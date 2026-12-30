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
      if (ModContent.HOVERING != null && e.m_21023_((MobEffect)ModContent.HOVERING.get()) && !e.m_21023_(MobEffects.f_19620_)) {
         if (!Mc.onGround(e) && !e.m_20069_() && !e.m_20077_()) {
            Vec3 v = e.m_20184_();
            double y = e.m_6144_() ? -0.18 : Math.sin(e.f_19797_ * 0.15) * 0.025;
            e.m_20334_(v.f_82479_, y, v.f_82481_);
            Mc.resetFallDistance(e);
         }
      }
   }
}
