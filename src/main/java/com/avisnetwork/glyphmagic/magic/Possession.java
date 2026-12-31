package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** O jogador entra no mob: anda, pula e ataca por ele. O corpo fica para tras, parado e vulneravel. */
public final class Possession {
   private static final Map<UUID, Host> HOSTS = new HashMap<>();

   private Possession() {
   }

   static boolean enter(Cast c, LivingEntity target, int duration) {
      if (!(target instanceof Mob mob) || mob instanceof EnderDragon || mob instanceof WitherBoss || mob instanceof Warden || mob instanceof com.avisnetwork.glyphmagic.story.Guardian || mob instanceof com.avisnetwork.glyphmagic.story.Titan || mob.isVehicle()) {
         return false;
      }

      if (!(c.caster instanceof ServerPlayer p)) {
         return false;
      }

      leave(p);
      ArmorStand body = EntityType.ARMOR_STAND.create(c.level);
      if (body == null) {
         return false;
      }

      body.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0.0F);
      ItemStack head = new ItemStack(Items.PLAYER_HEAD);
      head.getOrCreateTag().putString("SkullOwner", p.getGameProfile().getName());
      body.setItemSlot(EquipmentSlot.HEAD, head);
      body.setItemSlot(EquipmentSlot.CHEST, p.getItemBySlot(EquipmentSlot.CHEST).copy());
      body.setItemSlot(EquipmentSlot.LEGS, p.getItemBySlot(EquipmentSlot.LEGS).copy());
      body.setItemSlot(EquipmentSlot.FEET, p.getItemBySlot(EquipmentSlot.FEET).copy());
      body.setCustomName(p.getName());
      body.addTag("glyphmagic_fx");
      c.level.addFreshEntity(body);

      Host h = new Host(c, p, mob, body);
      mob.stopRiding();
      mob.setTarget(null);
      flags(mob, false);
      if (!p.startRiding(mob, true)) {
         flags(mob, true);
         body.discard();
         return false;
      }

