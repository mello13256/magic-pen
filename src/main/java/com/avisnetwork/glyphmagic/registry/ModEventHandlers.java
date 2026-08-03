package com.avisnetwork.glyphmagic.registry;

import com.avisnetwork.glyphmagic.item.GlyphItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Regras de mundo do mod. Registrado no bus de eventos de FORGE (não no ModEventBus).
 */
@Mod.EventBusSubscriber(modid = "glyphmagic")
public final class ModEventHandlers {

    /**
     * O item Glyph Shard ("ponto vermelho") não pode existir largado no chão -
     * ele representa um glifo já "carregado" e só faz sentido no inventário do
     * jogador que o desenhou. Se for dropado, desaparece imediatamente.
     */
    @SubscribeEvent
    public static void onItemToss(PlayerEvent.ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (stack.getItem() instanceof GlyphItem) {
            event.getEntity().discard();
        }
    }

    private ModEventHandlers() {}
}
