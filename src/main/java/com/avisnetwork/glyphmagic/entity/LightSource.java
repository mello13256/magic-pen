package com.avisnetwork.glyphmagic.entity;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class LightSource {
   private LightSource() {
   }

   static BlockState state() {
      return (BlockState)Blocks.f_152480_.m_49966_().m_61124_(LightBlock.f_153657_, 15);
   }

   static boolean is(BlockState state) {
      return state.m_60713_(Blocks.f_152480_);
   }

   static BlockState waterlogged(BlockState light) {
      return (BlockState)light.m_61124_(BlockStateProperties.f_61362_, true);
   }

   static boolean isWaterlogged(BlockState state) {
      return (Boolean)state.m_61143_(BlockStateProperties.f_61362_);
   }
}
