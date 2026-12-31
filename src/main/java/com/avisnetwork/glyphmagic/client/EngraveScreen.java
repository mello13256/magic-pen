package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.world.Engrave;
import com.avisnetwork.glyphmagic.world.EngraveMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;

/** A mesa de gravacao: a tecla acende, voce acerta, a magia entra. Ganancia quebra item. */
public final class EngraveScreen extends AbstractContainerScreen<EngraveMenu> {
   private static final int GOOD = 0xFF5FE0A0, WEAK = 0xFFE8B84A, BAD = 0xFFE0405A;
   private static final String[] HINT = {"Item", "Esfera", "Material", "Lacre (opcional)"};
   private int[] order = new int[0];
   private int at, sentKeys, sentCracks, held = -1;
   private boolean playing;
   private double left = 1, limit = 1, pop, hurt, ready;
   private String result = "";
   private int resultColor = 0xFFFFFFFF;
   private double resultAge = 999;

   public EngraveScreen(EngraveMenu m, Inventory inv, Component title) {
      super(m, inv, title);
      this.imageWidth = 176;
      this.imageHeight = 190;
      this.inventoryLabelY = 97;
      this.titleLabelY = 7;
   }

   /** O servidor sorteou a ordem das teclas. */
   void begin(CompoundTag t) {
      this.order = t.getIntArray("teclas");
      this.at = this.sentKeys = this.sentCracks = 0;
      this.playing = true;
      this.result = "";
      this.resultAge = 999;
      this.ready = 26;
      this.time();
   }

   void done(CompoundTag t) {
      this.playing = false;
      this.resultAge = 0;
      int r = t.getInt("r"), f = t.getInt("f");
      this.result = r == 0 ? "Gravou! Força " + f + " (" + Engrave.rank(f).toLowerCase() + ")" : r == 1 ? "Falhou. A esfera se apagou" : t.getString("item") + " quebrou!";
      this.resultColor = r == 0 ? GOOD : r == 1 ? WEAK : BAD;
      this.hurt = r == 2 ? 1 : 0;
      this.pop = r == 0 ? 1 : 0;
   }

   private void time() {
      this.limit = this.left = Math.max(11, 32 - this.at * 0.8); // em ticks: comeca folgado e aperta
   }

   private void click(int id) {
      this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
   }

   private void press(int key) {
      boolean ok = this.at < this.order.length && this.order[this.at] == key;
      this.click(key < 0 ? EngraveMenu.MISS : EngraveMenu.KEY + key);
      this.at++;
      if (ok) {
         this.sentKeys++;
         this.pop = 1;
      } else {
         this.sentCracks++;
         this.hurt = 1;
      }

      this.time();
      if (this.sentCracks >= Engrave.CRACKS || this.sentKeys >= Engrave.MOST) {
         this.playing = false; // o servidor responde com o resultado
      }
   }

   @Override
   public boolean keyReleased(int key, int scan, int mod) {
      if (key == this.held) {
         this.held = -1;
      }

      return super.keyReleased(key, scan, mod);
   }

   @Override
   public boolean keyPressed(int key, int scan, int mod) {
      boolean again = key == this.held; // tecla segurada repete sozinha: isso nao pode contar como erro
      this.held = key;
      if (again && key != GLFW.GLFW_KEY_ESCAPE) {
         return true;
      }

      if (this.playing) {
         if (key == GLFW.GLFW_KEY_ESCAPE) {
            return super.keyPressed(key, scan, mod);
         }

         if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER) {
            if (this.sentKeys >= Engrave.MIN) {
               this.playing = false;
               this.click(EngraveMenu.SEAL);
            }

            return true;
         }

         String n = GLFW.glfwGetKeyName(key, scan); // pela letra impressa: vale em qualquer teclado
         if (n == null && key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            n = String.valueOf((char)key);
         }

         int k = n == null || n.length() != 1 ? -1 : Engrave.KEYS.indexOf(Character.toUpperCase(n.charAt(0)));
         if (k >= 0 && this.ready <= 0) {
            this.press(k);
         }

         return true; // E nao fecha, Q nao joga item fora
      }

      if (key != GLFW.GLFW_KEY_ESCAPE && (this.menu.phase() == EngraveMenu.PLAY || this.resultAge < 16)) {
         return true; // o dedo ainda esta no ritmo: E nao pode fechar a mesa logo depois do fim
      }

      if (key == GLFW.GLFW_KEY_ENTER && this.menu.missing() == null) {
         this.click(EngraveMenu.START);
         return true;
      }

