package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.magic.Formula;
import com.avisnetwork.glyphmagic.magic.MagicEngine;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.entity.SpellProjectile;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.registry.ModContent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class SpellCaster {
   private static final Map<UUID, Long> LAST_CAST = new HashMap();
   private static final double MAX_HAND_OFFSET = 1.6;

   private SpellCaster() {
   }

   public static void handleCast(ServerPlayer player, CastSpellMessage m) {
      if (!player.isAlive() || player.isSpectator()) {
         return;
      }

      ServerLevel level = Mc.serverLevel(player);
      if (!cooldownReady(player)) {
         return;
      }

      Vec3 look = !isFinite(m.look) || m.look.lengthSqr() < 1.0E-4 ? player.getLookAngle() : m.look;
      look = look.normalize();
      Vec3 hand = isFinite(m.hand) ? m.hand : Vec3.ZERO;
      if (hand.length() > MAX_HAND_OFFSET) {
         hand = hand.normalize().scale(MAX_HAND_OFFSET);
      }

      Vec3 origin = player.getEyePosition().add(hand);
      if (m.spell >= CastSpellMessage.CUSTOM_BASE) {
         CustomSpellCaster.cast(player, level, m.spell - CastSpellMessage.CUSTOM_BASE, look, origin);
         return;
      }

      Formula formula = Formula.fromIndices(m.spell, m.second, m.third);
      if (formula == null) {
         fizzle(level, origin);
      } else {
         MagicEngine.cast(player, formula, look, origin, m.score);
      }
   }

   public static boolean cooldownReady(ServerPlayer player) {
      long now = Mc.serverLevel(player).getGameTime();
      Long last = (Long)LAST_CAST.get(player.getUUID());
      if (last != null && now - last < GlyphConfig.castCooldownTicks() && now >= last) {
         return false;
      }

      LAST_CAST.put(player.getUUID(), now);
      return true;
   }

   public static void forget(UUID id) {
      LAST_CAST.remove(id);
   }

   public static void clear() {
      LAST_CAST.clear();
   }

   public static void fizzle(ServerLevel level, Vec3 at) {
      level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 14, 0.12, 0.12, 0.12, 0.02);
      level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 3, 0.05, 0.05, 0.05, 0.01);
      sound(level, at, SoundEvents.FIRE_EXTINGUISH, 0.45F, 0.7F);
   }





   public static boolean isSafe(ServerPlayer player, ServerLevel level, Vec3 feet) {
      AABB box = player.getDimensions(player.getPose()).makeBoundingBox(feet);
      if (!level.noCollision(player, box)) {
         return false;
      } else {
         return level.getBlockStates(box.inflate(0.05))
               .anyMatch(s -> s.getFluidState().is(FluidTags.LAVA) || s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE))
            ? false
            : Mc.inWorldBounds(level, Mc.pos(feet));
      }
   }




   public static Vec3 crosshairTarget(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      HitResult hit = raycast(player, level, look, range);
      return hit.getType() == Type.MISS ? player.getEyePosition().add(look.scale(range)) : hit.getLocation();
   }

   public static Vec3 raycastOrGround(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      HitResult hit = raycast(player, level, look, range);
      if (hit.getType() == Type.ENTITY) {
         Entity e = ((EntityHitResult)hit).getEntity();
         return e.position();
      }

      if (hit.getType() == Type.BLOCK) {
         return hit.getLocation();
      }

      Vec3 end = player.getEyePosition().add(look.scale(range));
      int x = Mth.floor(end.x);
      int z = Mth.floor(end.z);
      int ground = level.getHeight(Types.MOTION_BLOCKING, x, z);
      return ground <= Mc.minBuildHeight(level) ? null : new Vec3(end.x, ground, end.z);
   }

   public static HitResult raycast(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      Vec3 eye = player.getEyePosition();
      Vec3 end = eye.add(look.scale(range));
      BlockHitResult blockHit = level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
      double maxSq = blockHit.getType() == Type.MISS ? range * range : blockHit.getLocation().distanceToSqr(eye);
      Vec3 entEnd = eye.add(look.scale(Math.sqrt(maxSq)));
      AABB box = player.getBoundingBox().expandTowards(look.scale(Math.sqrt(maxSq))).inflate(1.0);
      EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, entEnd, box, e -> !e.isSpectator() && e.isPickable(), maxSq);
      return (HitResult)(entityHit != null ? entityHit : blockHit);
   }

   public static Vec3 randomInCone(Level level, Vec3 axis, double halfAngleDeg) {
      Vec3 up = Math.abs(axis.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 u = axis.cross(up).normalize();
      Vec3 v = axis.cross(u).normalize();
      double ang = Math.toRadians(halfAngleDeg) * Math.sqrt(level.getRandom().nextDouble());
      double rot = level.getRandom().nextDouble() * Math.PI * 2.0;
      return axis.scale(Math.cos(ang)).add(u.scale(Math.sin(ang) * Math.cos(rot))).add(v.scale(Math.sin(ang) * Math.sin(rot)));
   }

   public static void burst(ServerLevel level, Vec3 at, ParticleOptions type, int count, double spread, double speed) {
      level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
   }

   public static void sound(ServerLevel level, Vec3 at, Object sound, float volume, float pitch) {
      level.playSound(null, at.x, at.y, at.z, Sounds.v(sound), SoundSource.PLAYERS, volume, pitch);
   }

   private static boolean isFinite(Vec3 v) {
      return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
   }

   public static boolean isFriendly(ServerPlayer player, Entity e) {
      if (e == player) {
         return true;
      } else if (e instanceof TamableAnimal && ((TamableAnimal)e).isOwnedBy(player)) {
         return true;
      } else {
         return Summons.isAllyOf(e, player);
      }
   }
}
