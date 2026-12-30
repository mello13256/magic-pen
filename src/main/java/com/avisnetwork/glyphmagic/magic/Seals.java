package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.spell.Particles;
import com.avisnetwork.glyphmagic.spell.Spell;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Prende alguem dentro da area de um feitico enquanto ele durar. */
final class Seals {
   private static final Set<String> HELD = new HashSet<>();

   private Seals() {
   }

   static void keep(MagicCast c, LivingEntity e) {
      String key = System.identityHashCode(c) + "/" + e.getId();
      if (!HELD.add(key)) {
         return;
      }

      boolean dome = c.core() == Spell.DOMINIO;
      Vec3 center = c.pos;
      double r = dome ? c.radius - 0.8 : Math.max(4.0, Math.min(12.0, c.radius));
      int ticks = Math.max(80, c.duration - c.age);
      if (!dome) {
         Fx.sphere(c.level, center, r + 0.6, Spell.DOMINIO.color(), ticks);
      }

      MagicEngine.run(ticks, t -> {
         if (!e.isAlive() || e.level() != c.level || dome && c.done) {
            return;
         }

         Vec3 rel = Aim.center(e).subtract(center);
         double d = rel.length();
         if (d > r) {
            Vec3 back = center.add(rel.scale((r - 0.5) / d)).add(0.0, -e.getBbHeight() / 2.0, 0.0);
            Vec3 at = d > r + 6.0 ? center : back;
            if (e instanceof ServerPlayer p) {
               McServer.teleport(p, at.x, at.y, at.z);
            } else {
               e.teleportTo(at.x, at.y, at.z);
            }

            e.setDeltaMovement(rel.scale(-0.35 / d));
            e.hurtMarked = true;
            Vec3 wall = center.add(rel.scale(r / d));
            c.level.sendParticles(Particles.SPARK, wall.x, wall.y, wall.z, 10, 0.3, 0.3, 0.3, 0.1);
         }
      }, () -> HELD.remove(key));
   }

   static void clear() {
      HELD.clear();
   }
}
