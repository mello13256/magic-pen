package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Weave;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

/** As paginas arrancadas: cada uma ensina uma magia combinada. Flutuam pelo mundo, aparecem em baus e caem de monstros. */
public final class Pages {
   /** O cliente responde se o jogador ja conhece a magia. */
   public static Predicate<Formula> known = f -> true;

   private Pages() {
   }

   /** Sorteia uma magia combinada que este jogador ainda nao conhece. Nulo se ja conhece todas. */
   public static Formula roll(ServerPlayer p, RandomSource r, boolean rich) {
      List<Formula> l = new ArrayList<>();
      for (Formula f : Formula.book()) {
         if (f.level() > 1 && (p == null || !Mage.of(p).found.contains(f.id))) {
            int w = f.work() ? rich ? 8 : 1 : f.level() == 3 ? rich ? 5 : 2 : rich ? 2 : 5;
            for (int i = 0; i < w; i++) {
               l.add(f);
            }
         }
      }

      return l.isEmpty() ? null : l.get(r.nextInt(l.size()));
   }

   public static ItemStack of(Formula f) {
      ItemStack s = new ItemStack(Things.PAGE.get());
      if (f != null) {
         s.getOrCreateTag().putString("Magia", f.id);
      }

      return s;
   }

   static void read(ServerPlayer p, Formula f, Vec3 at) {
      if (f == null) { // ja sabe tudo: a pagina vira uma esfera forte
         List<Formula> works = Formula.book().stream().filter(x -> x.level() == 3).toList();
         ItemStack o = OrbItem.of(works.get(p.getRandom().nextInt(works.size())).id);
         if (!p.getInventory().add(o)) {
            p.drop(o, false);
         }

         p.displayClientMessage(Component.literal("§dVocê já conhece todas as magias. A página virou uma esfera."), true);
         return;
      }

      boolean fresh = Weave.learn(p, f);
      new Fx(FxMsg.BURST, at).size(1.1).p(f.main().style).color(f.c1(), f.c2()).life(30).send(p.serverLevel());
      new Fx(FxMsg.SHOCK, at).size(2.6).color(f.c1(), 0xFFFFFF).life(14).send(p.serverLevel());
      Fx.sound(p.serverLevel(), at, SoundEvents.BOOK_PAGE_TURN, 1.4, 0.8);
      Fx.sound(p.serverLevel(), at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6, 0.8);
      CompoundTag t = new CompoundTag();
      t.putString("id", f.id);
      t.putBoolean("nova", fresh);
      Net.toPlayer(p, "pagina", t);
   }

   /** A pagina no inventario: usar le e cola no livro. */
   public static final class Page extends Item {
      public Page(Properties p) {
         super(p);
      }

      private static Formula formula(ItemStack s) {
         return s.getTag() == null ? null : Formula.of(s.getTag().getString("Magia"));
      }

      @Override
      public Component getName(ItemStack s) {
         Formula f = formula(s);
         return Component.literal(f == null ? "Página Arrancada" : "Página: " + f.name);
      }

      @Override
      public void appendHoverText(ItemStack s, Level level, List<Component> l, TooltipFlag flag) {
         Formula f = formula(s);
         l.add(Component.literal(f == null ? "§7Ensina uma magia que você ainda não conhece" : "§7" + f.kind()));
         l.add(Component.literal("§8Botão direito: ler e guardar no livro"));
      }

      @Override
      public boolean isFoil(ItemStack s) {
         return false;
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
         ItemStack s = player.getItemInHand(hand);
         if (player instanceof ServerPlayer p) {
            Formula f = formula(s);
            if (f != null && Mage.of(p).found.contains(f.id)) { // ja conhece: mostra de novo e nao gasta
               CompoundTag t = new CompoundTag();
               t.putString("id", f.id);
               Net.toPlayer(p, "pagina", t);
               return InteractionResultHolder.sidedSuccess(s, false);
            }

            Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(1.5));
            read(p, f == null ? roll(p, p.getRandom(), false) : f, at);
            if (!p.isCreative()) {
               s.shrink(1);
            }
         }