      HOSTS.put(p.getUUID(), h);
      p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, duration, 0, false, false));
      c.burst(Cast.center(mob), 1.8);
      c.fx(FxMsg.AURA, mob).p(3).size(0.8).life(duration).send(c.level);
      c.fx(FxMsg.CIRCLE, body.position().add(0.0, 0.06, 0.0)).size(1.3).p(5).life(duration).send(c.level);
      c.fx(FxMsg.THREAD, body).to(mob).size(0.1).life(30).send(c.level);
      Fx.sound(c.level, mob.position(), SoundEvents.SOUL_ESCAPE, 3.0F, 0.6F);
      Fx.sound(c.level, mob.position(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 0.6F, 1.4F);
      h.left = duration;
      c.later(4, () -> {
         if (HOSTS.get(p.getUUID()) == h) {
            net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
            t.putString("t", "Você está em " + mob.getDisplayName().getString() + ". Agache para sair.");
            com.avisnetwork.glyphmagic.net.Net.toPlayer(p, "dica", t);
         }
      });
      return true;
   }

   private static void flags(Mob mob, boolean on) {
      for (Goal.Flag f : Goal.Flag.values()) {
         mob.goalSelector.setControlFlag(f, on);
         mob.targetSelector.setControlFlag(f, on);
      }
   }

   static boolean isHosted(ServerPlayer p) {
      return HOSTS.containsKey(p.getUUID());
   }

   static boolean isBodyOrHost(Entity e, ServerPlayer p) {
      if (e instanceof ArmorStand) {
         return true;
      }

      Host h = HOSTS.get(p.getUUID());
      return h != null && h.mob == e;
   }

   static void tick() {
      for (Host h : new ArrayList<>(HOSTS.values())) {
         if (--h.left <= 0 || !h.mob.isAlive() || h.player.getVehicle() != h.mob || !h.player.isAlive() || h.player.level() != h.body.level()) {
            leave(h.player);
            continue;
         }

         if (!h.body.isAlive()) {
            leave(h.player);
            h.player.hurt(h.player.damageSources().magic(), 6.0F);
            continue;
         }

         boolean swing = h.player.swinging && h.player.swingTime <= 0;
         if (swing && !h.swung) {
            attack(h);
         }

         h.swung = swing;
         h.wait = Math.max(0, h.wait - 1);
         h.age++;
         bodyInDanger(h);
      }
   }

   /** Roda no inicio do tick do mob, para o movimento dele obedecer ao jogador. */
   public static void drive(LivingEntity e) {
      if (HOSTS.isEmpty() || !(e instanceof Mob mob) || !(mob.getFirstPassenger() instanceof ServerPlayer p)) {
         return;
      }

      Host h = HOSTS.get(p.getUUID());
      if (h == null || h.mob != mob) {
         return;
      }

      flags(mob, false);
      mob.getNavigation().stop();
      mob.setTarget(null);
      mob.setYRot(p.getYRot());
      mob.setXRot(p.getXRot() * 0.5F);
      mob.yBodyRot = p.getYRot();
      mob.yHeadRot = p.getYRot();
      double yaw = Math.toRadians(p.getYRot());
      double speed = Math.max(0.2, Math.min(0.45, mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.15));
      double fx = -Math.sin(yaw) * p.zza + Math.cos(yaw) * p.xxa;
      double fz = Math.cos(yaw) * p.zza + Math.sin(yaw) * p.xxa;
      Vec3 v = mob.getDeltaMovement();
      if (flies(mob)) {
         Vec3 look = p.getLookAngle();
         mob.setDeltaMovement(look.scale(p.zza * 0.45).add(Math.cos(yaw) * p.xxa * 0.3, p.isShiftKeyDown() ? -0.2 : 0.0, Math.sin(yaw) * p.xxa * 0.3));
      } else {
         double up = v.y;
         if (jumping(p) && mob.onGround()) {
            up = 0.5;
         } else if (jumping(p) && mob.isInWater()) {
            up = 0.12;
         } else if (mob.horizontalCollision && mob.onGround() && p.zza > 0.0F) {
            up = 0.45;
         }

         mob.setDeltaMovement(fx * speed, up, fz * speed);
      }

      p.resetFallDistance();
   }

   private static boolean jumping(ServerPlayer p) {
      return net.minecraftforge.fml.util.ObfuscationReflectionHelper.<Boolean, LivingEntity>getPrivateValue(LivingEntity.class, p, "f_20899_") == Boolean.TRUE;
   }

   private static boolean flies(Mob m) {
      return m instanceof FlyingMob || m instanceof FlyingAnimal || m instanceof Blaze || m instanceof Vex || m.isNoGravity();
   }

   private static void attack(Host h) {
      if (h.wait > 0) {
         return;
      }

      h.cast.follow();
      ServerPlayer p = h.player;
      Mob mob = h.mob;
      ServerLevel level = p.serverLevel();
      Vec3 look = p.getLookAngle();
      Vec3 from = mob.getEyePosition().add(look.scale(mob.getBbWidth() * 0.6 + 0.4));
      h.wait = 12;
      mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
      if (mob instanceof Creeper) {
         level.explode(mob, mob.getX(), mob.getY() + 0.5, mob.getZ(), 3.0F, Level.ExplosionInteraction.NONE);
         for (LivingEntity e : h.cast.living(mob.position(), 5.0)) {
            strike(h, e, 18.0F);
         }

         mob.discard();
         leave(p);
         return;
      }

      if (mob instanceof Ghast) {
         LargeFireball f = new LargeFireball(level, mob, look.x, look.y, look.z, 1);
         f.setPos(from);
         level.addFreshEntity(f);
         h.wait = 25;
         Fx.sound(level, from, SoundEvents.GHAST_SHOOT, 1.5F, 1.0F);
         return;
      }

      if (mob instanceof Blaze) {
         SmallFireball f = new SmallFireball(level, mob, look.x, look.y, look.z);
         f.setPos(from);
         level.addFreshEntity(f);
         h.wait = 7;
         Fx.sound(level, from, SoundEvents.BLAZE_SHOOT, 1.0F, 1.0F);
         return;
      }

      LivingEntity near = mark(h, 4.0 + mob.getBbWidth());
      if (near == null && mob instanceof EnderMan) {
         Vec3 to = h.cast.wall(24.0);
         mob.teleportTo(to.x, to.y, to.z);
         mob.hurtMarked = true;
         Fx.sound(level, to, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
         h.wait = 20;
         return;
      }

      if (near == null && mob instanceof RangedAttackMob ranged) {
         LivingEntity far = mark(h, 28.0);
         if (far != null) {
            ranged.performRangedAttack(far, 1.0F);
         } else {
            Arrow a = new Arrow(level, mob);
            a.setPos(from);
            a.shoot(look.x, look.y, look.z, 2.2F, 2.0F);
            level.addFreshEntity(a);
            Fx.sound(level, from, SoundEvents.ARROW_SHOOT, 1.0F, 1.0F);
         }

         h.wait = 18;
         return;
      }

      if (near != null) {
         float damage = mob.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 3.0F : (float)mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
         strike(h, near, Math.max(3.0F, damage * 1.5F));
         near.knockback(0.6, mob.getX() - near.getX(), mob.getZ() - near.getZ());
         near.hurtMarked = true;
         Vec3 at = Cast.center(near);
         level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
         Fx.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 1.0F, 0.8F);
      }
   }

   private static LivingEntity mark(Host h, double range) {
      ServerPlayer p = h.player;
      Vec3 eye = p.getEyePosition();
      Vec3 look = p.getLookAngle();
      LivingEntity best = null;
      double score = 0.86;
      for (LivingEntity e : h.cast.living(eye.add(look.scale(range / 2.0)), range / 2.0 + 1.5)) {
         Vec3 to = Cast.center(e).subtract(eye);
         double dot = to.normalize().dot(look);
         if (to.length() <= range && dot > score) {
            score = dot;
            best = e;
         }
      }

      return best;
   }

   private static void strike(Host h, LivingEntity e, float damage) {
      h.cast.hit(e, damage);
      h.cast.impact(Cast.center(e));
   }

   /** Mobs hostis percebem o corpo parado e vao atras dele. */
   private static void bodyInDanger(Host h) {
      if (h.age % 20 != 0) {
         return;
      }

      ServerLevel level = h.player.serverLevel();
      for (Mob m : level.getEntitiesOfClass(Mob.class, h.body.getBoundingBox().inflate(12.0), m -> m instanceof Enemy && m != h.mob && m.getTarget() == null)) {
         if (m.distanceToSqr(h.body) < 4.0) {
            m.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            Fx.sound(level, h.body.position(), SoundEvents.PLAYER_HURT, 1.0F, 1.0F);
            float left = h.player.getHealth() - 3.0F;
            h.player.displayClientMessage(net.minecraft.network.chat.Component.literal("§cSeu corpo está apanhando!"), true);
            if (left <= 2.0F) {
               leave(h.player);
            } else {
               h.player.setHealth(left);
            }

            return;
         }

         m.getNavigation().moveTo(h.body, 1.1);
      }
   }

   /** Quem apanha e o mob, nao o jogador la dentro. */
   public static boolean onAttacked(LivingEntity target, DamageSource source, float amount) {
      if (target instanceof ServerPlayer p) {
         Host h = HOSTS.get(p.getUUID());
         if (h != null && h.mob.isAlive()) {
            if (source.getEntity() != p && source.getEntity() != h.mob) {
               h.mob.hurt(source, amount);
            }

            return true;
         }
      }

      return false;
   }

   static void leave(ServerPlayer p) {
      Host h = HOSTS.remove(p.getUUID());
      if (h == null) {
         return;
      }

      Vec3 back = h.body.position();
      float yaw = h.body.getYRot();
      p.stopRiding();
      p.removeEffect(MobEffects.INVISIBILITY);
      if (h.mob.isAlive()) {
         flags(h.mob, true);
      }

      if (p.level() == h.body.level()) {
         p.teleportTo(p.serverLevel(), back.x, back.y, back.z, yaw, 0.0F);
      }

      p.resetFallDistance();
      h.cast.burst(back.add(0.0, 1.0, 0.0), 1.5);
      Fx.sound((ServerLevel)h.body.level(), back, SoundEvents.SOUL_ESCAPE, 3.0F, 1.2F);
      h.body.discard();
   }

   static void leaveAll() {
      for (Host h : new ArrayList<>(HOSTS.values())) {
         leave(h.player);
      }
   }

   private static final class Host {
      final Cast cast;
      final ServerPlayer player;
      final Mob mob;
      final ArmorStand body;
      boolean swung;
      int wait;
      int age;
      int left;

      Host(Cast cast, ServerPlayer player, Mob mob, ArmorStand body) {
         this.cast = cast;
         this.player = player;
         this.mob = mob;
         this.body = body;
      }
   }
}
