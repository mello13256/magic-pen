package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** Fio da alma: o dano de um vira dano de todos. */
public final class Links {
   record Knot(Cast cast, List<LivingEntity> all) {
   }

   static final Map<LivingEntity, Knot> ON = new HashMap<>();
   private static boolean busy;

   private Links() {
   }

   static void clear() {
      ON.clear();
   }

   public static void damaged(LivingEntity e, float amount) {
      Knot k = busy ? null : ON.get(e);
      if (k == null || amount < 0.5F) {
         return;
      }

      busy = true;
      try {
         for (LivingEntity o : k.all) {
            if (o != e && o.isAlive()) {
               o.invulnerableTime = 0;
               o.hurt(k.cast.level.damageSources().indirectMagic(k.cast.caster, k.cast.caster), amount * 0.8F);
               k.cast.burst(Cast.center(o), 0.5);
            }
         }

         k.cast.impact(Cast.center(e));
         k.cast.sound(e.position(), SoundEvents.SOUL_ESCAPE, 2.0, 1.4);
      } finally {
         busy = false;
      }
   }
}
