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
      if (player.isAlive() && !player.isSpectator()) {
         ServerLevel level = Mc.serverLevel(player);
         if (cooldownReady(player)) {
            if (!isFinite(look) || look.lengthSqr() < 1.0E-4) {
               look = player.getLookAngle();
            }

            look = look.normalize();
            if (!isFinite(hand)) {
               hand = Vec3.ZERO;
            }

            if (hand.length() > 1.6) {
               hand = hand.normalize().scale(1.6);
            }

            Vec3 origin = player.getEyePosition().add(hand);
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

   static void fizzle(ServerLevel level, Vec3 at) {
      level.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 14, 0.12, 0.12, 0.12, 0.02);
      level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 3, 0.05, 0.05, 0.05, 0.01);
      sound(level, at, SoundEvents.FIRE_EXTINGUISH, 0.45F, 0.7F);
   }

   private static void fireball(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      Vec3 target = crosshairTarget(player, level, look, 96.0);
      Vec3 dir = target.subtract(origin);
      if (dir.lengthSqr() < 1.0E-4) {
         dir = look;
      }

      dir = dir.normalize();
      Vec3 spawn = origin.add(dir.scale(0.6)).subtract(0.0, 0.5, 0.0);
      SpellProjectile ball = SpellProjectile.create((EntityType<SpellProjectile>)ModContent.SPELL_FIREBALL.get(), level, player, spawn, dir.scale(1.5));
      level.addFreshEntity(ball);
      burst(level, origin, ParticleTypes.FLAME, 16, 0.1, 0.06);
      burst(level, origin, ParticleTypes.LAVA, 3, 0.1, 0.0);
      sound(level, origin, SoundEvents.BLAZE_SHOOT, 1.0F, 0.9F);
      sound(level, origin, SoundEvents.FIRECHARGE_USE, 0.7F, 1.1F);
   }

   private static void lightning(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      Vec3 target = raycastOrGround(player, level, look, 64.0);
      if (target == null) {
         fizzle(level, origin);
      } else {
         burst(level, origin, Particles.SPARK, 20, 0.15, 0.25);
         sound(level, origin, Sounds.TRIDENT_THUNDER, 0.6F, 1.6F);
         boolean grief = GlyphConfig.griefing();
         LightningBolt bolt = Mc.create(EntityType.LIGHTNING_BOLT, level);
         if (bolt != null) {
            Mc.moveTo(bolt, target.x, target.y, target.z);
            bolt.setCause(player);
            if (!grief) {
               bolt.setVisualOnly(true);
               AABB area = new AABB(
                  target.x - 3.0, target.y - 3.0, target.z - 3.0, target.x + 3.0, target.y + 6.0, target.z + 3.0
               );

               for (Entity e : level.getEntities(player, area, Entity::isAlive)) {
                  if (!Platform.get().lightningStrikeCancelled(e, bolt)) {
                     e.thunderHit(level, bolt);
                  }
               }
            }

            level.addFreshEntity(bolt);
            level.sendParticles(Particles.SPARK, target.x, target.y + 0.5, target.z, 60, 0.8, 1.0, 0.8, 0.4);
            level.sendParticles(Particles.FLASH, target.x, target.y + 1.0, target.z, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private static void levitate(ServerPlayer player, ServerLevel level) {
      player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 30, 4, false, false, true));
      player.addEffect(new MobEffectInstance((MobEffect)ModContent.HOVERING.get(), 150, 0, false, false, true));
      player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 220, 0, false, false, true));
      Vec3 feet = player.position();
      level.sendParticles(ParticleTypes.CLOUD, feet.x, feet.y + 0.1, feet.z, 30, 0.5, 0.05, 0.5, 0.06);

      for (int i = 0; i < 24; i++) {
         double a = i / 24.0 * Math.PI * 4.0;
         double r = 0.7;
         level.sendParticles(
            ParticleTypes.END_ROD, feet.x + Math.cos(a) * r, feet.y + i * 0.08, feet.z + Math.sin(a) * r, 1, 0.0, 0.0, 0.0, 0.01
         );
      }

      sound(level, feet, SoundEvents.ENDER_DRAGON_FLAP, 0.7F, 1.7F);
      sound(level, feet, SoundEvents.SHULKER_BULLET_HIT, 0.6F, 1.4F);
   }

   private static void blink(ServerPlayer player, ServerLevel level, Vec3 look) {
      Vec3 from = player.position();
      Vec3 eye = player.getEyePosition();
      double range = 20.0;
      BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), Block.COLLIDER, Fluid.NONE, player));
      double maxDist = hit.getType() == Type.MISS ? range : hit.getLocation().distanceTo(eye) - 0.4;
      Vec3 dest = null;
      double eyeH = player.getEyeHeight();

      label44:
      for (double d = maxDist; d >= 1.5; d -= 0.5) {
         Vec3 feet = eye.add(look.scale(d)).subtract(0.0, eyeH, 0.0);

         for (double dy : new double[]{0.0, 0.6, 1.2, -0.6, -1.2, 1.8}) {
            Vec3 cand = feet.add(0.0, dy, 0.0);
            if (isSafe(player, level, cand)) {
               dest = cand;
               break label44;
            }
         }
      }

      if (dest == null) {
         fizzle(level, player.getEyePosition());
      } else {
         for (int i = 0; i < 6; i++) {
            Vec3 lower = dest.subtract(0.0, 0.5, 0.0);
            if (!isSafe(player, level, lower)) {
               break;
            }

            dest = lower;
         }

         level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + 1.0, from.z, 60, 0.4, 0.8, 0.4, 0.4);
         level.sendParticles(ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1.0, from.z, 30, 0.3, 0.6, 0.3, 0.05);
         sound(level, from, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.2F);
         player.stopRiding();
         McServer.teleport(player, dest.x, dest.y, dest.z);
         Mc.resetFallDistance(player);
         level.sendParticles(ParticleTypes.REVERSE_PORTAL, dest.x, dest.y + 1.0, dest.z, 60, 0.4, 0.8, 0.4, 0.08);
         level.sendParticles(Mc.dust(Spell.BLINK.color(), 1.5F), dest.x, dest.y + 1.0, dest.z, 30, 0.4, 0.8, 0.4, 0.0);
         sound(level, dest, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.5F);
      }
   }

   static boolean isSafe(ServerPlayer player, ServerLevel level, Vec3 feet) {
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

   private static void freeze(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      double range = 8.0;
      double cosHalf = Math.cos(Math.toRadians(35.0));
      Vec3 eye = player.getEyePosition();

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), ex -> ex != player && ex.isAlive() && !ex.isSpectator())) {
         Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
         double dist = to.length();
         if (!(dist > range + e.getBbWidth() / 2.0F) && (!(dist > 1.5) || !(to.normalize().dot(look) < cosHalf))) {
            Mc.hurt(e, Mc.indirectMagic(player, player), 4.0F);
            Mc.addEffect(e, new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 3), player);
            e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 120));
            e.clearFire();
            level.sendParticles(
               Particles.SNOWFLAKE,
               e.getX(),
               e.getY() + e.getBbHeight() / 2.0F,
               e.getZ(),
               20,
               e.getBbWidth() / 2.0F,
               e.getBbHeight() / 2.0F,
               e.getBbWidth() / 2.0F,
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
               pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
               Vec3 to = Vec3.atCenterOf(pos).subtract(eye);
               double dist = to.length();
               if (!(dist > range) && !(dist < 0.5) && !(to.normalize().dot(look) < cosHalf)) {
                  BlockState state = level.getBlockState(pos);
                  if (state.is(Blocks.FIRE)) {
                     level.removeBlock(pos, false);
                  } else if (grief && state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                     level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
                     level.sendParticles(Particles.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.01);
                  }
               }
            }
         }
      }

      for (int i = 0; i < 90; i++) {
         Vec3 d = randomInCone(level, look, 30.0).scale(0.5 + level.getRandom().nextDouble() * 0.7);
         ParticleOptions type = (ParticleOptions)(i % 3 == 0 ? ParticleTypes.ITEM_SNOWBALL : Particles.SNOWFLAKE);
         level.sendParticles(type, origin.x, origin.y, origin.z, 0, d.x, d.y, d.z, 1.0);
      }

      for (int i = 0; i < 20; i++) {
         Vec3 d = randomInCone(level, look, 25.0).scale(0.35);
         level.sendParticles(ParticleTypes.CLOUD, origin.x, origin.y, origin.z, 0, d.x, d.y, d.z, 1.0);
      }

      sound(level, origin, Sounds.POWDER_SNOW_BREAK, 1.0F, 0.8F);
      sound(level, origin, SoundEvents.GLASS_BREAK, 0.6F, 1.7F);
      sound(level, origin, Sounds.HURT_FREEZE, 0.6F, 1.2F);
   }

   private static void heal(ServerPlayer player, ServerLevel level) {
      player.heal(12.0F);
      Vec3 c = player.position();
      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 1.0, c.z, 30, 0.5, 0.7, 0.5, 0.1);
      level.sendParticles(ParticleTypes.HEART, c.x, c.y + 1.6, c.z, 6, 0.5, 0.3, 0.5, 0.1);
      ParticleOptions green = Mc.dust(Spell.HEAL.color(), 1.3F);

      for (int i = 0; i < 32; i++) {
         double a = i / 32.0 * Math.PI * 2.0;
         level.sendParticles(green, c.x + Math.cos(a) * 0.9, c.y + 0.2, c.z + Math.sin(a) * 0.9, 1, 0.0, 0.3, 0.0, 0.0);
      }

      sound(level, c, Sounds.CHIME, 1.2F, 1.2F);
      sound(level, c, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.8F);
   }

   private static void starfall(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      Vec3 target = raycastOrGround(player, level, look, 48.0);
      if (target == null) {
         fizzle(level, origin);
      } else {
         burst(level, origin, ParticleTypes.END_ROD, 16, 0.1, 0.08);
         sound(level, origin, SoundEvents.ILLUSIONER_CAST_SPELL, 1.0F, 1.3F);
         sound(level, origin, Sounds.RESONATE, 1.0F, 1.5F);

         for (int i = 0; i < 40; i++) {
            double a = i / 40.0 * Math.PI * 2.0;
            level.sendParticles(
               ParticleTypes.FIREWORK, target.x + Math.cos(a) * 4.5, target.y + 0.3, target.z + Math.sin(a) * 4.5, 1, 0.0, 0.1, 0.0, 0.01
            );
         }

         int meteors = 9;

         for (int i = 0; i < meteors; i++) {
            int delay = 6 + i * 5 + level.getRandom().nextInt(3);
            ServerScheduler.schedule(
               level,
               delay,
               () -> {
                  if (player.isAlive() && Mc.level(player) == level) {
                     double ang = level.getRandom().nextDouble() * Math.PI * 2.0;
                     double rad = Math.sqrt(level.getRandom().nextDouble()) * 4.5;
                     Vec3 impact = target.add(Math.cos(ang) * rad, 0.0, Math.sin(ang) * rad);
                     Vec3 start = impact.add(
                        (level.getRandom().nextDouble() - 0.5) * 8.0, 24.0 + level.getRandom().nextDouble() * 6.0, (level.getRandom().nextDouble() - 0.5) * 8.0
                     );
                     Vec3 vel = impact.subtract(start).normalize().scale(1.3);
                     SpellProjectile m = SpellProjectile.create((EntityType<SpellProjectile>)ModContent.METEOR.get(), level, player, start, vel);
                     level.addFreshEntity(m);
                     sound(level, start, SoundEvents.FIRECHARGE_USE, 2.5F, 0.6F);
                  }
               }
            );
         }
      }
   }

   static Vec3 crosshairTarget(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      HitResult hit = raycast(player, level, look, range);
      return hit.getType() == Type.MISS ? player.getEyePosition().add(look.scale(range)) : hit.getLocation();
   }

   static Vec3 raycastOrGround(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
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

   private static HitResult raycast(ServerPlayer player, ServerLevel level, Vec3 look, double range) {
      Vec3 eye = player.getEyePosition();
      Vec3 end = eye.add(look.scale(range));
      BlockHitResult blockHit = level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
      double maxSq = blockHit.getType() == Type.MISS ? range * range : blockHit.getLocation().distanceToSqr(eye);
      Vec3 entEnd = eye.add(look.scale(Math.sqrt(maxSq)));
      AABB box = player.getBoundingBox().expandTowards(look.scale(Math.sqrt(maxSq))).inflate(1.0);
      EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, entEnd, box, e -> !e.isSpectator() && e.isPickable(), maxSq);
      return (HitResult)(entityHit != null ? entityHit : blockHit);
   }

   static Vec3 randomInCone(Level level, Vec3 axis, double halfAngleDeg) {
      Vec3 up = Math.abs(axis.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 u = axis.cross(up).normalize();
      Vec3 v = axis.cross(u).normalize();
      double ang = Math.toRadians(halfAngleDeg) * Math.sqrt(level.getRandom().nextDouble());
      double rot = level.getRandom().nextDouble() * Math.PI * 2.0;
      return axis.scale(Math.cos(ang)).add(u.scale(Math.sin(ang) * Math.cos(rot))).add(v.scale(Math.sin(ang) * Math.sin(rot)));
   }

   static void burst(ServerLevel level, Vec3 at, ParticleOptions type, int count, double spread, double speed) {
      level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, speed);
   }

   static void sound(ServerLevel level, Vec3 at, Object sound, float volume, float pitch) {
      level.playSound(null, at.x, at.y, at.z, Sounds.v(sound), SoundSource.PLAYERS, volume, pitch);
   }

   private static boolean isFinite(Vec3 v) {
      return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
   }
}
