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

   public void m_213897_(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      level.m_8767_(ParticleTypes.f_123759_, pos.m_123341_() + 0.5, pos.m_123342_() + 0.5, pos.m_123343_() + 0.5, 4, 0.3, 0.3, 0.3, 0.01);
      level.m_46961_(pos, false);
      if (random.m_188503_(3) == 0) {
         level.m_5594_(null, pos, SoundEvents.f_11993_, SoundSource.BLOCKS, 0.6F, 0.7F);
      }
   }
}
