package com.avisnetwork.glyphmagic.magic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** As sombras deixadas pelo Eco repetem o que o dono conjura. */
final class Echoes {
   static final Set<String> SKIP = Set.of("A", "SS", "VS", "VA", "VL", "RA", "LS", "RL", "L", "MM", "HH", "VH", "LH", "S", "H", "RH", "FH", "GV", "RVA", "FVA", "GLS");
   static final Map<UUID, List<Live>> ON = new HashMap<>();

   private Echoes() {
   }

   static void clear() {
      ON.clear();
   }

   static void cast(Cast c) {
      List<Live> l = ON.get(c.caster.getUUID());
      if (l == null || SKIP.contains(c.f.form)) {
         return;
      }

      LivingEntity prey = c.mark(40.0);
      Vec3 at = prey != null ? Cast.center(prey) : c.wall(40.0);
      for (Live e : new ArrayList<>(l)) {
         if (e.dead) {
            continue;
         }

         c.later(12, () -> {
            Cast r = new Cast(c.caster, c.f, at.subtract(e.pos.add(0.0, 1.6, 0.0)), c.power * 0.7);
            r.eye = e.pos.add(0.0, 1.6, 0.0);
            r.repeat = 1;
            r.prey = prey;
            r.strokes = c.strokes;
            Magic.cast(r);
            if (e.cast.inf != null) {
               Touch.impact(e.cast, e.cast.inf, at);
            }
         });
      }
   }
}
