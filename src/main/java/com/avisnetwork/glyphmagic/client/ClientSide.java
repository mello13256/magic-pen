package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.Things;
import com.avisnetwork.glyphmagic.world.TomeItem;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientSide {
   private static final String CAT = "key.categories.glyphmagic";
   // Nomes novos de proposito: "key.glyphmagic.draw" era o botao esquerdo ate a 3.0, e o jogo guarda a tecla
   // escolhida pelo nome. Reaproveitar o nome colocava desenhar e conjurar no mesmo botao.
   public static final KeyMapping DRAW = new KeyMapping("key.glyphmagic.desenhar", GLFW.GLFW_KEY_V, CAT);
   public static final KeyMapping TOME = new KeyMapping("key.glyphmagic.tomo", GLFW.GLFW_KEY_K, CAT);
   public static final KeyMapping UNDO = new KeyMapping("key.glyphmagic.desfazer", GLFW.GLFW_KEY_G, CAT);
   public static final KeyMapping WIPE = new KeyMapping("key.glyphmagic.limpar", GLFW.GLFW_KEY_Z, CAT);
   private static int undo;
   private static boolean undone;

   private ClientSide() {
   }

   public static String name(KeyMapping k) {
      return k.getTranslatedKeyMessage().getString().toUpperCase();
   }

   @Mod.EventBusSubscriber(modid = GlyphMagic.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
   public static final class Setup {
      @SubscribeEvent
      public static void client(FMLClientSetupEvent e) {
         Net.onFx = Fxs::add;
         Net.onMove = Fxs::move;
         Net.onClient = ClientSide::message;
         com.avisnetwork.glyphmagic.world.AltarBlock.sparkle = Fxs::altar;
         com.avisnetwork.glyphmagic.world.MagicBlocks.sparkle = Fxs::sparkle;
         e.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(Things.ENGRAVE.get(), EngraveScreen::new));
         com.avisnetwork.glyphmagic.world.Pages.known = Mine::has;
         TomeItem.open = () -> Minecraft.getInstance().setScreen(new TomeScreen());
      }

      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent e) {
         e.register(DRAW);
         e.register(TOME);
         e.register(UNDO);
         e.register(WIPE);
      }

      @SubscribeEvent
      public static void shaders(RegisterShadersEvent e) throws IOException {
         for (int i = 0; i < Shade.FAMILIES.length; i++) {
            int k = i;
            e.registerShader(new ShaderInstance(e.getResourceProvider(), GlyphMagic.id(Shade.FAMILIES[i]), DefaultVertexFormat.POSITION_TEX_COLOR), s -> Shade.SHADERS[k] = s);
         }
      }

      @SubscribeEvent
      public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
         e.registerEntityRenderer(Things.PORTAL.get(), PortalRenderer::new);
         e.registerEntityRenderer(Things.GUARDIAN.get(), GuardianRenderer::new);
         e.registerBlockEntityRenderer(Things.PAGE_SPOT.get(), c -> new PageRenderer());
         Models.renderers(e);
         Beasts.renderers(e);
      }

      @SubscribeEvent
      public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
         Models.layers(e);
      }

      @SubscribeEvent
      public static void sky(net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent e) {
         e.register(GlyphMagic.id("margem"), new MarginSky());
         for (int i = 0; i < 3; i++) {
            e.register(GlyphMagic.id(com.avisnetwork.glyphmagic.story.Seals.IDS[i]), new SealSky(i));
         }
      }

      /** Um pinguinho da cor da magia no canto de todo item gravado. */
      @SubscribeEvent
      public static void decorate(net.minecraftforge.client.event.RegisterItemDecorationsEvent e) {
         net.minecraftforge.client.IItemDecorator d = (g, font, s, x, y) -> {
            com.avisnetwork.glyphmagic.core.Formula f = com.avisnetwork.glyphmagic.world.Engrave.formula(s);
            if (f == null) {
               return false;
            }

            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y + 1, x + 5, y + 4, 0xFF0C0616);
            g.fill(x + 1, y, x + 4, y + 5, 0xFF0C0616);
            g.fill(x + 1, y + 1, x + 4, y + 4, 0xFF000000 | f.c1());
            g.fill(x + 2, y + 2, x + 3, y + 3, 0xFF000000 | Dust.mix(f.c2(), 0xFFFFFF, 0.4));
            g.pose().popPose();
            return true;
         };
         for (net.minecraft.world.item.Item i : net.minecraftforge.registries.ForgeRegistries.ITEMS) {
            if (i.canBeDepleted()) {
               e.register(i, d);
            }
         }
      }

      @SubscribeEvent
      public static void overlays(RegisterGuiOverlaysEvent e) {
         e.registerAboveAll("magia", (gui, g, pt, w, h) -> Hud.render(g, pt, w, h));
      }
   }

   static void message(String type, CompoundTag t) {
      switch (type) {
         case "mago" -> Mine.server(t);
         case "selo" -> Regal.message(t);
         case "pulso" -> Regal.pulse(t);
         case "brasa" -> Ember.lit(t);
         case "lasso" -> Mine.lasso = t.getBoolean("on");
         case "pagina" -> Minecraft.getInstance().setScreen(new PageScreen(t));
         case "destinos" -> Minecraft.getInstance().setScreen(new PortalScreen(t));
         case "vista" -> PortalView.receive(t);
         case "gravar" -> {
            if (Minecraft.getInstance().screen instanceof EngraveScreen s) {
               s.begin(t);
            }
         }
         case "gravou" -> {
            if (Minecraft.getInstance().screen instanceof EngraveScreen s) {
               s.done(t);
            }
         }
         default -> Hud.message(type, t);
      }
   }

   private static void lasso(int a, double v) {
      CompoundTag t = new CompoundTag();
      t.putInt("a", a);
      t.putDouble("v", v);
      Net.toServer("laco", t);
   }

   @Mod.EventBusSubscriber(modid = GlyphMagic.MODID, value = Dist.CLIENT)
   public static final class Game {
      @SubscribeEvent
      public static void tick(TickEvent.ClientTickEvent e) {
         Minecraft mc = Minecraft.getInstance();
         if (e.phase != TickEvent.Phase.END) {
            return;
         }

         if (mc.level == null) {
            Fxs.clear();
            PortalView.clear();
            Passage.stop();
            Mine.lasso = false;
            return;
         }

         if (mc.isPaused()) {
            return;
         }

         Passage.tick();
         Fxs.tick();
         Fxs.held(mc.level);
         Regal.tick();
         if (DRAW.getKey().getType() == InputConstants.Type.MOUSE && DRAW.getKey().getValue() < 2) { // o esquerdo risca e o direito guarda: nao podem ser a tecla de desenhar
            mc.options.setKey(DRAW, DRAW.getDefaultKey());
            KeyMapping.resetMapping();
            Draw.say("Os botões do mouse já são usados no desenho. Voltei para " + name(DRAW));
         }

         Draw.tick(DRAW.isDown());
         while (WIPE.consumeClick()) {
            Draw.wipe();
         }

         while (TOME.consumeClick()) {
            mc.setScreen(new TomeScreen());
         }

         if (UNDO.isDown() && mc.screen == null) {
            if (++undo == 12) {
               dismiss(true);
               undone = true;
            }
         } else {
            if (undo > 0 && !undone) {
               dismiss(false);
            }

            undo = 0;
            undone = false;
         }

         while (UNDO.consumeClick()) {
            if (undo == 0) {
               dismiss(false);
            }
         }
      }

      private static void dismiss(boolean all) {
         CompoundTag t = new CompoundTag();
         t.putBoolean("todas", all);
         Net.toServer("desfazer", t);
      }

      @SubscribeEvent(priority = EventPriority.HIGH)
      public static void mouse(InputEvent.MouseButton.Pre e) {
         if (Minecraft.getInstance().screen != null) {
            return;
         }

         // So o aperto e nosso. O soltar sempre segue para o jogo: sem ele, o ataque ficava preso ligado.
         boolean press = e.getAction() == 1;
         if (Draw.mouse(e.getButton(), e.getAction())) {
            e.setCanceled(press);
         } else if (Mine.lasso && e.getButton() == 0 && press) {
            lasso(1, 0);
            e.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void scroll(InputEvent.MouseScrollingEvent e) {
         if (Mine.lasso && Minecraft.getInstance().screen == null) {
            lasso(0, e.getScrollDelta());
            e.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void frame(TickEvent.RenderTickEvent e) {
         if (e.phase == TickEvent.Phase.START) {
            Passage.start();
            if (Minecraft.getInstance().player != null) {
               Draw.sample(e.renderTickTime);
            }
         } else {
            Passage.finish();
         }
      }

      /** Atravessar o portal nao tem tela de carregamento. */
      @SubscribeEvent(priority = EventPriority.HIGHEST)
      public static void loading(net.minecraftforge.client.event.ScreenEvent.Opening e) {
         if (Passage.blocks(e.getNewScreen())) {
            e.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void hand(net.minecraftforge.client.event.RenderHandEvent e) {
         if (Passage.dark()) {
            e.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void body(net.minecraftforge.client.event.RenderLivingEvent.Pre<?, ?> e) {
         if (Minecraft.getInstance().level != null && Passage.behind(e.getEntity(), Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), e.getPartialTick())) {
            e.setCanceled(true);
         }
      }

      @SubscribeEvent
      public static void flame(net.minecraftforge.client.event.RenderLivingEvent.Post<?, ?> e) {
         Ember.draw(e.getEntity(), e.getPoseStack(), e.getMultiBufferSource());
      }

      @SubscribeEvent
      public static void world(RenderLevelStageEvent e) {
         if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            Passage.veil(e.getCamera().getPosition(), e.getPartialTick());
         }

         if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            Ember.restore();
         }

         if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_WEATHER) {
            Passage.look(e.getPoseStack());
            // Nesta hora o jogo ja girou a camera na matriz dele; a nossa vem completa na pilha.
            com.mojang.blaze3d.vertex.PoseStack mv = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
            mv.pushPose();
            mv.setIdentity();
            com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
            Fxs.render(e.getPoseStack(), e.getCamera(), e.getPartialTick());
            Draw.render(e.getPoseStack(), e.getCamera(), e.getPartialTick());
            mv.popPose();
            com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
         }
      }

      @SubscribeEvent
      public static void shake(ViewportEvent.ComputeCameraAngles e) {
         double k = Fxs.shake;
         if (k > 0.01) {
            double t = Fxs.time((float)e.getPartialTick()) * 31;
            e.setPitch(e.getPitch() + (float)(Math.sin(t * 1.3) * k * 1.7));
            e.setYaw(e.getYaw() + (float)(Math.sin(t * 1.7 + 2) * k * 1.4));
            e.setRoll(e.getRoll() + (float)(Math.sin(t * 1.1 + 4) * k * 1.6));
         }
      }

      @SubscribeEvent
      public static void leave(ClientPlayerNetworkEvent.LoggingOut e) {
         Fxs.clear();
         PortalView.clear();
         Passage.stop();
         Mine.lasso = false;
         Mine.banned = 0;
         Regal.clear();
      }
   }

   static InputConstants.Key key(KeyMapping k) {
      return k.getKey();
   }
}
