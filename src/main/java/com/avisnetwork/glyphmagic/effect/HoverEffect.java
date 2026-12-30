package com.avisnetwork.glyphmagic.effect;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.registry.ModContent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class HoverEffect extends MobEffect {
   public HoverEffect() {
      super(MobEffectCategory.BENEFICIAL, 15128319);
   }

   public static void tickEntity(LivingEntity e) {
      if (ModContent.HOVERING != null && e.hasEffect((MobEffect)ModContent.HOVERING.get()) && !e.hasEffect(MobEffects.LEVITATION)) {
         if (!Mc.onGround(e) && !e.isInWater() && !e.isInLava()) {
            Vec3 v = e.getDeltaMovement();
            double y = e.isShiftKeyDown() ? -0.18 : Math.sin(e.tickCount * 0.15) * 0.025;
            e.setDeltaMovement(v.x, y, v.z);
            Mc.resetFallDistance(e);
         }
      }
   }
}
