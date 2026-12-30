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
      for (String t : e.m_19880_()) {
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
      long until = level.m_46467_() + 600L;
      Vec3 p = player.m_20182_();
      float yaw = player.m_146908_() * (float) (Math.PI / 180.0);
      int spawned = 0;

      for (int i = 0; i < 3; i++) {
         double fx = -Math.sin(yaw);
         double fz = Math.cos(yaw);
         double rx = -Math.cos(yaw);
         double rz = -Math.sin(yaw);
         double x = p.f_82479_ + fx * 2.0 + rx * (i - 1) * 1.5;
         double z = p.f_82481_ + fz * 2.0 + rz * (i - 1) * 1.5;
         Wolf wolf = Mc.create(EntityType.f_20499_, level);
         if (wolf != null) {
            Mc.moveTo(wolf, x, p.f_82480_, z, player.m_146908_(), 0.0F);
            if (!level.m_45786_(wolf)) {
               Mc.moveTo(wolf, p.f_82479_, p.f_82480_, p.f_82481_, player.m_146908_(), 0.0F);
            }

            wolf.m_21828_(player);
            Mc.setCollarColor(wolf, DyeColor.CYAN);
            wolf.m_6593_(Mc.tr("entity.glyphmagic.spectral_wolf"));
            wolf.m_7292_(new MobEffectInstance(MobEffects.f_19619_, 620, 0, false, false));
            wolf.m_7292_(new MobEffectInstance(MobEffects.f_19596_, 620, 1, false, false));
            wolf.m_20049_("glyphcast_spectral_until=" + until);
            level.m_7967_(wolf);
            level.m_8767_(ParticleTypes.f_123746_, wolf.m_20185_(), wolf.m_20186_() + 0.5, wolf.m_20189_(), 14, 0.3, 0.4, 0.3, 0.03);
            level.m_8767_(ParticleTypes.f_123745_, wolf.m_20185_(), wolf.m_20186_() + 0.3, wolf.m_20189_(), 8, 0.3, 0.2, 0.3, 0.02);
            spawned++;
         }
      }

      if (spawned == 0) {
         SpellCaster.fizzle(level, player.m_146892_());
      } else {
         SpellCaster.sound(level, p, Sounds.WOLF_HOWL, 1.2F, 0.8F);
         SpellCaster.sound(level, p, SoundEvents.f_12404_, 1.5F, 1.0F);
      }
   }

   public static void tickEntity(LivingEntity e) {
      if (e instanceof Wolf && !Mc.isClientSide(Mc.level(e))) {
         long until = expiry(e);
         if (until >= 0L) {
            Wolf wolf = (Wolf)e;
            ServerLevel level = (ServerLevel)Mc.level(wolf);
            if (level.m_46467_() >= until) {
               level.m_8767_(ParticleTypes.f_123746_, wolf.m_20185_(), wolf.m_20186_() + 0.5, wolf.m_20189_(), 16, 0.3, 0.4, 0.3, 0.04);
               level.m_8767_(ParticleTypes.f_123759_, wolf.m_20185_(), wolf.m_20186_() + 0.5, wolf.m_20189_(), 6, 0.3, 0.3, 0.3, 0.02);
               SpellCaster.sound(level, wolf.m_20182_(), SoundEvents.f_12404_, 1.2F, 1.3F);
               wolf.m_146870_();
            } else {
               wolf.m_27594_();
               if (wolf.f_19797_ % 8 == 0) {
                  level.m_8767_(ParticleTypes.f_123745_, wolf.m_20185_(), wolf.m_20186_() + 0.4, wolf.m_20189_(), 1, 0.25, 0.25, 0.25, 0.005);
               }

               if (wolf.f_19797_ % 20 == 0 && (wolf.m_5448_() == null || !wolf.m_5448_().m_6084_()) && !wolf.m_21827_()) {
                  LivingEntity owner = wolf.m_269323_();
                  Vec3 c = owner != null ? owner.m_20182_() : wolf.m_20182_();
                  LivingEntity best = null;
                  double bestD = 196.0;

                  for (LivingEntity m : level.m_6443_(
                     LivingEntity.class, wolf.m_20191_().m_82400_(14.0), mx -> mx instanceof Enemy && !(mx instanceof Creeper) && mx.m_6084_()
                  )) {
                     double d = m.m_20238_(c);
                     if (d < bestD) {
                        bestD = d;
                        best = m;
                     }
                  }

                  if (best != null) {
                     wolf.m_6710_(best);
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
