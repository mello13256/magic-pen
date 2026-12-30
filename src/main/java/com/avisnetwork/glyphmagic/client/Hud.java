package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.world.OrbItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;

/** Mana, estilo, a magia que esta se formando e os avisos. */
public final class Hud {
   private static final String[] RANKS = {"", "Dá pro gasto", "Caprichado", "Brabo", "Absurdo", "Sinistro", "Sobrenatural", "DIVINO"};
   private static final int[] COLORS = {0, 0xB8C0D0, 0x7FE8C0, 0x4FC3FF, 0xFFD66B, 0xFF8A3A, 0xE43FCB, 0xFFFFFF};
   private static final List<Line> LINES = new ArrayList<>();
   private static double mana = 100, show, rankPop;
   private static int rank;
   private static String title = "", sub = "";
   private static double titleAge = 999;
   private static int titleColor = 0xFFFFFF;

   private static final class Line {
      String s;
      int c;
      double age;
   }

   private Hud() {
   }

   static void message(String type, CompoundTag t) {
      switch (type) {
         case "mana" -> {
            Mine.mana = t.getFloat("m");
            Mine.maxMana = t.getFloat("x");
            Mine.style = t.getFloat("s");
            Mine.free = t.getBoolean("f");
         }
         case "estilo" -> {
            Line l = new Line();
            l.s = t.getString("t");
            l.c = t.getInt("c");
            LINES.add(0, l);
            if (LINES.size() > 5) {
               LINES.remove(5);
            }
         }
         case "falhou" -> Draw.say(t.getString("t"));
         case "nova" -> {
            Formula f = Formula.of(t.getString("id"));
            announce("Nova magia: " + t.getString("t"), Mine.found.size() + " de 164 descobertas", f == null ? 0xFFFFFF : f.c1());
         }
         default -> {
         }
      }
   }

   public static void announce(String a, String b, int color) {
      title = a;
      sub = b;
      titleColor = color;
      titleAge = 0;
   }

