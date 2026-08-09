package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.registry.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Registra os EntityRenderer de cada entidade custom do mod. Sem isso, o jogo
 * crasha com NullPointerException ("entityrenderer" null) assim que qualquer
 * instância dessas entidades precisa ser desenhada.
 */
@Mod.EventBusSubscriber(modid = "glyphmagic", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientRenderers {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Usa o renderer padrão de "item jogado" (mesma classe usada por snowball/ovo)
        event.registerEntityRenderer(ModEntities.GLYPH_PROJECTILE.get(), ThrownItemRenderer::new);
        // Manifestação e Barreira não têm modelo visual próprio (efeito é via partículas) -
        // NoopRenderer satisfaz o requisito do motor sem desenhar nada.
        event.registerEntityRenderer(ModEntities.GLYPH_MANIFESTATION.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.BARRIER.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.LASSO_PROJECTILE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.CUT_BARRIER_ORB.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.CUT_DOMAIN.get(), NoopRenderer::new);
    }
}