      return super.keyPressed(key, scan, mod);
   }

   /** So para as fotos dos testes. */
   void demo(boolean right) {
      if (this.playing && this.ready <= 0) {
         this.press(right ? this.order[this.at] : -1);
      }
   }

   private boolean over(int x, int y, int w, int h, double mx, double my) {
      return mx >= this.leftPos + x && mx < this.leftPos + x + w && my >= this.topPos + y && my < this.topPos + y + h;
   }

   @Override
   public boolean mouseClicked(double x, double y, int b) {
      if (b == 0 && this.over(82, 76, 86, 16, x, y)) {
         if (this.playing && this.sentKeys >= Engrave.MIN) {
            this.playing = false;
            this.click(EngraveMenu.SEAL);
            return true;
         }

         if (!this.playing && this.menu.phase() == EngraveMenu.IDLE && this.menu.missing() == null) {
            Draw.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F, 0.4F);
            this.click(EngraveMenu.START);
            return true;
         }
      }

      return this.playing || super.mouseClicked(x, y, b);
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      double dt = this.minecraft.getDeltaFrameTime();
      this.pop = Math.max(0, this.pop - dt * 0.18);
      this.hurt = Math.max(0, this.hurt - dt * 0.12);
      this.resultAge += dt;
      if (this.playing) {
         if (this.ready > 0) {
            this.ready -= dt;
         } else if ((this.left -= dt) <= 0) {
            this.press(-1);
         }
      }

      this.renderBackground(g);
      super.render(g, mx, my, pt);
      if (!this.playing) {
         this.renderTooltip(g, mx, my);
         if (this.hoveredSlot != null && this.hoveredSlot.index < 4 && !this.hoveredSlot.hasItem()) {
            g.renderTooltip(this.font, Component.literal(HINT[this.hoveredSlot.index]), mx, my);
         }
      }
   }

   @Override
   protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
      int x = this.leftPos + (int)(Math.sin(Fxs.time(pt) * 70) * this.hurt * 4), y = this.topPos;
      g.fillGradient(x, y, x + this.imageWidth, y + this.imageHeight, 0xF01A1030, 0xF00E0820);
      g.renderOutline(x, y, this.imageWidth, this.imageHeight, 0xFFE8C27A);
      g.renderOutline(x + 2, y + 2, this.imageWidth - 4, this.imageHeight - 4, 0x60E8C27A);
      for (Slot s : this.menu.slots) {
         boolean mine = s.index < 4;
         g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, mine ? 0xFF4A3470 : 0xFF2A1D44);
         g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF120A22);
      }

      Formula f = this.menu.formula();
      int c1 = f == null ? 0x6A5A90 : f.c1(), c2 = f == null ? 0xB8A8D0 : f.c2();
      Ui.fx(g, Shade.CIRCLE, x + 125, y + 41, 34 + this.pop * 5, 1, this.playing ? 0.75 : 0.35, c1, c2, 5, 0);
      if (this.playing) {
         this.game(g, x, y, c1, c2);
      } else if (this.resultAge < 90) {
         float k = (float)Math.min(1, 84.0 / this.font.width(this.result));
         Ui.center(g, this.result, x + 125, y + 37, this.resultColor, k * (float)(1 + this.pop * 0.2));
      } else if (f != null) {
         Ui.orb(g, f, x + 125, y + 38, 9);
         Ui.center(g, f.name, x + 125, y + 58, 0xFF000000 | Dust.mix(c1, 0xFFFFFF, 0.45), (float)Math.min(0.9, 84.0 / this.font.width(f.name)));
      }

      this.bar(g, x, y);
      String no = this.menu.missing();
      boolean on = this.playing ? this.sentKeys >= Engrave.MIN : no == null && this.menu.phase() == EngraveMenu.IDLE, over = this.over(82, 76, 86, 16, mx, my);
      g.fill(x + 82, y + 76, x + 168, y + 92, 0xFF000000 | Dust.mix(this.playing ? 0xFFCB4F : c1, 0x0C0418, on ? over ? 0.35 : 0.6 : 0.88));
      g.renderOutline(x + 82, y + 76, 86, 16, on ? 0xFFE8C27A : 0xFF4A3A66);
      Ui.center(g, this.playing ? "Selar (espaço)" : "Gravar", x + 125, y + 80, on ? 0xFFFFFFFF : 0xFF7A6A9A, 0.95F);
   }

   private void game(GuiGraphics g, int x, int y, int c1, int c2) {
      int cx = x + 125, cy = y + 37;
      if (this.ready > 0) {
         Ui.center(g, this.ready > 13 ? "Prepare" : "Já!", cx, cy, 0xFFFFFFFF, 1.6F);
         return;
      }

      for (int i = 2; i >= 1; i--) { // as proximas, menores e mais apagadas
         if (this.at + i < this.order.length) {
            Ui.center(g, String.valueOf(Engrave.KEYS.charAt(this.order[this.at + i])), cx + 11 + i * 12, cy + 2, i == 1 ? 0xFFE4DCF4 : 0xA0C8BCE0, i == 1 ? 1.2F : 1.0F);
         }
      }

      double q = Math.max(0, this.left / this.limit);
      int half = (int)(13 + this.pop * 3);
      int edge = q > 0.45 ? 0xFFFFFFFF : q > 0.2 ? WEAK : BAD;
      g.fill(cx - half - 8, cy - half + 3, cx + half - 8, cy + half + 3, this.hurt > 0.4 ? 0xE0701830 : 0xE0241640);
      g.renderOutline(cx - half - 8, cy - half + 3, half * 2, half * 2, edge);
      if (this.at < this.order.length) {
         Ui.center(g, String.valueOf(Engrave.KEYS.charAt(this.order[this.at])), cx - 7.5, cy - 5, 0xFFFFFFFF, 2.1F);
      }

      g.fill(cx - 42, cy + 20, cx + 42, cy + 37, 0xE0140A28);
      g.fill(cx - 40, cy + 21, cx + 40, cy + 24, 0xFF2A1D44);
      g.fill(cx - 40, cy + 21, cx - 40 + (int)(80 * q), cy + 24, edge);
      Ui.center(g, "Força " + Engrave.strength(this.sentKeys, this.menu.unstable()), cx - 17, y + 63, 0xFFFFFFFF, 0.85F);
      for (int i = 0; i < Engrave.CRACKS; i++) {
         g.drawString(this.font, "x", cx + 14 + i * 9, y + 63, i < this.sentCracks ? BAD : 0xFF6A5A90);
      }
   }

   /** Verde funciona, amarelo falha, vermelho quebra. */
   private void bar(GuiGraphics g, int x, int y) {
      double[] o = this.playing ? this.live() : this.menu.odds(this.menu.phase() == EngraveMenu.PLAY ? 0 : Engrave.MIN);
      int bx = x + 8, by = y + 74, w = 66;
      if (o == null) {
         return;
      }

      int a = (int)Math.round(w * o[0]), b = (int)Math.round(w * o[1]);
      g.fill(bx - 1, by - 1, bx + w + 1, by + 7, 0xFF0C0616);
      g.fill(bx, by, bx + a, by + 6, GOOD);
      g.fill(bx + a, by, bx + a + b, by + 6, WEAK);
      g.fill(bx + a + b, by, bx + w, by + 6, BAD);
      String[] s = {Math.round(o[0] * 100) + "%", Math.round(o[1] * 100) + "%", Math.round(o[2] * 100) + "%"};
      int[] c = {GOOD, WEAK, BAD};
      for (int i = 0; i < 3; i++) {
         Ui.center(g, s[i], bx + 11 + i * 22, by + 10, c[i], 0.85F);
      }
   }

   private double[] live() {
      Formula f = this.menu.formula();
      return f == null ? null : Engrave.odds(Engrave.item(this.menu.item()), Engrave.material(this.menu.slots.get(2).getItem()), f.level(), this.sentKeys, this.sentCracks, this.menu.unstable(), this.menu.sealed());
   }

   @Override
   protected void renderLabels(GuiGraphics g, int mx, int my) {
      g.drawString(this.font, "Mesa de Gravação", 8, 7, 0xFFE8C27A, false);
      String no = this.menu.missing();
      if (!this.playing && no != null && this.resultAge > 90) {
         int n = this.font.width(no);
         g.pose().pushPose();
         g.pose().translate(8, 97, 0);
         float k = Math.min(0.9F, 160.0F / n);
         g.pose().scale(k, k, 1);
         g.drawString(this.font, no, 0, 0, 0xFFC8BCE0, false);
         g.pose().popPose();
      } else {
         String s = this.playing ? "Verde grava, amarelo falha, vermelho quebra" : "";
         g.pose().pushPose();
         g.pose().translate(8, 97, 0);
         g.pose().scale(0.68F, 0.68F, 1);
         g.drawString(this.font, s, 0, 0, 0xFFA89CCB, false);
         g.pose().popPose();
      }
   }
}
