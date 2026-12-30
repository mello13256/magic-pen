package com.avisnetwork.glyphmagic.forge;

import com.avisnetwork.glyphmagic.CommonEvents;
import com.avisnetwork.glyphmagic.magic.Debris;
import com.avisnetwork.glyphmagic.registry.ModContent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "glyphmagic")
public final class ForgeEvents {
   private ForgeEvents() {
   }

   static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
      if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
         event.accept((ItemLike)ModContent.SPELL_TOME.get());
      }
   }

   @SubscribeEvent
   public static void onLivingTick(LivingTickEvent event) {
      if (CommonEvents.onLivingTick(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END && event.player instanceof ServerPlayer) {
         CommonEvents.onPlayerTickEnd((ServerPlayer)event.player);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         CommonEvents.onServerTickEnd();
      }
   }

   @SubscribeEvent
   public static void onServerStopping(ServerStoppingEvent event) {
      CommonEvents.onServerStopping();
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      CommonEvents.onServerStopped();
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer) {
         CommonEvents.onLogin((ServerPlayer)event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer) {
         CommonEvents.onLogout((ServerPlayer)event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onAttack(LivingAttackEvent event) {
      if (CommonEvents.onLivingAttacked(event.getEntity(), event.getSource(), event.getAmount())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingDamageEvent event) {
      CommonEvents.onLivingDamaged(event.getEntity(), event.getSource(), event.getAmount());
   }

   /** Enfeites de magia que ficaram salvos por acidente nao voltam com o mundo. */
   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent event) {
      if (event.loadedFromDisk() && event.getEntity().getTags().contains(Debris.TAG)) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onDeath(LivingDeathEvent event) {
      CommonEvents.onLivingDeath(event.getEntity());
   }

   @SubscribeEvent
   public static void onChangeDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer) {
         CommonEvents.onChangedDimension((ServerPlayer)event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onStartTracking(StartTracking event) {
      if (event.getEntity() instanceof ServerPlayer) {
         CommonEvents.onStartTracking(event.getTarget(), (ServerPlayer)event.getEntity());
      }
   }

   @SubscribeEvent
   public static void onDrops(LivingDropsEvent event) {
      if (CommonEvents.cancelDrops(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onXp(LivingExperienceDropEvent event) {
      if (CommonEvents.cancelXp(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onBreed(BabyEntitySpawnEvent event) {
      if (CommonEvents.cancelBreed(event.getParentA(), event.getParentB())) {
         event.setCanceled(true);
      }
   }
}