         return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
      }
   }

   /** A pagina solta no mundo, flutuando e girando. */
   public static final class Loose extends BaseEntityBlock {
      private static final VoxelShape BOX = box(3.0, 2.0, 3.0, 13.0, 15.0, 13.0);

      public Loose(Properties p) {
         super(p);
      }

      @Override
      public RenderShape getRenderShape(BlockState s) {
         return RenderShape.INVISIBLE;
      }

      @Override
      public VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) {
         return BOX;
      }

      @Override
      public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
         return new Spot(p, s);
      }

      @Override
      public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
         MagicBlocks.sparkle.at(p, 5, 0.5);
      }

      @Override
      public InteractionResult use(BlockState s, Level l, BlockPos at, Player player, InteractionHand h, BlockHitResult hit) {
         if (player instanceof ServerPlayer p && !p.isSpectator() && l.removeBlock(at, false)) {
            read(p, roll(p, p.getRandom(), false), Vec3.atCenterOf(at));
         }

         return InteractionResult.sidedSuccess(l.isClientSide);
      }

      @Override
      public void attack(BlockState s, Level l, BlockPos at, Player player) {
         this.use(s, l, at, player, InteractionHand.MAIN_HAND, null);
      }
   }

   public static final class Spot extends BlockEntity {
      public Spot(BlockPos p, BlockState s) {
         super(Things.PAGE_SPOT.get(), p, s);
      }
   }

   /** Poe paginas nos baus do jogo e nos das masmorras. */
   public static final class Loot extends LootModifier {
      public static final Codec<Loot> CODEC = RecordCodecBuilder.create(i -> codecStart(i).apply(i, Loot::new));

      public Loot(LootItemCondition[] c) {
         super(c);
      }

      @Override
      protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> l, LootContext c) {
         net.minecraft.resources.ResourceLocation id = c.getQueriedLootTableId();
         if (id != null && id.getPath().startsWith("chests/")) {
            boolean ours = id.getNamespace().equals(GlyphMagic.MODID);
            RandomSource r = c.getRandom();
            if (r.nextFloat() < (ours ? 0.75F : 0.33F)) {
               l.add(of(ours && r.nextInt(3) == 0 ? roll(null, r, true) : null));
            }
         }

         return l;
      }

      @Override
      public Codec<? extends IGlobalLootModifier> codec() {
         return CODEC;
      }
   }

   // ---- /glyph ----

   public static void commands(CommandDispatcher<CommandSourceStack> d) {
      d.register(Commands.literal("glyph").requires(s -> s.hasPermission(2) || s.getServer().isSingleplayer())
         .then(Commands.literal("desbloquear").executes(c -> all(c.getSource(), List.of(c.getSource().getPlayerOrException()), true))
            .then(Commands.argument("jogadores", EntityArgument.players()).executes(c -> all(c.getSource(), EntityArgument.getPlayers(c, "jogadores"), true))))
         .then(Commands.literal("esquecer").executes(c -> all(c.getSource(), List.of(c.getSource().getPlayerOrException()), false))
            .then(Commands.argument("jogadores", EntityArgument.players()).executes(c -> all(c.getSource(), EntityArgument.getPlayers(c, "jogadores"), false))))
         .then(Commands.literal("pagina").executes(c -> page(c.getSource(), null))
            .then(Commands.argument("magia", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Formula.book().stream().filter(f -> f.level() > 1).map(f -> f.id), b)).executes(c -> page(c.getSource(), StringArgumentType.getString(c, "magia"))))));
   }

   private static int all(CommandSourceStack s, Collection<ServerPlayer> l, boolean learn) {
      for (ServerPlayer p : l) {
         Mage m = Mage.of(p);
         if (learn) {
            Formula.book().forEach(f -> m.found.add(f.id));
         } else {
            m.found.clear();
         }

         m.sync(p);
         p.sendSystemMessage(Component.literal(learn ? "§dTodas as " + Formula.book().size() + " magias estão abertas no seu livro." : "§7As magias combinadas sumiram do seu livro."));
      }

      if (l.size() > 1 || !(s.getEntity() instanceof ServerPlayer)) {
         s.sendSuccess(() -> Component.literal((learn ? "Magias abertas para " : "Magias apagadas de ") + l.size() + " jogador(es)"), true);
      }

      return l.size();
   }

   private static int page(CommandSourceStack s, String id) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
      ServerPlayer p = s.getPlayerOrException();
      Formula f = id == null ? null : Formula.of(id.toUpperCase(java.util.Locale.ROOT));
      if (id != null && (f == null || f.infusion != null)) {
         s.sendFailure(Component.literal("Não existe página dessa magia"));
         return 0;
      }

      if (!p.getInventory().add(of(f))) {
         p.drop(of(f), false);
      }

      return 1;
   }
}
