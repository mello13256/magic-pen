package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Quem esta dentro do espelho devolve o golpe. */
public final class Mirrors {
   static final Map<UUID, Cast> ON = new HashMap<>();
   private static boolean busy;

   private Mirrors() {
   }

   static void clear() {
      ON.clear();
   }

   public static boolean attacked(LivingEntity e, DamageSource source, float amount) {
      Cast c = ON.get(e.getUUID());
      if (c == null || busy || source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
         return false;
      }

      Vec3 at = Cast.center(e);
      if (source.getEntity() instanceof LivingEntity foe && foe != e) {
         busy = true;
         try {
            c.hit(foe, Math.min(30.0, amount * 1.5));
            Vec3 d = foe.position().subtract(e.position()).multiply(1.0, 0.0, 1.0).normalize();
            c.push(foe, d.scale(0.9).add(0.0, 0.35, 0.0));
            c.fx(FxMsg.BEAM, at).to(Cast.center(foe)).size(0.18).life(8).send(c.level);
            c.impact(Cast.center(foe));
         } finally {
            busy = false;
         }
      }

      c.sound(at, SoundEvents.AMETHYST_BLOCK_HIT, 1.6, 1.4);
      return true;
   }
}
