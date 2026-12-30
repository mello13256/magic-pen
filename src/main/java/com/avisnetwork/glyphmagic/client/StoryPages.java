package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.story.Tale;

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

   static void render(TomeScreen t) {
      double x = t.left(), y = t.top(), w = t.inner(), r = t.right();
      if (!Mine.story) {
         boolean mid = Mine.chapter > 0 && Mine.chapter < Tale.END;
         t.title(x, y + 2, "Modo História", TomeScreen.GOLD);
         t.text(x, y + 24, w, "Oito santuários, oito guardiões e um arquimago que queria apagar a magia do mundo.\n\nVocê começa só com a runa do Fogo e conquista as outras. Os santuários aparecem perto de você, em qualquer mundo.", TomeScreen.INK, 0.95F);
         t.text(x, t.bottom() - 44, w, "Agora você está no modo livre, com as oito runas. Dá para trocar quando quiser: o progresso fica guardado.", TomeScreen.SOFT, 0.8F);
         t.button(x, t.bottom() - 16, w, mid ? "Continuar do capítulo " + Mine.chapter : Mine.chapter >= Tale.END ? "Jogar de novo" : "Começar a história", 0x9A5CFF, () -> {
            TomeScreen.server("comecar");
            net.minecraft.client.Minecraft.getInstance().setScreen(null);
         });
         face(t, r + w / 2, y + w * 0.42, w * 0.20);
         t.text(r + 8, y + w * 0.86, w - 16, "\"Finalmente alguém abriu na página certa. Prazer, Tomé.\"", TomeScreen.INK, 1);
         return;
      }

      int c = Math.max(1, Mine.chapter);
      t.title(x, y + 2, (c >= Tale.END ? "" : c + ". ") + Tale.title(c), TomeScreen.GOLD);
      double yy = y + 24;
      t.text(x, yy, w, Tale.text(c), TomeScreen.INK, 0.9F);
      double gy = t.bottom() - 46;
      t.g().fill((int)x, (int)gy, (int)(x + w), (int)gy + 1, t.al(0x80E8C27A));
      String far = "";
      if (Mine.goal != null) {
         far = " (" + PortalScreen.far(Mine.goal).replace("Mundo normal, ", "") + ")";
      }

      t.text(x, gy + 5, w, Tale.goal(c) + far, 0xFFFFE6A8, 0.85F);
      if (c >= Tale.FIRST && c <= Tale.LAST) {
         t.button(x, t.bottom() - 16, w, "Mostrar o caminho", 0xFFCB4F, () -> TomeScreen.server("caminho"));
      }

      t.title(r, y + 2, "Runas conquistadas", TomeScreen.GOLD);
      double cw = w / 4;
      for (int i = 0; i < 8; i++) {
         Rune u = Rune.ALL[i];
         boolean ok = Mine.knows(u);
         double cx = r + i % 4 * cw, cy = y + 24 + i / 4 * (cw + 8);
         t.g().fill((int)cx, (int)cy, (int)(cx + cw - 3), (int)(cy + cw - 3), t.al(ok ? 0x80000000 | Dust.mix(u.c1, 0, 0.65) : 0x50100420));
         if (ok) {
            Ui.rune(t.g(), u, cx + cw * 0.2, cy + cw * 0.2, cw * 0.52);
         } else {
            Ui.center(t.g(), "?", cx + (cw - 3) / 2, cy + cw * 0.32, t.al(0xFF6A5A90), 1.4F);
         }
      }

      face(t, r + w / 2, y + 48 + cw * 2 + w * 0.17, w * 0.12);
      t.button(r, t.bottom() - 16, w, sure ? "Certeza? Clique de novo" : "Pausar e ir para o modo livre", 0x8A7AB8, () -> {
         if (sure) {
            TomeScreen.server("livre");
         }

         sure = !sure;
      });
   }
}
