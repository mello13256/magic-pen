package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.network.ShieldSyncMessage;
import com.avisnetwork.glyphmagic.platform.Platform;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class ShieldManager {
   public static final int DURATION = 160;
   public static final double RADIUS = 1.7;
   private static final Map<UUID, Integer> ACTIVE = new HashMap();

   private ShieldManager() {
   }

   public static void activate(ServerPlayer player) {
      activate(player, 160);
   }

   public static void activate(ServerPlayer player, int ticks) {
      ACTIVE.put(player.getUUID(), ticks);
      sync(player, ticks);
      ServerLevel level = Mc.serverLevel(player);
      Vec3 c = center(player);
      SpellCaster.sound(level, c, SoundEvents.BEACON_ACTIVATE, 1.0F, 1.5F);
      SpellCaster.sound(level, c, Sounds.RESONATE, 1.0F, 0.8F);

      for (int i = 0; i < 24; i++) {
         Vec3 d = randomUnit(level);
         level.sendParticles(
            ParticleTypes.END_ROD, c.x + d.x * 1.7, c.y + d.y * 1.7, c.z + d.z * 1.7, 1, 0.0, 0.0, 0.0, 0.0
         );
      }
   }

   public static boolean isShielded(Player player) {
      return ACTIVE.containsKey(player.getUUID());
   }

   public static int ticksLeft(Player player) {
      Integer left = (Integer)ACTIVE.get(player.getUUID());
      return left == null ? 0 : left;
   }

   private static Vec3 center(Entity e) {
      return e.position().add(0.0, e.getBbHeight() / 2.0F, 0.0);
   }

   private static void sync(ServerPlayer player, int ticks) {
      Platform.get().sendToTrackingAndSelf(player, new ShieldSyncMessage(player.getId(), ticks));
   }

   public static void tickPlayer(ServerPlayer player) {
      Integer left = (Integer)ACTIVE.get(player.getUUID());
      if (left != null) {
         if (left > 0 && player.isAlive()) {
            ACTIVE.put(player.getUUID(), left - 1);
            ServerLevel level = Mc.serverLevel(player);
            Vec3 c = center(player);
            if (player.tickCount % 3 == 0) {
               for (int i = 0; i < 1; i++) {
                  Vec3 d = randomUnit(level);
                  level.sendParticles(
                     Mc.dust(Spell.ESPELHO.color(), 0.8F),
                     c.x + d.x * 1.7,
                     c.y + d.y * 1.7,
                     c.z + d.z * 1.7,
                     1,
                     0.0,
                     0.0,
                     0.0,
                     0.0
                  );
               }
            }

            for (Projectile p : level.getEntitiesOfClass(Projectile.class, player.getBoundingBox().inflate(4.2))) {
               if (p.getOwner() != player) {
                  Vec3 v = p.getDeltaMovement();
                  if (!(v.lengthSqr() < 0.01)) {
                     Vec3 rel = p.position().add(0.0, p.getBbHeight() / 2.0F, 0.0).subtract(c);
                     double dist = rel.length();
                     if (!(dist > 2.9)) {
                        Vec3 n = dist < 0.001 ? new Vec3(0.0, 1.0, 0.0) : rel.scale(1.0 / dist);
                        if (!(v.dot(n) >= 0.0)) {
                           Vec3 reflected = v.subtract(n.scale(2.0 * v.dot(n))).scale(0.6);
                           p.setDeltaMovement(reflected);
                           if (p instanceof AbstractHurtingProjectile) {
                              ProjectileCompat.reflectPower((AbstractHurtingProjectile)p, n);
                           }

                           p.setOwner(player);
                           p.hurtMarked = true;
                           p.hasImpulse = true;
                           Vec3 at = c.add(n.scale(1.7));
                           level.sendParticles(Particles.SPARK, at.x, at.y, at.z, 10, 0.1, 0.1, 0.1, 0.2);
                           SpellCaster.sound(level, at, SoundEvents.SHIELD_BLOCK, 0.9F, 1.4F);
                        }
                     }
                  }
               }
            }

            if (player.tickCount % 4 == 0) {
               for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(2.3))) {
                  if ((!(mob instanceof TamableAnimal) || !((TamableAnimal)mob).isOwnedBy(player)) && !mob.isPassengerOfSameVehicle(player)) {
                     Vec3 rel = mob.position().subtract(player.position());
                     if (!(Mc.horizontalDistanceSqr(rel) > 6.76F)) {
                        Mc.knockback(mob, 0.9, player.getX() - mob.getX(), player.getZ() - mob.getZ());
                        mob.hurtMarked = true;
                        Vec3 at = center(mob);
                        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.08);
                        SpellCaster.sound(level, at, Sounds.AMETHYST_HIT, 0.8F, 1.6F);
                     }
                  }
               }
            }
         } else {
            end(player);
         }
      }
   }

   private static void end(ServerPlayer player) {
      ACTIVE.remove(player.getUUID());
      sync(player, 0);
      SpellCaster.sound(Mc.serverLevel(player), center(player), SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.5F);
   }

   public static boolean blocksDamage(Entity target, DamageSource source) {
      if (target instanceof ServerPlayer && isShielded((ServerPlayer)target) && Mc.isProjectile(source)) {
         ServerPlayer player = (ServerPlayer)target;
         Vec3 c = center(player);
         Mc.serverLevel(player).sendParticles(Particles.SPARK, c.x, c.y, c.z, 12, 0.6, 0.6, 0.6, 0.2);
         return true;
      } else {
         return false;
      }
   }

   public static void onStartTracking(Entity target, ServerPlayer watcher) {
      if (target instanceof ServerPlayer) {
         Integer left = (Integer)ACTIVE.get(target.getUUID());
         if (left != null && left > 0) {
            Platform.get().sendToPlayer(watcher, new ShieldSyncMessage(target.getId(), left));
         }
      }
   }

   public static void onDeathOrDimensionChange(Entity e) {
      if (e instanceof ServerPlayer && ACTIVE.containsKey(e.getUUID())) {
         end((ServerPlayer)e);
      }
   }

   public static void forget(UUID id) {
      ACTIVE.remove(id);
   }

   public static void clear() {
      ACTIVE.clear();
   }

   private static Vec3 randomUnit(ServerLevel level) {
      double z = level.getRandom().nextDouble() * 2.0 - 1.0;
      double a = level.getRandom().nextDouble() * Math.PI * 2.0;
      double r = Math.sqrt(1.0 - z * z);
      return new Vec3(r * Math.cos(a), z, r * Math.sin(a));
   }
}
