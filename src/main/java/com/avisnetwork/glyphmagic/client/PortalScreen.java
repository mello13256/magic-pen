package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/** Para onde o portal vai? */
final class PortalScreen extends Screen {
   private final List<CompoundTag> places = new ArrayList<>();
   private final int fixed;
   private EditBox name;
   private boolean done;
   private int scroll;

   PortalScreen(CompoundTag t) {
      super(Component.literal("Para onde?"));
      t.getList("lugares", Tag.TAG_COMPOUND).forEach(x -> this.places.add((CompoundTag)x));
      this.fixed = t.getInt("fixos");
   }

   private static void send(String a, int i, String name) {
      CompoundTag t = new CompoundTag();
      t.putString("a", a);
      t.putInt("i", i);
      t.putString("nome", name);
      Net.toServer("portal", t);
   }

   @Override
   protected void init() {
      this.name = new EditBox(this.font, this.width / 2 - 100, this.height - 62, 140, 18, Component.literal("Nome"));
      this.name.setMaxLength(28);
      this.name.setHint(Component.literal("Nome deste lugar"));
      this.addRenderableWidget(this.name);
      this.addRenderableWidget(Button.builder(Component.literal("Marcar"), b -> {
         this.done = true;
         send("marcar", 0, this.name.getValue());
      }).bounds(this.width / 2 + 44, this.height - 63, 56, 20).build(Ui.Btn::new));
   }

   private int row(double x, double y) {
      int i = (int)Math.floor((y - 58) / 24) + this.scroll;
      return Math.abs(x - this.width / 2.0) < 130 && y >= 58 && y < 58 + 24 * this.rows() && i >= 0 && i < this.places.size() ? i : -1;
   }

   private int rows() {
      return Math.max(2, (this.height - 140) / 24);
   }

   static String far(CompoundTag t) {
      var mc = net.minecraft.client.Minecraft.getInstance();
      String dim = t.getString("dim");
      String d = switch (dim) {
         case "minecraft:overworld" -> "Mundo normal";
         case "minecraft:the_nether" -> "Nether";
         case "minecraft:the_end" -> "End";
         case "glyphmagic:margem" -> "A Margem";
         default -> dim;
      };
      return dim.equals(mc.level.dimension().location().toString()) ? d + ", a " + (int)Math.sqrt(mc.player.distanceToSqr(t.getDouble("x"), t.getDouble("y"), t.getDouble("z"))) + " blocos" : d;
   }

   @Override
   public void render(GuiGraphics g, int mx, int my, float pt) {
      this.renderBackground(g);
      Ui.fx(g, Shade.CIRCLE, this.width / 2.0, this.height / 2.0, this.height * 0.62, 1, 0.16, 0xE43FCB, 0x7FE8C0, 7, 0);
      Ui.center(g, "Para onde o portal vai?", this.width / 2.0, 22, 0xFFFFFFFF, 1.5F);
      int hover = this.row(mx, my);
      for (int k = 0; k < this.rows() && k + this.scroll < this.places.size(); k++) {
         int i = k + this.scroll, y = 58 + k * 24;
         CompoundTag t = this.places.get(i);
         g.fill(this.width / 2 - 130, y, this.width / 2 + 130, y + 21, i == hover ? 0xC04A2470 : 0x90180C28);
         g.fill(this.width / 2 - 130, y, this.width / 2 - 128, y + 21, i < this.fixed ? 0xFFFFCB4F : 0xFFE43FCB);
         g.drawString(this.font, t.getString("nome"), this.width / 2 - 121, y + 7, 0xFFFFFFFF);
         String d = far(t);
         g.drawString(this.font, d, this.width / 2 + (i >= this.fixed ? 108 : 122) - this.font.width(d), y + 7, 0xFFB8A8D0);
         if (i >= this.fixed) {
            g.drawString(this.font, "x", this.width / 2 + 118, y + 6, mx > this.width / 2 + 112 && i == hover ? 0xFFFF6070 : 0xFF806890);
         }
      }

      g.drawCenteredString(this.font, "Marque o lugar onde você está para voltar aqui de qualquer canto do mundo", this.width / 2, this.height - 78, 0xFFC8BCE0);
      super.render(g, mx, my, pt);
   }

   @Override
   public boolean mouseClicked(double x, double y, int b) {
      int i = this.row(x, y);
      if (i >= 0 && b == 0) {
         this.done = true;
         if (i >= this.fixed && x > this.width / 2.0 + 112) {
            send("apagar", i, "");
         } else {
            send("abrir", i, "");
            this.onClose();
         }

         return true;
      }

      return super.mouseClicked(x, y, b);
   }

   @Override
   public boolean mouseScrolled(double x, double y, double d) {
      this.scroll = Math.max(0, Math.min(Math.max(0, this.places.size() - this.rows()), this.scroll - (int)Math.signum(d)));
      return true;
   }

   @Override
   public void removed() {
      if (!this.done) {
         send("cancelar", 0, "");
      }
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }
}
