package com.avisnetwork.glyphmagic.forge.client;

import com.avisnetwork.glyphmagic.client.DrawingController;
import com.avisnetwork.glyphmagic.client.FloatingHandRenderer;
import com.avisnetwork.glyphmagic.client.FxRenderer;
import com.avisnetwork.glyphmagic.client.MathCompat;
import com.avisnetwork.glyphmagic.client.ShieldBubbleRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.InputEvent.MouseScrollingEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.client.event.ScreenEvent.Opening;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "glyphmagic", value = Dist.CLIENT)
public final class ForgeClientEvents {
   private ForgeClientEvents() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         DrawingController.onClientTickEnd();
      }
   }

   @SubscribeEvent
   public static void onRenderTick(RenderTickEvent event) {
      if (event.phase == Phase.START) {
         DrawingController.onRenderFrameStart();
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_SKY) {
         DrawingController.onWorldProjection(MathCompat.m00(event.getProjectionMatrix()), MathCompat.m11(event.getProjectionMatrix()));
      } else if (event.getStage() == Stage.AFTER_PARTICLES) {
         ShieldBubbleRenderer.render(event.getPoseStack(), event.getCamera().getPosition(), event.getPartialTick());
         FxRenderer.render(event.getPoseStack(), event.getCamera().getPosition(), event.getPartialTick());
      }
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent event) {
      if (FloatingHandRenderer.hidesVanillaHands()) {
         event.setCanceled(true);
         if (event.getHand() == InteractionHand.MAIN_HAND) {
            FloatingHandRenderer.render(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
         }
      }
   }

   @SubscribeEvent(priority = EventPriority.HIGHEST)
   public static void onInteraction(InteractionKeyMappingTriggered event) {
      if (DrawingController.blocksInteraction()) {
         event.setSwingHand(false);
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onScroll(MouseScrollingEvent event) {
      if (DrawingController.blocksScroll()) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onScreenOpen(Opening event) {
      if (DrawingController.onScreenOpening(event.getNewScreen())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      DrawingController.onLogout();
   }
}
