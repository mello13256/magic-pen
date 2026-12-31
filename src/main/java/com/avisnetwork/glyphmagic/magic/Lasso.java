package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O laco telecinetico: uma vara bamba de luz com a criatura pendurada na ponta. */
public final class Lasso {
   private static final Map<UUID, Hold> ON = new HashMap<>();
   private static final List<Thrown> THROWN = new ArrayList<>();

   private static final class Hold {
      ServerPlayer player;
      Entity prey;
      Cast cast;
      double dist;
      int fx;
      int age;
      Vec3 tip;
      Vec3 last = Vec3.ZERO;
      int wait;
      boolean gravity;
   }

   private static final class Thrown {
      Cast cast;
      Entity prey;
      int age;
      Vec3 last;
      final List<Entity> hit = new ArrayList<>();
   }

   private Lasso() {
   }

   public static boolean holding(Player p) {
      return ON.containsKey(p.getUUID());
   }

   public static boolean held(Entity e) {
      for (Hold h : ON.values()) {
         if (h.prey == e) {
            return true;
         }
      }

      return false;
   }

   static void clear() {
      new ArrayList<>(ON.values()).forEach(h -> release(h.player));
      THROWN.clear();
   }

   static void start(Cast c) {
      if (!(c.caster instanceof ServerPlayer p)) {
         // Chefes nao carregam ninguem no laco: eles puxam.
         LivingEntity e = c.mark(24.0);
         if (e != null) {
            c.fx(FxMsg.THREAD, c.caster).to(e).size(0.12).life(16).send(c.level);
            c.pull(e, c.eye, 1.6);
            c.hit(e, 3.0);
         }

         return;
      }

      release(p);
      Entity prey = c.mark(32.0);
      if (prey == null) {
         double best = 1.6;
         for (Entity e : c.level.getEntities(p, new AABB(c.eye, c.eye.add(c.look.scale(24.0))).inflate(1.5), e -> e.isAlive() && !(e instanceof Player) && !e.isSpectator() && e.isPickable() | e instanceof net.minecraft.world.entity.item.ItemEntity)) {
            Vec3 to = Cast.center(e).subtract(c.eye);
            double off = to.subtract(c.look.scale(to.dot(c.look))).length();
            if (off < best && to.dot(c.look) > 0.0) {
               best = off;
               prey = e;
            }
         }
      }

      if (prey == null || prey instanceof com.avisnetwork.glyphmagic.story.Guardian || prey instanceof com.avisnetwork.glyphmagic.story.Titan || prey instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) {
         c.failed = "Mire numa criatura";
         return;
      }

      Hold h = new Hold();
      h.player = p;
      h.prey = prey;
      h.cast = c;
      h.dist = Math.max(3.0, Math.min(14.0, Cast.center(prey).distanceTo(c.eye)));
      h.tip = Cast.center(prey);
      h.gravity = prey.isNoGravity();
      h.fx = new Fx(FxMsg.ROPE, p).to(prey).size(0.16).color(c.c1, c.c2).life(20 * 60 * 10).send(c.level);
      prey.stopRiding();
      if (prey instanceof Mob m) {
         m.setTarget(null);
      }

      ON.put(p.getUUID(), h);
      c.sound(prey.position(), SoundEvents.LEASH_KNOT_PLACE, 1.5, 0.8);
      c.sound(prey.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.8, 1.6);
      tell(p, true);
   }

   private static void tell(ServerPlayer p, boolean on) {
      CompoundTag t = new CompoundTag();
      t.putBoolean("on", on);
      Net.toPlayer(p, "lasso", t);
   }

   public static void scroll(ServerPlayer p, double d) {
      Hold h = ON.get(p.getUUID());
      if (h != null) {
         h.dist = Math.max(2.5, Math.min(26.0, h.dist + Math.max(-3.0, Math.min(3.0, d)) * 1.4));
      }
   }

   public static void release(ServerPlayer p) {
      Hold h = ON.remove(p.getUUID());
      if (h != null) {
         Fx.end(h.cast.level, h.fx, h.prey.position());
         h.prey.fallDistance = 0.0F;
         h.prey.setNoGravity(h.gravity);
         Thrown t = new Thrown();
         t.cast = h.cast;
         t.prey = h.prey;
         t.last = h.prey.getDeltaMovement();
         THROWN.add(t);
         tell(p, false);
      }
   }

