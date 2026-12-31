package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Guide;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.world.Engrave;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraftforge.registries.ForgeRegistries;

/** A aba Guia: assuntos na pagina da esquerda; crafts, criaturas e explicacao na da direita. */
final class GuidePages {
   private static int topic, sheet;
   private static final Map<String, LivingEntity> MOBS = new HashMap<>();
   private static Object world;

   private GuidePages() {
   }

   static void open(int t, int s) {
      topic = Math.floorMod(t, Guide.ALL.size());
      sheet = Math.max(0, Math.min(Guide.ALL.get(topic).pages().size() - 1, s));
   }

   /** Rolar a rodinha passa a pagina do assunto. */
   static boolean scroll(int d) {
      int to = sheet + d;
      if (to < 0 || to >= Guide.ALL.get(topic).pages().size()) {
         return false;
      }

      sheet = to;
      return true;
   }

   private static ItemStack stack(String id) {
      ResourceLocation r = id.contains(":") ? new ResourceLocation(id) : GlyphMagic.id(id);
      var i = ForgeRegistries.ITEMS.getValue(r);
      return i == null ? ItemStack.EMPTY : id.equals("magic_orb") ? com.avisnetwork.glyphmagic.world.OrbItem.of("FF") : new ItemStack(i);
   }

   static void render(TomeScreen t) {
      double x = t.left(), y = t.top(), w = t.inner(), r = t.right();
      t.title(x, y + 2, "Guia", TomeScreen.GOLD);
      int rows = (Guide.ALL.size() + 1) / 2;
      double cw = w / 2, ch = Math.min(26, (t.bottom() - y - 20) / rows);
      for (int i = 0; i < Guide.ALL.size(); i++) {
         Guide.Topic q = Guide.ALL.get(i);
         int n = i;
         double cx = x + i / rows * cw, cy = y + 20 + i % rows * ch;
         boolean over = t.spot(cx, cy, cw - 2, ch - 2, () -> {
            open(n, 0);
            Draw.sound(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.7F);
         });
         t.g().fill((int)cx, (int)cy, (int)(cx + cw - 2), (int)(cy + ch - 2), t.al(i == topic ? 0x90704A20 : over ? 0x70503080 : 0x40100420));
         if (i == topic) {
            t.g().renderOutline((int)cx, (int)cy, (int)(cw - 2), (int)(ch - 2), t.al(TomeScreen.GOLD));
         }

         double iy = cy + (ch - 2 - 16) / 2;
         if (t.fade() > 0.5) {
            t.g().renderItem(stack(q.icon()), (int)cx + 2, (int)Math.round(iy));
         }

         int full = Minecraft.getInstance().font.width(q.name());
         float k = (float)Math.min(0.9, (cw - 25) / full);
         t.g().pose().pushPose();
         t.g().pose().translate(cx + 21, cy + (ch - 2) / 2 - 4 * k, 0);
         t.g().pose().scale(k, k, 1);
         Ui.flat(t.g(), Minecraft.getInstance().font, q.name(), 0, 0, t.al(i == topic ? 0xFFFFFFFF : TomeScreen.INK));
         t.g().pose().popPose();
      }

      Guide.Topic q = Guide.ALL.get(topic);
      Guide.Page p = q.pages().get(sheet);
      t.title(r, y + 2, p.title(), TomeScreen.GOLD);
      double yy = y + 20 + art(t, p.art(), r, y + 20, w), foot = q.pages().size() > 1 ? 20 : 2;
      float k = 0.9F;
      while (k > 0.6F && Minecraft.getInstance().font.split(Component.literal(p.text()), (int)(w / k)).size() * 10 * k > t.bottom() - foot - yy) {
         k -= 0.05F;
      }

      t.text(r, yy, w, p.text(), TomeScreen.INK, k);
      if (q.pages().size() > 1) {
         double by = t.bottom() - 15;
         if (sheet > 0) {
            t.button(r, by, 20, "<", 0x8A7AB8, () -> t.flipTo(-1, () -> sheet--));
         }

         Ui.center(t.g(), sheet + 1 + " / " + q.pages().size(), r + w / 2, by + 4, t.al(TomeScreen.SOFT), 0.9F);
         if (sheet < q.pages().size() - 1) {
            t.button(r + w - 20, by, 20, ">", 0xFFCB4F, () -> t.flipTo(1, () -> sheet++));
         }
      }
   }

   // ---- desenhos ----

