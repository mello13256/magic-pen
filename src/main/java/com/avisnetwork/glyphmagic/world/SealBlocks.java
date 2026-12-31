package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.story.Seals;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Os blocos dos selos: a porta que pede chave e o altar que acorda o chefe. */
public final class SealBlocks {
   private SealBlocks() {
   }

   /** Parede de luz de um selo (0 Caldeira, 1 Fundo, 2 Zenite). Aberta, da para atravessar. */
   public static final class Door extends Block {
      public static final IntegerProperty SEAL = IntegerProperty.create("selo", 0, 2);
      public static final BooleanProperty OPEN = BooleanProperty.create("aberta");

      public Door(Properties p) {
         super(p);
         this.registerDefaultState(this.stateDefinition.any().setValue(SEAL, 0).setValue(OPEN, false));
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
         b.add(SEAL, OPEN);
      }

      @Override
      public VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
         return s.getValue(OPEN) ? Shapes.empty() : Shapes.block();
      }

      @Override
      public VoxelShape getOcclusionShape(BlockState s, BlockGetter g, BlockPos p) {
         return Shapes.empty();
      }

      @Override
      public boolean skipRendering(BlockState s, BlockState o, net.minecraft.core.Direction d) {
         return o.is(this) || super.skipRendering(s, o, d);
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
         if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
         }

         if (p instanceof ServerPlayer sp) {
            Seals.knock(sp, at, s);
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
         if (r.nextInt(3) == 0) {
            MagicBlocks.sparkle.at(at, new int[]{0, 1, 5}[s.getValue(SEAL)], r.nextDouble());
         }
      }
   }

   /** Toque para acordar o chefe do selo (3 e o trono do Rei, que pede os tres fragmentos). */
   public static final class Throne extends Block {
      public static final IntegerProperty BOSS = IntegerProperty.create("chefe", 0, 3);

      public Throne(Properties p) {
         super(p);
         this.registerDefaultState(this.stateDefinition.any().setValue(BOSS, 3));
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
         b.add(BOSS);
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
         if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
         }

         if (p instanceof ServerPlayer sp) {
            Seals.wake(sp, at, s.getValue(BOSS));
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
         MagicBlocks.sparkle.at(at, new int[]{0, 1, 5, 3}[s.getValue(BOSS)], 1.0);
      }
   }
}
