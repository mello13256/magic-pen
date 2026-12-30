package com.avisnetwork.glyphmagic.forge;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.registry.ModContent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod("glyphmagic")
public final class GlyphMagicForge {
   static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "glyphmagic");
   static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "glyphmagic");

   public GlyphMagicForge() {
      IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
      ModContent.SPELL_TOME = ITEMS.register("spell_tome", ModContent::newSpellTome);
      ModContent.LIGHT_ORB = ENTITIES.register("light_orb", ModContent::newLightOrb);
      ITEMS.register(modBus);
      ENTITIES.register(modBus);
      modBus.addListener(this::commonSetup);
      modBus.addListener(ForgeEvents::addToCreativeTabs);
      Platform.install(new ForgePlatform());
      ForgeConfig.register();
      GlyphConfig.install(new ForgeConfig());
      ModLoadingContext.get().registerConfig(Type.COMMON, ForgeConfig.COMMON_SPEC, "glyphmagic-common.toml");
      ModLoadingContext.get().registerConfig(Type.CLIENT, ForgeConfig.CLIENT_SPEC, "glyphmagic-client.toml");
   }

   private void commonSetup(FMLCommonSetupEvent event) {
      event.enqueueWork(ForgeNetwork::register);
   }
}
