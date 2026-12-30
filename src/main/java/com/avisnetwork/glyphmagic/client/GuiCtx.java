package com.avisnetwork.glyphmagic.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public final class GuiCtx {
   public final GuiGraphics g;

   public GuiCtx(GuiGraphics g) {
      this.g = g;
   }

   public void fill(int x0, int y0, int x1, int y1, int argb) {
      this.g.fill(x0, y0, x1, y1, argb);
   }

   public void text(Font font, Component text, int x, int y, int color, boolean shadow) {
      this.g.drawString(font, text, x, y, color, shadow);
   }

   public void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
      this.g.drawString(font, text, x, y, color, shadow);
   }

   public void text(Font font, String text, int x, int y, int color, boolean shadow) {
      this.g.drawString(font, text, x, y, color, shadow);
   }

   public void push() {
      this.g.pose().pushPose();
   }

   public void pop() {
      this.g.pose().popPose();
   }

   public void translate(float x, float y) {
      this.g.pose().translate(x, y, 0.0F);
   }

   public void scale(float s) {
      this.g.pose().scale(s, s, 1.0F);
   }

   public void blit(ResourceLocation tex, int x, int y, int w, int h, int u, int v, int uw, int vh, int texW, int texH) {
      this.g.blit(tex, x, y, w, h, u, v, uw, vh, texW, texH);
   }

   public Matrix4f matrix() {
      return this.g.pose().last().pose();
   }

   public int guiWidth() {
      return this.g.guiWidth();
   }

   public int guiHeight() {
      return this.g.guiHeight();
   }

   public void item(ItemStack stack, int x, int y) {
      this.g.renderItem(stack, x, y);
   }

   public void nextLayer() {
      this.g.pose().translate(0.0F, 0.0F, 300.0F);
   }
}
