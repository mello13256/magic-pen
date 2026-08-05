package com.avisnetwork.glyphmagic.registry;

import com.avisnetwork.glyphmagic.entity.BoundEntities;
import com.avisnetwork.glyphmagic.item.GlyphItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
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
    public static void onItemToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (stack.getItem() instanceof GlyphItem) {
            event.getEntity().discard();
        }
    }

    /** Entidade "amarrada" pelo Laço não se move - zera o movimento a cada tick. */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (BoundEntities.isBound(entity)) {
            entity.setDeltaMovement(0, entity.getDeltaMovement().y < 0 ? 0 : entity.getDeltaMovement().y, 0);
            entity.hasImpulse = false;
        }
    }

    /** Entidade amarrada não consegue usar/ativar item (arco, comida, poção, etc). */
    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        if (BoundEntities.isBound(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private ModEventHandlers() {}
}
