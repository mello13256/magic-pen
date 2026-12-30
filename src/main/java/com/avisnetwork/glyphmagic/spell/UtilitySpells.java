package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.entity.LightOrb;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.registry.ModContent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class UtilitySpells {
   static final int WALL_SECONDS = 20;

   private UtilitySpells() {
   }

   static boolean isFriendly(ServerPlayer player, Entity e) {
      if (e == player) {
         return true;
      } else if (e instanceof TamableAnimal && ((TamableAnimal)e).m_21830_(player)) {
         return true;
      } else {
         return Summons.isAllyOf(e, player) ? true : SpectralWolves.isSpectral(e);
      }
   }

   static void gust(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      double range = 10.0;
      double cosHalf = Math.cos(Math.toRadians(40.0));
      Vec3 eye = player.m_146892_();

      for (Entity e : level.m_6249_(player, player.m_20191_().m_82400_(range), Entity::m_6084_)) {
         boolean living = e instanceof LivingEntity;
         if ((living || e instanceof ItemEntity || e instanceof ExperienceOrb) && !isFriendly(player, e) && !e.m_5833_()) {
            Vec3 to = e.m_20191_().m_82399_().m_82546_(eye);
            double dist = to.m_82553_();
            if (!(dist > range) && (!(dist > 1.2) || !(to.m_82541_().m_82526_(look) < cosHalf))) {
               double falloff = 1.0 - dist / (range * 1.4);
               Vec3 push = living ? look.m_82490_(2.3 * falloff).m_82520_(0.0, 0.45, 0.0) : look.m_82490_(1.7 * falloff).m_82520_(0.0, 0.3, 0.0);
               if (!living || !(e instanceof Player) || !((Player)e).m_7500_()) {
                  e.m_20256_(e.m_20184_().m_82490_(0.2).m_82549_(push));
                  e.f_19864_ = true;
                  e.f_19812_ = true;
                  if (living) {
                     level.m_8767_(ParticleTypes.f_123766_, e.m_20185_(), e.m_20186_() + e.m_20206_() / 2.0F, e.m_20189_(), 1, 0.0, 0.0, 0.0, 0.0);
                  }
               }
            }
         }
      }

      for (int i = 0; i < 70; i++) {
         Vec3 d = SpellCaster.randomInCone(level, look, 32.0).m_82490_(0.9 + level.m_213780_().m_188500_() * 0.9);
         level.m_8767_(
            i % 4 == 0 ? ParticleTypes.f_123759_ : ParticleTypes.f_123796_,
            origin.f_82479_,
            origin.f_82480_,
            origin.f_82481_,
            0,
            d.f_82479_,
            d.f_82480_,
            d.f_82481_,
            1.0
         );
      }

      for (int i = 0; i < 30; i++) {
         Vec3 d = SpellCaster.randomInCone(level, look, 38.0).m_82490_(1.6);
         level.m_8767_(ParticleTypes.f_123790_, origin.f_82479_, origin.f_82480_, origin.f_82481_, 0, d.f_82479_, d.f_82480_, d.f_82481_, 1.0);
      }

      for (int i = 1; i <= 3; i++) {
         Vec3 p = origin.m_82549_(look.m_82490_(i * 2.2));
         level.m_8767_(ParticleTypes.f_123766_, p.f_82479_, p.f_82480_, p.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
      }

      SpellCaster.sound(level, origin, SoundEvents.f_12232_, 1.0F, 0.7F);
      SpellCaster.sound(level, origin, SoundEvents.f_12317_, 1.0F, 0.6F);
   }

   static void wall(ServerPlayer player, ServerLevel level) {
      boolean grief = GlyphConfig.griefing();
      Direction facing = player.m_6350_();
      Direction side = facing.m_122427_();
      BlockPos center = player.m_20183_().m_5484_(facing, 3);
      Block stone = (Block)ModContent.CONJURED_STONE.get();
      int placed = 0;

      for (int i = -2; i <= 2; i++) {
         BlockPos column = center.m_5484_(side, i);
         BlockPos base = findGround(level, column, grief);

         for (int h = 0; h < 3; h++) {
            BlockPos pos = base.m_6630_(h);
            BlockState state = level.m_8055_(pos);
            boolean replaceable = state.m_60795_() || grief && Mc.canBeReplaced(state) && state.m_60819_().m_76178_();
            if (replaceable && level.m_7966_(player, pos) && level.m_45976_(Player.class, new AABB(pos)).isEmpty()) {
               int row = h;
               placed++;
               ServerScheduler.schedule(
                  level,
                  row * 2 + Math.abs(i),
                  () -> {
                     if (Mc.canBeReplaced(level.m_8055_(pos)) || level.m_8055_(pos).m_60795_()) {
                        level.m_7731_(pos, stone.m_49966_(), 3);
                        level.m_186460_(pos, stone, 400 + (2 - row) * 8 + level.m_213780_().m_188503_(14));
                        level.m_8767_(
                           new BlockParticleOption(ParticleTypes.f_123794_, stone.m_49966_()),
                           pos.m_123341_() + 0.5,
                           pos.m_123342_() + 0.5,
                           pos.m_123343_() + 0.5,
                           8,
                           0.3,
                           0.3,
                           0.3,
                           0.05
                        );
                        if (row == 0) {
                           level.m_5594_(null, pos, SoundEvents.f_12447_, SoundSource.BLOCKS, 1.0F, 0.6F);
                        }
                     }
                  }
               );
            }
         }
      }

      if (placed == 0) {
         SpellCaster.fizzle(level, player.m_146892_());
      } else {
         Vec3 c = Vec3.m_82539_(center);
         level.m_8767_(ParticleTypes.f_123777_, c.f_82479_, c.f_82480_ + 0.2, c.f_82481_, 10, 1.5, 0.1, 1.5, 0.01);
         SpellCaster.sound(level, c, SoundEvents.f_12312_, 1.0F, 0.5F);
         SpellCaster.sound(level, c, SoundEvents.f_12653_, 1.0F, 0.7F);
      }
   }

   private static BlockPos findGround(ServerLevel level, BlockPos column, boolean grief) {
      for (int dy = 2; dy >= -4; dy--) {
         BlockPos pos = column.m_6630_(dy);
         BlockState state = level.m_8055_(pos);
         boolean free = state.m_60795_() || grief && Mc.canBeReplaced(state) && state.m_60819_().m_76178_();
         BlockPos below = pos.m_7495_();
         if (free && level.m_8055_(below).m_60783_(level, below, Direction.UP)) {
            return pos;
         }
      }

      return column;
   }

   static void shockwave(ServerPlayer player, ServerLevel level) {
      double radius = 6.0;
      Vec3 c = player.m_20182_();

      for (LivingEntity e : level.m_6443_(LivingEntity.class, player.m_20191_().m_82377_(radius, 3.0, radius), ex -> ex.m_6084_() && !ex.m_5833_())) {
         if (!isFriendly(player, e)) {
            Vec3 rel = e.m_20182_().m_82546_(c);
            double dist = Mc.horizontalDistance(rel);
            if (!(dist > radius)) {
               double strength = 1.0 - dist / (radius + 1.0);
               boolean hurt = Mc.hurt(e, Mc.playerAttack(player), 5.0F);
               if (!(e instanceof Player) || hurt) {
                  Vec3 out = dist < 0.1 ? Vec3.f_82478_ : new Vec3(rel.f_82479_ / dist, 0.0, rel.f_82481_ / dist);
                  e.m_20334_(out.f_82479_ * 0.7 * strength, 0.75 + 0.35 * strength, out.f_82481_ * 0.7 * strength);
                  e.f_19864_ = true;
               }
            }
         }
      }

      for (int r = 1; r <= 6; r++) {
         int ring = r;
         ServerScheduler.schedule(level, r * 2, () -> {
            int n = ring * 9;

            for (int i = 0; i < n; i++) {
               double a = i * Math.PI * 2.0 / n;
               double x = c.f_82479_ + Math.cos(a) * ring;
               double z = c.f_82481_ + Math.sin(a) * ring;
               BlockPos below = Mc.pos(x, c.f_82480_ - 0.5, z);
               BlockState ground = level.m_8055_(below);
               if (!ground.m_60795_()) {
                  level.m_8767_(new BlockParticleOption(ParticleTypes.f_123794_, ground), x, c.f_82480_ + 0.1, z, 4, 0.15, 0.05, 0.15, 0.15);
               }

               level.m_8767_(ParticleTypes.f_123796_, x, c.f_82480_ + 0.1, z, 1, 0.05, 0.02, 0.05, 0.02);
            }
         });
      }

      level.m_8767_(ParticleTypes.f_123813_, c.f_82479_, c.f_82480_ + 0.3, c.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
      SpellCaster.sound(level, c, SoundEvents.f_11913_, 0.8F, 0.55F);
      SpellCaster.sound(level, c, SoundEvents.f_11668_, 0.6F, 0.5F);
   }

   static void tunnel(ServerPlayer player, ServerLevel level, Vec3 look) {
      if (!GlyphConfig.griefing()) {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.needs_griefing", Spell.TUNNEL.displayName()));
         SpellCaster.fizzle(level, player.m_146892_());
      } else if (!player.m_36326_()) {
         SpellCaster.fizzle(level, player.m_146892_());
      } else {
         Vec3 start = player.m_20182_().m_82520_(0.0, 1.0, 0.0);
         Vec3 right = look.m_82537_(new Vec3(0.0, 1.0, 0.0));
         if (right.m_82556_() < 1.0E-4) {
            Direction f = player.m_6350_().m_122427_();
            right = new Vec3(f.m_122429_(), 0.0, f.m_122431_());
         }

         right = right.m_82541_();
         Vec3 up = right.m_82537_(look).m_82541_();
         Map<Integer, Set<BlockPos>> slices = new LinkedHashMap();
         Set<BlockPos> seen = new LinkedHashSet();

         for (double d = 0.5; d <= 12.0; d += 0.5) {
            Vec3 c = start.m_82549_(look.m_82490_(d));

            for (int u = -1; u <= 1; u++) {
               for (int v = -1; v <= 1; v++) {
                  BlockPos pos = Mc.pos(c.m_82549_(right.m_82490_(u)).m_82549_(up.m_82490_(v)));
                  if (seen.add(pos)) {
                     ((Set)slices.computeIfAbsent((int)Math.ceil(d), k -> new LinkedHashSet())).add(pos);
                  }
               }
            }
         }

         for (Entry<Integer, Set<BlockPos>> e : slices.entrySet()) {
            List<BlockPos> list = new ArrayList((Collection)e.getValue());
            ServerScheduler.schedule(
               level,
               (Integer)e.getKey(),
               () -> {
                  if (player.m_6084_()) {
                     for (BlockPos posx : list) {
                        BlockState state = level.m_8055_(posx);
                        if (!state.m_60795_()
                           && state.m_60819_().m_76178_()
                           && !Mc.hasBlockEntity(state)
                           && !(state.m_60800_(level, posx) < 0.0F)
                           && level.m_7966_(player, posx)
                           && Platform.get().mayBreak(level, posx, state, player)) {
                           level.m_46953_(posx, true, player);
                        }
                     }

                     Vec3 c = start.m_82549_(look.m_82490_(((Integer)e.getKey()).intValue()));
                     level.m_8767_(ParticleTypes.f_123789_, c.f_82479_, c.f_82480_, c.f_82481_, 12, 0.8, 0.8, 0.8, 0.05);
                     level.m_8767_(Mc.dust(Spell.TUNNEL.color(), 1.4F), c.f_82479_, c.f_82480_, c.f_82481_, 8, 0.9, 0.9, 0.9, 0.0);
                  }
               }
            );
         }

         Vec3 eye = player.m_146892_();
         SpellCaster.sound(level, eye, SoundEvents.f_11739_, 1.0F, 0.6F);
         SpellCaster.sound(level, eye, SoundEvents.f_11998_, 1.0F, 0.6F);
      }
   }

   static void grow(ServerPlayer player, ServerLevel level) {
      int r = 7;
      BlockPos c = player.m_20183_();
      ItemStack meal = new ItemStack(Items.f_42499_, 64);
      int grown = 0;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) {
               for (int dy = -3; dy <= 3; dy++) {
                  pos.m_122178_(c.m_123341_() + dx, c.m_123342_() + dy, c.m_123343_() + dz);
                  Block b = level.m_8055_(pos).m_60734_();
                  boolean plant = b instanceof CropBlock
                     || b instanceof StemBlock
                     || b instanceof SaplingBlock
                     || b instanceof SweetBerryBushBlock
                     || b instanceof CocoaBlock
                     || b instanceof BambooSaplingBlock;
                  boolean grass = b instanceof GrassBlock && level.m_213780_().m_188501_() < 0.18F && level.m_8055_(pos.m_7494_()).m_60795_();
                  if (plant || grass) {
                     BlockPos at = pos.m_7949_();
                     boolean any = false;

                     for (int i = 0; i < (plant ? 2 : 1); i++) {
                        meal.m_41764_(64);
                        if (Platform.get().applyBonemeal(meal, level, at, player)) {
                           any = true;
                        }
                     }

                     if (any) {
                        level.m_46796_(1505, at, 0);
                        grown++;
                     }
                  }
               }
            }
         }
      }

      Vec3 p = player.m_20182_();

      for (int i = 0; i < 40; i++) {
         double a = i / 40.0 * Math.PI * 2.0;
         level.m_8767_(
            Mc.dust(Spell.GROW.color(), 1.3F), p.f_82479_ + Math.cos(a) * 1.2, p.f_82480_ + 0.3, p.f_82481_ + Math.sin(a) * 1.2, 1, 0.0, 0.2, 0.0, 0.0
         );
      }

      level.m_8767_(ParticleTypes.f_123748_, p.f_82479_, p.f_82480_ + 1.0, p.f_82481_, 20, 2.5, 0.5, 2.5, 0.0);
      level.m_8767_(Particles.SPORE_BLOSSOM, p.f_82479_, p.f_82480_ + 1.5, p.f_82481_, 30, 3.0, 1.0, 3.0, 0.0);
      SpellCaster.sound(level, p, SoundEvents.f_144074_, 1.0F, 0.8F);
      SpellCaster.sound(level, p, Sounds.AZALEA_LEAVES_PLACE, 1.0F, 0.7F);
      if (grown == 0) {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.nothing_to_grow"));
      }
   }

   static void light(ServerPlayer player, ServerLevel level, Vec3 origin) {
      for (LightOrb old : level.m_143280_((EntityTypeTest)ModContent.LIGHT_ORB.get(), o -> o.isOwnedBy(player))) {
         old.expire();
      }

      LightOrb orb = Mc.create((EntityType<LightOrb>)ModContent.LIGHT_ORB.get(), level);
      if (orb != null) {
         orb.setOwner(player);
         Mc.moveTo(orb, origin.f_82479_, origin.f_82480_ - 0.2, origin.f_82481_);
         level.m_7967_(orb);
         level.m_8767_(ParticleTypes.f_123810_, origin.f_82479_, origin.f_82480_, origin.f_82481_, 24, 0.1, 0.1, 0.1, 0.12);
         level.m_8767_(Particles.FLASH, origin.f_82479_, origin.f_82480_, origin.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
         SpellCaster.sound(level, origin, Sounds.AMETHYST_CLUSTER_PLACE, 1.0F, 1.4F);
         SpellCaster.sound(level, origin, SoundEvents.f_11739_, 0.5F, 1.8F);
      }
   }
}
