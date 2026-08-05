package com.avisnetwork.glyphmagic.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class GlyphNetwork {

    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation("glyphmagic", "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int id = 0;

    public static void register() {
        CHANNEL.registerMessage(id++, RequestGlyphItemPacket.class,
                RequestGlyphItemPacket::encode, RequestGlyphItemPacket::decode, RequestGlyphItemPacket::handle);
        CHANNEL.registerMessage(id++, RequestDirectCastPacket.class,
                RequestDirectCastPacket::encode, RequestDirectCastPacket::decode, RequestDirectCastPacket::handle);
    }

    private GlyphNetwork() {}
}
