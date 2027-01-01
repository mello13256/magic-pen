package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** Lousa para trocar o desenho de qualquer runa ou dar um desenho proprio a qualquer magia. */
final class PadScreen extends Screen {
   private final Screen back;
   private final String key;
   private final List<double[]> pts = new ArrayList<>();
   private boolean down;
   private String warn = "";
   private Button save;

   PadScreen(Screen back, String key) {
      super(Component.literal("Desenho"));
      this.back = back;
      this.key = key;
   }

   private double size() {
      return Math.min(this.height - 110, this.width * 0.5);
   }

   @Override
   protected void init() {
      int y = this.height - 30, c = this.width / 2;
      this.save = this.addRenderableWidget(Button.builder(Component.literal("Usar este desenho"), b -> {
         Mine.draw(this.key, this.pts);
         Draw.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1);
         this.onClose();
      }).bounds(c - 160, y, 104, 20).build(Ui.Btn::new));
      Button reset = this.addRenderableWidget(Button.builder(Component.literal(this.key.length() == 1 ? "Voltar ao original" : "Tirar o desenho"), b -> {
         Mine.draw(this.key, null);
         this.onClose();
      }).bounds(c - 52, y, 104, 20).build(Ui.Btn::new));
      reset.active = Mine.changed(this.key);
      this.addRenderableWidget(Button.builder(Component.literal("Cancelar"), b -> this.onClose()).bounds(c + 56, y, 104, 20).build(Ui.Btn::new));
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Formula f = Formula.of(this.key);
      int c1 = f == null ? 0xE43FCB : f.c1(), c2 = f == null ? 0xFFFFFF : f.c2();
      Ui.center(g, this.key.length() == 1 ? "Novo desenho para " + Rune.of(this.key.charAt(0)).title : "Desenho para " + Mine.title(this.key), this.width / 2.0, 12, 0xFFFFFFFF, 1.4F);
      Ui.center(g, "Risque de uma vez só, sem soltar o botão", this.width / 2.0, 30, 0xFFB8A8D0, 1);
      double s = this.size(), x = this.width / 2.0 - s / 2, y = 44;
      g.fill((int)x, (int)y, (int)(x + s), (int)(y + s), 0xE0100620);
      g.renderOutline((int)x, (int)y, (int)s, (int)s, 0xFFE8C27A);
      Ui.fx(g, Shade.CIRCLE, this.width / 2.0, y + s / 2, s * 0.48, 1, 0.10, c1, c2, 8, 0);
      if (this.pts.isEmpty()) {
         Ui.glyph(g, Mine.drawing(this.key), x + s * 0.2, y + s * 0.2, s * 0.6, c1, c2, 0.35, Math.min(1, Fxs.time(pt) % 2.6 / 1.6));
      } else {
         Ui.path(g, this.pts, 7, c1, c2 == c1 ? 0xFFFFFF : c2, 1);
      }

      this.save.active = !this.down && this.pts.size() > 3 && this.warn.isEmpty();
      Ui.center(g, this.warn, this.width / 2.0, y + s + 6, 0xFFFF8A9A, 1);
      super.render(g, mx, my, pt);
   }

   private boolean inside(double x, double y) {
      return Math.abs(x - this.width / 2.0) < this.size() / 2 && y > 44 && y < 44 + this.size();
   }

   @Override
   public boolean mouseClicked(double x, double y, int b) {
      if (b == 0 && this.inside(x, y)) {
         this.down = true;
         this.warn = "";
         this.pts.clear();
         this.pts.add(new double[]{x, y});
         return true;
      }

      return super.mouseClicked(x, y, b);
   }

   @Override
   public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
      if (this.down) {
         double[] l = this.pts.get(this.pts.size() - 1);
         if (this.inside(x, y) && Math.hypot(l[0] - x, l[1] - y) > 1) {
            this.pts.add(new double[]{x, y});
         }

         return true;
      }

      return super.mouseDragged(x, y, b, dx, dy);
   }

   @Override
   public boolean mouseReleased(double x, double y, int b) {
      if (this.down) {
         this.down = false;
         if (this.pts.size() > 3) {
            String other = Mine.clash(this.key, this.pts);
            this.warn = other == null ? "" : "Parecido demais com " + other + ". Tente outro.";
         }

         return true;
      }

      return super.mouseReleased(x, y, b);
   }

   @Override
   public void onClose() {
      Minecraft.getInstance().setScreen(this.back);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
