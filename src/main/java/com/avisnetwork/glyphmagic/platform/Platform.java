package com.avisnetwork.glyphmagic.platform;

import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.network.FxMessage;
import com.avisnetwork.glyphmagic.network.ShieldSyncMessage;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToClient;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public interface Platform {
   void sendToServer(CastSpellMessage var1);

   void sendToTrackingAndSelf(ServerPlayer var1, ShieldSyncMessage var2);

   void sendToPlayer(ServerPlayer var1, ShieldSyncMessage var2);

   void sendToServer(ToServer var1);

   void sendToPlayer(ServerPlayer var1, ToClient var2);

   /** Efeito visual para todos por perto. */
   void sendNear(ServerLevel level, Vec3 pos, FxMessage message);

   boolean mayBreak(ServerLevel var1, BlockPos var2, BlockState var3, ServerPlayer var4);

   boolean lightningStrikeCancelled(Entity var1, LightningBolt var2);

   boolean applyBonemeal(ItemStack var1, ServerLevel var2, BlockPos var3, ServerPlayer var4);

   boolean tomeGiven(ServerPlayer var1);

   void setTomeGiven(ServerPlayer var1);

   default String modName(String modId) {
      return null;
   }

   static void install(Platform platform) {
      Platform.Holder.instance = platform;
   }

   static Platform get() {
      return Platform.Holder.instance;
   }

   final class Holder {
      static Platform instance;

      private Holder() {
      }
   }
}
