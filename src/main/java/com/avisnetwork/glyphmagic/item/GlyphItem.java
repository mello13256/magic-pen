package com.avisnetwork.glyphmagic.item;

import com.avisnetwork.glyphmagic.entity.GlyphProjectileEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.item.ItemExpireEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Item que representa um glifo já desenhado e reconhecido: um "ponto vermelho brilhante".
 * - Guarda o ID do glifo na NBT ("GlyphId") e o fator de velocidade do traço ("SpeedFactor").
 * - Ao usar (botão direito), lança um GlyphProjectileEntity que carrega esses dados.
 * - Se dropado (sem ser usado), o item entity é destruído no próximo tick (ver GlyphItemDropListener).
 */
public class GlyphItem extends Item {

    public GlyphItem(Properties properties) {
        super(properties);
    }

    public static void setGlyphData(ItemStack stack, String glyphId, float speedFactor) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString("GlyphId", glyphId);
        tag.putFloat("SpeedFactor", speedFactor);
    }

    @Nullable
    public static String getGlyphId(ItemStack stack) {
        if (!stack.hasTag()) return null;
        return stack.getTag().getString("GlyphId");
    }

    public static float getSpeedFactor(ItemStack stack) {
        if (!stack.hasTag()) return 1.0f;
        return stack.getTag().getFloat("SpeedFactor");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        String glyphId = getGlyphId(stack);

        if (glyphId == null) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide) {
            GlyphProjectileEntity projectile = new GlyphProjectileEntity(level, player, glyphId, getSpeedFactor(stack));
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 0.6f, 0f);
            level.addFreshEntity(projectile);
            stack.shrink(1);
        }

        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String glyphId = getGlyphId(stack);
        if (glyphId != null) {
            tooltip.add(Component.translatable("tooltip.glyphmagic.glyph." + glyphId));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }

    /** Listener registrado no ModEventBus (ver GlyphMagicMod) que remove o item se ficar dropado no chão. */
    public static class DropListener {
        @SubscribeEvent
        public static void onItemExpireCheck(ItemExpireEvent event) {
            // ItemExpireEvent já cobre o timer padrão; a remoção imediata ao dropar é feita
            // via PlayerDropItemEvent em ModEventHandlers para não interferir no timer normal de outros itens.
        }
    }
}
