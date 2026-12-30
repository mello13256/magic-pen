package com.avisnetwork.glyphmagic.forge;

import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.network.FxMessage;
import com.avisnetwork.glyphmagic.network.ShieldSyncMessage;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToClient;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import com.avisnetwork.glyphmagic.platform.Platform;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.fml.ModList;

final class ForgePlatform implements Platform {
   private static final String TOME_FLAG = "glyphcast_tome_given";
   private static final String PERSISTED = "PlayerPersisted";

   @Override
   public void sendToServer(CastSpellMessage message) {
      ForgeNetwork.toServer(message);
   }

   @Override
   public void sendToTrackingAndSelf(ServerPlayer target, ShieldSyncMessage message) {
      ForgeNetwork.toTrackingAndSelf(target, message);
   }

   @Override
   public void sendToPlayer(ServerPlayer player, ShieldSyncMessage message) {
      ForgeNetwork.toPlayer(player, message);
   }

   @Override
   public void sendToServer(ToServer message) {
      ForgeNetwork.toServer(message);
   }

   @Override
   public void sendToPlayer(ServerPlayer player, ToClient message) {
      ForgeNetwork.toPlayer(player, message);
   }

   @Override
   public void sendNear(ServerLevel level, Vec3 pos, FxMessage message) {
      ForgeNetwork.near(level, pos, message);
   }

   @Override
   public boolean mayBreak(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player) {
      return !MinecraftForge.EVENT_BUS.post(new BreakEvent(level, pos, state, player));
   }

   @Override
   public boolean lightningStrikeCancelled(Entity entity, LightningBolt bolt) {
      return ForgeEventFactory.onEntityStruckByLightning(entity, bolt);
   }

   @Override
   public boolean applyBonemeal(ItemStack stack, ServerLevel level, BlockPos pos, ServerPlayer player) {
      return BoneMealItem.applyBonemeal(stack, level, pos, player);
   }

   @Override
   public boolean tomeGiven(ServerPlayer player) {
      return player.getPersistentData().getCompound("PlayerPersisted").getBoolean("glyphcast_tome_given");
   }

   @Override
   public void setTomeGiven(ServerPlayer player) {
      CompoundTag root = player.getPersistentData();
      CompoundTag persisted = root.getCompound("PlayerPersisted");
      persisted.putBoolean("glyphcast_tome_given", true);
      root.put("PlayerPersisted", persisted);
   }

   @Override
   public String modName(String modId) {
      try {
         return (String)ModList.get().getModContainerById(modId).map(c -> c.getModInfo().getDisplayName()).orElse(null);
      } catch (RuntimeException e) {
         return null;
      }
   }
}
