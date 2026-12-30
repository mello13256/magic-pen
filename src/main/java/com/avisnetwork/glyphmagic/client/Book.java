package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** O tomo em tres dimensoes: capa, lombada, folhas curvas e paginas virando. */
final class Book {
   static final ResourceLocation PAGE = GlyphMagic.id("textures/tome/page.png"), COVER = GlyphMagic.id("textures/tome/cover.png"), SPINE = GlyphMagic.id("textures/tome/spine.png");
   private static BufferBuilder b;
   private static Matrix4f m;
   private static double cx, cy, tiltX, tiltY;

   private Book() {
   }

   // ---- na tela ----

   private static void begin(ResourceLocation t) {
      RenderSystem.setShaderTexture(0, t);
      RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
      b = Tesselator.getInstance().getBuilder();
      b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
   }

   private static void end() {
      BufferUploader.drawWithShader(b.end());
   }

   /** Perspectiva caseira: z para fora da tela aumenta. */
   private static void v(double x, double y, double z, double u, double w, double light) {
      double x2 = x * Math.cos(tiltY) + z * Math.sin(tiltY), z2 = -x * Math.sin(tiltY) + z * Math.cos(tiltY);
      double y2 = y * Math.cos(tiltX) - z2 * Math.sin(tiltX);
      z2 = y * Math.sin(tiltX) + z2 * Math.cos(tiltX);
      double k = 1 / (1 - z2 / 900.0);
      float l = (float)Math.max(0, Math.min(1, light));
      b.vertex(m, (float)(cx + x2 * k), (float)(cy + y2 * k), (float)(z2 * 0.05)).uv((float)u, (float)w).color(l, l, l, 1.0F).endVertex();
   }

   /**
    * @param open 0 fechado, 1 aberto
    * @param flip progresso da folha que vira (0..1); dir 1 = para a frente, -1 = para tras, 0 = nenhuma
    */
   static void screen(GuiGraphics g, double x, double y, double pw, double ph, double open, double flip, int dir, double tx, double ty) {
      g.flush();
      m = g.pose().last().pose();
      cx = x;
      cy = y;
      tiltX = tx;
      tiltY = ty;
      RenderSystem.enableDepthTest();
      RenderSystem.clear(256, false);
      RenderSystem.disableCull();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      double a = Math.PI * open; // angulo da capa da frente: fechada cobre a direita, aberta deita na esquerda
      double h = ph / 2, e = pw * 0.045;
      double thick = pw * 0.07;
      // capa de tras (direita) e da frente (esquerda, girando)
      begin(COVER);
      board(0, pw + e, h + e, -thick, 0, false);
      board(a, pw + e, h + e, -thick, 0, true);
      end();
      begin(SPINE);
      double s = thick * 0.9;
      v(-s, -h - e, -thick, 0, 0, 0.8);
      v(s, -h - e, -thick, 0.5, 0, 0.8);
      v(s, h + e, -thick, 0.5, 1, 0.8);
      v(-s, h + e, -thick, 0, 1, 0.8);
      for (int side = -1; side <= 1; side += 2) { // bordas das folhas
         if (side < 0 && open < 0.98) {
            continue;
         }

         v(side * pw, -h, -thick * 0.9, 0.5, 0, 0.9);
         v(side * pw, h, -thick * 0.9, 0.5, 1, 0.9);
         v(side * (pw - 1), h, 0, 1, 1, 0.75);
         v(side * (pw - 1), -h, 0, 1, 0, 0.75);
         v(side * pw, h, -thick * 0.9, 0.5, 0, 0.7);
         v(0, h, -thick * 0.9, 0.5, 1, 0.7);
         v(0, h, 0, 1, 1, 0.5);
         v(side * pw, h, 0, 1, 0, 0.5);
      }

      end();
      begin(PAGE);
      sheet(0, pw, h, 1, 0);
      if (open > 0.05) {
         sheet(a, pw, h, 1, 0);
      }

      if (dir != 0) {
         double q = flip * flip * (3 - 2 * flip);
         double f = dir > 0 ? Math.PI * q : Math.PI * (1 - q);
         for (int k = 0; k < 3; k++) {
            double d = Math.max(0.02, Math.min(Math.PI - 0.02, f - k * 0.13 * dir * Math.sin(q * Math.PI)));
            sheet(d, pw, h, 0.94 - 0.06 * k, Math.sin(d) * 0.5 * -dir);
         }
      }

      end();
      RenderSystem.enableCull();
      RenderSystem.clear(256, false);
   }

