package com.avisnetwork.glyphmagic;

import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.Things;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(GlyphMagic.MODID)
public final class GlyphMagic {
   public static final String MODID = "glyphmagic";
   public static final Logger LOGGER = LogUtils.getLogger();

   public GlyphMagic() {
      IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
      Things.register(bus);
      com.avisnetwork.glyphmagic.world.Giant.register(bus);
      ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC, "glyphmagic.toml");
      bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(Net::register));
   }

   public static ResourceLocation id(String path) {
      return new ResourceLocation(MODID, path);
   }
}