   static void render(GuiGraphics g, float pt, int w, int h) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null || mc.options.hideGui || !Shade.ready()) {
         return;
      }

      Font font = mc.font;
      double step = mc.getDeltaFrameTime();
      mana += (Mine.mana - mana) * Math.min(1, step * 0.3);
      boolean hold = mc.player.getMainHandItem().getItem() instanceof OrbItem || Draw.active || Mine.lasso;
      boolean want = !mc.player.isSpectator() && (hold || !Mine.free && Mine.mana < Mine.maxMana - 0.6 || Mine.style > 20);
      show += ((want ? 1 : 0) - show) * Math.min(1, step * 0.2);
      if (show > 0.02) {
         mana(g, font, w, h);
      }

      style(g, font, w, h, step);
      if (Draw.active) {
         drawing(g, font, w, h, pt);
      } else if (Mine.lasso) {
         hint(g, font, w / 2, h / 2 + 34, "Roda: puxar e afastar   Botão esquerdo: arremessar   " + ClientSide.name(ClientSide.DRAW) + ": soltar");
      }

      if (Draw.noteAge < 50 && !Draw.note.isEmpty()) {
         int a = (int)(255 * Math.min(1, (50 - Draw.noteAge) / 12));
         g.drawCenteredString(font, Draw.note, w / 2, h / 2 + 20, 0xFF8A9A | Math.max(8, a) << 24);
      }

      titleAge += step;
      if (titleAge < 80) {
         double in = Math.min(1, titleAge / 6), out = Math.min(1, (80 - titleAge) / 14), a = Math.min(in, out);
         Ui.fx(g, Shade.CIRCLE, w / 2.0, h * 0.24, 46 * (0.7 + 0.3 * in), 1, a * 0.55, titleColor, 0xFFFFFF, 5, 0);
         int al = Math.max(8, (int)(255 * a)) << 24;
         Ui.center(g, title, w / 2.0, h * 0.24 - 9, 0xFFFFFF | al, 1.35F);
         Ui.center(g, sub, w / 2.0, h * 0.24 + 8, 0xC8C0E0 | al, 0.9F);
      }
   }

   static void hint(GuiGraphics g, Font f, int x, int y, String s) {
      int n = f.width(s) / 2 + 5;
      g.fill(x - n, y - 3, x + n, y + 11, 0x70100818);
      g.drawCenteredString(f, s, x, y, 0xFFE4DCF4);
   }

   private static void mana(GuiGraphics g, Font font, int w, int h) {
      double x = w / 2.0 + 112, y = h - 12;
      double q = Mine.free ? 1 : Math.max(0, Math.min(1, mana / Math.max(1, Mine.maxMana)));
      int c = Mine.free ? 0xFFCB4F : 0x8A5CFF;
      int bx = (int)x + 13, by = (int)y - 3;
      int a = (int)(show * 255);
      g.fill(bx - 1, by - 1, bx + 61, by + 6, (int)(a * 0.65) << 24 | 0x0C0616);
      int fill = (int)(60 * q);
      g.fillGradient(bx, by, bx + fill, by + 5, a << 24 | Dust.mix(c, 0xFFFFFF, 0.35), a << 24 | Dust.mix(c, 0x000000, 0.25));
      double cost = Draw.active ? Draw.cost() : 0;
      if (cost > 0 && !Mine.free) {
         int k = (int)(60 * Math.min(1, cost / Mine.maxMana));
         boolean ok = mana >= cost;
         g.fill(Math.max(bx, bx + fill - k), by, bx + fill, by + 5, (ok ? 0xB0FFFFFF : 0xC0FF4050));
      }

      Ui.fx(g, Shade.ARCANE, x, y, 13 * show, 1, show * (0.35 + 0.65 * q), c, Dust.mix(c, 0xFFFFFF, 0.6), 0, 0);
      if (!Mine.free) {
         g.drawString(font, String.valueOf((int)mana), bx + 1, by - 10, (Math.max(8, a) << 24) | 0xD8CCFF, true);
      }
   }

   private static void style(GuiGraphics g, Font font, int w, int h, double step) {
      double s = Mine.style;
      int r = s < 25 ? 0 : s < 90 ? 1 : s < 180 ? 2 : s < 300 ? 3 : s < 440 ? 4 : s < 600 ? 5 : s < 800 ? 6 : 7;
      if (r > rank) {
         rankPop = 1;
      }

      rank = r;
      rankPop = Math.max(0, rankPop - step * 0.12);
      int y = h / 2 - 40;
      if (r > 0) {
         int c = r == 7 ? java.awt.Color.HSBtoRGB((float)(Fxs.time(0) * 0.5 % 1), 0.45F, 1) & 0xFFFFFF : COLORS[r];
         float k = (float)(1.25 + r * 0.06 + rankPop * 0.5);
         int tw = (int)(font.width(RANKS[r]) * k);
         g.pose().pushPose();
         g.pose().translate(w - 10 - tw, y, 0);
         g.pose().scale(k, k, 1);
         g.drawString(font, RANKS[r], 0, 0, 0xFF000000 | c, true);
         g.pose().popPose();
         double[] lim = {0, 25, 90, 180, 300, 440, 600, 800, 1000};
         double q = Math.min(1, (s - lim[r]) / (lim[r + 1] - lim[r]));
         g.fill(w - 72, y + 16, w - 10, y + 18, 0x80100818);
         g.fill(w - 72, y + 16, w - 72 + (int)(62 * q), y + 18, 0xFF000000 | c);
      }

      int i = 0;
      for (Line l : new ArrayList<>(LINES)) {
         l.age += step;
         if (l.age > 60) {
            LINES.remove(l);
            continue;
         }

         int a = Math.max(8, (int)(255 * Math.min(1, (60 - l.age) / 15)));
         g.drawString(font, l.s, w - 10 - font.width(l.s), y + 22 + i * 10, a << 24 | Dust.mix(l.c, 0xFFFFFF, 0.35), true);
         i++;
      }
   }

   private static void drawing(GuiGraphics g, Font font, int w, int h, float pt) {
      List<Rune> l = Draw.runes();
      int y = h / 2 + 34;
      if (l.isEmpty() && Draw.program() == null) {
         hint(g, font, w / 2, h - 74, "Segure o botão esquerdo e risque o ar com a mira");
         // Cola das runas, para quem ainda nao decorou.
         int n = Rune.ALL.length, x0 = w / 2 - n * 34 / 2;
         for (int i = 0; i < n; i++) {
            Rune r = Rune.ALL[i];
            int x = x0 + i * 34;
            boolean ok = Mine.knows(r);
            g.fill(x + 1, h - 120, x + 33, h - 80, 0x60100818);
            Ui.glyph(g, Mine.drawing(String.valueOf(r.letter)), x + 9, h - 116, 16, ok ? r.c1 : 0x444455, ok ? r.c2 : 0x777788, 1, 1);
            g.drawCenteredString(font, ok ? r.title : "?", x + 17, h - 91, 0xFF000000 | Dust.mix(r.c1, 0xFFFFFF, 0.5));
         }

         return;
      }

      for (int i = 0; i < 3 && Draw.program() == null; i++) {
         int x = w / 2 - 36 + i * 26;
         g.fill(x, y, x + 20, y + 20, i < l.size() ? 0x80100818 : 0x40100818);
         if (i < l.size()) {
            Ui.rune(g, l.get(i), x + 3, y + 3, 14);
         }
      }

      Formula f = Draw.formula();
      CompoundTag p = Draw.program();
      String name = f != null ? f.name : p != null ? p.getString("nome") : "";
      int c = f != null ? Dust.mix(f.c1(), 0xFFFFFF, 0.4) : 0xFFFFFF;
      boolean ok = Mine.free || Mine.mana >= Draw.cost();
      Ui.center(g, name, w / 2.0, y + 26, 0xFF000000 | c, 1.25F);
      String cost = Mine.free ? "" : ok ? "   " + (int)Draw.cost() + " de mana" : "   falta mana";
      hint(g, font, w / 2, y + 42, "Solte " + ClientSide.name(ClientSide.DRAW) + ": conjurar   Botão direito: guardar numa esfera" + cost);
   }
}
