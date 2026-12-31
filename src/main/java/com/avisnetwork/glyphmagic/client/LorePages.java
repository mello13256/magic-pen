package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Lore;
import com.avisnetwork.glyphmagic.core.Rune;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/** A aba Cronicas: a historia inteira para ler. O sumario fica a esquerda; o texto, a direita. */
final class LorePages {
   private static int story, sheet;

   private LorePages() {
   }

   private static boolean open(Lore.Tale t) {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.player.isCreative() || Lore.open(t, Mine.chapter, Mine.tale.getInt("titas"));
   }

   static void show(int s, int p) {
      story = Math.floorMod(s, Lore.ALL.size());
      sheet = p;
   }

   static boolean scroll(int d) {
      int to = sheet + d;
      if (!open(Lore.ALL.get(story)) || to < 0 || to >= Lore.ALL.get(story).pages().size()) {
         return false;
      }

      sheet = to;
      return true;
   }

   static void render(TomeScreen t) {
      double x = t.left(), y = t.top(), w = t.inner(), r = t.right();
      t.title(x, y + 2, "Crônicas", TomeScreen.GOLD);
      int n = Lore.ALL.size(), read = 0;
      double ch = Math.min(20, (t.bottom() - y - 34) / n);
      for (int i = 0; i < n; i++) {
         Lore.Tale q = Lore.ALL.get(i);
         boolean ok = open(q);
         read += ok ? 1 : 0;
         int k = i;
         double cy = y + 20 + i * ch;
         boolean over = t.spot(x, cy, w, ch - 2, () -> {
            show(k, 0);
            Draw.sound(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.7F);
         });
         t.g().fill((int)x, (int)cy, (int)(x + w), (int)(cy + ch - 2), t.al(i == story ? 0x90204A38 : over ? 0x70305040 : 0x40100420));
         t.g().fill((int)x, (int)cy, (int)x + 2, (int)(cy + ch - 2), t.al(ok ? 0xFF3AD096 : 0xFF4A3E68));
         String s = (i + 1) + ". " + (ok ? q.title() : "Páginas coladas");
         int full = Minecraft.getInstance().font.width(s);
         float z = (float)Math.min(0.9, (w - 10) / full);
         t.g().pose().pushPose();
         t.g().pose().translate(x + 7, cy + (ch - 2) / 2 - 4 * z, 0);
         t.g().pose().scale(z, z, 1);
         t.g().drawString(Minecraft.getInstance().font, s, 0, 0, t.al(i == story ? 0xFFFFFFFF : ok ? TomeScreen.INK : 0xFF7A6EA0), false);
         t.g().pose().popPose();
      }

      t.text(x, t.bottom() - 10, w, read + " de " + n + " capítulos abertos", TomeScreen.SOFT, 0.8F);
      Lore.Tale q = Lore.ALL.get(story);
      if (!open(q)) {
         t.title(r, y + 2, "Páginas coladas", 0xFF7A6EA0);
         t.text(r, y + 30, w, "Estas folhas ainda não querem abrir.\n\n" + Lore.locked(q) + ".", TomeScreen.SOFT, 0.95F);
         return;
      }

      sheet = Math.max(0, Math.min(q.pages().size() - 1, sheet));
      t.title(r, y + 2, q.title(), TomeScreen.GOLD);
      t.text(r, y + 18, w, q.when(), 0xFF7FD8B0, 0.8F);
      double yy = y + 32;
      if (sheet == 0 && q.art().startsWith("i:") && t.fade() > 0.5) {
         String[] l = q.art().substring(2).split(",");
         for (int i = 0; i < l.length; i++) {
            var it = ForgeRegistries.ITEMS.getValue(GlyphMagic.id(l[i]));
            t.g().pose().pushPose();
            t.g().pose().translate(r + w / 2 - l.length * 15 + i * 30 + 3, yy, 0);
            t.g().pose().scale(1.5F, 1.5F, 1);
            t.g().renderItem(new ItemStack(it), 0, 0);
            t.g().pose().popPose();
         }

         yy += 32;
      } else if (sheet == 0 && q.art().startsWith("r:")) {
         double c = w / 10;
         for (int i = 0; i < 10; i++) {
            Ui.rune(t.g(), Rune.ALL[i], r + i * c + 1, yy, c * 0.7);
         }

         yy += c + 8;
      }

      String s = q.pages().get(sheet);
      float k = 0.95F;
      while (k > 0.6F && Minecraft.getInstance().font.split(Component.literal(s), (int)(w / k)).size() * 10 * k > t.bottom() - 20 - yy) {
         k -= 0.05F;
      }

      t.text(r, yy, w, s, TomeScreen.INK, k);
      double by = t.bottom() - 15;
      if (sheet > 0) {
         t.button(r, by, 20, "<", 0x8A7AB8, () -> t.flipTo(-1, () -> sheet--));
      }

      if (q.pages().size() > 1) {
         Ui.center(t.g(), sheet + 1 + " / " + q.pages().size(), r + w / 2, by + 4, t.al(TomeScreen.SOFT), 0.9F);
      }

      if (sheet < q.pages().size() - 1) {
         t.button(r + w - 20, by, 20, ">", 0x3AD096, () -> t.flipTo(1, () -> sheet++));
      } else if (story < n - 1) {
         t.button(r + w - 58, by, 58, "Próximo", 0x3AD096, () -> t.flipTo(1, () -> show(story + 1, 0)));
      }
   }
}
