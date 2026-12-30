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
      fx(g, Math.min(style, 7) > 5 ? Shade.ARCANE : style, x, y, r * 2, 1, 1, c1, c2, 0, 0);
   }

   /** Traco luminoso por pontos ja em pixels. */
   public static void path(GuiGraphics g, List<double[]> pts, double w, int c1, int c2, double alpha) {
      if (!Shade.ready() || pts.size() < 2) {
         return;
      }

      on(g);
      Shade.begin(Shade.BOLT, 0, 0, 1, alpha, c1, c2);
      double px = 0, py = 0;
      boolean first = true;
      for (int i = 0; i < pts.size(); i++) {
         double[] a = pts.get(Math.max(0, i - 1)), b = pts.get(Math.min(pts.size() - 1, i + 1)), p = pts.get(i);
         double dx = b[0] - a[0], dy = b[1] - a[1], n = Math.max(1.0E-6, Math.hypot(dx, dy));
         double sx = -dy / n * w, sy = dx / n * w;
         if (!first) {
            double[] q = pts.get(i - 1);
            Shade.raw(q[0] - px, q[1] - py, 0, 0, -1);
            Shade.raw(q[0] + px, q[1] + py, 0, 0, 1);
            Shade.raw(p[0] + sx, p[1] + sy, 0, 1, 1);
            Shade.raw(p[0] - sx, p[1] - sy, 0, 1, -1);
         }

         px = sx;
         py = sy;
         first = false;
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

      path(g, r, Math.max(1.6, size * 0.10), c1, c2, alpha);
   }

   public static void rune(GuiGraphics g, Rune r, double x, double y, double size) {
      glyph(g, Mine.drawing(String.valueOf(r.letter)), x, y, size, r.c1, r.c2, 1, 1);
   }

   public static void center(GuiGraphics g, String s, double x, double y, int color, float scale) {
      Font f = Minecraft.getInstance().font;
      g.pose().pushPose();
      g.pose().translate(x, y, 0);
      g.pose().scale(scale, scale, 1);
      g.drawString(f, s, -f.width(s) / 2, 0, color, true);
      g.pose().popPose();
   }
}
