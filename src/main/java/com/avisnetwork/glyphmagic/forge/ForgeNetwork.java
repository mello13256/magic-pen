package com.avisnetwork.glyphmagic.forge;

import com.avisnetwork.glyphmagic.ClientBridge;
import com.avisnetwork.glyphmagic.CommonEvents;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.network.ShieldSyncMessage;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToClient;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

final class ForgeNetwork {
   private static final String PROTOCOL = "4";
   static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(GlyphMagic.id("main"), () -> "4", "4"::equals, "4"::equals);
   private static boolean registered;

   private ForgeNetwork() {
   }

   static void register() {
      if (!registered) {
         registered = true;
         int id = 0;
         CHANNEL.messageBuilder(CastSpellMessage.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(CastSpellMessage::encode)
            .decoder(CastSpellMessage::decode)
            .consumerMainThread(ForgeNetwork::handleCast)
            .add();
         CHANNEL.messageBuilder(ShieldSyncMessage.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ShieldSyncMessage::encode)
            .decoder(ShieldSyncMessage::decode)
            .consumerMainThread(ForgeNetwork::handleShield)
            .add();
         CHANNEL.messageBuilder(ToServer.class, id++, NetworkDirection.PLAY_TO_SERVER)
            .encoder(ToServer::encode)
            .decoder(ToServer::decode)
            .consumerMainThread(ForgeNetwork::handleCustomToServer)
            .add();
         CHANNEL.messageBuilder(ToClient.class, id++, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(ToClient::encode)
            .decoder(ToClient::decode)
            .consumerMainThread(ForgeNetwork::handleCustomToClient)
            .add();
      }
   }

   private static void handleCast(CastSpellMessage m, Supplier<Context> ctx) {
      CommonEvents.onCast(((Context)ctx.get()).getSender(), m);
      ((Context)ctx.get()).setPacketHandled(true);
   }

   private static void handleShield(ShieldSyncMessage m, Supplier<Context> ctx) {
      ClientBridge.shieldSync.accept(m);
      ((Context)ctx.get()).setPacketHandled(true);
   }

   static void toServer(CastSpellMessage m) {
      CHANNEL.sendToServer(m);
   }

   static void toTrackingAndSelf(ServerPlayer target, ShieldSyncMessage m) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> target), m);
   }

   static void toPlayer(ServerPlayer player, ShieldSyncMessage m) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), m);
   }

   private static void handleCustomToServer(ToServer m, Supplier<Context> ctx) {
      CommonEvents.onCustomSpellData(((Context)ctx.get()).getSender(), m);
      ((Context)ctx.get()).setPacketHandled(true);
   }

   private static void handleCustomToClient(ToClient m, Supplier<Context> ctx) {
      ClientBridge.customSpellData.accept(m.data);
      ((Context)ctx.get()).setPacketHandled(true);
   }

   static void toServer(ToServer m) {
      CHANNEL.sendToServer(m);
   }

   static void toPlayer(ServerPlayer player, ToClient m) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), m);
   }
}
