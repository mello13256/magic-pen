package com.avisnetwork.glyphmagic.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public class ConjuredStoneBlock extends Block {
   public ConjuredStoneBlock(Properties props) {
      super(props);
   }

   public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.01);
      level.destroyBlock(pos, false);
      if (random.nextInt(3) == 0) {
         level.playSound(null, pos, SoundEvents.GRAVEL_BREAK, SoundSource.BLOCKS, 0.6F, 0.7F);
      }
   }
}