   private static void board(double a, double w, double h, double z, double u0, boolean front) {
      double c = Math.cos(a), s = Math.sin(a), l = 0.45 + 0.5 * Math.abs(c);
      v(0, -h, z, front ? 0 : 1, 0, l);
      v(0, h, z, front ? 0 : 1, 1, l);
      v(c * w * (front && a > 0.01 ? 1 : 1), h, z + s * w + (front && c > 0 ? Math.abs(z) * 2.2 * c : 0), front ? 1 : 0, 1, l);
      v(c * w, -h, z + s * w + (front && c > 0 ? Math.abs(z) * 2.2 * c : 0), front ? 1 : 0, 0, l);
   }

   /** Folha curva presa na lombada. a = 0 deitada na direita, PI deitada na esquerda. */
   private static void sheet(double a, double w, double h, double light, double bend) {
      int n = 12;
      double px = 0, pz = 0, ang = a;
      for (int i = 0; i < n; i++) {
         double q = i / (double)n, step = w / n;
         double hump = i < 4 && (a < 0.01 || a > 3.13) ? (0.42 - i * 0.14) * (a < 1 ? 1 : -1) : 0; // barriga perto da lombada
         ang = a + bend * (0.5 - q) + hump;
         double qx = px + Math.cos(ang) * step, qz = pz + Math.sin(ang) * step * (hump != 0 ? 0.5 : 1);
         double l0 = light * (0.42 + 0.58 * Math.min(1, q * 5)) * (0.7 + 0.3 * Math.abs(Math.cos(ang))), l1 = light * (0.42 + 0.58 * Math.min(1, (q + 1.0 / n) * 5)) * (0.7 + 0.3 * Math.abs(Math.cos(ang)));
         boolean left = Math.cos(a) < 0;
         double u0 = left ? 1 - q : q, u1 = left ? 1 - q - 1.0 / n : q + 1.0 / n;
         v(px, -h, pz, u0, 0, l0);
         v(px, h, pz, u0, 1, l0);
         v(qx, h, qz, u1, 1, l1);
         v(qx, -h, qz, u1, 0, l1);
         px = qx;
         pz = qz;
      }
   }

   // ---- na mao ----

   static void item(PoseStack pose, MultiBufferSource src, int light, float open) {
      float w = 0.62F, h = 0.80F, d = 0.17F;
      pose.pushPose();
      pose.translate(-w / 2, -h / 2, 0);
      VertexConsumer c = src.getBuffer(RenderType.entityCutoutNoCull(COVER));
      face(pose, c, light, 0, 0, d / 2, w, 0, 0, 0, h, 0, 0, 1, 1, 0, 0, 0, 1);
      face(pose, c, light, w, 0, -d / 2, -w, 0, 0, 0, h, 0, 0, 1, 1, 0, 0, 0, -1);
      face(pose, c, light, 0, 0, d / 2 - 0.03F, w, 0, 0, 0, h, 0, 0.02F, 0.06F, 0.06F, 0.02F, 0, 0, -1);
      VertexConsumer s = src.getBuffer(RenderType.entityCutoutNoCull(SPINE));
      face(pose, s, light, 0, 0, -d / 2, 0, 0, d, 0, h, 0, 0, 1, 0.5F, 0, -1, 0, 0);
      float i = 0.03F;
      face(pose, s, light, w - i, i, d / 2 - i, 0, 0, -d + 2 * i, 0, h - 2 * i, 0, 0.5F, 1, 1, 0, 1, 0, 0);
      face(pose, s, light, 0, h - i, d / 2 - i, w - i, 0, 0, 0, 0, -d + 2 * i, 0.5F, 1, 1, 0, 0, 1, 0);
      face(pose, s, light, 0, i, -d / 2 + i, w - i, 0, 0, 0, 0, d - 2 * i, 0.5F, 1, 1, 0, 0, -1, 0);
      pose.popPose();
   }

   private static void face(PoseStack p, VertexConsumer c, int light, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, float u0, float v0, float u1, float v1, float nx, float ny, float nz) {
      Matrix4f m = p.last().pose();
      Matrix3f n = p.last().normal();
      float[][] k = {{0, 0, u0, v0}, {1, 0, u1, v0}, {1, 1, u1, v1}, {0, 1, u0, v1}};
      for (float[] q : k) {
         c.vertex(m, x + ax * q[0] + bx * q[1], y + ay * q[0] + by * q[1], z + az * q[0] + bz * q[1]).color(255, 255, 255, 255).uv(q[2], q[3]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, nx, ny, nz).endVertex();
      }
   }
}
