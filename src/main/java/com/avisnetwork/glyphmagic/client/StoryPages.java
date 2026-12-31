package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Guide;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.story.Tale;
import net.minecraft.nbt.CompoundTag;

/** As paginas da historia dentro do tomo. */
final class StoryPages {
   private static boolean sure;

   private StoryPages() {
   }

   private static void face(TomeScreen t, double x, double y, double r) {
      Ui.fx(t.g(), Shade.CIRCLE, x, y, r * 1.7, 1, t.fade() * 0.7, 0x9A5CFF, 0xFFD6FF, 8, 0);
      Ui.fx(t.g(), Shade.ARCANE, x, y, r * 2, 1, t.fade(), 0x9A5CFF, 0xFFD6FF, 0, 0);
      boolean blink = Fxs.time(0) % 4 < 0.12;
      int w = (int)Math.max(2, r * 0.13), h = blink ? 1 : (int)(r * 0.34);
      for (int k = -1; k <= 1; k += 2) {
         int ex = (int)(x + k * r * 0.27);
         t.g().fill(ex - w / 2, (int)y - h / 2, ex - w / 2 + w, (int)y - h / 2 + h, t.al(0xFFFFFFFF));
      }
   }

   private static void contract(boolean fresh) {
      CompoundTag t = new CompoundTag();
      t.putString("a", "contrato");
      t.putBoolean("novo", fresh);
      Net.toServer("historia", t);
   }

   /** Contrato do Velino: vale com ou sem historia. */
   private static void work(TomeScreen t, double x, double y, double w) {
      CompoundTag c = Mine.tale.getCompound("contrato");
      t.text(x, y, w, "Contratos do Velino" + (Mine.tale.getInt("contratos") > 0 ? " (" + Mine.tale.getInt("contratos") + " cumpridos)" : ""), TomeScreen.GOLD, 0.85F);
      if (c.isEmpty()) {
         t.text(x, y + 11, w, "Um serviço rápido em troca de Runita e esferas.", TomeScreen.SOFT, 0.8F);
         t.button(x, y + 31, w, "Pegar um contrato", 0x5FE0B4, () -> contract(false));
         return;
      }

      int n = c.getInt("n"), q = Math.max(1, c.getInt("q"));
      t.text(x, y + 11, w, c.getString("nome"), TomeScreen.INK, 0.85F);
      bar(t, x, y + 32, w - 62, n / (double)q, 0x5FE0B4);
      t.text(x + w - 56, y + 30, 30, n + "/" + q, TomeScreen.INK, 0.8F);
      t.button(x + w - 34, y + 27, 34, "Trocar", 0x8A7AB8, () -> contract(true));
   }

   private static void bar(TomeScreen t, double x, double y, double w, double k, int c) {
      t.g().fill((int)x, (int)y, (int)(x + w), (int)y + 4, t.al(0x80100420));
      t.g().fill((int)x, (int)y, (int)(x + w * Math.min(1, k)), (int)y + 4, t.al(0xFF000000 | c));
   }

