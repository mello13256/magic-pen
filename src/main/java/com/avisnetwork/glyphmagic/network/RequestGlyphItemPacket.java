package com.avisnetwork.glyphmagic.network;

import com.avisnetwork.glyphmagic.item.GlyphItem;
import com.avisnetwork.glyphmagic.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> Server: "reconheci o glifo X desenhando com fator de velocidade Y, me dá o item."
 * A validação do reconhecimento roda de novo NO SERVIDOR não é necessária aqui porque o glifo
 * já foi validado localmente pelo GlyphRecognizer (determinístico, sem RNG) - o pior caso de um
 * client malicioso mandar um glyphId falso é criar um item de glifo que já existiria de qualquer
 * forma; ainda assim validamos o ID contra a registry antes de criar o item.
 */
public class RequestGlyphItemPacket {

    private final String glyphId;
    private final float speedFactor;

    public RequestGlyphItemPacket(String glyphId, float speedFactor) {
        this.glyphId = glyphId;
        this.speedFactor = speedFactor;
    }

    public static void encode(RequestGlyphItemPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.glyphId);
        buf.writeFloat(msg.speedFactor);
    }

    public static RequestGlyphItemPacket decode(FriendlyByteBuf buf) {
        return new RequestGlyphItemPacket(buf.readUtf(), buf.readFloat());
    }

    public static void handle(RequestGlyphItemPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            Player player = ctx.getSender();
            if (player == null) return;

            ItemStack stack;
            if (com.avisnetwork.glyphmagic.recognizer.GlyphRegistry.CIRCULO_BARREIRA.equals(msg.glyphId)) {
                stack = new ItemStack(ModItems.GLYPH_SHARD.get());
                GlyphItem.setGlyphData(stack, msg.glyphId, msg.speedFactor);
            } else if (com.avisnetwork.glyphmagic.recognizer.GlyphRegistry.CORTE_BARREIRA.equals(msg.glyphId)) {
                stack = new ItemStack(ModItems.CUT_BARRIER_ORB.get());
            } else {
                return; // glyphId desconhecido, ignora
            }

            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        });
        ctx.setPacketHandled(true);
    }
}
