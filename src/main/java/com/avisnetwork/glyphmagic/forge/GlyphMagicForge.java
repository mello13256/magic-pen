package com.avisnetwork.glyphmagic.forge;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.registry.ModContent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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
   static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "glyphmagic");
   static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "glyphmagic");
   static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "glyphmagic");
   static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, "glyphmagic");

   public GlyphMagicForge() {
      IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
      ModContent.CONJURED_STONE = BLOCKS.register("conjured_stone", ModContent::newConjuredStone);
      ModContent.SPELL_TOME = ITEMS.register("spell_tome", ModContent::newSpellTome);
      ModContent.SPELL_FIREBALL = ENTITIES.register("spell_fireball", ModContent::newSpellFireball);
      ModContent.METEOR = ENTITIES.register("meteor", ModContent::newMeteor);
      ModContent.LIGHT_ORB = ENTITIES.register("light_orb", ModContent::newLightOrb);
      ModContent.HOVERING = EFFECTS.register("hovering", ModContent::newHoverEffect);
      BLOCKS.register(modBus);
      ITEMS.register(modBus);
      ENTITIES.register(modBus);
      EFFECTS.register(modBus);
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
