package com.avisnetwork.glyphmagic.entity;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

final class LightSource {
   private LightSource() {
   }

   static BlockState state() {
      return (BlockState)Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
   }

   static boolean is(BlockState state) {
      return state.is(Blocks.LIGHT);
   }

   static BlockState waterlogged(BlockState light) {
      return (BlockState)light.setValue(BlockStateProperties.WATERLOGGED, true);
   }

   static boolean isWaterlogged(BlockState state) {
      return (Boolean)state.getValue(BlockStateProperties.WATERLOGGED);
   }
}
