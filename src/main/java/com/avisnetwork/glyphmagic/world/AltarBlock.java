package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.story.Story;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Altar de runa: tocar nele acorda o guardiao. */
public class AltarBlock extends Block {
   public static final IntegerProperty RUNE = IntegerProperty.create("runa", 0, com.avisnetwork.glyphmagic.story.Guardian.LAST);

   public interface Sparkle {
      void at(BlockPos pos, int rune);
   }

   /** Preenchido no cliente. */
   public static Sparkle sparkle = (p, r) -> {
   };

   public AltarBlock(Properties p) {
      super(p);
      this.registerDefaultState(this.stateDefinition.any().setValue(RUNE, 7));
   }

   @Override
   protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
      b.add(RUNE);
   }

   @Override
   public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      }

      if (p instanceof ServerPlayer sp) {
         Story.altar(sp, at, s.getValue(RUNE));
      }

      return InteractionResult.sidedSuccess(l.isClientSide);
   }

   @Override
   public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
      sparkle.at(at, s.getValue(RUNE));
   }
}
