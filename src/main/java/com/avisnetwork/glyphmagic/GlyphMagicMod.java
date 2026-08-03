package com.avisnetwork.glyphmagic;

import com.avisnetwork.glyphmagic.network.GlyphNetwork;
import com.avisnetwork.glyphmagic.registry.ModEntities;
import com.avisnetwork.glyphmagic.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("glyphmagic")
public class GlyphMagicMod {

    public GlyphMagicMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(GlyphNetwork::register);
    }
}
