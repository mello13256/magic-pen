package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.client.DrawingController.FadingGlyph;
import com.avisnetwork.glyphmagic.client.DrawingController.Mode;
import com.avisnetwork.glyphmagic.client.GlowRender.Batch;
import com.avisnetwork.glyphmagic.client.HandEffects.Wisp;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.magic.Formula;
import com.avisnetwork.glyphmagic.spell.Spell;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

public final class GlyphOverlays {
   private static final int TRAIL_RGB = 5949695;

   private GlyphOverlays() {
   }

   public static void renderTrail(GuiCtx g, int width, int height) {
      if (!ClientCompat.hideGui(Minecraft.getInstance())) {
         Mode mode = DrawingController.mode();
         boolean drawing = mode == Mode.DRAWING;
         if (drawing || !DrawingController.fading.isEmpty() || !HandEffects.WISPS.isEmpty()) {
            float H = height;
            float time = (float)(System.nanoTime() / 1.0E9 % 1000.0);
            long now = System.nanoTime();
            double fadeSeconds = GlyphConfig.trailFadeSeconds();
            Batch b = GlowRender.quads();
            if (drawing) {
               float shimmer = 0.88F + 0.12F * (float)Math.sin(time * 7.0F);

               for (List<double[]> stroke : DrawingController.strokes) {
                  strokeLayers(b, stroke, H, 1.0F, shimmer, 5949695);
               }
            }

            for (FadingGlyph f : DrawingController.fading) {
               float t = (float)Math.min(1.0, (now - f.startNanos()) / 1.0E9 / fadeSeconds);
               float widthMul;
               float alpha;
               int rgb;
               if (f.fizzle()) {
                  widthMul = 1.0F - 0.6F * t;
                  alpha = (1.0F - t) * (1.0F - t) * 0.8F;
                  rgb = f.color();
               } else {
                  float flare = t < 0.12F ? t / 0.12F : Math.max(0.0F, 1.0F - (t - 0.12F) / 0.45F);
                  widthMul = 1.0F + 1.6F * flare;
                  alpha = (float)Math.pow(1.0F - t, 1.3) * (1.0F + 0.6F * flare);
                  rgb = lerpRgb(5949695, f.color(), Math.min(1.0F, t / 0.08F));
               }

               for (List<double[]> stroke : f.strokes()) {
                  strokeLayers(b, stroke, H, widthMul, Math.min(1.5F, alpha), rgb);
               }
            }

            GlowRender.draw(g, b);
            b = GlowRender.sprites();
            if (drawing) {
               for (List<double[]> stroke : DrawingController.strokes) {
                  double[] s = (double[])stroke.get(0);
                  GlowRender.sprite(b, (float)(s[0] * H), (float)(s[1] * H), H * 0.022F, 0.45F, 0.8F, 1.0F, stroke.size() == 1 ? 0.9F : 0.35F);
               }

               boolean pressing = GlyphKeys.input.drawDown();
               float tx = (float)(DrawingController.handX * H);
               float ty = (float)(DrawingController.handY * H);
               float pulse = 0.8F + 0.2F * (float)Math.sin(time * 9.0F);
               GlowRender.sprite(b, tx, ty, H * (pressing ? 0.05F : 0.035F) * pulse, 0.35F, 0.75F, 1.0F, pressing ? 0.75F : 0.4F);
               GlowRender.sprite(b, tx, ty, H * 0.012F, 0.9F, 0.97F, 1.0F, pressing ? 0.95F : 0.6F);
               if (FloatingHandRenderer.tipValid) {
                  float wx = FloatingHandRenderer.wristU * g.guiWidth();
                  float wy = FloatingHandRenderer.wristV * H;
                  GlowRender.sprite(b, wx, wy, H * 0.07F * pulse, 0.4F, 0.6F, 1.0F, 0.35F);
                  GlowRender.sprite(b, wx, wy, H * 0.025F, 0.8F, 0.9F, 1.0F, 0.5F);
               }
            }

            for (Wisp w : HandEffects.WISPS) {
               float k = 1.0F - w.age / w.life;
               GlowRender.sprite(b, w.u * g.guiWidth(), w.v * H, w.size * (0.5F + 0.5F * k), 0.55F, 0.75F, 1.0F, 0.7F * k);
            }

            for (FadingGlyph f : DrawingController.fading) {
               if (!f.fizzle()) {
                  float t = (float)Math.min(1.0, (now - f.startNanos()) / 1.0E9 / fadeSeconds);
                  float flare = t < 0.12F ? t / 0.12F : Math.max(0.0F, 1.0F - (t - 0.12F) / 0.5F);
                  if (!(flare <= 0.0F)) {
                     int rgb = f.color();

                     for (List<double[]> stroke : f.strokes()) {
                        for (int i = 0; i < stroke.size(); i += 6) {
                           double[] p = (double[])stroke.get(i);
                           GlowRender.sprite(
                              b,
                              (float)(p[0] * H),
                              (float)(p[1] * H),
                              H * 0.03F * (0.6F + flare),
                              GlowRender.red(rgb),
                              GlowRender.green(rgb),
                              GlowRender.blue(rgb),
                              0.25F * flare
                           );
                        }
                     }
                  }
               }
            }

            GlowRender.draw(g, b);
         }
      }
   }

