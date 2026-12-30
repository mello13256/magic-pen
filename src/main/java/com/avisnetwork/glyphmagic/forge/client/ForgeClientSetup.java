package com.avisnetwork.glyphmagic.forge.client;

import com.avisnetwork.glyphmagic.client.ClientCompat;
import com.avisnetwork.glyphmagic.client.ClientSetup;
import com.avisnetwork.glyphmagic.client.GlyphKeys;
import com.avisnetwork.glyphmagic.client.GlyphOverlays;
import com.avisnetwork.glyphmagic.client.GuiCtx;
import com.avisnetwork.glyphmagic.client.LightOrbRenderer;
import com.avisnetwork.glyphmagic.registry.ModContent;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "glyphmagic", bus = Bus.MOD, value = Dist.CLIENT)
public final class ForgeClientSetup {
   static final IKeyConflictContext DRAWING_CONTEXT = new IKeyConflictContext() {
      public boolean isActive() {
         return ClientCompat.screen(Minecraft.getInstance()) == null;
      }

      public boolean conflicts(IKeyConflictContext other) {
         return false;
      }
   };

   private ForgeClientSetup() {
   }

   @SubscribeEvent
   public static void onClientSetup(FMLClientSetupEvent event) {
      ClientSetup.init();
   }

   @SubscribeEvent
   public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
      event.register(GlyphKeys.DETACH);
      event.register(GlyphKeys.DRAW);
      event.register(GlyphKeys.CAST);
      event.register(GlyphKeys.SPELLBOOK);
   }

   @SubscribeEvent
   public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
      event.registerBelowAll("glyph_trail", (gui, g, partialTick, width, height) -> GlyphOverlays.renderTrail(new GuiCtx(g), width, height));
      event.registerAboveAll("glyph_hud", (gui, g, partialTick, width, height) -> GlyphOverlays.renderHud(new GuiCtx(g), width, height));
   }

   @SubscribeEvent
   public static void onRegisterRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModContent.SPELL_FIREBALL.get(), ctx -> new ThrownItemRenderer(ctx, 2.0F, true));
      event.registerEntityRenderer((EntityType)ModContent.METEOR.get(), ctx -> new ThrownItemRenderer(ctx, 2.5F, true));
      event.registerEntityRenderer((EntityType)ModContent.LIGHT_ORB.get(), LightOrbRenderer::new);
   }

   static {
      GlyphKeys.DETACH = new KeyMapping("key.glyphmagic.detach", KeyConflictContext.IN_GAME, Type.KEYSYM, 86, "key.categories.glyphmagic");
      GlyphKeys.DRAW = new KeyMapping("key.glyphmagic.draw", DRAWING_CONTEXT, Type.MOUSE, 0, "key.categories.glyphmagic");
      GlyphKeys.CAST = new KeyMapping("key.glyphmagic.cast", DRAWING_CONTEXT, Type.MOUSE, 1, "key.categories.glyphmagic");
      GlyphKeys.SPELLBOOK = new KeyMapping("key.glyphmagic.spellbook", KeyConflictContext.IN_GAME, Type.KEYSYM, 75, "key.categories.glyphmagic");
   }
}
