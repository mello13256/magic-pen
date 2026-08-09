package com.avisnetwork.glyphmagic.item;

import com.avisnetwork.glyphmagic.entity.CutBarrierOrbEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Item combo (Círculo esquerdo + Linha horizontal direita). Ao usar, lança um
 * projétil na velocidade de uma bola de neve - o efeito de verdade acontece
 * quando ele acerta algo (ver CutBarrierOrbEntity + SpellEffects).
 */
public class CutBarrierOrbItem extends Item {

    public CutBarrierOrbItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide) {
            CutBarrierOrbEntity orb = new CutBarrierOrbEntity(level, player);
            orb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 1.5f, 1.0f);
            level.addFreshEntity(orb);
            stack.shrink(1);
        }

        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
