package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Duas bocas ligadas por jogador. Passa tudo: gente, bicho, item, flecha e a mira das magias. */
final class Portals {
   private static final Map<UUID, List<Mouth>> OPEN = new HashMap<>();
   private static final Map<Entity, Long> RECENT = new HashMap<>();

   private Portals() {
   }

   static void open(MagicCast c) {
      List<Mouth> mouths = OPEN.computeIfAbsent(c.caster.getUUID(), k -> new ArrayList<>());
      mouths.removeIf(m -> m.cast.done || m.cast.level != c.level);
      if (mouths.size() >= 2) {
         mouths.remove(0).cast.done = true;
      }

      Vec3 flat = new Vec3(-c.look.x, 0.0, -c.look.z);
      Vec3 out = flat.lengthSqr() < 1.0E-3 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize();
      Mouth m = new Mouth(c, c.pos.add(0.0, 1.3, 0.0).add(out.scale(0.4)), out);
      mouths.add(m);
      SpellCaster.sound(c.level, m.pos, SoundEvents.END_PORTAL_FRAME_FILL, 1.5F, 0.6F);
      if (mouths.size() == 1) {
         Mc.actionBar(c.caster, Mc.tr("message.glyphmagic.portal_first").withStyle(ChatFormatting.AQUA));
      } else {
         SpellCaster.sound(c.level, m.pos, SoundEvents.PORTAL_TRIGGER, 0.3F, 1.6F);
      }
   }

   static void tick() {
      for (List<Mouth> mouths : new ArrayList<>(OPEN.values())) {
         mouths.removeIf(m -> m.cast.done || m.cast.age >= m.cast.duration);
         for (Mouth m : mouths) {
            if (m.age++ % 20 == 0) {
               Fx.disc(m.cast.level, m.pos, m.out, 1.4, m.cast.color(), 26);
            }
         }

         if (mouths.size() == 2) {
            pass(mouths.get(0), mouths.get(1));
            pass(mouths.get(1), mouths.get(0));
         }
      }

      RECENT.entrySet().removeIf(e -> e.getKey().isRemoved() || e.getKey().level().getGameTime() - e.getValue() > 25L);
   }

   private static void pass(Mouth a, Mouth b) {
      ServerLevel level = a.cast.level;
      for (Entity e : level.getEntities((Entity)null, AABB.ofSize(a.pos, 5.0, 5.0, 5.0), Portals::movable)) {
         Vec3 v = e.getDeltaMovement();
         double reach = 1.25 + Math.min(2.0, v.length() * 0.6);
         if (RECENT.containsKey(e) || Aim.center(e).distanceTo(a.pos) > reach) {
            continue;
         }

         RECENT.put(e, level.getGameTime());
         Vec3 to = b.pos.add(b.out.scale(1.0)).add(0.0, -1.25, 0.0);
         double speed = Math.max(0.25, v.length());
         float yaw = (float)(Math.toDegrees(Math.atan2(-b.out.x, b.out.z)));
         level.sendParticles(ParticleTypes.REVERSE_PORTAL, a.pos.x, a.pos.y, a.pos.z, 20, 0.3, 0.5, 0.3, 0.05);
         if (e instanceof ServerPlayer p) {
            McServer.teleport(p, level, to.x, to.y, to.z, yaw, p.getXRot());
         } else {
            boolean shot = !(e instanceof LivingEntity);
            Vec3 at = shot ? b.pos.add(b.out.scale(0.8)) : to;
            e.teleportTo(at.x, at.y, at.z);
         }

         e.setDeltaMovement(b.out.scale(speed).add(0.0, Math.max(0.0, v.y * 0.3), 0.0));
         if (e instanceof AbstractHurtingProjectile h) {
            double power = new Vec3(h.xPower, h.yPower, h.zPower).length();
            h.xPower = b.out.x * power;
            h.yPower = 0.0;
            h.zPower = b.out.z * power;
         }

         e.hurtMarked = true;
         Mc.resetFallDistance(e);
         level.sendParticles(ParticleTypes.REVERSE_PORTAL, b.pos.x, b.pos.y, b.pos.z, 20, 0.3, 0.5, 0.3, 0.05);
         SpellCaster.sound(level, b.pos, SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.4F);
         if (e instanceof LivingEntity l) {
            // Cada travessia conta de novo para as infusoes.
            a.cast.touched.remove(l);
            a.cast.hit(l, 0.0F);
         }
      }
   }

   private static boolean movable(Entity e) {
      return e.isAlive() && !e.isSpectator() && !e.isPassenger() && !(e instanceof Display) && !(e instanceof HangingEntity) && !e.getTags().contains(Debris.TAG);
   }

   /** Se a mira passa por uma boca, diz de onde ela sai. */
   static Exit crossing(ServerPlayer p, ServerLevel level, Vec3 eye, Vec3 look, double dist) {
      List<Mouth> mouths = OPEN.getOrDefault(p.getUUID(), List.of());
      if (mouths.size() == 2) {
         for (int i = 0; i < 2; i++) {
            Mouth m = mouths.get(i);
            double along = m.pos.subtract(eye).dot(look);
            if (m.cast.level == level && along > 0.5 && along < dist + 1.0 && eye.add(look.scale(along)).distanceTo(m.pos) < 1.2) {
               Mouth o = mouths.get(1 - i);
               return new Exit(o.pos.add(o.out.scale(0.6)), o.out);
            }
         }
      }

      return null;
   }

   /** Segundo lugar de um feitico com a infusao Portal: a boca mais distante do jogador ou outro inimigo por perto. */
   static Vec3 otherMouth(MagicCast c) {
      Mouth far = null;
      for (Mouth m : OPEN.getOrDefault(c.caster.getUUID(), List.of())) {
         if (m.cast.level == c.level && !m.cast.done && (far == null || m.pos.distanceTo(c.pos) > far.pos.distanceTo(c.pos))) {
            far = m;
         }
      }

      if (far != null && far.pos.distanceTo(c.pos) > 4.0) {
         return Aim.ground(c.level, far.pos.add(far.out.scale(2.0)));
      }

      LivingEntity other = null;
      for (LivingEntity e : c.living(c.pos, 24.0)) {
         double d = e.position().distanceTo(c.pos);
         if (d > 3.5 && (other == null || d < other.position().distanceTo(c.pos))) {
            other = e;
         }
      }

      if (other != null) {
         return other.position();
      }

      Vec3 side = new Vec3(-c.look.z, 0.0, c.look.x);
      side = side.lengthSqr() < 1.0E-3 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
      return Aim.ground(c.level, c.pos.add(side.scale(6.0)).add(0.0, 2.0, 0.0));
   }

   static void forget(UUID id) {
      List<Mouth> l = OPEN.remove(id);
      if (l != null) {
         l.forEach(m -> m.cast.done = true);
      }
   }

   static void clear() {
      OPEN.clear();
      RECENT.clear();
   }

   record Exit(Vec3 pos, Vec3 dir) {
   }

   private static final class Mouth {
      final MagicCast cast;
      final Vec3 pos;
      final Vec3 out;
      int age;

      Mouth(MagicCast cast, Vec3 pos, Vec3 out) {
         this.cast = cast;
         this.pos = pos;
         this.out = out;
      }
   }
}