   /** Desenha o que a pagina pede e devolve a altura usada. */
   private static double art(TomeScreen t, String art, double x, double y, double w) {
      if (art.isEmpty()) {
         return 2;
      }

      String[] l = art.substring(2).split(",");
      double time = Fxs.time(0);
      switch (art.charAt(0)) {
         case 'r' -> {
            recipe(t, l[(int)(time / 2.4) % l.length], x + w / 2, y + 30);
            return 76;
         }
         case 'i' -> {
            double gap = Math.min(24, w / l.length);
            String name = null;
            for (int i = 0; i < l.length; i++) {
               ItemStack s = stack(l[i]);
               int sx = (int)(x + w / 2 + (i - l.length / 2.0) * gap + (gap - 18) / 2), sy = (int)y + 2;
               if (slot(t, s, sx, sy, l.length == 1)) {
                  name = s.getHoverName().getString();
               }
            }

            Ui.center(t.g(), name != null ? name : l.length == 1 ? stack(l[0]).getHoverName().getString() : "", x + w / 2, y + 24, t.al(TomeScreen.SOFT), 0.8F);
            return 37;
         }
         case 'm' -> {
            LivingEntity e = mob(l[0]);
            Ui.fx(t.g(), Shade.CIRCLE, x + w / 2, y + 32, 36, 1, t.fade() * 0.5, 0x8A5CFF, 0xE8D8FF, 7, 0);
            if (e != null && t.fade() > 0.5) {
               e.tickCount = (int)(time * 20);
               int size = (int)Math.min(40, 46 / Math.max(e.getBbHeight(), e.getBbWidth()));
               int foot = (int)(y + 32 + e.getBbHeight() * size / 2);
               if (e.getType() == com.avisnetwork.glyphmagic.world.Things.NACAR.get()) { // comprida demais para caber inteira
                  size = 9;
                  foot = (int)y + 42;
               }

               t.g().enableScissor((int)x - 4, (int)y - 6, (int)(x + w) + 4, (int)y + 72);
               InventoryScreen.renderEntityInInventoryFollowsMouse(t.g(), (int)(x + w / 2), foot, size, (float)(x + w / 2 - t.mouseX()), (float)(y + 20 - t.mouseY()), e);
               t.g().flush(); // o VulkanMod guarda o recorte ate o proximo despejo
               t.g().disableScissor();
            }

            return 72;
         }
         case 's' -> {
            for (int i = 0; i < 2; i++) {
               double cx = x + w * (0.27 + 0.46 * i);
               Ui.fx(t.g(), Shade.CIRCLE, cx, y + 22, 24, 1, t.fade() * 0.45, com.avisnetwork.glyphmagic.magic.Regalia.GREEN, com.avisnetwork.glyphmagic.magic.Regalia.PALE, 5, 0);
               Ui.glyph(t.g(), com.avisnetwork.glyphmagic.recognizer.RuneShapes.points(i == 0 ? com.avisnetwork.glyphmagic.recognizer.RuneShapes.COROA : com.avisnetwork.glyphmagic.recognizer.RuneShapes.LACO), cx - 13, y + 9, 26, com.avisnetwork.glyphmagic.magic.Regalia.GREEN, com.avisnetwork.glyphmagic.magic.Regalia.PALE, t.fade(), Math.min(1, time % 3 / 1.6));
               Ui.center(t.g(), i == 0 ? "Coroa: o elmo" : "Laço: tudo", cx, y + 50, t.al(TomeScreen.SOFT), 0.8F);
            }

            return 64;
         }
         case 't' -> {
            String keys = Engrave.KEYS;
            int now = (int)(time * 1.6) % keys.length();
            for (int i = 0; i < keys.length(); i++) {
               int kx = (int)(x + w / 2 + (i % 5 - 2) * 20), ky = (int)y + 11 + i / 5 * 20;
               t.g().fill(kx - 8, ky - 8, kx + 9, ky + 9, t.al(i == now ? 0xFF6A3FC0 : 0xB0140A28));
               t.g().renderOutline(kx - 8, ky - 8, 17, 17, t.al(i == now ? 0xFFFFFFFF : 0x80807098));
               Ui.center(t.g(), String.valueOf(keys.charAt(i)), kx + 1, ky - 4, t.al(0xFFFFFFFF), 1);
            }

            return 46;
         }
         case 'o' -> {
            Rune[][] pairs = {{Rune.FOGO, Rune.GELO}, {Rune.RAIO, Rune.TERRA}, {Rune.LUZ, Rune.SOMBRA}, {Rune.VENTO, Rune.METAL}, {Rune.ARCANO, Rune.SANGUE}};
            for (int i = 0; i < pairs.length; i++) {
               double cy = y + 2 + i * 17;
               t.g().fill((int)x, (int)cy, (int)(x + w), (int)cy + 15, t.al(0x50100420));
               for (int k = 0; k < 2; k++) {
                  Rune u = pairs[i][k];
                  double cx = x + w * (k == 0 ? 0.05 : 0.57);
                  Ui.glyph(t.g(), Mine.drawing(String.valueOf(u.letter)), cx, cy + 2, 11, u.c1, u.c2, t.fade(), 1);
                  t.text(cx + 17, cy + 4, 80, u.title, 0xFF000000 | Dust.mix(u.c1, 0xFFFFFF, 0.5), 0.85F);
               }

               Ui.center(t.g(), "x", x + w * 0.5, cy + 3, t.al(TomeScreen.SOFT), 0.9F);
            }

            return 92;
         }
         default -> {
            return 2;
         }
      }
   }

