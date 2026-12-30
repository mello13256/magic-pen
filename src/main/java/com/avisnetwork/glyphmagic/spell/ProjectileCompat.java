package com.avisnetwork.glyphmagic.spell;

import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.Vec3;

final class ProjectileCompat {
   private ProjectileCompat() {
   }

   static void reflectPower(AbstractHurtingProjectile h, Vec3 n) {
      Vec3 pow = new Vec3(h.f_36813_, h.f_36814_, h.f_36815_);
      Vec3 rp = pow.m_82546_(n.m_82490_(2.0 * pow.m_82526_(n)));
      h.f_36813_ = rp.f_82479_;
      h.f_36814_ = rp.f_82480_;
      h.f_36815_ = rp.f_82481_;
   }
}
