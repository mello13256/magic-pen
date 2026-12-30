package com.avisnetwork.glyphmagic.network;

import net.minecraft.network.FriendlyByteBuf;

public final class CustomSpellPacket {
   public static final String CHANNEL_TO_SERVER = "custom_c2s";
   public static final String CHANNEL_TO_CLIENT = "custom_s2c";
   static final int MAX = 30000;
   static final int MAX_TO_CLIENT = 200000;

   private CustomSpellPacket() {
   }

   static void write(FriendlyByteBuf buf, byte[] data) {
      buf.writeVarInt(data.length);
      buf.writeBytes(data);
   }

   static byte[] read(FriendlyByteBuf buf, int max) {
      int n = buf.readVarInt();
      if (n >= 0 && n <= max && n <= buf.readableBytes()) {
         byte[] data = new byte[n];
         buf.readBytes(data);
         return data;
      } else {
         throw new IllegalArgumentException("bad custom spell payload size " + n);
      }
   }

   public static final class ToClient {
      public final byte[] data;

      public ToClient(byte[] data) {
         this.data = data;
      }

      public void encode(FriendlyByteBuf buf) {
         CustomSpellPacket.write(buf, this.data);
      }

      public static CustomSpellPacket.ToClient decode(FriendlyByteBuf buf) {
         return new CustomSpellPacket.ToClient(CustomSpellPacket.read(buf, 200000));
      }
   }

   public static final class ToServer {
      public final byte[] data;

      public ToServer(byte[] data) {
         this.data = data;
      }

      public void encode(FriendlyByteBuf buf) {
         CustomSpellPacket.write(buf, this.data);
      }

      public static CustomSpellPacket.ToServer decode(FriendlyByteBuf buf) {
         return new CustomSpellPacket.ToServer(CustomSpellPacket.read(buf, 30000));
      }
   }
}
