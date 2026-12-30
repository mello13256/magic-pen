package com.avisnetwork.glyphmagic.spell;

import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.phys.Vec3;

final class ProjectileCompat {
   private ProjectileCompat() {
   }

   static void reflectPower(AbstractHurtingProjectile h, Vec3 n) {
      Vec3 pow = new Vec3(h.xPower, h.yPower, h.zPower);
      Vec3 rp = pow.subtract(n.scale(2.0 * pow.dot(n)));
      h.xPower = rp.x;
      h.yPower = rp.y;
      h.zPower = rp.z;
   }
}
