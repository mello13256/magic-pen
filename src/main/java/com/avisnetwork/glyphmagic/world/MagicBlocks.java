package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.story.Siege;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Os blocos que fazem alguma coisa. */
public final class MagicBlocks {
   private MagicBlocks() {
   }

   /** Mesa de Gravacao. */
   /** Bloco conjurado: se desfaz sozinho e nunca vira item. */
   public static final class Fading extends Block {
      private final int ticks;

      public Fading(int ticks, Properties p) {
         super(p);
         this.ticks = ticks;
      }

      @Override
      public void onPlace(BlockState s, Level l, BlockPos at, BlockState old, boolean moved) {
         l.scheduleTick(at, this, this.ticks + l.random.nextInt(14));
      }

      @Override
      public void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
         l.destroyBlock(at, false);
      }

      @Override
      public boolean skipRendering(BlockState s, BlockState o, net.minecraft.core.Direction d) {
         return !s.canOcclude() && o.is(this) || super.skipRendering(s, o, d);
      }
   }

   public static final class Table extends HorizontalDirectionalBlock {
      private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

      public Table(Properties p) {
         super(p);
         this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
         b.add(FACING);
      }

      @Override
      public BlockState getStateForPlacement(BlockPlaceContext c) {
         return this.defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
      }

      @Override
      public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
         return SHAPE;
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
         if (!l.isClientSide) {
            p.openMenu(new SimpleMenuProvider((id, inv, who) -> new EngraveMenu(id, inv, ContainerLevelAccess.create(l, at)), Component.literal("Mesa de Gravação")));
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
         if (r.nextInt(3) == 0) {
            sparkle.at(at, 20, 0.95);
         }
      }
   }

   public interface Sparkle {
      /** kind: 0-9 runa, 20 mesa, 21 brasa acesa, 22 ancora, 23 rasgo. */
      void at(BlockPos pos, int kind, double height);
   }

   /** Preenchido no cliente. */
   public static Sparkle sparkle = (p, k, h) -> {
   };

   /** Brasa Viva: o coracao de uma aldeia. Tocar nela chama a invasao. 0 dormindo, 1 em perigo, 2 em paz. */
   public static final class Ember extends Block {
      public static final IntegerProperty STATE = IntegerProperty.create("estado", 0, 2);
      private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

      public Ember(Properties p) {
         super(p);
         this.registerDefaultState(this.stateDefinition.any().setValue(STATE, 0));
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
         b.add(STATE);
      }

      @Override
      public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
         return SHAPE;
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
         if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) {
            Siege.ember(sp, at, s.getValue(STATE));
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      /** Um dia depois, da para defender de novo. */
      @Override
      public void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
         if (s.getValue(STATE) == 2 || s.getValue(STATE) == 1 && !Siege.at(l, at)) {
            l.setBlockAndUpdate(at, s.setValue(STATE, 0));
         }
      }

      /** Mundo recarregado no meio da invasao: a brasa volta a dormir. */
      @Override
      public void randomTick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
         if (s.getValue(STATE) == 1 && !Siege.at(l, at)) {
            l.setBlockAndUpdate(at, s.setValue(STATE, 0));
         }
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
         sparkle.at(at, s.getValue(STATE) == 1 ? 21 : 0, 1.0);
      }
   }

   /** Pedestal com uma runa apagada: acende quando voce conjura, olhando para ele, uma magia que tenha a runa. */
   public static final class Pedestal extends Block {
      public static final IntegerProperty RUNE = IntegerProperty.create("runa", 0, 9);
      public static final BooleanProperty LIT = BooleanProperty.create("aceso");
      private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

      public Pedestal(Properties p) {
         super(p);
         this.registerDefaultState(this.stateDefinition.any().setValue(RUNE, 0).setValue(LIT, false));
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
         b.add(RUNE, LIT);
      }

      @Override
      public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
         return SHAPE;
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
         if (hand == InteractionHand.MAIN_HAND && !l.isClientSide) {
            p.displayClientMessage(Component.literal("§dConjure olhando para ele uma magia que tenha " + Rune.ALL[s.getValue(RUNE)].title), true);
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      /** Apaga se o jogador demorar. */
      @Override
      public void tick(BlockState s, ServerLevel l, BlockPos at, RandomSource r) {
         if (s.getValue(LIT)) {
            l.setBlockAndUpdate(at, s.setValue(LIT, false));
            l.playSound(null, at, net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH, net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 1.2F);
         }
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
         if (s.getValue(LIT) || r.nextInt(5) == 0) {
            sparkle.at(at, s.getValue(RUNE), 1.1);
         }
      }
   }

   /** Ancora: prende um pedaco do mundo na Margem. Os copistas nao vao gostar que voce mexa. */
   public static final class Anchor extends Block {
      public static final BooleanProperty AWAKE = BooleanProperty.create("ativa");

      public Anchor(Properties p) {
         super(p);
         this.registerDefaultState(this.stateDefinition.any().setValue(AWAKE, false));
      }

      @Override
      protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
         b.add(AWAKE);
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit) {
         if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp) {
            Siege.anchor(sp, at);
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos at, RandomSource r) {
         sparkle.at(at, 22, 1.0);
      }
   }

   /** Plantas da Margem. */
   public static final class Weed extends BushBlock {
      private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

      public Weed(Properties p) {
         super(p);
      }

      @Override
      protected boolean mayPlaceOn(BlockState s, BlockGetter g, BlockPos p) {
         return ground(s);
      }

      @Override
      public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
         return SHAPE;
      }
   }

   public static boolean ground(BlockState s) {
      return s.is(BlockTags.DIRT) || s.is(Things.DRAFT_GRASS.get()) || s.is(Things.INK_GRASS.get()) || s.is(Things.BLANK_DUST.get()) || s.is(Things.SILT.get());
   }

   /** Muda da arvore de tinta. */
   public static final class Sapling extends net.minecraft.world.level.block.SaplingBlock {
      public Sapling(Properties p) {
         super(new net.minecraft.world.level.block.grower.AbstractTreeGrower() {
            @Override
            protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource r, boolean flowers) {
               return net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE, com.avisnetwork.glyphmagic.GlyphMagic.id("arvore_tinta"));
            }
         }, p);
      }

      @Override
      protected boolean mayPlaceOn(BlockState s, BlockGetter g, BlockPos p) {
         return ground(s);
      }
   }

   public static final class Log extends RotatedPillarBlock {
      public Log(Properties p) {
         super(p);
      }

      @Override
      public boolean isFlammable(BlockState s, BlockGetter g, BlockPos p, Direction d) {
         return true;
      }

      @Override
      public int getFlammability(BlockState s, BlockGetter g, BlockPos p, Direction d) {
         return 5;
      }

      @Override
      public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos p, Direction d) {
         return 5;
      }
   }

   public static final class Leaves extends LeavesBlock {
      public Leaves(Properties p) {
         super(p);
      }

      @Override
      public boolean isFlammable(BlockState s, BlockGetter g, BlockPos p, Direction d) {
         return true;
      }

      @Override
      public int getFlammability(BlockState s, BlockGetter g, BlockPos p, Direction d) {
         return 60;
      }

      @Override
      public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos p, Direction d) {
         return 30;
      }
   }
}
