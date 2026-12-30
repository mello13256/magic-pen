package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.GlyphMagic;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Itens e entidades do mod. */
public final class Things {
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GlyphMagic.MODID);
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GlyphMagic.MODID);
   private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GlyphMagic.MODID);
   public static final RegistryObject<Item> TOME = ITEMS.register("spell_tome", () -> new TomeItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
   public static final RegistryObject<Item> ORB = ITEMS.register("magic_orb", () -> new OrbItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
   public static final RegistryObject<EntityType<PortalEntity>> PORTAL = ENTITIES.register("portal", () -> EntityType.Builder.<PortalEntity>of(PortalEntity::new, MobCategory.MISC).sized(2.4F, 3.4F).fireImmune().clientTrackingRange(8).updateInterval(20).build("portal"));
   public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder().title(Component.literal("Glyph Magic")).icon(() -> OrbItem.of("SA")).displayItems((p, o) -> {
      o.accept(TOME.get());
      com.avisnetwork.glyphmagic.core.Formula.all().forEach(f -> o.accept(OrbItem.of(f.id)));
   }).build());

   private Things() {
   }

   public static void register(IEventBus bus) {
      ITEMS.register(bus);
      ENTITIES.register(bus);
      TABS.register(bus);
   }
}
