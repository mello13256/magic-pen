package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.story.Tale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** A cela de Nulo: ouvir e decidir. */
final class ChoiceScreen extends Screen {
   private double age;
   private int line;

   ChoiceScreen() {
      super(Component.literal("Nulo"));
   }

   private int over(double mx, double my) {
      if (this.line < Tale.MEET.length - 1 || Math.abs(my - (this.height - 57)) > 25) {
         return 0;
      }

      double x = mx - this.width / 2.0;
      return x > -154 && x < -4 ? 1 : x > 4 && x < 154 ? 2 : 0;
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.age += this.minecraft.getDeltaFrameTime();
      this.renderBackground(g);
      double cx = this.width / 2.0, cy = this.height * 0.34, r = this.height * 0.17;
      Ui.fx(g, Shade.CIRCLE, cx, cy, r * 1.9, 1, 0.45, 0xDADAF0, 0x8A4CFF, 8, 0);
      Ui.fx(g, Shade.GHOST, cx, cy, r * 1.5, 1, 1, 0xDADAF0, 0x8A4CFF, 0, 0);
      Ui.center(g, "Nulo", cx, 14, 0xFFDADAF0, 1.6F);
      String s = Tale.MEET[this.line];
      int n = (int)Math.min(s.length(), this.age * 1.6), y = (int)(this.height * 0.60);
      g.fill(this.width / 2 - 158, y - 5, this.width / 2 + 158, y + 28, 0xB0100818);
      for (net.minecraft.util.FormattedCharSequence l : this.font.split(Component.literal(s.substring(0, n)), Math.min(300, this.width - 40))) {
         g.drawCenteredString(this.font, l, (int)cx, y, 0xFFF2ECFF);
         y += 11;
      }

      if (this.line < Tale.MEET.length - 1) {
         if (n >= s.length()) {
            g.drawCenteredString(this.font, "clique para continuar", (int)cx, this.height - 30, 0xFFA89CCB);
         }

         return;
      }

      int o = this.over(mx, my);
      this.option(g, -154, Tale.FREE, Tale.FREE_TEXT, 0xFFCB4F, o == 1);
      this.option(g, 4, Tale.TAKE, Tale.TAKE_TEXT, 0x8A4CFF, o == 2);
   }

   private void option(GuiGraphics g, int x, String a, String b, int c, boolean on) {
      int x0 = this.width / 2 + x, y0 = this.height - 82;
      g.fill(x0, y0, x0 + 150, y0 + 50, 0xE0000000 | Dust.mix(c, 0x0C0418, on ? 0.55 : 0.82));
      g.renderOutline(x0, y0, 150, 50, 0xFF000000 | Dust.mix(c, 0xFFFFFF, on ? 0.5 : 0.1));
      Ui.center(g, a, x0 + 75, y0 + 7, 0xFFFFFFFF, 1.1F);
      int y = y0 + 22;
      for (net.minecraft.util.FormattedCharSequence l : this.font.split(Component.literal(b), 138)) {
         g.drawCenteredString(this.font, l, x0 + 75, y, 0xFFC8BCE0);
         y += 10;
      }
   }

   @Override
   public boolean mouseClicked(double x, double y, int b) {
      if (this.line < Tale.MEET.length - 1) {
         if (this.age * 1.6 < Tale.MEET[this.line].length()) {
            this.age = 9999;
         } else {
            this.line++;
            this.age = 0;
            Draw.sound(SoundEvents.SOUL_ESCAPE, 0.8F, 1.5F);
         }

         return true;
      }

      int o = this.over(x, y);
      if (o > 0) {
         CompoundTag t = new CompoundTag();
         t.putString("a", "escolher");
         t.putInt("v", o);
         Net.toServer("historia", t);
         this.onClose();
      }

      return true;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
