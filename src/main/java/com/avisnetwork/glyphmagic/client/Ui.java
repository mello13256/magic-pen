package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Desenhos de tela: brilhos, esferas e simbolos com o mesmo shader das magias. */
public final class Ui {
   private Ui() {
   }

   private static void on(GuiGraphics g) {
      g.flush();
      Shade.on();
      Shade.matrix(g.pose().last().pose());
      RenderSystem.disableDepthTest();
   }

   private static void off() {
      Shade.off();
      RenderSystem.enableDepthTest();
   }

   /** Qualquer efeito quadrado centrado em x, y. */
   public static void fx(GuiGraphics g, int mode, double x, double y, double half, double age, double fade, int c1, int c2, double p0, double p1) {
      if (Shade.ready()) {
         on(g);
         Shade.begin(mode, Fxs.time(Minecraft.getInstance().getFrameTime()), 3.7, age, fade, c1, c2, p0, p1, 0, 0);
         Shade.raw(x - half, y + half, 0, -1, -1);
         Shade.raw(x + half, y + half, 0, 1, -1);
         Shade.raw(x + half, y - half, 0, 1, 1);
         Shade.raw(x - half, y - half, 0, -1, 1);
         Shade.end();
         off();
      }
   }

   public static void orb(GuiGraphics g, Formula f, double x, double y, double r) {
      orb(g, f.main().style, x, y, r, f.c1(), f.c2());
   }

   public static void orb(GuiGraphics g, int style, double x, double y, double r, int c1, int c2) {
      fx(g, Shade.orb(style), x, y, r * 2, 1, 1, c1, c2, 0, 0);
   }

   /** Traco luminoso por pontos ja em pixels. */
   public static void path(GuiGraphics g, List<double[]> pts, double w, int c1, int c2, double alpha) {
      if (!Shade.ready() || pts.size() < 2) {
         return;
      }

      on(g);
      Shade.begin(Shade.BOLT, 0, 0, 1, alpha, c1, c2);
      for (int i = 1; i < pts.size(); i++) { // um quadrado por segmento, com pontas esticadas para fechar as quinas
         double[] a = pts.get(i - 1), b = pts.get(i);
         double dx = b[0] - a[0], dy = b[1] - a[1], n = Math.hypot(dx, dy);
         if (n < 1.0E-4) {
            continue;
         }

         double ex = dx / n * w * 0.08, ey = dy / n * w * 0.08, sx = -dy / n * w, sy = dx / n * w;
         Shade.raw(a[0] - ex - sx, a[1] - ey - sy, 0, 0, -1);
         Shade.raw(a[0] - ex + sx, a[1] - ey + sy, 0, 0, 1);
         Shade.raw(b[0] + ex + sx, b[1] + ey + sy, 0, 1, 1);
         Shade.raw(b[0] + ex - sx, b[1] + ey - sy, 0, 1, -1);
      }

      Shade.end();
      off();
   }

   /** Desenho (0..1) dentro de um quadrado; part < 1 desenha so o comeco, para animar. */
   public static void glyph(GuiGraphics g, List<double[]> l, double x, double y, double size, int c1, int c2, double alpha, double part) {
      if (l == null) {
         return;
      }

      int n = Math.max(2, (int)Math.ceil(l.size() * part));
      List<double[]> r = new java.util.ArrayList<>();
      for (int i = 0; i < Math.min(n, l.size()); i++) {
         double[] p = l.get(i);
         double k = 1;
         if (part < 1 && l.size() <= 8) { // poucos pontos: anda dentro do segmento
            double f = part * (l.size() - 1) - (i - 1);
            if (i > 0 && f < 1) {
               double[] o = l.get(i - 1);
               f = Math.max(0, f);
               p = new double[]{o[0] + (p[0] - o[0]) * f, o[1] + (p[1] - o[1]) * f};
            }
         }

         r.add(new double[]{x + p[0] * size, y + p[1] * size});
      }

      path(g, r, Math.max(2.2, size * 0.13), c1, c2, alpha);
   }

   public static void rune(GuiGraphics g, Rune r, double x, double y, double size) {
      glyph(g, Mine.drawing(String.valueOf(r.letter)), x, y, size, r.c1, r.c2, 1, 1);
   }

   /** Texto sem sombra, um fio de cabelo a frente do fundo: na mesma altura o VulkanMod some com ele. */
   static void flat(GuiGraphics g, Font f, String s, int x, int y, int color) {
      g.pose().pushPose();
      g.pose().translate(0, 0, 0.05F);
      g.drawString(f, s, x, y, color, false);
      g.pose().popPose();
   }

   static void flat(GuiGraphics g, Font f, net.minecraft.util.FormattedCharSequence s, int x, int y, int color) {
      g.pose().pushPose();
      g.pose().translate(0, 0, 0.05F);
      g.drawString(f, s, x, y, color, false);
      g.pose().popPose();
   }

   public static void center(GuiGraphics g, String s, double x, double y, int color, float scale) {
      Font f = Minecraft.getInstance().font;
      g.pose().pushPose();
      g.pose().translate(x, y, 0);
      g.pose().scale(scale, scale, 1);
      g.drawString(f, s, -f.width(s) / 2, 0, color, true);
      g.pose().popPose();
   }

   /** Botao com a cara do livro, no lugar do cinza do jogo. */
   static final class Btn extends net.minecraft.client.gui.components.Button {
      private double warm;

      Btn(Builder b) {
         super(b);
      }

      @Override
      protected void renderWidget(GuiGraphics g, int mx, int my, float pt) {
         this.warm += ((this.active && this.isHoveredOrFocused() ? 1 : 0) - this.warm) * 0.25;
         int x = this.getX(), y = this.getY(), X = x + this.width, Y = y + this.height, edge = this.active ? Dust.mix(0x7A62C8, 0xFFCB4F, this.warm) : 0x4A4462;
         g.fillGradient(x, y, X, Y, 0xF0000000 | Dust.mix(0x2C2152, 0x4A3690, this.warm), 0xF0000000 | Dust.mix(0x191230, 0x2E2160, this.warm));
         g.fill(x, y, X, y + 1, 0xFF000000 | edge);
         g.fill(x, Y - 1, X, Y, 0xFF000000 | Dust.mix(edge, 0x000000, 0.35));
         g.fill(x, y, x + 1, Y, 0xFF000000 | edge);
         g.fill(X - 1, y, X, Y, 0xFF000000 | Dust.mix(edge, 0x000000, 0.35));
         g.drawCenteredString(Minecraft.getInstance().font, this.getMessage(), x + this.width / 2, y + (this.height - 8) / 2, this.active ? 0xFF000000 | Dust.mix(0xD8CCF4, 0xFFF4D0, this.warm) : 0xFF6E6688);
      }
   }
}
