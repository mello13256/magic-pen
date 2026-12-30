package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.compat.Mc;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class SpellCaster {
   private static final Map<UUID, Long> LAST_CAST = new HashMap();
   private static final double MAX_HAND_OFFSET = 1.6;

   private SpellCaster() {
   }

   public static void handleCast(ServerPlayer player, int spellIndex, Vec3 look, Vec3 hand) {
      if (player.m_6084_() && !player.m_5833_()) {
         ServerLevel level = Mc.serverLevel(player);
         if (cooldownReady(player)) {
            if (!isFinite(look) || look.m_82556_() < 1.0E-4) {
               look = player.m_20154_();
            }

            look = look.m_82541_();
            if (!isFinite(hand)) {
               hand = Vec3.f_82478_;
            }

            if (hand.m_82553_() > 1.6) {
               hand = hand.m_82541_().m_82490_(1.6);
            }

            Vec3 origin = player.m_146892_().m_82549_(hand);
            if (spellIndex == -1) {
               fizzle(level, origin);
            } else if (spellIndex >= 64) {
               CustomSpellCaster.cast(player, level, spellIndex - 64, look, origin);
            } else {
               Spell spell = Spell.byIndex(spellIndex);
               if (spell != null) {
                  if (!GlyphConfig.isEnabled(spell)) {
                     Mc.actionBar(player, Mc.tr("message.glyphmagic.disabled", spell.displayName()));
                     fizzle(level, origin);
                  } else {
                     burst(level, origin, Mc.dust(spell.color(), 1.2F), 14, 0.15, 0.02);
                     switch (spell) {
                        case FIREBALL:
                           fireball(player, level, look, origin);
                           break;
                        case LIGHTNING:
                           lightning(player, level, look, origin);
                           break;
                        case SHIELD:
                           ShieldManager.activate(player);
                           break;
                        case LEVITATE:
                           levitate(player, level);
                           break;
                        case BLINK:
                           blink(player, level, look);
                           break;
                        case FREEZE:
                           freeze(player, level, look, origin);
                           break;
                        case HEAL:
                           heal(player, level);
                           break;
                        case STARFALL:
                           starfall(player, level, look, origin);
                           break;
                        case GUST:
                           UtilitySpells.gust(player, level, look, origin);
                           break;
                        case WALL:
                           UtilitySpells.wall(player, level);
                           break;
                        case SHOCKWAVE:
                           UtilitySpells.shockwave(player, level);
                           break;
                        case TUNNEL:
                           UtilitySpells.tunnel(player, level, look);
                           break;
                        case GROW:
                           UtilitySpells.grow(player, level);
                           break;
                        case LIGHT:
                           UtilitySpells.light(player, level, origin);
                           break;
                        case RECALL:
                           RecallManager.start(player);
                           break;
                        case SUMMON:
                           SpectralWolves.summon(player, level);
                     }
                  }
               }
            }
         }
      }
   }

   static boolean cooldownReady(ServerPlayer player) {
      long now = Mc.serverLevel(player).m_46467_();
      Long last = (Long)LAST_CAST.get(player.m_20148_());
      if (last != null && now - last < GlyphConfig.castCooldownTicks() && now >= last) {
         return false;
      }

      LAST_CAST.put(player.m_20148_(), now);
      return true;
   }

   public static void forget(UUID id) {
      LAST_CAST.remove(id);
   }

   public static void clear() {
      LAST_CAST.clear();
   }

   static void fizzle(ServerLevel level, Vec3 at) {
      level.m_8767_(ParticleTypes.f_123762_, at.f_82479_, at.f_82480_, at.f_82481_, 14, 0.12, 0.12, 0.12, 0.02);
      level.m_8767_(ParticleTypes.f_123759_, at.f_82479_, at.f_82480_, at.f_82481_, 3, 0.05, 0.05, 0.05, 0.01);
      sound(level, at, SoundEvents.f_11937_, 0.45F, 0.7F);
   }

   private static void fireball(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      Vec3 target = crosshairTarget(player, level, look, 96.0);
      Vec3 dir = target.m_82546_(origin);
      if (dir.m_82556_() < 1.0E-4) {
         dir = look;
      }

      dir = dir.m_82541_();
      Vec3 spawn = origin.m_82549_(dir.m_82490_(0.6)).m_82492_(0.0, 0.5, 0.0);
      SpellProjectile ball = SpellProjectile.create((EntityType<SpellProjectile>)ModContent.SPELL_FIREBALL.get(), level, player, spawn, dir.m_82490_(1.5));
      level.m_7967_(ball);
      burst(level, origin, ParticleTypes.f_123744_, 16, 0.1, 0.06);
      burst(level, origin, ParticleTypes.f_123756_, 3, 0.1, 0.0);
      sound(level, origin, SoundEvents.f_11705_, 1.0F, 0.9F);
      sound(level, origin, SoundEvents.f_11874_, 0.7F, 1.1F);
   }

   private static void lightning(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      Vec3 target = raycastOrGround(player, level, look, 64.0);
      if (target == null) {
         fizzle(level, origin);
      } else {
         burst(level, origin, Particles.SPARK, 20, 0.15, 0.25);
         sound(level, origin, Sounds.TRIDENT_THUNDER, 0.6F, 1.6F);
         boolean grief = GlyphConfig.griefing();
         LightningBolt bolt = Mc.create(EntityType.f_20465_, level);
         if (bolt != null) {
            Mc.moveTo(bolt, target.f_82479_, target.f_82480_, target.f_82481_);
            bolt.m_20879_(player);
            if (!grief) {
               bolt.m_20874_(true);
               AABB area = new AABB(
                  target.f_82479_ - 3.0, target.f_82480_ - 3.0, target.f_82481_ - 3.0, target.f_82479_ + 3.0, target.f_82480_ + 6.0, target.f_82481_ + 3.0
               );

               for (Entity e : level.m_6249_(player, area, Entity::m_6084_)) {
                  if (!Platform.get().lightningStrikeCancelled(e, bolt)) {
                     e.m_8038_(level, bolt);
                  }
               }
            }

            level.m_7967_(bolt);
            level.m_8767_(Particles.SPARK, target.f_82479_, target.f_82480_ + 0.5, target.f_82481_, 60, 0.8, 1.0, 0.8, 0.4);
            level.m_8767_(Particles.FLASH, target.f_82479_, target.f_82480_ + 1.0, target.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private static void levitate(ServerPlayer player, ServerLevel level) {
      player.m_7292_(new MobEffectInstance(MobEffects.f_19620_, 30, 4, false, false, true));
      player.m_7292_(new MobEffectInstance((MobEffect)ModContent.HOVERING.get(), 150, 0, false, false, true));
      player.m_7292_(new MobEffectInstance(MobEffects.f_19591_, 220, 0, false, false, true));
      Vec3 feet = player.m_20182_();
      level.m_8767_(ParticleTypes.f_123796_, feet.f_82479_, feet.f_82480_ + 0.1, feet.f_82481_, 30, 0.5, 0.05, 0.5, 0.06);

      for (int i = 0; i < 24; i++) {
         double a = i / 24.0 * Math.PI * 4.0;
         double r = 0.7;
         level.m_8767_(
            ParticleTypes.f_123810_, feet.f_82479_ + Math.cos(a) * r, feet.f_82480_ + i * 0.08, feet.f_82481_ + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.01
         );
      }

      sound(level, feet, SoundEvents.f_11893_, 0.7F, 1.7F);
      sound(level, feet, SoundEvents.f_12410_, 0.6F, 1.4F);
   }

   private static void blink(ServerPlayer player, ServerLevel level, Vec3 look) {
      Vec3 from = player.m_20182_();
      Vec3 eye = player.m_146892_();
      double range = 20.0;
      BlockHitResult hit = level.m_45547_(new ClipContext(eye, eye.m_82549_(look.m_82490_(range)), Block.COLLIDER, Fluid.NONE, player));
      double maxDist = hit.m_6662_() == Type.MISS ? range : hit.m_82450_().m_82554_(eye) - 0.4;
      Vec3 dest = null;
      double eyeH = player.m_20192_();

      label44:
      for (double d = maxDist; d >= 1.5; d -= 0.5) {
         Vec3 feet = eye.m_82549_(look.m_82490_(d)).m_82492_(0.0, eyeH, 0.0);

         for (double dy : new double[]{0.0, 0.6, 1.2, -0.6, -1.2, 1.8}) {
            Vec3 cand = feet.m_82520_(0.0, dy, 0.0);
            if (isSafe(player, level, cand)) {
               dest = cand;
               break label44;
            }
         }
      }

      if (dest == null) {
         fizzle(level, player.m_146892_());
      } else {
         for (int i = 0; i < 6; i++) {
            Vec3 lower = dest.m_82492_(0.0, 0.5, 0.0);
            if (!isSafe(player, level, lower)) {
               break;
            }

            dest = lower;
         }

         level.m_8767_(ParticleTypes.f_123760_, from.f_82479_, from.f_82480_ + 1.0, from.f_82481_, 60, 0.4, 0.8, 0.4, 0.4);
         level.m_8767_(ParticleTypes.f_123789_, from.f_82479_, from.f_82480_ + 1.0, from.f_82481_, 30, 0.3, 0.6, 0.3, 0.05);
         sound(level, from, SoundEvents.f_11852_, 1.0F, 1.2F);
         player.m_8127_();
         McServer.teleport(player, dest.f_82479_, dest.f_82480_, dest.f_82481_);
         Mc.resetFallDistance(player);
         level.m_8767_(ParticleTypes.f_123789_, dest.f_82479_, dest.f_82480_ + 1.0, dest.f_82481_, 60, 0.4, 0.8, 0.4, 0.08);
         level.m_8767_(Mc.dust(Spell.BLINK.color(), 1.5F), dest.f_82479_, dest.f_82480_ + 1.0, dest.f_82481_, 30, 0.4, 0.8, 0.4, 0.0);
         sound(level, dest, SoundEvents.f_11852_, 1.0F, 1.5F);
      }
   }

   static boolean isSafe(ServerPlayer player, ServerLevel level, Vec3 feet) {
      AABB box = player.m_6972_(player.m_20089_()).m_20393_(feet);
      if (!level.m_45756_(player, box)) {
         return false;
      } else {
         return level.m_45556_(box.m_82400_(0.05))
               .anyMatch(s -> s.m_60819_().m_205070_(FluidTags.f_13132_) || s.m_60713_(Blocks.f_50083_) || s.m_60713_(Blocks.f_50084_))
            ? false
            : Mc.inWorldBounds(level, Mc.pos(feet));
      }
   }

   private static void freeze(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      double range = 8.0;
      double cosHalf = Math.cos(Math.toRadians(35.0));
      Vec3 eye = player.m_146892_();

      for (LivingEntity e : level.m_6443_(LivingEntity.class, player.m_20191_().m_82400_(range), ex -> ex != player && ex.m_6084_() && !ex.m_5833_())) {
         Vec3 to = e.m_20191_().m_82399_().m_82546_(eye);
         double dist = to.m_82553_();
         if (!(dist > range + e.m_20205_() / 2.0F) && (!(dist > 1.5) || !(to.m_82541_().m_82526_(look) < cosHalf))) {
            Mc.hurt(e, Mc.indirectMagic(player, player), 4.0F);
            Mc.addEffect(e, new MobEffectInstance(MobEffects.f_19597_, 120, 3), player);
            e.m_146917_(Math.max(e.m_146888_(), e.m_146891_() + 120));
            e.m_20095_();
            level.m_8767_(
               Particles.SNOWFLAKE,
               e.m_20185_(),
               e.m_20186_() + e.m_20206_() / 2.0F,
               e.m_20189_(),
               20,
               e.m_20205_() / 2.0F,
               e.m_20206_() / 2.0F,
               e.m_20205_() / 2.0F,
               0.02
            );
         }
      }

      boolean grief = GlyphConfig.griefing();
      BlockPos center = Mc.pos(eye);
      int r = (int)Math.ceil(range);
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               pos.m_122178_(center.m_123341_() + dx, center.m_123342_() + dy, center.m_123343_() + dz);
               Vec3 to = Vec3.m_82512_(pos).m_82546_(eye);
               double dist = to.m_82553_();
               if (!(dist > range) && !(dist < 0.5) && !(to.m_82541_().m_82526_(look) < cosHalf)) {
                  BlockState state = level.m_8055_(pos);
                  if (state.m_60713_(Blocks.f_50083_)) {
                     level.m_7471_(pos, false);
                  } else if (grief && state.m_60713_(Blocks.f_49990_) && state.m_60819_().m_76170_()) {
                     level.m_46597_(pos, Blocks.f_50126_.m_49966_());
                     level.m_8767_(Particles.SNOWFLAKE, pos.m_123341_() + 0.5, pos.m_123342_() + 1.0, pos.m_123343_() + 0.5, 2, 0.3, 0.05, 0.3, 0.01);
                  }
               }
            }
         }
      }

      for (int i = 0; i < 90; i++) {
         Vec3 d = randomInCone(level, look, 30.0).m_82490_(0.5 + level.m_213780_().m_188500_() * 0.7);
         ParticleOptions type = (ParticleOptions)(i % 3 == 0 ? ParticleTypes.f_123754_ : Particles.SNOWFLAKE);
         level.m_8767_(type, origin.f_82479_, origin.f_82480_, origin.f_82481_, 0, d.f_82479_, d.f_82480_, d.f_82481_, 1.0);
      }

      for (int i = 0; i < 20; i++) {
         Vec3 d = randomInCone(level, look, 25.0).m_82490_(0.35);
         level.m_8767_(ParticleTypes.f_123796_, origin.f_82479_, origin.f_82480_, origin.f_82481_, 0, d.f_82479_, d.f_82480_, d.f_82481_, 1.0);
      }

      sound(level, origin, Sounds.POWDER_SNOW_BREAK, 1.0F, 0.8F);
      sound(level, origin, SoundEvents.f_11983_, 0.6F, 1.7F);
      sound(level, origin, Sounds.HURT_FREEZE, 0.6F, 1.2F);
   }

   private static void heal(ServerPlayer player, ServerLevel level) {
      player.m_5634_(12.0F);
      Vec3 c = player.m_20182_();
      level.m_8767_(ParticleTypes.f_123748_, c.f_82479_, c.f_82480_ + 1.0, c.f_82481_, 30, 0.5, 0.7, 0.5, 0.1);
      level.m_8767_(ParticleTypes.f_123750_, c.f_82479_, c.f_82480_ + 1.6, c.f_82481_, 6, 0.5, 0.3, 0.5, 0.1);
      ParticleOptions green = Mc.dust(Spell.HEAL.color(), 1.3F);

      for (int i = 0; i < 32; i++) {
         double a = i / 32.0 * Math.PI * 2.0;
         level.m_8767_(green, c.f_82479_ + Math.cos(a) * 0.9, c.f_82480_ + 0.2, c.f_82481_ + Math.sin(a) * 0.9, 1, 0.0, 0.3, 0.0, 0.0);
      }

      sound(level, c, Sounds.CHIME, 1.2F, 1.2F);
      sound(level, c, SoundEvents.f_12275_, 0.5F, 1.8F);
   }

   private static void starfall(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      Vec3 target = raycastOrGround(player, level, look, 48.0);
      if (target == null) {
         fizzle(level, origin);
      } else {
         burst(level, origin, ParticleTypes.f_123810_, 16, 0.1, 0.08);
         sound(level, origin, SoundEvents.f_12049_, 1.0F, 1.3F);
         sound(level, origin, Sounds.RESONATE, 1.0F, 1.5F);

         for (int i = 0; i < 40; i++) {
            double a = i / 40.0 * Math.PI * 2.0;
            level.m_8767_(
               ParticleTypes.f_123815_, target.f_82479_ + Math.cos(a) * 4.5, target.f_82480_ + 0.3, target.f_82481_ + Math.sin(a) * 4.5, 1, 0.0, 0.1, 0.0, 0.01
            );
         }

         int meteors = 9;

         for (int i = 0; i < meteors; i++) {
            int delay = 6 + i * 5 + level.m_213780_().m_188503_(3);
            ServerScheduler.schedule(
               level,
               delay,
               () -> {
                  if (player.m_6084_() && Mc.level(player) == level) {
                     double ang = level.m_213780_().m_188500_() * Math.PI * 2.0;
                     double rad = Math.sqrt(level.m_213780_().m_188500_()) * 4.5;
                     Vec3 impact = target.m_82520_(Math.cos(ang) * rad, 0.0, Math.sin(ang) * rad);
                     Vec3 start = impact.m_82520_(
                        (level.m_213780_().m_188500_() - 0.5) * 8.0, 24.0 + level.m_213780_().m_188500_() * 6.0, (level.m_213780_().m_188500_() - 0.5) * 8.0
                     );
                     Vec3 vel = impact.m_82546_(start).m_82541_().m_82490_(1.3);
                     SpellProjectile m = SpellProjectile.create((EntityType<SpellProjectile>)ModContent.METEOR.get(), level, player, start, vel);
                     level.m_7967_(m);
                     sound(level, start, SoundEvents.f_11874_, 2.5F, 0.6F);
                  }
               }
            );
         }
      }
   }

   static Vec3 crosshairTarget(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      HitResult hit = raycast(player, level, look, range);
      return hit.m_6662_() == Type.MISS ? player.m_146892_().m_82549_(look.m_82490_(range)) : hit.m_82450_();
   }

   static Vec3 raycastOrGround(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      HitResult hit = raycast(player, level, look, range);
      if (hit.m_6662_() == Type.ENTITY) {
         Entity e = ((EntityHitResult)hit).m_82443_();
         return e.m_20182_();
      }

      if (hit.m_6662_() == Type.BLOCK) {
         return hit.m_82450_();
      }

      Vec3 end = player.m_146892_().m_82549_(look.m_82490_(range));
      int x = Mth.m_14107_(end.f_82479_);
      int z = Mth.m_14107_(end.f_82481_);
      int ground = level.m_6924_(Types.MOTION_BLOCKING, x, z);
      return ground <= Mc.minBuildHeight(level) ? null : new Vec3(end.f_82479_, ground, end.f_82481_);
   }

   private static HitResult raycast(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      Vec3 eye = player.m_146892_();
      Vec3 end = eye.m_82549_(look.m_82490_(range));
      BlockHitResult blockHit = level.m_45547_(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
      double maxSq = blockHit.m_6662_() == Type.MISS ? range * range : blockHit.m_82450_().m_82557_(eye);
      Vec3 entEnd = eye.m_82549_(look.m_82490_(Math.sqrt(maxSq)));
      AABB box = player.m_20191_().m_82369_(look.m_82490_(Math.sqrt(maxSq))).m_82400_(1.0);
      EntityHitResult entityHit = ProjectileUtil.m_37287_(player, eye, entEnd, box, e -> !e.m_5833_() && e.m_6087_(), maxSq);
      return (HitResult)(entityHit != null ? entityHit : blockHit);
   }

   static Vec3 randomInCone(Level level, Vec3 axis, double halfAngleDeg) {
      Vec3 up = Math.abs(axis.f_82480_) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 u = axis.m_82537_(up).m_82541_();
      Vec3 v = axis.m_82537_(u).m_82541_();
      double ang = Math.toRadians(halfAngleDeg) * Math.sqrt(level.m_213780_().m_188500_());
      double rot = level.m_213780_().m_188500_() * Math.PI * 2.0;
      return axis.m_82490_(Math.cos(ang)).m_82549_(u.m_82490_(Math.sin(ang) * Math.cos(rot))).m_82549_(v.m_82490_(Math.sin(ang) * Math.sin(rot)));
   }

   static void burst(ServerLevel level, Vec3 at, ParticleOptions type, int count, double spread, double speed) {
      level.m_8767_(type, at.f_82479_, at.f_82480_, at.f_82481_, count, spread, spread, spread, speed);
   }

   static void sound(ServerLevel level, Vec3 at, Object sound, float volume, float pitch) {
      level.m_6263_(null, at.f_82479_, at.f_82480_, at.f_82481_, Sounds.v(sound), SoundSource.PLAYERS, volume, pitch);
   }

   private static boolean isFinite(Vec3 v) {
      return Double.isFinite(v.f_82479_) && Double.isFinite(v.f_82480_) && Double.isFinite(v.f_82481_);
   }
}