   public static void hurl(ServerPlayer p) {
      Hold h = ON.get(p.getUUID());
      if (h == null) {
         return;
      }

      release(p);
      Vec3 v = p.getLookAngle().scale(2.9).add(h.last.scale(0.35));
      h.prey.setDeltaMovement(v);
      h.prey.hurtMarked = true;
      THROWN.get(THROWN.size() - 1).last = v;
      Vec3 at = Cast.center(h.prey);
      h.cast.fx(FxMsg.SHOCK, at).size(2.5).p(1).to(p.getLookAngle()).life(12).send(h.cast.level);
      h.cast.burst(at, 1.2);
      h.cast.sound(at, SoundEvents.TRIDENT_RIPTIDE_3, 1.0, 1.2);
   }

   static void tick() {
      for (Hold h : new ArrayList<>(ON.values())) {
         ServerPlayer p = h.player;
         if (!p.isAlive() || p.isRemoved() || !h.prey.isAlive() || h.prey.level() != p.level() || h.prey.distanceTo(p) > 48.0F) {
            release(p);
            continue;
         }

         if (++h.age % 10 == 0 && !Mage.of(p).spend(p, 1.0)) {
            release(p);
            continue;
         }

         // A ponta da vara persegue a mira; a criatura persegue a ponta. Duas molas = vara bamba.
         Vec3 want = p.getEyePosition().add(p.getLookAngle().scale(h.dist));
         h.tip = h.tip.add(want.subtract(h.tip).scale(0.34));
         Vec3 at = Cast.center(h.prey);
         Vec3 v = h.last.scale(0.72).add(h.tip.subtract(at).scale(0.24));
         double n = v.length();
         if (n > 3.2) {
            v = v.scale(3.2 / n);
         }

         h.prey.setNoGravity(true);
         h.prey.setDeltaMovement(v);
         h.prey.hurtMarked = true;
         h.prey.fallDistance = 0.0F;
         if (h.wait > 0) {
            h.wait--;
         } else if (slam(h.cast, h.prey, h.last, null)) {
            h.wait = 7;
         }

         h.last = v;
      }

      for (Thrown t : new ArrayList<>(THROWN)) {
         if (++t.age > 50 || !t.prey.isAlive()) {
            THROWN.remove(t);
            continue;
         }

         if (t.age % 2 == 0 && t.last.length() > 0.8) {
            t.cast.fx(FxMsg.BURST, Cast.center(t.prey)).size(0.5).p(4).life(12).send(t.cast.level);
         }

         if (t.age > 1 && slam(t.cast, t.prey, t.last, t.hit)) {
            THROWN.remove(t);
         } else {
            t.last = t.prey.getDeltaMovement();
         }
      }
   }

   /** Bateu na parede, no chao ou em alguem? */
   private static boolean slam(Cast c, Entity prey, Vec3 v, List<Entity> once) {
      double speed = v.length();
      if (speed < 0.65) {
         return false;
      }

      for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, prey.getBoundingBox().inflate(0.35).expandTowards(v.scale(0.5)), e -> e != prey && !c.ally(e) && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
         if (once == null || !once.contains(e)) {
            if (once != null) {
               once.add(e);
            }

            c.poke(e, 2.0 + speed * 3.5);
            c.push(e, v.scale(0.7).add(0.0, 0.25, 0.0));
            if (prey instanceof LivingEntity l) {
               c.poke(l, 1.0 + speed * 2.0);
            }

            c.fx(FxMsg.BURST, Cast.center(e)).size(0.9).p(2).life(14).send(c.level);
            c.sound(e.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2, 0.8);
            if (once == null) {
               return true;
            }
         }
      }

      if (prey.horizontalCollision && v.horizontalDistance() > 0.65 || prey.verticalCollision && Math.abs(v.y) > 0.75) {
         Vec3 at = Cast.center(prey);
         if (prey instanceof LivingEntity l) {
            c.poke(l, 2.0 + speed * 5.0);
         }

         c.shock(at, 1.5 + speed);
         new Fx(FxMsg.BURST, at).size(1.1).p(6).block(c.soil(at)).color(0xB8AFA0, 0xE8E0D4).p(6).life(24).send(c.level);
         c.shake(at, Math.min(0.8, speed * 0.25));
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 0.7, 1.3);
         return true;
      }

      return false;
   }
}
