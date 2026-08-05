package com.avisnetwork.glyphmagic.entity;

import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rastreia entidades presas pelo Laço. Uma entidade "amarrada" não se move
 * (zerado a cada tick por ModEventHandlers) e não pode usar itens enquanto
 * o efeito estiver ativo.
 *
 * SIMPLIFICAÇÃO: "impossibilita segurar item na mão" é implementado como
 * "não pode usar/ativar item enquanto amarrado" (cancela o evento de uso) -
 * não removemos o item da mão do jogador, só bloqueamos a ação de usá-lo.
 */
public final class BoundEntities {

    private static final Map<UUID, Long> BOUND_UNTIL_TICK = new HashMap<>();

    public static void bind(LivingEntity entity, int durationTicks) {
        long until = entity.level().getGameTime() + durationTicks;
        BOUND_UNTIL_TICK.put(entity.getUUID(), until);
    }

    public static boolean isBound(LivingEntity entity) {
        Long until = BOUND_UNTIL_TICK.get(entity.getUUID());
        if (until == null) return false;
        if (entity.level().getGameTime() >= until) {
            BOUND_UNTIL_TICK.remove(entity.getUUID());
            return false;
        }
        return true;
    }

    private BoundEntities() {}
}