   private static void strokeLayers(Batch b, List<double[]> stroke, float H, float widthMul, float alpha, int rgb) {
      int n = stroke.size();
      if (n >= 2) {
         float[] xs = new float[n];
         float[] ys = new float[n];
         GlowRender.toGui(stroke, H, xs, ys);
         float r = GlowRender.red(rgb);
         float gr = GlowRender.green(rgb);
         float bl = GlowRender.blue(rgb);
         GlowRender.polyline(b, xs, ys, n, H * 0.018F * widthMul, r, gr, bl, 0.14F * alpha);
         GlowRender.polyline(b, xs, ys, n, H * 0.008F * widthMul, r, gr, bl, 0.4F * alpha);
         GlowRender.polyline(b, xs, ys, n, H * 0.0032F * widthMul, 0.75F + r * 0.25F, 0.75F + gr * 0.25F, 0.75F + bl * 0.25F, Math.min(1.0F, 0.95F * alpha));
      }
   }

   private static int lerpRgb(int a, int b, float t) {
      int r = (int)((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * t);
      int g = (int)((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * t);
      int bl = (int)((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return r << 16 | g << 8 | bl;
   }

   /** Mostra as magias ja seladas e o nome que a combinacao tem ate agora. */
   private static void sealedRunes(GuiCtx g, Font font) {
      List<Spell> sealed = DrawingController.sealed;
      if (!sealed.isEmpty()) {
         int size = 30;
         for (int i = 0; i < sealed.size(); i++) {
            int x = 6 + i * (size + 4);
            GlyphDiagram.panel(g, x, 20, size, size);
            GlyphDiagram.draw(g, font, sealed.get(i), x, 20, size, 0.0F, false);
         }

         Formula f = DrawingController.preview(null);
         g.text(font, f.displayName(), 6, 20 + size + 5, 0xFF000000 | f.color(), true);
      }
   }

   public static void renderHud(GuiCtx g, int width, int height) {
      Minecraft mc = Minecraft.getInstance();
      if (!ClientCompat.hideGui(mc)) {
         Font font = mc.font;
         if (DrawingController.mode() == Mode.DRAWING) {
            Component hint = Mc.tr(
               "hud.glyphmagic.hint",
               GlyphKeys.DRAW.getTranslatedKeyMessage(),
               GlyphKeys.SEAL.getTranslatedKeyMessage(),
               GlyphKeys.CAST.getTranslatedKeyMessage(),
               GlyphKeys.DETACH.getTranslatedKeyMessage()
            );
            g.text(font, hint, 6, 6, -1596987137, true);
            sealedRunes(g, font);
         }

         Component flash = DrawingController.flashText;
         if (flash != null) {
            float el = (float)((System.nanoTime() - DrawingController.flashStartNanos) / 1.0E9);
            float life = DrawingController.flashSmall ? 2.4F : 1.6F;
            if (el > life) {
               DrawingController.flashText = null;
               return;
            }

            float alpha = el < 0.1F ? el / 0.1F : (el > life - 0.7F ? 1.0F - (el - (life - 0.7F)) / 0.7F : 1.0F);
            if (alpha < 0.03F) {
               return;
            }

            float base = DrawingController.flashSmall ? 1.25F : 2.2F;
            float scale = base + (el < 0.15F ? (0.15F - el) * base * 1.4F : 0.0F);
            int a = Math.max(5, (int)(alpha * 255.0F));
            g.push();
            g.translate(width / 2.0F, height * 0.3F);
            g.scale(scale);
            g.text(font, flash, -font.width(flash) / 2, -4, a << 24 | DrawingController.flashColor, true);
            g.pop();
         }
      }
   }
}
