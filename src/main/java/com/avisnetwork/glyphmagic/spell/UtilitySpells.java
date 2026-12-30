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
      } else if (e instanceof TamableAnimal && ((TamableAnimal)e).isOwnedBy(player)) {
         return true;
      } else {
         return Summons.isAllyOf(e, player) ? true : SpectralWolves.isSpectral(e);
      }
   }

   static void gust(ServerPlayer player, ServerLevel level, Vec3 look, Vec3 origin) {
      double range = 10.0;
      double cosHalf = Math.cos(Math.toRadians(40.0));
      Vec3 eye = player.getEyePosition();

      for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(range), Entity::isAlive)) {
         boolean living = e instanceof LivingEntity;
         if ((living || e instanceof ItemEntity || e instanceof ExperienceOrb) && !isFriendly(player, e) && !e.isSpectator()) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double dist = to.length();
            if (!(dist > range) && (!(dist > 1.2) || !(to.normalize().dot(look) < cosHalf))) {
               double falloff = 1.0 - dist / (range * 1.4);
               Vec3 push = living ? look.scale(2.3 * falloff).add(0.0, 0.45, 0.0) : look.scale(1.7 * falloff).add(0.0, 0.3, 0.0);
               if (!living || !(e instanceof Player) || !((Player)e).isCreative()) {
                  e.setDeltaMovement(e.getDeltaMovement().scale(0.2).add(push));
                  e.hurtMarked = true;
                  e.hasImpulse = true;
                  if (living) {
                     level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + e.getBbHeight() / 2.0F, e.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                  }
               }
            }
         }
      }

      for (int i = 0; i < 70; i++) {
         Vec3 d = SpellCaster.randomInCone(level, look, 32.0).scale(0.9 + level.getRandom().nextDouble() * 0.9);
         level.sendParticles(
            i % 4 == 0 ? ParticleTypes.POOF : ParticleTypes.CLOUD,
            origin.x,
            origin.y,
            origin.z,
            0,
            d.x,
            d.y,
            d.z,
            1.0
         );
      }

      for (int i = 0; i < 30; i++) {
         Vec3 d = SpellCaster.randomInCone(level, look, 38.0).scale(1.6);
         level.sendParticles(ParticleTypes.WHITE_ASH, origin.x, origin.y, origin.z, 0, d.x, d.y, d.z, 1.0);
      }

      for (int i = 1; i <= 3; i++) {
         Vec3 p = origin.add(look.scale(i * 2.2));
         level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
      }

      SpellCaster.sound(level, origin, SoundEvents.PHANTOM_SWOOP, 1.0F, 0.7F);
      SpellCaster.sound(level, origin, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
   }

   static void wall(ServerPlayer player, ServerLevel level) {
      boolean grief = GlyphConfig.griefing();
      Direction facing = player.getDirection();
      Direction side = facing.getClockWise();
      BlockPos center = player.blockPosition().relative(facing, 3);
      Block stone = (Block)ModContent.CONJURED_STONE.get();
      int placed = 0;

      for (int i = -2; i <= 2; i++) {
         BlockPos column = center.relative(side, i);
         BlockPos base = findGround(level, column, grief);

         for (int h = 0; h < 3; h++) {
            BlockPos pos = base.above(h);
            BlockState state = level.getBlockState(pos);
            boolean replaceable = state.isAir() || grief && Mc.canBeReplaced(state) && state.getFluidState().isEmpty();
            if (replaceable && level.mayInteract(player, pos) && level.getEntitiesOfClass(Player.class, new AABB(pos)).isEmpty()) {
               int row = h;
               placed++;
               ServerScheduler.schedule(
                  level,
                  row * 2 + Math.abs(i),
                  () -> {
                     if (Mc.canBeReplaced(level.getBlockState(pos)) || level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, stone.defaultBlockState(), 3);
                        level.scheduleTick(pos, stone, 400 + (2 - row) * 8 + level.getRandom().nextInt(14));
                        level.sendParticles(
                           new BlockParticleOption(ParticleTypes.BLOCK, stone.defaultBlockState()),
                           pos.getX() + 0.5,
                           pos.getY() + 0.5,
                           pos.getZ() + 0.5,
                           8,
                           0.3,
                           0.3,
                           0.3,
                           0.05
                        );
                        if (row == 0) {
                           level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
                        }
                     }
                  }
               );
            }
         }
      }

      if (placed == 0) {
         SpellCaster.fizzle(level, player.getEyePosition());
      } else {
         Vec3 c = Vec3.atBottomCenterOf(center);
         level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.2, c.z, 10, 1.5, 0.1, 1.5, 0.01);
         SpellCaster.sound(level, c, SoundEvents.PISTON_EXTEND, 1.0F, 0.5F);
         SpellCaster.sound(level, c, SoundEvents.ANCIENT_DEBRIS_PLACE, 1.0F, 0.7F);
      }
   }

   private static BlockPos findGround(ServerLevel level, BlockPos column, boolean grief) {
      for (int dy = 2; dy >= -4; dy--) {
         BlockPos pos = column.above(dy);
         BlockState state = level.getBlockState(pos);
         boolean free = state.isAir() || grief && Mc.canBeReplaced(state) && state.getFluidState().isEmpty();
         BlockPos below = pos.below();
         if (free && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            return pos;
         }
      }

      return column;
   }

   static void shockwave(ServerPlayer player, ServerLevel level) {
      double radius = 6.0;
      Vec3 c = player.position();

      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius, 3.0, radius), ex -> ex.isAlive() && !ex.isSpectator())) {
         if (!isFriendly(player, e)) {
            Vec3 rel = e.position().subtract(c);
            double dist = Mc.horizontalDistance(rel);
            if (!(dist > radius)) {
               double strength = 1.0 - dist / (radius + 1.0);
               boolean hurt = Mc.hurt(e, Mc.playerAttack(player), 5.0F);
               if (!(e instanceof Player) || hurt) {
                  Vec3 out = dist < 0.1 ? Vec3.ZERO : new Vec3(rel.x / dist, 0.0, rel.z / dist);
                  e.setDeltaMovement(out.x * 0.7 * strength, 0.75 + 0.35 * strength, out.z * 0.7 * strength);
                  e.hurtMarked = true;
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
               double x = c.x + Math.cos(a) * ring;
               double z = c.z + Math.sin(a) * ring;
               BlockPos below = Mc.pos(x, c.y - 0.5, z);
               BlockState ground = level.getBlockState(below);
               if (!ground.isAir()) {
                  level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, c.y + 0.1, z, 4, 0.15, 0.05, 0.15, 0.15);
               }

               level.sendParticles(ParticleTypes.CLOUD, x, c.y + 0.1, z, 1, 0.05, 0.02, 0.05, 0.02);
            }
         });
      }

      level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.3, c.z, 1, 0.0, 0.0, 0.0, 0.0);
      SpellCaster.sound(level, c, SoundEvents.GENERIC_EXPLODE, 0.8F, 0.55F);
      SpellCaster.sound(level, c, SoundEvents.ANVIL_LAND, 0.6F, 0.5F);
   }

   static void tunnel(ServerPlayer player, ServerLevel level, Vec3 look) {
      if (!GlyphConfig.griefing()) {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.needs_griefing", Spell.TUNNEL.displayName()));
         SpellCaster.fizzle(level, player.getEyePosition());
      } else if (!player.mayBuild()) {
         SpellCaster.fizzle(level, player.getEyePosition());
      } else {
         Vec3 start = player.position().add(0.0, 1.0, 0.0);
         Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
         if (right.lengthSqr() < 1.0E-4) {
            Direction f = player.getDirection().getClockWise();
            right = new Vec3(f.getStepX(), 0.0, f.getStepZ());
         }

         right = right.normalize();
         Vec3 up = right.cross(look).normalize();
         Map<Integer, Set<BlockPos>> slices = new LinkedHashMap();
         Set<BlockPos> seen = new LinkedHashSet();

         for (double d = 0.5; d <= 12.0; d += 0.5) {
            Vec3 c = start.add(look.scale(d));

            for (int u = -1; u <= 1; u++) {
               for (int v = -1; v <= 1; v++) {
                  BlockPos pos = Mc.pos(c.add(right.scale(u)).add(up.scale(v)));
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
                  if (player.isAlive()) {
                     for (BlockPos posx : list) {
                        BlockState state = level.getBlockState(posx);
                        if (!state.isAir()
                           && state.getFluidState().isEmpty()
                           && !Mc.hasBlockEntity(state)
                           && !(state.getDestroySpeed(level, posx) < 0.0F)
                           && level.mayInteract(player, posx)
                           && Platform.get().mayBreak(level, posx, state, player)) {
                           level.destroyBlock(posx, true, player);
                        }
                     }

                     Vec3 c = start.add(look.scale(((Integer)e.getKey()).intValue()));
                     level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 12, 0.8, 0.8, 0.8, 0.05);
                     level.sendParticles(Mc.dust(Spell.TUNNEL.color(), 1.4F), c.x, c.y, c.z, 8, 0.9, 0.9, 0.9, 0.0);
                  }
               }
            );
         }

         Vec3 eye = player.getEyePosition();
         SpellCaster.sound(level, eye, SoundEvents.BEACON_POWER_SELECT, 1.0F, 0.6F);
         SpellCaster.sound(level, eye, SoundEvents.GRINDSTONE_USE, 1.0F, 0.6F);
      }
   }

   static void grow(ServerPlayer player, ServerLevel level) {
      int r = 7;
      BlockPos c = player.blockPosition();
      ItemStack meal = new ItemStack(Items.BONE_MEAL, 64);
      int grown = 0;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) {
               for (int dy = -3; dy <= 3; dy++) {
                  pos.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
                  Block b = level.getBlockState(pos).getBlock();
                  boolean plant = b instanceof CropBlock
                     || b instanceof StemBlock
                     || b instanceof SaplingBlock
                     || b instanceof SweetBerryBushBlock
                     || b instanceof CocoaBlock
                     || b instanceof BambooSaplingBlock;
                  boolean grass = b instanceof GrassBlock && level.getRandom().nextFloat() < 0.18F && level.getBlockState(pos.above()).isAir();
                  if (plant || grass) {
                     BlockPos at = pos.immutable();
                     boolean any = false;

                     for (int i = 0; i < (plant ? 2 : 1); i++) {
                        meal.setCount(64);
                        if (Platform.get().applyBonemeal(meal, level, at, player)) {
                           any = true;
                        }
                     }

                     if (any) {
                        level.levelEvent(1505, at, 0);
                        grown++;
                     }
                  }
               }
            }
         }
      }

      Vec3 p = player.position();

      for (int i = 0; i < 40; i++) {
         double a = i / 40.0 * Math.PI * 2.0;
         level.sendParticles(
            Mc.dust(Spell.GROW.color(), 1.3F), p.x + Math.cos(a) * 1.2, p.y + 0.3, p.z + Math.sin(a) * 1.2, 1, 0.0, 0.2, 0.0, 0.0
         );
      }

      level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.x, p.y + 1.0, p.z, 20, 2.5, 0.5, 2.5, 0.0);
      level.sendParticles(Particles.SPORE_BLOSSOM, p.x, p.y + 1.5, p.z, 30, 3.0, 1.0, 3.0, 0.0);
      SpellCaster.sound(level, p, SoundEvents.BONE_MEAL_USE, 1.0F, 0.8F);
      SpellCaster.sound(level, p, Sounds.AZALEA_LEAVES_PLACE, 1.0F, 0.7F);
      if (grown == 0) {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.nothing_to_grow"));
      }
   }

   static void light(ServerPlayer player, ServerLevel level, Vec3 origin) {
      for (LightOrb old : level.getEntities((EntityTypeTest)ModContent.LIGHT_ORB.get(), o -> o.isOwnedBy(player))) {
         old.expire();
      }

      LightOrb orb = Mc.create((EntityType<LightOrb>)ModContent.LIGHT_ORB.get(), level);
      if (orb != null) {
         orb.setOwner(player);
         Mc.moveTo(orb, origin.x, origin.y - 0.2, origin.z);
         level.addFreshEntity(orb);
         level.sendParticles(ParticleTypes.END_ROD, origin.x, origin.y, origin.z, 24, 0.1, 0.1, 0.1, 0.12);
         level.sendParticles(Particles.FLASH, origin.x, origin.y, origin.z, 1, 0.0, 0.0, 0.0, 0.0);
         SpellCaster.sound(level, origin, Sounds.AMETHYST_CLUSTER_PLACE, 1.0F, 1.4F);
         SpellCaster.sound(level, origin, SoundEvents.BEACON_POWER_SELECT, 0.5F, 1.8F);
      }
   }
}
