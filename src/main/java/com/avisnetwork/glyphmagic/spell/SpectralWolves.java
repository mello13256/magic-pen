package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

public final class SpectralWolves {
   private static final String TAG = "glyphcast_spectral_until=";
   private static final int DURATION = 600;

   private SpectralWolves() {
   }

   public static boolean isSpectral(Entity e) {
      return e instanceof Wolf && expiry(e) >= 0L;
   }

   private static long expiry(Entity e) {
      for (String t : e.getTags()) {
         if (t.startsWith("glyphcast_spectral_until=")) {
            try {
               return Long.parseLong(t.substring("glyphcast_spectral_until=".length()));
            } catch (NumberFormatException ignored) {
               return 0L;
            }
         }
      }

      return -1L;
   }

   static void summon(ServerPlayer player, ServerLevel level) {
      long until = level.getGameTime() + 600L;
      Vec3 p = player.position();
      float yaw = player.getYRot() * (float) (Math.PI / 180.0);
      int spawned = 0;

      for (int i = 0; i < 3; i++) {
         double fx = -Math.sin(yaw);
         double fz = Math.cos(yaw);
         double rx = -Math.cos(yaw);
         double rz = -Math.sin(yaw);
         double x = p.x + fx * 2.0 + rx * (i - 1) * 1.5;
         double z = p.z + fz * 2.0 + rz * (i - 1) * 1.5;
         Wolf wolf = Mc.create(EntityType.WOLF, level);
         if (wolf != null) {
            Mc.moveTo(wolf, x, p.y, z, player.getYRot(), 0.0F);
            if (!level.noCollision(wolf)) {
               Mc.moveTo(wolf, p.x, p.y, p.z, player.getYRot(), 0.0F);
            }

            wolf.tame(player);
            Mc.setCollarColor(wolf, DyeColor.CYAN);
            wolf.setCustomName(Mc.tr("entity.glyphmagic.spectral_wolf"));
            wolf.addEffect(new MobEffectInstance(MobEffects.GLOWING, 620, 0, false, false));
            wolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 620, 1, false, false));
            wolf.addTag("glyphcast_spectral_until=" + until);
            level.addFreshEntity(wolf);
            level.sendParticles(ParticleTypes.SOUL, wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 14, 0.3, 0.4, 0.3, 0.03);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wolf.getX(), wolf.getY() + 0.3, wolf.getZ(), 8, 0.3, 0.2, 0.3, 0.02);
            spawned++;
         }
      }

      if (spawned == 0) {
         SpellCaster.fizzle(level, player.getEyePosition());
      } else {
         SpellCaster.sound(level, p, Sounds.WOLF_HOWL, 1.2F, 0.8F);
         SpellCaster.sound(level, p, SoundEvents.SOUL_ESCAPE, 1.5F, 1.0F);
      }
   }

   public static void tickEntity(LivingEntity e) {
      if (e instanceof Wolf && !Mc.isClientSide(Mc.level(e))) {
         long until = expiry(e);
         if (until >= 0L) {
            Wolf wolf = (Wolf)e;
            ServerLevel level = (ServerLevel)Mc.level(wolf);
            if (level.getGameTime() >= until) {
               level.sendParticles(ParticleTypes.SOUL, wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 16, 0.3, 0.4, 0.3, 0.04);
               level.sendParticles(ParticleTypes.POOF, wolf.getX(), wolf.getY() + 0.5, wolf.getZ(), 6, 0.3, 0.3, 0.3, 0.02);
               SpellCaster.sound(level, wolf.position(), SoundEvents.SOUL_ESCAPE, 1.2F, 1.3F);
               wolf.discard();
            } else {
               wolf.resetLove();
               if (wolf.tickCount % 8 == 0) {
                  level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wolf.getX(), wolf.getY() + 0.4, wolf.getZ(), 1, 0.25, 0.25, 0.25, 0.005);
               }

               if (wolf.tickCount % 20 == 0 && (wolf.getTarget() == null || !wolf.getTarget().isAlive()) && !wolf.isOrderedToSit()) {
                  LivingEntity owner = wolf.getOwner();
                  Vec3 c = owner != null ? owner.position() : wolf.position();
                  LivingEntity best = null;
                  double bestD = 196.0;

                  for (LivingEntity m : level.getEntitiesOfClass(
                     LivingEntity.class, wolf.getBoundingBox().inflate(14.0), mx -> mx instanceof Enemy && !(mx instanceof Creeper) && mx.isAlive()
                  )) {
                     double d = m.distanceToSqr(c);
                     if (d < bestD) {
                        bestD = d;
                        best = m;
                     }
                  }

                  if (best != null) {
                     wolf.setTarget(best);
                  }
               }
            }
         }
      }
   }

   public static boolean blocksDrops(Entity e) {
      return isSpectral(e);
   }

   public static boolean blocksBreeding(Entity a, Entity b) {
      return isSpectral(a) || isSpectral(b);
   }
}
