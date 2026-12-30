package com.avisnetwork.glyphmagic.magic;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Porta de entrada dos eventos de dano para as magias. */
public final class MagicEvents {
   private MagicEvents() {
   }

   public static boolean blocksDamage(LivingEntity target, DamageSource source, float amount) {
      return Possession.onAttacked(target, source, amount) || TimeStop.onAttacked(target, source, amount) || Mirrors.onAttacked(target, source, amount);
   }

   public static void damaged(LivingEntity target, DamageSource source, float amount) {
      SoulLinks.onDamaged(target, source, amount);
   }
}
