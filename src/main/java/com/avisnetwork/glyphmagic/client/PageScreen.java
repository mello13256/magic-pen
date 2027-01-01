package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Uma pagina arrancada, aberta na mao: o video em cima, o desenho das runas e o que a magia faz. */
public final class PageScreen extends Screen {
   private static final int INK = 0x2A1B12, FADED = 0x7A5E44;
   private final Formula f;
   private final boolean fresh;
   private double age;

   public PageScreen(CompoundTag t) {
      super(Component.literal("Página"));
      this.f = Formula.of(t.getString("id"));
      this.fresh = t.getBoolean("nova");
      Mine.load();
      Hud.hush();
      Draw.sound(SoundEvents.BOOK_PAGE_TURN, 0.8F, 1);
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   private static int al(double a, int c) {
      return Math.max(8, (int)(255 * Mth.clamp(a, 0, 1))) << 24 | c;
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.age += Minecraft.getInstance().getDeltaFrameTime() / 20.0;
      if (this.f == null) {
         this.onClose();
         return;
      }

      double in = 1 - Math.pow(1 - Math.min(1, this.age / 0.45), 3);
      g.fill(0, 0, this.width, this.height, (int)(150 * in) << 24 | 0x080410);
      double h = Math.min(this.height - 24, 250), w = h * 0.74, vw = w - 28, vh = vw * 9 / 16;
      g.pose().pushPose();
      g.pose().translate(this.width / 2.0, this.height / 2.0 + (1 - in) * 90, 0);
      g.pose().mulPose(Axis.ZP.rotationDegrees((float)((1 - in) * -9 - 0.8)));
      int x = (int)(-w / 2), y = (int)(-h / 2), r = -x, b = -y;
      sheet(g, x, y, r, b, in);
      double vx = x + 14, vy = y + 13;
      if (!Reel.draw(g, this.f, vx, vy, vw, vh, in)) {
         g.fill((int)vx, (int)vy, (int)(vx + vw), (int)(vy + vh), al(in, 0x1A0E2C));
         Ui.orb(g, this.f, 0, vy + vh / 2, vh * 0.3);
      }

      double ty = vy + vh + 9;
      Ui.center(g, this.f.name, 0, ty, al(in, Dust.mix(this.f.c1(), INK, 0.62)), (float)Math.min(1.35, (w - 20) / this.font.width(this.f.name)));
      int n = this.f.runes.size();
      double z = Math.min(34, h * 0.13), gap = z * 0.62, x0 = -(n * z + (n - 1) * gap) / 2, ry = ty + 17;
      for (int i = 0; i < n; i++) { // as runas se desenham uma depois da outra
         Rune u = this.f.runes.get(i);
         double part = Mth.clamp((this.age % (n * 0.9 + 1.8) - 0.5 - i * 0.9) / 0.8, 0, 1), px = x0 + i * (z + gap);
         g.fill((int)px - 3, (int)ry - 3, (int)(px + z) + 3, (int)(ry + z) + 3, al(in, 0x24162E));
         Ui.glyph(g, Mine.drawing(String.valueOf(u.letter)), px + 3, ry + 3, z - 6, u.c1, u.c2, in, this.age < 0.5 ? 0 : part);
         Ui.center(g, u.title, px + z / 2, ry + z + 6, al(in, FADED), 0.75F);
         if (i < n - 1) {
            Ui.flat(g, this.font, "+", (int)(px + z + gap / 2 - 2), (int)(ry + z / 2 - 4), al(in, FADED));
         }
      }

      double yy = ry + z + 20;
      float k = 0.85F;
      List<FormattedCharSequence> l = this.font.split(Component.literal(this.f.text()), (int)((w - 30) / k));
      for (FormattedCharSequence s : l) {
         g.pose().pushPose();
         g.pose().translate(x + 15, yy, 0);
         g.pose().scale(k, k, 1);
         Ui.flat(g, this.font, s, 0, 0, al(in, INK));
         g.pose().popPose();
         yy += 9.5 * k;
      }

      Ui.center(g, this.fresh ? "Guardada no seu livro" : this.f.cost() + " de mana", 0, b - 15, al(in * 0.85, FADED), 0.75F);
      g.pose().popPose();
      if (this.age > 1.2) {
         Ui.center(g, "Clique para fechar", this.width / 2.0, this.height - 10, al(Math.min(1, this.age - 1.2) * 0.7, 0xC8BCE0), 0.75F);
      }
   }

   /** Papel com a borda rasgada e manchas. */
   private static void sheet(GuiGraphics g, int x, int y, int r, int b, double a) {
      g.fill(x + 3, y + 4, r + 4, b + 5, (int)(110 * a) << 24);
      for (int j = y; j < b; j++) { // a esquerda foi arrancada do livro
         int cut = (int)(2.5 + 2.2 * Math.sin(j * 0.9) * Math.sin(j * 0.37) + 1.4 * Math.sin(j * 2.3));
         double v = (j - y) / (double)(b - y), e = Math.min(1, Math.min(j - y, b - 1 - j) / 9.0);
         int c = Dust.mix(0xC9AC7C, Dust.mix(0xEFE0BE, 0xDFC99C, v), e);
         g.fill(x + cut, j, r, j + 1, al(a, c));
         g.fill(x + cut, j, x + cut + 1, j + 1, al(a, 0xFFF6DC));
         g.fill(r - 2, j, r, j + 1, (int)(40 * a) << 24 | 0x6A4A20);
      }

      for (int i = 0; i < 46; i++) {
         int px = x + 8 + (i * 7919 % Math.max(1, r - x - 12)), py = y + (i * 5147 % Math.max(1, b - y - 2));
         g.fill(px, py, px + 1 + i % 3, py + 1, (int)(26 * a) << 24 | 0x6A4A20);
      }
   }

   @Override
   public boolean mouseClicked(double x, double y, int b) {
      if (this.age > 0.6) {
         this.onClose();
      }

      return true;
   }

   @Override
   public void removed() {
      Reel.drop();
   }
}
