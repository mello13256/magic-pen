package com.avisnetwork.glyphmagic.net;

import com.avisnetwork.glyphmagic.GlyphMagic;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
   private static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(GlyphMagic.id("main"), () -> "7", "7"::equals, "7"::equals);
   /** Preenchidos so no cliente. */
   public static Consumer<FxMsg> onFx = m -> {};
   public static Consumer<FxMsg.Move> onMove = m -> {};
   public static BiConsumer<String, CompoundTag> onClient = (t, d) -> {};
   public static TriConsumer onServer = (p, t, d) -> {};

   public interface TriConsumer {
      void accept(ServerPlayer p, String type, CompoundTag data);
   }

   /** Mensagem solta: um nome e uns dados. */
   public record Tag(String type, CompoundTag data) {
      void encode(FriendlyByteBuf b) {
         b.writeUtf(this.type);
         b.writeNbt(this.data);
      }

      static Tag decode(FriendlyByteBuf b) {
         String t = b.readUtf(64);
         CompoundTag d = b.readNbt();
         return new Tag(t, d == null ? new CompoundTag() : d);
      }
   }

   private Net() {
   }

   public static void register() {
      CH.messageBuilder(FxMsg.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder(FxMsg::encode).decoder(FxMsg::decode).consumerMainThread((m, c) -> onFx.accept(m)).add();
      CH.messageBuilder(FxMsg.Move.class, 1, NetworkDirection.PLAY_TO_CLIENT).encoder(FxMsg.Move::encode).decoder(FxMsg.Move::decode).consumerMainThread((m, c) -> onMove.accept(m)).add();
      CH.messageBuilder(Tag.class, 2).encoder(Tag::encode).decoder(Tag::decode).consumerMainThread((m, c) -> {
         if (c.get().getDirection().getReceptionSide().isServer()) {
            ServerPlayer p = c.get().getSender();
            if (p != null) {
               onServer.accept(p, m.type, m.data);
            }
         } else {
            onClient.accept(m.type, m.data);
         }
      }).add();
   }

   public static void near(ServerLevel level, Vec3 at, Object m) {
      CH.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(at.x, at.y, at.z, 160.0, level.dimension())), m);
   }

   public static void near(ServerLevel level, Vec3 at, String type, CompoundTag data) {
      near(level, at, new Tag(type, data));
   }

   public static void toPlayer(ServerPlayer p, String type, CompoundTag data) {
      if (!(p instanceof net.minecraftforge.common.util.FakePlayer)) {
         CH.send(PacketDistributor.PLAYER.with(() -> p), new Tag(type, data));
      }
   }

   public static void toServer(String type, CompoundTag data) {
      CH.sendToServer(new Tag(type, data));
   }
}
