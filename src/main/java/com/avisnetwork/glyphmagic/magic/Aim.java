package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.SpellCaster;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Para onde a magia vai. Se a mira atravessa um portal do proprio jogador, ela sai pelo outro lado. */
final class Aim {
   private Aim() {
   }

   static Vec3 point(ServerPlayer p, ServerLevel level, Vec3 look, double range) {
      Vec3 eye = p.getEyePosition();
      HitResult hit = SpellCaster.raycast(p, level, look, range);
      double dist = hit.getType() == HitResult.Type.MISS ? range : hit.getLocation().distanceTo(eye);
      Portals.Exit exit = Portals.crossing(p, level, eye, look, dist);
      if (exit != null) {
         BlockHitResult b = level.clip(
            new ClipContext(exit.pos(), exit.pos().add(exit.dir().scale(16.0)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)
         );
         return b.getType() == HitResult.Type.MISS ? ground(level, exit.pos().add(exit.dir().scale(5.0))) : b.getLocation();
      }

      if (hit instanceof EntityHitResult e) {
         return e.getEntity().position();
      }

      return hit.getType() == HitResult.Type.MISS ? ground(level, eye.add(look.scale(14.0))) : hit.getLocation();
   }

   /** Desce ate o chao, se ele estiver por perto. */
   static Vec3 ground(ServerLevel level, Vec3 v) {
      BlockHitResult b = level.clip(new ClipContext(v, v.add(0.0, -24.0, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
      return b.getType() == HitResult.Type.MISS ? v : b.getLocation();
   }

   /** O alvo na mira ou, se nao houver, o mais perto do ponto mirado. */
   static LivingEntity target(MagicCast c, double slack) {
      if (c.target != null && c.canAffect(c.target)) {
         return c.target;
      }

      HitResult hit = SpellCaster.raycast(c.caster, c.level, c.look, 40.0);
      if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity l && c.canAffect(l)) {
         return l;
      }

      return nearest(c, c.pos, slack);
   }

   static LivingEntity nearest(MagicCast c, Vec3 at, double r) {
      LivingEntity best = null;
      for (LivingEntity e : c.living(at, r)) {
         if (best == null || e.distanceToSqr(at) < best.distanceToSqr(at)) {
            best = e;
         }
      }

      return best;
   }

   static Vec3 center(Entity e) {
      return e.getBoundingBox().getCenter();
   }
}
