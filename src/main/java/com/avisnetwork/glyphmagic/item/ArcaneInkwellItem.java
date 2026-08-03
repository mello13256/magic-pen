package com.avisnetwork.glyphmagic.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Tinteiro Arcano: item usado para "conjurar" - abre a DrawingScreen no client.
 * Não faz nada no servidor; toda a mágica de reconhecimento acontece no client,
 * e o resultado (glifo reconhecido) é o que viaja pro servidor via packet.
 */
public class ArcaneInkwellItem extends Item {

    public ArcaneInkwellItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientOpener::open);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Classe separada para isolar a referência client-only (Screen) do código comum. */
    private static class ClientOpener {
        static void open() {
            net.minecraft.client.Minecraft.getInstance().setScreen(
                    new com.avisnetwork.glyphmagic.client.DrawingScreen());
        }
    }
}
