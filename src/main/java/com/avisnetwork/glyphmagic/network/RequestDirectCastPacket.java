package com.avisnetwork.glyphmagic.network;

import com.avisnetwork.glyphmagic.entity.SpellEffects;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> Server: "conjurei o feitiço X direto, sem passar pelo item Ponto Vermelho."
 * Usado pelos glifos de linha (Laço e Corte) - conforme desenhados, eles já disparam
 * o efeito, ao contrário do Círculo (que vira item pra ser lançado depois).
 */
public class RequestDirectCastPacket {

    private final String spellId;
    private final float angleDegrees;
    private final float speedFactor;

    public RequestDirectCastPacket(String spellId, float angleDegrees, float speedFactor) {
        this.spellId = spellId;
        this.angleDegrees = angleDegrees;
        this.speedFactor = speedFactor;
    }

    public static void encode(RequestDirectCastPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.spellId);
        buf.writeFloat(msg.angleDegrees);
        buf.writeFloat(msg.speedFactor);
    }

    public static RequestDirectCastPacket decode(FriendlyByteBuf buf) {
        return new RequestDirectCastPacket(buf.readUtf(), buf.readFloat(), buf.readFloat());
    }

    public static void handle(RequestDirectCastPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;

            switch (msg.spellId) {
                case "laco" -> SpellEffects.castLaco(player, msg.speedFactor);
                case "corte" -> SpellEffects.castCorte(player, msg.angleDegrees);
                default -> {}
            }
        });
        ctx.setPacketHandled(true);
    }
}
