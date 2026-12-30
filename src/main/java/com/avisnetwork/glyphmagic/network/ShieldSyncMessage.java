package com.avisnetwork.glyphmagic.network;

import net.minecraft.network.FriendlyByteBuf;

public final class ShieldSyncMessage {
   public static final String CHANNEL = "shield";
   public final int entityId;
   public final int ticks;

   public ShieldSyncMessage(int entityId, int ticks) {
      this.entityId = entityId;
      this.ticks = ticks;
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeVarInt(this.entityId);
      buf.writeVarInt(this.ticks);
   }

   public static ShieldSyncMessage decode(FriendlyByteBuf buf) {
      return new ShieldSyncMessage(buf.readVarInt(), buf.readVarInt());
   }
}