   static void render(TomeScreen t) {
      double x = t.left(), y = t.top(), w = t.inner(), r = t.right();
      if (!Mine.story) {
         boolean mid = Mine.chapter > 0 && Mine.chapter < Tale.END;
         t.title(x, y + 2, "Modo História", TomeScreen.GOLD);
         t.text(x, y + 24, w, "Alguém está apagando o mundo, página por página, e o Velino quer saber quem.\n\nSão dezessete capítulos: rasgos, uma aldeia, uma cripta, guardiões, a Margem, uma decisão que muda o final. Depois, um rei que não devia ter voltado: três selos, quatro chefes e a armadura dele.\n\nSuas dez runas funcionam desde já, com ou sem história.", TomeScreen.INK, 0.9F);
         t.button(x, t.bottom() - 16, w, mid ? "Continuar do capítulo " + Mine.chapter : Mine.chapter >= Tale.END ? "Jogar de novo" : "Começar a história", 0x9A5CFF, () -> {
            TomeScreen.server("comecar");
            net.minecraft.client.Minecraft.getInstance().setScreen(null);
         });
         face(t, r + w / 2, y + w * 0.32, w * 0.17);
         t.text(r + 8, y + w * 0.66, w - 16, "\"Finalmente alguém abriu na página certa. Prazer, Velino.\"", TomeScreen.INK, 0.95F);
         work(t, r, t.bottom() - 48, w);
         return;
      }

      int c = Math.max(1, Mine.chapter);
      t.title(x, y + 2, (c >= Tale.END ? "" : c + ". ") + Tale.title(c), TomeScreen.GOLD);
      double k = 0.9;
      t.text(x, y + 22, w, Tale.text(c), TomeScreen.INK, (float)k);
      double gy = t.bottom() - 52;
      t.g().fill((int)x, (int)gy, (int)(x + w), (int)gy + 1, t.al(0x80E8C27A));
      String far = Mine.goal != null ? " (" + PortalScreen.far(Mine.goal).replace("Mundo normal, ", "").replace("A Margem, ", "") + ")" : "";
      t.text(x, gy + 5, w, Tale.goal(c) + far, 0xFFFFE6A8, 0.85F);
      if (Tale.need(c) > 1) {
         bar(t, x, t.bottom() - 23, w, Mine.tale.getInt("n") / (double)Tale.need(c), 0xFFCB4F);
      }

      if (Tale.place(c) != null || c == Tale.RIFT) {
         t.button(x, t.bottom() - 16, w, "Mostrar o caminho", 0xFFCB4F, () -> TomeScreen.server("caminho"));
      } else if (c == Tale.MINE || c == Tale.ENGRAVE || c == Tale.CROSS) {
         t.button(x, t.bottom() - 16, w, "Ver no guia", 0xE8A24A, () -> t.flipTo(-1, () -> TomeScreen.guide(c == Tale.MINE ? Guide.RUNITA : c == Tale.ENGRAVE ? Guide.TABLE : Guide.QUILL, 0)));
      }

      if (c >= Tale.FORT) {
         t.button(r, t.bottom() - 34, w, "Ler as Crônicas", 0x3AD096, () -> t.flipTo(1, TomeScreen::toLore));
      }

      t.title(r, y + 2, "Relíquias", TomeScreen.GOLD);
      double cw = w / 5;
      int have = Mine.tale.getInt("reliquias");
      for (int i = 0; i < Rune.ALL.length; i++) {
         Rune u = Rune.ALL[i];
         boolean ok = (have >> i & 1) == 1;
         double cx = r + i % 5 * cw, cy = y + 20 + i / 5 * cw;
         t.g().fill((int)cx, (int)cy, (int)(cx + cw - 2), (int)(cy + cw - 2), t.al(ok ? 0x80000000 | Dust.mix(u.c1, 0, 0.65) : 0x50100420));
         Ui.glyph(t.g(), Mine.drawing(String.valueOf(u.letter)), cx + cw * 0.2, cy + cw * 0.2, cw * 0.5, ok ? u.c1 : 0x3A3050, ok ? u.c2 : 0x5A4E78, t.fade(), 1);
      }

      double ty = y + 26 + cw * 2;
      for (int i = 1; i < Tale.END; i++) { // a trilha dos capitulos
         double px = r + (i - 0.5) * w / (Tale.END - 1);
         int col = i < c ? 0xFF7FE8C0 : i == c ? 0xFFFFCB4F : 0xFF4A3E68;
         t.g().fill((int)px - 2, (int)ty, (int)px + 2, (int)ty + 4, t.al(col));
      }

      t.text(r, ty + 8, w, c >= Tale.END ? "História concluída" : "Capítulo " + c + " de " + (Tale.END - 1) + (Mine.tale.getInt("nulo") == 1 ? ". Nulo está com você" : Mine.tale.getInt("nulo") == 2 ? ". A magia de Nulo é sua" : ""), TomeScreen.SOFT, 0.8F);
      work(t, r, ty + 24, w);
      if (c >= Tale.END) {
         t.button(r, t.bottom() - 16, w, "Jogar de novo", 0x9A5CFF, () -> TomeScreen.server("comecar"));
      } else {
         t.button(r, t.bottom() - 16, w, sure ? "Certeza? Clique de novo" : "Pausar a história", 0x8A7AB8, () -> {
            if (sure) {
               TomeScreen.server("livre");
            }

            sure = !sure;
         });
      }
   }
}
