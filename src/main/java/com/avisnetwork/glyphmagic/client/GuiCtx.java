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
      this.g.m_280509_(x0, y0, x1, y1, argb);
   }

   public void text(Font font, Component text, int x, int y, int color, boolean shadow) {
      this.g.m_280614_(font, text, x, y, color, shadow);
   }

   public void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
      this.g.m_280649_(font, text, x, y, color, shadow);
   }

   public void text(Font font, String text, int x, int y, int color, boolean shadow) {
      this.g.m_280056_(font, text, x, y, color, shadow);
   }

   public void push() {
      this.g.m_280168_().m_85836_();
   }

   public void pop() {
      this.g.m_280168_().m_85849_();
   }

   public void translate(float x, float y) {
      this.g.m_280168_().m_252880_(x, y, 0.0F);
   }

   public void scale(float s) {
      this.g.m_280168_().m_85841_(s, s, 1.0F);
   }

   public void blit(ResourceLocation tex, int x, int y, int w, int h, int u, int v, int uw, int vh, int texW, int texH) {
      this.g.m_280411_(tex, x, y, w, h, u, v, uw, vh, texW, texH);
   }

   public Matrix4f matrix() {
      return this.g.m_280168_().m_85850_().m_252922_();
   }

   public int guiWidth() {
      return this.g.m_280182_();
   }

   public int guiHeight() {
      return this.g.m_280206_();
   }

   public void item(ItemStack stack, int x, int y) {
      this.g.m_280480_(stack, x, y);
   }

   public void nextLayer() {
      this.g.m_280168_().m_252880_(0.0F, 0.0F, 300.0F);
   }
}
