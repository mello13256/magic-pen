package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class GlowRender {
   public static final ResourceLocation GLOW = GlyphMagic.id("textures/misc/glow.png");

   private GlowRender() {
   }

   public static GlowRender.Batch quads() {
      return new GlowRender.Batch(false);
   }

   public static GlowRender.Batch sprites() {
      return new GlowRender.Batch(true);
   }

   public static void draw(GuiCtx ctx, GlowRender.Batch b) {
      if (b.vertices != 0) {
         Matrix4f m = ctx.matrix();
         RenderSystem.enableBlend();
         RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
         RenderSystem.disableDepthTest();
         RenderSystem.disableCull();
         RenderSystem.depthMask(false);
         if (b.textured) {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, GLOW);
         } else {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
         }

         VertexFormat format = b.textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR;
         BufferBuilder bb = Tesselator.getInstance().getBuilder();
         bb.begin(Mode.QUADS, format);
         float[] d = b.data;

         for (int v = 0; v < b.vertices; v++) {
            int i = v * 8;
            if (b.textured) {
               bb.vertex(m, d[i], d[i + 1], 0.0F).uv(d[i + 2], d[i + 3]).color(d[i + 4], d[i + 5], d[i + 6], d[i + 7]).endVertex();
            } else {
               bb.vertex(m, d[i], d[i + 1], 0.0F).color(d[i + 4], d[i + 5], d[i + 6], d[i + 7]).endVertex();
            }
         }

         BufferUploader.drawWithShader(bb.end());
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.enableDepthTest();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   public static void polyline(GlowRender.Batch b, float[] xs, float[] ys, int n, float halfWidth, float r, float g, float bl, float a) {
      if (n >= 2) {
         float pLx = 0.0F;
         float pLy = 0.0F;
         float pRx = 0.0F;
         float pRy = 0.0F;

         for (int i = 0; i < n; i++) {
            int i0 = Math.max(0, i - 1);
            int i1 = Math.min(n - 1, i + 1);
            float dx = xs[i1] - xs[i0];
            float dy = ys[i1] - ys[i0];
            float len = (float)Math.sqrt(dx * dx + dy * dy);
            if (len < 1.0E-5F) {
               dx = 1.0F;
               dy = 0.0F;
               len = 1.0F;
            }

            float nx = -dy / len * halfWidth;
            float ny = dx / len * halfWidth;
            float lx = xs[i] + nx;
            float ly = ys[i] + ny;
            float rx = xs[i] - nx;
            float ry = ys[i] - ny;
            if (i > 0) {
               b.vertex(pLx, pLy, 0.0F, 0.0F, r, g, bl, a);
               b.vertex(pRx, pRy, 0.0F, 0.0F, r, g, bl, a);
               b.vertex(rx, ry, 0.0F, 0.0F, r, g, bl, a);
               b.vertex(lx, ly, 0.0F, 0.0F, r, g, bl, a);
            }

            pLx = lx;
            pLy = ly;
            pRx = rx;
            pRy = ry;
         }
      }
   }

   public static void triangle(GlowRender.Batch b, float x1, float y1, float x2, float y2, float x3, float y3, float r, float g, float bl, float a) {
      b.vertex(x1, y1, 0.0F, 0.0F, r, g, bl, a);
      b.vertex(x2, y2, 0.0F, 0.0F, r, g, bl, a);
      b.vertex(x3, y3, 0.0F, 0.0F, r, g, bl, a);
      b.vertex(x3, y3, 0.0F, 0.0F, r, g, bl, a);
   }

   public static void sprite(GlowRender.Batch b, float x, float y, float radius, float r, float g, float bl, float a) {
      b.vertex(x - radius, y - radius, 0.0F, 0.0F, r, g, bl, a);
      b.vertex(x - radius, y + radius, 0.0F, 1.0F, r, g, bl, a);
      b.vertex(x + radius, y + radius, 1.0F, 1.0F, r, g, bl, a);
      b.vertex(x + radius, y - radius, 1.0F, 0.0F, r, g, bl, a);
   }

   public static int toGui(List<double[]> pts, float guiHeight, float[] xs, float[] ys) {
      int n = Math.min(pts.size(), xs.length);

      for (int i = 0; i < n; i++) {
         xs[i] = (float)(((double[])pts.get(i))[0] * guiHeight);
         ys[i] = (float)(((double[])pts.get(i))[1] * guiHeight);
      }

      return n;
   }

   public static float red(int rgb) {
      return (rgb >> 16 & 0xFF) / 255.0F;
   }

   public static float green(int rgb) {
      return (rgb >> 8 & 0xFF) / 255.0F;
   }

   public static float blue(int rgb) {
      return (rgb & 0xFF) / 255.0F;
   }

   public static final class Batch {
      final boolean textured;
      float[] data = new float[2048];
      int vertices;

      Batch(boolean textured) {
         this.textured = textured;
      }

      void vertex(float x, float y, float u, float v, float r, float g, float b, float a) {
         int i = this.vertices * 8;
         if (i + 8 > this.data.length) {
            this.data = Arrays.copyOf(this.data, this.data.length * 2);
         }

         this.data[i] = x;
         this.data[i + 1] = y;
         this.data[i + 2] = u;
         this.data[i + 3] = v;
         this.data[i + 4] = r;
         this.data[i + 5] = g;
         this.data[i + 6] = b;
         this.data[i + 7] = a;
         this.vertices++;
      }
   }
}