   private static LivingEntity mob(String id) {
      Minecraft mc = Minecraft.getInstance();
      if (world != mc.level) { // trocou de mundo: as criaturas antigas nao servem mais
         MOBS.clear();
         world = mc.level;
      }

      return MOBS.computeIfAbsent(id, k -> {
         var type = ForgeRegistries.ENTITY_TYPES.getValue(GlyphMagic.id(k));
         Entity e = type == null ? null : type.create(mc.level);
         return e instanceof LivingEntity v ? v : null;
      });
   }

   /** Quadradinho com um item. Clicar num item que tem assunto proprio leva ate ele. */
   private static boolean slot(TomeScreen t, ItemStack s, int x, int y, boolean gold) {
      t.g().fill(x, y, x + 18, y + 18, t.al(0xD0140A28));
      t.g().renderOutline(x, y, 18, 18, t.al(gold ? TomeScreen.GOLD : 0x80E8C27A));
      if (s.isEmpty()) {
         return false;
      }

      if (t.fade() > 0.5) {
         t.g().renderItem(s, x + 1, y + 1);
         t.g().renderItemDecorations(Minecraft.getInstance().font, s, x + 1, y + 1);
      }

      ResourceLocation id = ForgeRegistries.ITEMS.getKey(s.getItem());
      int to = id != null && id.getNamespace().equals(GlyphMagic.MODID) ? Guide.about(id.getPath()) : -1;
      return t.spot(x, y, 18, 18, () -> {
         if (to >= 0 && (to != topic || !TomeScreen.guide())) {
            t.flipTo(1, () -> {
               TomeScreen.toGuide();
               open(to, 0);
            });
         }
      });
   }

   private static ItemStack turn(Ingredient i) {
      ItemStack[] l = i.getItems();
      return l.length == 0 ? ItemStack.EMPTY : l[(int)(Fxs.time(0) / 1.2) % l.length];
   }

   /** Uma receita desenhada: bancada, fornalha ou mesa de ferraria. O centro da grade fica em cy. */
   static void recipe(TomeScreen t, String id, double cx, double cy) {
      Minecraft mc = Minecraft.getInstance();
      Recipe<?> r = mc.level.getRecipeManager().byKey(GlyphMagic.id(id)).orElse(null);
      if (r == null) {
         return;
      }

      List<ItemStack> in = new ArrayList<>();
      int cols = 3, rows = 3;
      ItemStack tool = ItemStack.EMPTY;
      String note = "";
      if (r instanceof ShapedRecipe s) {
         for (int i = 0; i < 9; i++) {
            in.add(i % 3 < s.getWidth() && i / 3 < s.getHeight() ? turn(s.getIngredients().get(i % 3 + i / 3 * s.getWidth())) : ItemStack.EMPTY);
         }
      } else if (r instanceof ShapelessRecipe s) {
         for (int i = 0; i < 9; i++) {
            in.add(i < s.getIngredients().size() ? turn(s.getIngredients().get(i)) : ItemStack.EMPTY);
         }

         note = " (qualquer ordem)";
      } else if (r instanceof AbstractCookingRecipe s) {
         cols = rows = 1;
         in.add(turn(s.getIngredients().get(0)));
         tool = r.getToastSymbol();
      } else if (r instanceof SmithingRecipe) {
         rows = 1;
         in.add(stack("lacre"));
         in.add(stack(id.replace("nulita_", "estelita_")));
         in.add(stack("nulita_lingote"));
         tool = new ItemStack(Items.SMITHING_TABLE);
      } else {
         return;
      }

      ItemStack out = r.getResultItem(mc.level.registryAccess());
      int wide = cols * 19 + 38, x0 = (int)(cx - wide / 2.0), y0 = (int)(cy - rows * 19 / 2.0);
      String name = null;
      for (int i = 0; i < in.size(); i++) {
         if (slot(t, in.get(i), x0 + i % cols * 19, y0 + i / cols * 19, false)) {
            name = in.get(i).getHoverName().getString();
         }
      }

      int ax = x0 + cols * 19 + 4, ay = (int)cy;
      if (!tool.isEmpty() && t.fade() > 0.5) {
         t.g().renderItem(tool, (int)cx - 8, y0 - 21);
      }

      t.g().fill(ax, ay - 1, ax + 7, ay + 1, t.al(TomeScreen.GOLD)); // seta
      for (int i = 0; i < 4; i++) {
         t.g().fill(ax + 6 + i, ay - 4 + i, ax + 7 + i, ay + 4 - i, t.al(TomeScreen.GOLD));
      }

      if (slot(t, out, x0 + cols * 19 + 18, ay - 9, true)) {
         name = out.getHoverName().getString();
      }

      Ui.center(t.g(), name != null ? name : out.getHoverName().getString() + note, cx, cy + 33, t.al(name != null ? 0xFFFFFFFF : TomeScreen.SOFT), 0.8F);
   }
}
