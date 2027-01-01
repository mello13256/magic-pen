package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.story.Critters;
import com.avisnetwork.glyphmagic.story.Guardian;
import com.avisnetwork.glyphmagic.story.Titan;
import com.avisnetwork.glyphmagic.story.Wardens;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Itens, blocos, criaturas e menus do mod. */
public final class Things {
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GlyphMagic.MODID);
   private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, GlyphMagic.MODID);
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GlyphMagic.MODID);
   private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, GlyphMagic.MODID);
   private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GlyphMagic.MODID);
   /** Tudo o que entra na aba do criativo, na ordem em que nasceu. */
   private static final List<RegistryObject<Item>> SHOWN = new ArrayList<>();

   private static final DeferredRegister<net.minecraft.world.level.block.entity.BlockEntityType<?>> SPOTS = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, GlyphMagic.MODID);
   private static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> LOOT = DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, GlyphMagic.MODID);
   public static final RegistryObject<com.mojang.serialization.Codec<? extends net.minecraftforge.common.loot.IGlobalLootModifier>> PAGE_LOOT = LOOT.register("paginas", () -> Pages.Loot.CODEC);

   // ---- paginas arrancadas ----
   public static final RegistryObject<Item> PAGE = show(ITEMS.register("pagina", () -> new Pages.Page(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))));
   public static final RegistryObject<Block> LOOSE = BLOCKS.register("pagina_solta", () -> new Pages.Loose(BlockBehaviour.Properties.of().noCollission().instabreak().noLootTable().sound(SoundType.AZALEA_LEAVES).lightLevel(s -> 9).pushReaction(PushReaction.DESTROY)));
   public static final RegistryObject<net.minecraft.world.level.block.entity.BlockEntityType<Pages.Spot>> PAGE_SPOT = SPOTS.register("pagina_solta", () -> net.minecraft.world.level.block.entity.BlockEntityType.Builder.of(Pages.Spot::new, LOOSE.get()).build(null));

   // ---- o que ja existia ----
   public static final RegistryObject<Item> TOME = ITEMS.register("spell_tome", () -> new TomeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
   public static final RegistryObject<Item> ORB = ITEMS.register("magic_orb", () -> new OrbItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
   public static final RegistryObject<EntityType<PortalEntity>> PORTAL = ENTITIES.register("portal", () -> EntityType.Builder.<PortalEntity>of(PortalEntity::new, MobCategory.MISC).sized(2.4F, 3.4F).fireImmune().clientTrackingRange(8).updateInterval(20).build("portal"));
   public static final RegistryObject<Block> ALTAR = BLOCKS.register("altar", () -> new AltarBlock(tough(MapColor.COLOR_PURPLE).lightLevel(s -> 12)));
   public static final RegistryObject<Item> ALTAR_ITEM = ITEMS.register("altar", () -> new BlockItem(ALTAR.get(), new Item.Properties()));
   public static final RegistryObject<EntityType<Guardian>> GUARDIAN = ENTITIES.register("guardian", () -> EntityType.Builder.<Guardian>of(Guardian::new, MobCategory.MONSTER).sized(1.4F, 3.2F).fireImmune().clientTrackingRange(10).build("guardian"));

   // ---- mesa e menu ----
   public static final RegistryObject<Block> TABLE = block("mesa_gravacao", () -> new MagicBlocks.Table(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 7)));
   public static final RegistryObject<MenuType<EngraveMenu>> ENGRAVE = MENUS.register("gravacao", () -> IForgeMenuType.create((id, inv, buf) -> new EngraveMenu(id, inv)));

   // ---- materiais ----
   public static final RegistryObject<Item> RUNITA = item("runita", "Cristal que guarda magia. Serve de material para gravar");
   public static final RegistryObject<Item> DUST = item("po_runita", "Moída, rende mais e segura menos");
   public static final RegistryObject<Item> RAW_ESTELITA = item("estelita_bruta", "Derreta para virar lingote");
   public static final RegistryObject<Item> ESTELITA = item("estelita_lingote", "Metal da Margem. Ótimo material para gravar");
   public static final RegistryObject<Item> SCRAP = item("nulita_fragmento", "Quatro fragmentos e quatro lingotes de Estelita viram Nulita");
   public static final RegistryObject<Item> NULITA = item("nulita_lingote", "O melhor material para gravar que existe");
   public static final RegistryObject<Item> UNSTABLE = item("fragmento_instavel", "Sobra de item quebrado. Na gravação: +3 de força, mas quebra bem mais");
   public static final RegistryObject<Item> SEAL = item("lacre", "Na mesa de gravação, o item não quebra: no máximo falha", "Só gasta se o item fosse quebrar");
   public static final RegistryObject<Item> FLASK = show(ITEMS.register("frasco_tinta", () -> new InkItems.Flask(60, new Item.Properties().stacksTo(16))));
   public static final RegistryObject<Item> QUILL = show(ITEMS.register("pena_margem", () -> new InkItems.Quill(new Item.Properties().durability(48).rarity(Rarity.RARE))));

   // ---- minerios e blocos deles ----
   public static final RegistryObject<Block> RUNITA_ORE = block("runita_minerio", () -> new DropExperienceBlock(ore(MapColor.STONE, SoundType.STONE, 3.0F, 5), UniformInt.of(2, 5)));
   public static final RegistryObject<Block> DEEP_RUNITA_ORE = block("runita_minerio_ardosia", () -> new DropExperienceBlock(ore(MapColor.DEEPSLATE, SoundType.DEEPSLATE, 4.5F, 5), UniformInt.of(2, 5)));
   public static final RegistryObject<Block> ESTELITA_ORE = block("estelita_minerio", () -> new DropExperienceBlock(ore(MapColor.SAND, SoundType.CALCITE, 4.0F, 7), UniformInt.of(3, 7)));
   public static final RegistryObject<Block> NULITA_ORE = block("nulita_minerio", () -> new DropExperienceBlock(ore(MapColor.COLOR_BLACK, SoundType.ANCIENT_DEBRIS, 12.0F, 3).explosionResistance(1200.0F), UniformInt.of(6, 12)));
   public static final RegistryObject<Block> RUNITA_BLOCK = block("runita_bloco", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST).lightLevel(s -> 8)));
   public static final RegistryObject<Block> ESTELITA_BLOCK = block("estelita_bloco", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(6.0F, 8.0F).requiresCorrectToolForDrops().sound(SoundType.METAL)));
   public static final RegistryObject<Block> NULITA_BLOCK = block("nulita_bloco", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(30.0F, 1200.0F).requiresCorrectToolForDrops().sound(SoundType.NETHERITE_BLOCK)));

   // ---- a Margem ----
   public static final RegistryObject<Block> SHALE = block("folhelho", () -> new Block(rock(MapColor.SAND)));
   public static final RegistryObject<Block> SHALE_BRICKS = block("folhelho_tijolos", () -> new Block(rock(MapColor.SAND)));
   public static final RegistryObject<Block> SHALE_CARVED = block("folhelho_entalhado", () -> new Block(rock(MapColor.SAND)));
   public static final RegistryObject<Block> SHALE_STAIRS = block("folhelho_tijolos_escada", () -> new StairBlock(() -> SHALE_BRICKS.get().defaultBlockState(), rock(MapColor.SAND)));
   public static final RegistryObject<Block> SHALE_SLAB = block("folhelho_tijolos_laje", () -> new SlabBlock(rock(MapColor.SAND)));
   public static final RegistryObject<Block> SHALE_WALL = block("folhelho_tijolos_muro", () -> new WallBlock(rock(MapColor.SAND).forceSolidOn()));
   public static final RegistryObject<Block> INK_STONE = block("tinta_seca", () -> new Block(rock(MapColor.COLOR_BLACK)));
   public static final RegistryObject<Block> INK_BRICKS = block("tinta_seca_tijolos", () -> new Block(rock(MapColor.COLOR_BLACK)));
   public static final RegistryObject<Block> INK_STAIRS = block("tinta_seca_escada", () -> new StairBlock(() -> INK_BRICKS.get().defaultBlockState(), rock(MapColor.COLOR_BLACK)));
   public static final RegistryObject<Block> INK_SLAB = block("tinta_seca_laje", () -> new SlabBlock(rock(MapColor.COLOR_BLACK)));
   public static final RegistryObject<Block> DRAFT_GRASS = block("relva_rascunho", () -> new Block(turf(MapColor.QUARTZ, SoundType.GRASS)));
   public static final RegistryObject<Block> INK_GRASS = block("relva_tinta", () -> new Block(turf(MapColor.COLOR_PURPLE, SoundType.NYLIUM)));
   public static final RegistryObject<Block> BLANK_DUST = block("po_apagado", () -> new Block(turf(MapColor.SNOW, SoundType.SAND)));
   public static final RegistryObject<Block> LOG = block("tronco_tinta", () -> new MagicBlocks.Log(wood()));
   public static final RegistryObject<Block> PLANKS = block("tabuas_tinta", () -> new Block(wood()));
   public static final RegistryObject<Block> LEAVES = block("folhas_tinta", () -> new MagicBlocks.Leaves(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(0.2F).randomTicks().sound(SoundType.AZALEA_LEAVES).noOcclusion().isValidSpawn((s, g, p, e) -> false).isSuffocating((s, g, p) -> false).isViewBlocking((s, g, p) -> false).pushReaction(PushReaction.DESTROY)));
   public static final RegistryObject<Block> SAPLING = block("muda_tinta", () -> new MagicBlocks.Sapling(plant().randomTicks()));
   public static final RegistryObject<Block> SCRIBBLE = block("capim_rabisco", () -> new MagicBlocks.Weed(plant().replaceable()));
   public static final RegistryObject<Block> COMMA = block("flor_virgula", () -> new MagicBlocks.Weed(plant().lightLevel(s -> 9)));
   public static final RegistryObject<Block> FADING_STONE = BLOCKS.register("pedra_fugaz", () -> new MagicBlocks.Fading(230, BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F, 12.0F).noLootTable().sound(SoundType.DEEPSLATE)));
   public static final RegistryObject<Block> FADING_ICE = BLOCKS.register("gelo_fugaz", () -> new MagicBlocks.Fading(50, BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.3F).friction(0.985F).noLootTable().noOcclusion().sound(SoundType.GLASS).isValidSpawn((s, g, p, e) -> false)));
   public static final RegistryObject<Block> LAMP = block("lampada_runica", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.5F).sound(SoundType.GLASS).lightLevel(s -> 15)));
   public static final RegistryObject<Block> EMBER = block("brasa_viva", () -> new MagicBlocks.Ember(tough(MapColor.FIRE).lightLevel(s -> 15).randomTicks()));
   public static final RegistryObject<Block> PEDESTAL = block("pedestal", () -> new MagicBlocks.Pedestal(tough(MapColor.STONE).lightLevel(s -> s.getValue(MagicBlocks.Pedestal.LIT) ? 14 : 4)));
   public static final RegistryObject<Block> ANCHOR = block("ancora", () -> new MagicBlocks.Anchor(tough(MapColor.COLOR_BLACK).lightLevel(s -> 10)));

   // ---- criaturas ----
   public static final RegistryObject<EntityType<Critters.Blot>> BLOT = ENTITIES.register("borrao", () -> EntityType.Builder.<Critters.Blot>of(Critters.Blot::new, MobCategory.MONSTER).sized(0.9F, 1.1F).clientTrackingRange(8).build("borrao"));
   public static final RegistryObject<EntityType<Critters.Moth>> MOTH = ENTITIES.register("traca", () -> EntityType.Builder.<Critters.Moth>of(Critters.Moth::new, MobCategory.MONSTER).sized(0.8F, 0.6F).clientTrackingRange(8).build("traca"));
   public static final RegistryObject<EntityType<Critters.Scribe>> SCRIBE = ENTITIES.register("copista", () -> EntityType.Builder.<Critters.Scribe>of(Critters.Scribe::new, MobCategory.MONSTER).sized(0.7F, 2.1F).clientTrackingRange(9).build("copista"));
   public static final RegistryObject<EntityType<Critters.Crane>> CRANE = ENTITIES.register("dobradura", () -> EntityType.Builder.<Critters.Crane>of(Critters.Crane::new, MobCategory.CREATURE).sized(0.8F, 0.7F).clientTrackingRange(9).build("dobradura"));

   // ---- os selos ----
   public static final RegistryObject<Item> SLAG_CORE = item("escoria_viva", "Brasa que não apaga. Vem da Caldeira");
   public static final RegistryObject<Item> PEARL = item("nacar_negro", "Lasca de concha funda. Vem do Fundo");
   public static final RegistryObject<Item> PRISM = item("vidro_zenite", "Caco que guarda luz. Vem do Zênite");
   public static final RegistryObject<Item> VERDETE = item("verdete_lingote", "Metal que nunca seca. O melhor material para gravar que existe");
   public static final RegistryObject<Item> KEY_CALDEIRA = item("chave_caldeira", "Abre a porta do selo na fortaleza");
   public static final RegistryObject<Item> KEY_FUNDO = item("chave_fundo", "Abre a porta do selo no galeão");
   public static final RegistryObject<Item> KEY_ZENITE = item("chave_zenite", "Abre a porta do selo na nau voadora");
   public static final RegistryObject<Item> PART_CALDEIRA = item("fragmento_caldeira", "Um terço do selo do Rei", "Leve os três ao trono do castelo");
   public static final RegistryObject<Item> PART_FUNDO = item("fragmento_fundo", "Um terço do selo do Rei", "Leve os três ao trono do castelo");
   public static final RegistryObject<Item> PART_ZENITE = item("fragmento_zenite", "Um terço do selo do Rei", "Leve os três ao trono do castelo");
   public static final RegistryObject<Item> TONIC_MANA = show(ITEMS.register("tonico_mana", () -> new InkItems.Tonic(0, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), "Enche a mana e regenera por 8 segundos")));
   public static final RegistryObject<Item> TONIC_STONE = show(ITEMS.register("tonico_pedra", () -> new InkItems.Tonic(1, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), "Resistência e vida extra por 45 segundos")));
   public static final RegistryObject<Item> TONIC_FREE = show(ITEMS.register("tonico_eco", () -> new InkItems.Tonic(2, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), "Magias de graça por 15 segundos")));
   public static final RegistryObject<Item> TONIC_WIND = show(ITEMS.register("tonico_passo", () -> new InkItems.Tonic(3, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), "Corre, pula alto e cai devagar por 90 segundos")));
   public static final RegistryObject<Item> MAP = show(ITEMS.register("carta", () -> new InkItems.Chart(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))));
   public static final RegistryObject<Item> BELL = show(ITEMS.register("sino_retorno", () -> new InkItems.Bell(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
   public static final RegistryObject<Item> AMULET = show(ITEMS.register("selo", () -> new SealItem(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC))));
   public static final RegistryObject<Item> HAMMER = show(ITEMS.register("malho", () -> new Mythic(0, 15, 0.95, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), "Botão direito: arremessa. De novo: ele volta atravessando tudo", "Agachado: salta e afunda o chão", "Cada golpe esquenta. Com a brasa cheia, o salto abre um vulcão")));
   public static final RegistryObject<Item> HARPOON = show(ITEMS.register("fisga", () -> new Mythic(1, 11, 1.5, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), "Segure na parede: balança na corda. Solte com embalo", "Segure num inimigo: gira ele como mangual e arremessa", "Agachado: chama o Leviatã")));
   public static final RegistryObject<Item> BOW = show(ITEMS.register("arco", () -> new Mythic(2, 0, 4, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), "Segure e passe a mira: marca até sete inimigos", "Solte: um caco para cada um. Não gasta flecha", "Agachado, carga cheia: o céu de vidro se quebra")));
   public static final RegistryObject<Item> HOURGLASS = show(ITEMS.register("ampulheta", () -> new Mythic(3, 0, 4, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC), "Botão direito: marca este instante. De novo: volta para ele", "Todo dano que você causou nesse tempo acontece outra vez", "Agachado: meia-noite. O tempo para e os outros três ficam prontos")));
   public static final RegistryObject<Block> SEAL_DOOR = block("porta_selo", () -> new SealBlocks.Door(tough(MapColor.COLOR_LIGHT_GREEN).lightLevel(s -> 11)));
   public static final RegistryObject<Block> THRONE = block("altar_selo", () -> new SealBlocks.Throne(tough(MapColor.COLOR_GREEN).lightLevel(s -> 12)));
   public static final RegistryObject<Block> SLAG = block("escoria", () -> new Block(hard(MapColor.COLOR_BLACK, SoundType.BASALT, 0)));
   public static final RegistryObject<Block> SLAG_BRICKS = block("escoria_tijolos", () -> new Block(hard(MapColor.COLOR_BLACK, SoundType.NETHER_BRICKS, 0)));
   public static final RegistryObject<Block> SLAG_STAIRS = block("escoria_escada", () -> new StairBlock(() -> SLAG_BRICKS.get().defaultBlockState(), hard(MapColor.COLOR_BLACK, SoundType.NETHER_BRICKS, 0)));
   public static final RegistryObject<Block> SLAG_SLAB = block("escoria_laje", () -> new SlabBlock(hard(MapColor.COLOR_BLACK, SoundType.NETHER_BRICKS, 0)));
   public static final RegistryObject<Block> SLAG_VEIN = block("escoria_veio", () -> new DropExperienceBlock(hard(MapColor.FIRE, SoundType.BASALT, 11), UniformInt.of(3, 6)));
   public static final RegistryObject<Block> SILT = block("lodo_seco", () -> new Block(turf(MapColor.TERRACOTTA_CYAN, SoundType.PACKED_MUD)));
   public static final RegistryObject<Block> NACRE = block("nacar", () -> new Block(hard(MapColor.WARPED_WART_BLOCK, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> NACRE_BRICKS = block("nacar_tijolos", () -> new Block(hard(MapColor.WARPED_WART_BLOCK, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> NACRE_STAIRS = block("nacar_escada", () -> new StairBlock(() -> NACRE_BRICKS.get().defaultBlockState(), hard(MapColor.WARPED_WART_BLOCK, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> NACRE_SLAB = block("nacar_laje", () -> new SlabBlock(hard(MapColor.WARPED_WART_BLOCK, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> NACRE_VEIN = block("nacar_veio", () -> new DropExperienceBlock(hard(MapColor.WARPED_WART_BLOCK, SoundType.CALCITE, 7), UniformInt.of(3, 6)));
   public static final RegistryObject<Block> CORAL = block("coral_lume", () -> new MagicBlocks.Weed(plant().lightLevel(s -> 12)));
   public static final RegistryObject<Block> ALABASTER = block("alabastro", () -> new Block(hard(MapColor.QUARTZ, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> ALABASTER_BRICKS = block("alabastro_tijolos", () -> new Block(hard(MapColor.QUARTZ, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> ALABASTER_STAIRS = block("alabastro_escada", () -> new StairBlock(() -> ALABASTER_BRICKS.get().defaultBlockState(), hard(MapColor.QUARTZ, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> ALABASTER_SLAB = block("alabastro_laje", () -> new SlabBlock(hard(MapColor.QUARTZ, SoundType.CALCITE, 0)));
   public static final RegistryObject<Block> ALABASTER_VEIN = block("alabastro_veio", () -> new DropExperienceBlock(hard(MapColor.GOLD, SoundType.CALCITE, 9), UniformInt.of(3, 6)));
   public static final RegistryObject<Block> STAINED = block("vitral", () -> new net.minecraft.world.level.block.GlassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.6F).sound(SoundType.GLASS).noOcclusion().lightLevel(s -> 8).isValidSpawn((s, g, p, e) -> false).isRedstoneConductor((s, g, p) -> false).isSuffocating((s, g, p) -> false).isViewBlocking((s, g, p) -> false)));
   public static final RegistryObject<Block> VERDETE_BLOCK = block("verdete_bloco", () -> new Block(hard(MapColor.WARPED_NYLIUM, SoundType.COPPER, 6)));
   public static final RegistryObject<Block> VERDETE_BRICKS = block("verdete_tijolos", () -> new Block(hard(MapColor.WARPED_NYLIUM, SoundType.COPPER, 0)));

   public static final RegistryObject<EntityType<Titan>> MORVANE = titan("morvane", 3.2F, 6.0F), NACAR = titan("nacar", 2.6F, 2.4F), SERAFEL = titan("serafel", 1.8F, 4.4F), REI = titan("rei", 0.9F, 2.5F);
   public static final RegistryObject<EntityType<Wardens.Sentry>> SENTINELA = ENTITIES.register("sentinela", () -> EntityType.Builder.<Wardens.Sentry>of(Wardens.Sentry::new, MobCategory.MONSTER).sized(0.8F, 2.2F).clientTrackingRange(9).build("sentinela"));
   public static final RegistryObject<EntityType<Wardens.Spark>> FAGULHA = ENTITIES.register("fagulha", () -> EntityType.Builder.<Wardens.Spark>of(Wardens.Spark::new, MobCategory.MONSTER).sized(0.9F, 0.7F).fireImmune().clientTrackingRange(8).build("fagulha"));
   public static final RegistryObject<EntityType<Wardens.Lantern>> LANTERNA = ENTITIES.register("lanterna", () -> EntityType.Builder.<Wardens.Lantern>of(Wardens.Lantern::new, MobCategory.MONSTER).sized(0.9F, 1.4F).clientTrackingRange(9).build("lanterna"));
   public static final RegistryObject<EntityType<Wardens.Splinter>> ESTILHACO = ENTITIES.register("estilhaco", () -> EntityType.Builder.<Wardens.Splinter>of(Wardens.Splinter::new, MobCategory.MONSTER).sized(0.8F, 0.9F).clientTrackingRange(9).build("estilhaco"));

   // ---- equipamento ----
   public static final Map<Gear, List<RegistryObject<Item>>> KIT = new EnumMap<>(Gear.class);
   public static final Map<Rune, RegistryObject<Item>> RELICS = new EnumMap<>(Rune.class);

   static {
      for (Gear g : Gear.values()) {
         Supplier<Item.Properties> p = () -> g == Gear.NULITA ? new Item.Properties().fireResistant().rarity(Rarity.EPIC) : g == Gear.ESTELITA ? new Item.Properties().rarity(Rarity.UNCOMMON) : new Item.Properties();
         KIT.put(g, List.of(
            show(ITEMS.register(g.id + "_espada", () -> new SwordItem(g, 3, -2.4F, p.get()))),
            show(ITEMS.register(g.id + "_picareta", () -> new PickaxeItem(g, 1, -2.8F, p.get()))),
            show(ITEMS.register(g.id + "_machado", () -> new AxeItem(g, 5.0F, -3.0F, p.get()))),
            show(ITEMS.register(g.id + "_pa", () -> new ShovelItem(g, 1.5F, -3.0F, p.get()))),
            show(ITEMS.register(g.id + "_enxada", () -> new HoeItem(g, (int)-g.getAttackDamageBonus(), 0.0F, p.get()))),
            show(ITEMS.register(g.id + "_capacete", () -> new Gear.Armor(g, ArmorItem.Type.HELMET, p.get()))),
            show(ITEMS.register(g.id + "_peitoral", () -> new Gear.Armor(g, ArmorItem.Type.CHESTPLATE, p.get()))),
            show(ITEMS.register(g.id + "_calca", () -> new Gear.Armor(g, ArmorItem.Type.LEGGINGS, p.get()))),
            show(ITEMS.register(g.id + "_bota", () -> new Gear.Armor(g, ArmorItem.Type.BOOTS, p.get())))));
      }

      for (Rune r : Rune.ALL) {
         RELICS.put(r, show(ITEMS.register("reliquia_" + r.name().toLowerCase(java.util.Locale.ROOT), () -> new RelicItem(r, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC)))));
      }

      show(ITEMS.register("ovo_sentinela", () -> new ForgeSpawnEggItem(SENTINELA, 0x24443C, 0x1FD487, new Item.Properties())));
      show(ITEMS.register("ovo_fagulha", () -> new ForgeSpawnEggItem(FAGULHA, 0x1C1512, 0xFF7A1E, new Item.Properties())));
      show(ITEMS.register("ovo_lanterna", () -> new ForgeSpawnEggItem(LANTERNA, 0x123A40, 0x9CFFF0, new Item.Properties())));
      show(ITEMS.register("ovo_estilhaco", () -> new ForgeSpawnEggItem(ESTILHACO, 0xF2B8FF, 0xFFE9A0, new Item.Properties())));
      show(ITEMS.register("ovo_borrao", () -> new ForgeSpawnEggItem(BLOT, 0x17102A, 0x8A5CFF, new Item.Properties())));
      show(ITEMS.register("ovo_traca", () -> new ForgeSpawnEggItem(MOTH, 0xE8DFC8, 0x9A5CFF, new Item.Properties())));
      show(ITEMS.register("ovo_copista", () -> new ForgeSpawnEggItem(SCRIBE, 0x2A2140, 0xE8C27A, new Item.Properties())));
      show(ITEMS.register("ovo_dobradura", () -> new ForgeSpawnEggItem(CRANE, 0xF6F2E6, 0xE0405A, new Item.Properties())));
   }

   public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder().title(Component.literal("Glyph Magic")).icon(() -> OrbItem.of("SA")).displayItems((p, o) -> {
      o.accept(TOME.get());
      SHOWN.forEach(i -> o.accept(i.get()));
      for (int i = 0; i <= Guardian.LAST; i++) {
         o.accept(state(ALTAR_ITEM.get(), "runa", i));
      }

      for (int i = 1; i < 3; i++) {
         o.accept(state(SEAL_DOOR.get().asItem(), "selo", i));
      }

      for (int i = 0; i < 3; i++) {
         o.accept(state(THRONE.get().asItem(), "chefe", i));
      }

      for (int i = 1; i < 10; i++) {
         o.accept(state(PEDESTAL.get().asItem(), "runa", i));
      }
   }).build());
   public static final RegistryObject<CreativeModeTab> ORBS = TABS.register("esferas", () -> CreativeModeTab.builder().title(Component.literal("Glyph Magic: esferas")).icon(() -> OrbItem.of("FFF")).displayItems((p, o) -> com.avisnetwork.glyphmagic.core.Formula.all().forEach(f -> o.accept(OrbItem.of(f.id)))).build());

   private Things() {
   }

   private static ItemStack state(Item i, String key, int v) {
      ItemStack s = new ItemStack(i);
      s.getOrCreateTagElement("BlockStateTag").putString(key, String.valueOf(v));
      return s;
   }

   private static BlockBehaviour.Properties tough(MapColor c) {
      return BlockBehaviour.Properties.of().mapColor(c).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion();
   }

   private static BlockBehaviour.Properties ore(MapColor c, SoundType s, float hard, int light) {
      return BlockBehaviour.Properties.of().mapColor(c).strength(hard, 3.0F).requiresCorrectToolForDrops().sound(s).lightLevel(x -> light);
   }

   private static BlockBehaviour.Properties rock(MapColor c) {
      return BlockBehaviour.Properties.of().mapColor(c).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(c == MapColor.SAND ? SoundType.CALCITE : SoundType.DEEPSLATE);
   }

   private static BlockBehaviour.Properties hard(MapColor c, SoundType s, int light) {
      return BlockBehaviour.Properties.of().mapColor(c).strength(2.5F, 9.0F).requiresCorrectToolForDrops().sound(s).lightLevel(x -> light);
   }

   private static RegistryObject<EntityType<Titan>> titan(String id, float w, float h) {
      return ENTITIES.register(id, () -> EntityType.Builder.<Titan>of(Titan::new, MobCategory.MONSTER).sized(w, h).fireImmune().clientTrackingRange(12).updateInterval(1).build(id));
   }

   private static BlockBehaviour.Properties turf(MapColor c, SoundType s) {
      return BlockBehaviour.Properties.of().mapColor(c).strength(0.6F).sound(s);
   }

   private static BlockBehaviour.Properties wood() {
      return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 3.0F).sound(SoundType.CHERRY_WOOD).ignitedByLava();
   }

   private static BlockBehaviour.Properties plant() {
      return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
   }

   private static RegistryObject<Item> show(RegistryObject<Item> i) {
      SHOWN.add(i);
      return i;
   }

   private static RegistryObject<Item> item(String id, String... notes) {
      return show(ITEMS.register(id, () -> new InkItems.Noted(id.startsWith("nulita") ? new Item.Properties().fireResistant().rarity(Rarity.RARE) : new Item.Properties(), notes)));
   }

   private static <T extends Block> RegistryObject<Block> block(String id, Supplier<T> b) {
      RegistryObject<Block> r = BLOCKS.register(id, b);
      show(ITEMS.register(id, () -> new BlockItem(r.get(), id.startsWith("nulita") ? new Item.Properties().fireResistant() : new Item.Properties())));
      return r;
   }

   public static void register(IEventBus bus) {
      BLOCKS.register(bus);
      ITEMS.register(bus);
      ENTITIES.register(bus);
      MENUS.register(bus);
      SPOTS.register(bus);
      LOOT.register(bus);
      TABS.register(bus);
      bus.addListener((EntityAttributeCreationEvent e) -> {
         e.put(GUARDIAN.get(), Guardian.attributes().build());
         e.put(BLOT.get(), Critters.Blot.attributes().build());
         e.put(MOTH.get(), Critters.Moth.attributes().build());
         e.put(SCRIBE.get(), Critters.Scribe.attributes().build());
         e.put(CRANE.get(), Critters.Crane.attributes().build());
         for (RegistryObject<EntityType<Titan>> t : List.of(MORVANE, NACAR, SERAFEL, REI)) {
            e.put(t.get(), Titan.attributes().build());
         }

         e.put(SENTINELA.get(), Wardens.Sentry.attributes().build());
         e.put(FAGULHA.get(), Wardens.Spark.attributes().build());
         e.put(LANTERNA.get(), Wardens.Lantern.attributes().build());
         e.put(ESTILHACO.get(), Wardens.Splinter.attributes().build());
      });
      bus.addListener((SpawnPlacementRegisterEvent e) -> {
         e.register(SENTINELA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(FAGULHA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(LANTERNA.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(ESTILHACO.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(BLOT.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(MOTH.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(SCRIBE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkAnyLightMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
         e.register(CRANE.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING, (t, l, r, p, k) -> !l.getBlockState(p.below()).isAir(), SpawnPlacementRegisterEvent.Operation.REPLACE);
      });
   }
}
