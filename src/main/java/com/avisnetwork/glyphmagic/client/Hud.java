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
   private static String warn = "";
   private static int warnColor;
   private static double warnAge = 999;
   private static double sheet;

   private static final class Line {
      String s;
      int c;
      double age;
   }

   private static final java.util.ArrayDeque<String> SPEECH = new java.util.ArrayDeque<>();
   private static double speechAge;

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
         case "fala" -> {
            if (SPEECH.size() > 3) {
               SPEECH.clear();
               speechAge = 0;
            }

            t.getList("l", net.minecraft.nbt.Tag.TAG_STRING).forEach(s -> SPEECH.add(s.getAsString()));
         }
         case "runa" -> {
            Rune r = Rune.ALL[t.getInt("r")];
            announce("Runa de " + r.title, "Desenhe " + r.how, r.c1);
            Draw.sound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
         }
         case "dica" -> {
            Mine.load();
            if (Mine.tipsSpell) {
               Draw.say(t.getString("t"));
            }
         }
         case "aviso" -> {
            warn = t.getString("t");
            warnColor = t.getInt("c");
            warnAge = 0;
         }
         case "rasura" -> {
            int was = Mine.banned;
            Mine.banned = t.getInt("r");
            if (was != 0 && Mine.banned == 0) {
               Draw.say("Suas runas voltaram");
            }
         }
         case "escolha" -> Minecraft.getInstance().setScreen(new ChoiceScreen());
         case "falhou" -> Draw.say(t.getString("t"));
         case "nova" -> {
            Formula f = Formula.of(t.getString("id"));
            announce("Nova magia: " + t.getString("t"), Mine.mixes() + " de " + Formula.all().size() + " combinações", f == null ? 0xFFFFFF : f.c1());
         }
         default -> {
         }
      }
   }

   /** A pagina aberta ja conta tudo: nada de aviso por cima. */
   static void hush() {
      titleAge = 1000;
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

      Mine.load();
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
      } else if (Mine.lasso && Mine.tipsSpell) {
         hint(g, font, w / 2, h / 2 + 34, "Roda: puxar e afastar   Botão esquerdo: arremessar   " + ClientSide.name(ClientSide.DRAW) + ": soltar");
      }

      if (Draw.noteAge < 50 && !Draw.note.isEmpty()) {
         int a = (int)(255 * Math.min(1, (50 - Draw.noteAge) / 12));
         g.drawCenteredString(font, Draw.note, w / 2, h / 2 + 20, 0xFF8A9A | Math.max(8, a) << 24);
      }

      warnAge += step;
      if (warnAge < 46) {
         double a = Math.min(1, warnAge / 3) * Math.min(1, (46 - warnAge) / 10);
         Ui.center(g, warn, w / 2.0, h * 0.36, 0xFFFFFF & Dust.mix(warnColor, 0xFFFFFF, 0.25) | Math.max(8, (int)(255 * a)) << 24, (float)Math.min(1.5 + 0.5 * Math.max(0, 1 - warnAge / 4), (w - 20.0) / Math.max(1, font.width(warn))));
      }

      if (Mine.banned != 0) { // runas riscadas pelo Revisor
         int k = 0;
         for (Rune r : Rune.ALL) {
            if (!Mine.knows(r)) {
               int x = w / 2 - 8 + k++ * 20, y = (int)(h * 0.36) + 17;
               Ui.rune(g, r, x, y, 14);
               Ui.path(g, List.of(new double[]{x - 3, y + 15}, new double[]{x + 17, y - 1}), 2.6, 0xE01A34, 0xFFFFFF, 1);
            }
         }
      }

      speech(g, font, w, h, step);
      titleAge += step;
      if (titleAge < 80) {
         double in = Math.min(1, titleAge / 6), out = Math.min(1, (80 - titleAge) / 14), a = Math.min(in, out);
         Ui.fx(g, Shade.CIRCLE, w / 2.0, h * 0.24, 46 * (0.7 + 0.3 * in), 1, a * 0.55, titleColor, 0xFFFFFF, 5, 0);
         int al = Math.max(8, (int)(255 * a)) << 24;
         Ui.center(g, title, w / 2.0, h * 0.24 - 9, 0xFFFFFF | al, 1.35F);
         Ui.center(g, sub, w / 2.0, h * 0.24 + 8, 0xC8C0E0 | al, 0.9F);
      }
   }

   /** O Velino falando: letra por letra, sem travar o jogo. */
   private static void speech(GuiGraphics g, Font font, int w, int h, double step) {
      String s = SPEECH.peek();
      if (s == null) {
         return;
      }

      double before = speechAge;
      speechAge += step;
      int n = (int)Math.min(s.length(), speechAge * 1.4);
      if (n < s.length() && (int)(before / 2) != (int)(speechAge / 2)) {
         Draw.sound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_STEP, 1.3F + Dust.RND.nextFloat() * 0.5F, 0.35F);
      }

      if (speechAge > s.length() / 1.4 + 45 + s.length() * 0.5) {
         SPEECH.poll();
         speechAge = 0;
         return;
      }

      List<net.minecraft.util.FormattedCharSequence> l = font.split(net.minecraft.network.chat.Component.literal(s), 230);
      int bh = Math.max(24, l.size() * 10 + 10), x = w / 2 - 138, y = h - 66 - bh;
      g.fill(x, y, x + 276, y + bh, 0xD0140A28);
      g.renderOutline(x, y, 276, bh, 0xFFE8C27A);
      Ui.fx(g, Shade.ARCANE, x + 17, y + bh / 2.0, 22, 1, 1, 0x9A5CFF, 0xFFD6FF, 0, 0);
      boolean blink = Fxs.time(0) % 4 < 0.12;
      for (int k = -1; k <= 1; k += 2) {
         g.fill(x + 16 + k * 3, y + bh / 2 - (blink ? 0 : 2), x + 18 + k * 3, y + bh / 2 + 1, 0xFFFFFFFF);
      }

      int left = n;
      for (int i = 0; i < l.size() && left > 0; i++) {
         StringBuilder b = new StringBuilder();
         l.get(i).accept((p, st, c) -> {
            b.appendCodePoint(c);
            return true;
         });
         g.drawString(font, b.length() > left ? b.substring(0, left) : b.toString(), x + 36, y + 7 + i * 10, 0xFFF2ECFF);
         left -= b.length();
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
      int c = Mine.free ? 0xFFCB4F : Regal.mine() ? com.avisnetwork.glyphmagic.magic.Regalia.GREEN : 0x8A5CFF;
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
      boolean trap = Draw.trap();
      if (l.isEmpty() && Draw.program() == null && !trap) {
         if (Mine.tipsDraw) {
            hint(g, font, w / 2, h - 88, "Segure o botão esquerdo e risque o ar com a mira");
         }

         // Cola das runas: pequena, transparente, e quase some enquanto voce risca.
         if (Mine.sheet == 2) {
            return;
         }

         boolean strong = Mine.sheet == 1;
         double goal = Draw.busy() ? strong ? 0.5 : 0.14 : strong ? 1 : 0.55;
         sheet += (goal - sheet) * Math.min(1, Minecraft.getInstance().getDeltaFrameTime() * 0.3);
         int n = Rune.ALL.length, cell = strong ? 26 : 19, size = strong ? 14 : 9, x0 = w / 2 - n * cell / 2, y0 = h - (strong ? 80 : 68);
         for (int i = 0; i < n; i++) {
            Rune r = Rune.ALL[i];
            int x = x0 + i * cell;
            boolean ok = Mine.knows(r);
            Ui.glyph(g, Mine.drawing(String.valueOf(r.letter)), x + (cell - size) / 2.0, y0, size, ok ? r.c1 : 0x444455, ok ? r.c2 : 0x777788, sheet, 1);
            Ui.center(g, ok ? r.title : "riscada", x + cell / 2.0, y0 + size + 3, Math.max(8, (int)(255 * sheet)) << 24 | Dust.mix(ok ? r.c1 : 0xE01A34, 0xFFFFFF, 0.5), strong ? 0.62F : 0.5F);
         }

         if (Regal.mine()) { // as duas runas do Selo, em cima da cola
            for (int i = 0; i < 2; i++) {
               int x = w / 2 + (i == 0 ? -46 : 10), y1 = y0 - size - 16;
               Ui.glyph(g, com.avisnetwork.glyphmagic.recognizer.RuneShapes.points(i == 0 ? com.avisnetwork.glyphmagic.recognizer.RuneShapes.COROA : com.avisnetwork.glyphmagic.recognizer.RuneShapes.LACO), x + 13 - size / 2.0, y1, size, com.avisnetwork.glyphmagic.magic.Regalia.GREEN, com.avisnetwork.glyphmagic.magic.Regalia.PALE, sheet, 1);
               Ui.center(g, i == 0 ? "tirar ou pôr o elmo" : "tirar a armadura", x + 13, y1 + size + 3, Math.max(8, (int)(255 * sheet)) << 24 | 0x9FF5CC, strong ? 0.62F : 0.5F);
            }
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
      boolean secret = f != null && !Mine.has(f);
      String name = secret ? "Mistura desconhecida" : f != null ? trap ? "Armadilha: " + f.name : f.name : trap ? "Armadilha: desenhe a runa" : p != null ? p.getString("nome") : "";
      if (trap) {
         Ui.glyph(g, com.avisnetwork.glyphmagic.recognizer.RuneShapes.points(com.avisnetwork.glyphmagic.recognizer.RuneShapes.SETA), w / 2.0 + 46, y + 2, 16, 0xFFC24A, 0xFFF3C4, 1, 1);
      }

      int c = f != null ? Dust.mix(f.c1(), 0xFFFFFF, 0.4) : 0xFFFFFF;
      boolean ok = Mine.free || Mine.mana >= Draw.cost();
      Ui.center(g, name, w / 2.0, y + 26, 0xFF000000 | c, 1.25F);
      String cost = Mine.free ? "" : ok ? "   " + (int)Draw.cost() + " de mana" : "   falta mana";
      if (Mine.tipsDraw) {
         hint(g, font, w / 2, y + 42, (Draw.tapping() ? "Aperte " : "Solte ") + ClientSide.name(ClientSide.DRAW) + (trap ? ": armar no chão" : secret ? ": descobrir" : ": conjurar") + (trap ? "" : "   Botão direito: guardar numa esfera") + cost);
      } else if (!ok) {
         hint(g, font, w / 2, y + 42, "Falta mana");
      }
   }
}
