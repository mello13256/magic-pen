package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/** Pincel do mod: liga o shader das magias, junta quadrados e desenha. */
public final class Shade {
   public static final int FIRE = 0, ICE = 1, BOLT_ORB = 2, SHADOW = 3, ARCANE = 4, LIGHT = 5, SUN = 6, HOLE = 7, CIRCLE = 8, SHOCK = 9, DOME = 10, BEAM = 11, BOLT = 12, SLASH = 13,
      ROPE = 14, SMOKE = 15, WHIRL = 16, PILLAR = 17, PORTAL = 18, DOT = 19, FLAKE = 20, CRYSTAL = 21, TENDRIL = 22, GHOST = 23, FEATHER = 24, METAL = 25, BLOOD = 26, LAYER = 27, FIELD = 28, EYE = 29, AURORA = 30;

   /** Qual esfera combina com o estilo de um elemento. */
   static int orb(int style) {
      return style == 10 ? METAL : style == 11 ? BLOOD : style > 5 || style < 0 ? ARCANE : style;
   }

   /** Um programa por familia: o que aparece aos milhares fica curto e nao paga pelo buraco negro. */
   static final String[] FAMILIES = {"magia", "esfera", "poeira", "lente"};
   static final ShaderInstance[] SHADERS = new ShaderInstance[FAMILIES.length];
   private static ShaderInstance shader;
   private static net.minecraft.client.renderer.texture.DynamicTexture noise;
   private static BufferBuilder buf;
   private static int mode;
   private static Matrix4f mat = new Matrix4f();
   static float r = 1, g = 1, b = 1, a = 1;
   private static RenderTarget copy, layer;
   private static boolean small;
   /** Onde esta a camera e para onde aponta, para virar os quadrados de frente. */
   static Vec3 cam = Vec3.ZERO, right = new Vec3(1, 0, 0), up = new Vec3(0, 1, 0);

   /** Ligado, toda cor vira verdete: e o Selo de quem conjura. */
   static boolean jade;
   private static final int[] VERDETE = {0x02140A, 0x06542A, 0x10A44C, 0x2CE272, 0x90FFB4, 0xFFFFFF};

   private Shade() {
   }

   /** Mesma luz, outra cor. O que ja era cinza ou branco quase nao muda. */
   static int verde(int c) {
      if (!jade) {
         return c;
      }

      double x = (c >> 16 & 255) / 255.0, y = (c >> 8 & 255) / 255.0, z = (c & 255) / 255.0;
      double hi = Math.max(x, Math.max(y, z)), lo = Math.min(x, Math.min(y, z)), sat = hi <= 0 ? 0 : (hi - lo) / hi;
      double q = Math.min(0.999, 0.55 * hi + 0.30 * lo + 0.15 * (x * 0.3 + y * 0.6 + z * 0.1)) * (VERDETE.length - 1);
      int g = Dust.mix(VERDETE[(int)q], VERDETE[(int)q + 1], q - (int)q);
      return Dust.mix(c, g, Math.min(1, sat * 2.4));
   }

   static boolean ready() {
      for (ShaderInstance s : SHADERS) {
         if (s == null) {
            return false;
         }
      }

      return true;
   }

   private static ShaderInstance family(int mode) {
      return SHADERS[switch (mode) {
         case FIRE, ICE, BOLT_ORB, SHADOW, ARCANE, LIGHT, SUN, METAL, BLOOD -> 1;
         case SMOKE, DOT, FLAKE, LAYER -> 2;
         case HOLE, SHOCK -> 3;
         default -> 0;
      }];
   }

   /** Tabela de ruido: o verde repete o vermelho deslocado, e uma consulta so entrega duas fatias do ruido 3D. */
   private static int noise() {
      if (noise == null) {
         java.util.Random r = new java.util.Random(5);
         int[] v = new int[65536];
         for (int i = 0; i < v.length; i++) {
            v[i] = r.nextInt(256);
         }

         com.mojang.blaze3d.platform.NativeImage im = new com.mojang.blaze3d.platform.NativeImage(256, 256, false);
         for (int y = 0; y < 256; y++) {
            for (int x = 0; x < 256; x++) {
               im.setPixelRGBA(x, y, 0xFF000000 | v[(y + 111 & 255) * 256 + (x + 37 & 255)] << 8 | v[y * 256 + x]);
            }
         }

         noise = new net.minecraft.client.renderer.texture.DynamicTexture(im);
         noise.bind();
         RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
         RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
         RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
         RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
      }

      return noise.getId();
   }

   static void on() {
      RenderSystem.enableBlend();
      RenderSystem.disableCull();
      RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
   }

   static void off() {
      RenderSystem.enableCull();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
      RenderSystem.setShaderColor(1, 1, 1, 1);
   }

   static Matrix4f matrix() {
      return mat;
   }

   static void matrix(Matrix4f m) {
      mat = m;
   }

   private static void f(String n, float v) {
      shader.safeGetUniform(n).set(v);
   }

   static void begin(int mode, double time, double seed, double age, double fade, int c1, int c2, double p0, double p1, double p2, double p3) {
      c1 = verde(c1);
      c2 = verde(c2);
      Shade.mode = mode;
      shader = family(mode);
      RenderSystem.setShaderTexture(3, noise());
      f("FxMode", mode);
      f("FxTime", (float)time);
      f("FxSeed", (float)seed);
      f("FxAge", (float)Math.max(0, Math.min(1, age)));
      f("FxFade", (float)Math.max(0, Math.min(1, fade)));
      shader.safeGetUniform("FxC1").set((c1 >> 16 & 255) / 255F, (c1 >> 8 & 255) / 255F, (c1 & 255) / 255F);
      shader.safeGetUniform("FxC2").set((c2 >> 16 & 255) / 255F, (c2 >> 8 & 255) / 255F, (c2 & 255) / 255F);
      shader.safeGetUniform("FxP").set((float)p0, (float)p1, (float)p2, (float)p3);
      RenderTarget t = small ? layer : Minecraft.getInstance().getMainRenderTarget();
      shader.safeGetUniform("FxScreen").set((float)t.width, (float)t.height);
      buf = Tesselator.getInstance().getBuilder();
      buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      tint(1, 1, 1, 1);
   }

   static void begin(int mode, double time, double seed, double age, double fade, int c1, int c2) {
      begin(mode, time, seed, age, fade, c1, c2, 0, 0, 0, 0);
   }

   static void end() {
      ShaderInstance now = shader;
      RenderSystem.setShader(() -> now);
      Meter.draw();
      BufferUploader.drawWithShader(buf.end());
      Meter.drawn(mode);
   }

   static void tint(double x, double y, double z, double w) {
      r = (float)x;
      g = (float)y;
      b = (float)z;
      a = (float)w;
   }

   static void tint(int c, double w) {
      tint((c >> 16 & 255) / 255.0, (c >> 8 & 255) / 255.0, (c & 255) / 255.0, w);
   }

   /** Ponto no mundo. */
   static void v(Vec3 p, double u, double w) {
      buf.vertex(mat, (float)(p.x - cam.x), (float)(p.y - cam.y), (float)(p.z - cam.z)).uv((float)u, (float)w).color(r, g, b, a).endVertex();
   }

   /** Ponto direto na tela ou no item, sem descontar a camera. */
   static void raw(double x, double y, double z, double u, double w) {
      buf.vertex(mat, (float)x, (float)y, (float)z).uv((float)u, (float)w).color(r, g, b, a).endVertex();
   }

   static void quad(Vec3 at, Vec3 x, Vec3 y, double u0, double w0, double u1, double w1) {
      v(at.subtract(x).subtract(y), u0, w0);
      v(at.add(x).subtract(y), u1, w0);
      v(at.add(x).add(y), u1, w1);
      v(at.subtract(x).add(y), u0, w1);
   }

   static void board(Vec3 at, double half) {
      quad(at, right.scale(half), up.scale(half), -1, -1, 1, 1);
   }

   /** Quadrado com a frente virada para n. */
   static void plane(Vec3 at, Vec3 n, double half) {
      Vec3 x = side(n), y = x.cross(n).normalize();
      quad(at, x.scale(half), y.scale(half), -1, -1, 1, 1);
   }

   static Vec3 side(Vec3 n) {
      Vec3 x = n.cross(new Vec3(0, 1, 0));
      return x.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : x.normalize();
   }

   /** Fita que acompanha os pontos e fica sempre de frente para a camera. */
   static void ribbon(List<Vec3> pts, double w0, double w1, double u0, double perBlock) {
      double u = u0;
      Vec3 lastA = null, lastB = null;
      double lu = u;
      for (int i = 0; i < pts.size(); i++) {
         Vec3 p = pts.get(i);
         Vec3 d = pts.get(Math.min(pts.size() - 1, i + 1)).subtract(pts.get(Math.max(0, i - 1)));
         Vec3 s = d.cross(cam.subtract(p));
         s = s.lengthSqr() < 1.0E-8 ? up : s.normalize();
         double w = w0 + (w1 - w0) * i / Math.max(1, pts.size() - 1);
         Vec3 A = p.subtract(s.scale(w)), B = p.add(s.scale(w));
         if (lastA != null) {
            u += pts.get(i - 1).distanceTo(p) * perBlock;
            v(lastA, lu, -1);
            v(lastB, lu, 1);
            v(B, u, 1);
            v(A, u, -1);
         }

         lastA = A;
         lastB = B;
         lu = u;
      }
   }

   /** Desenha um nada com cada programa ao entrar no mundo: o motorista de video monta tudo ai, e nao no meio da primeira magia. */
   static void warm() {
      on();
      for (int solid = 0; solid < 2; solid++) {
         RenderSystem.enableDepthTest();
         RenderSystem.depthMask(solid == 1);
         for (int m : new int[]{CRYSTAL, FIRE, DOT, HOLE}) {
            begin(m, 0, 0, 1, 0, 0, 0);
            board(cam.add(up.cross(right)), 1.0E-4);
            end();
         }
      }

      off();
   }

   /** Daqui ate shrunk() tudo sai numa tela `k` vezes menor: fumaca e borrada mesmo, e custa k*k vezes menos. */
   static void shrink(int k) {
      RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
      int w = Math.max(1, m.width / k), h = Math.max(1, m.height / k);
      if (layer == null) {
         layer = new TextureTarget(w, h, true, Minecraft.ON_OSX);
      }

      if (m.isStencilEnabled() && !layer.isStencilEnabled()) {
         layer.enableStencil(); // a profundidade so copia entre formatos iguais
      }

      if (layer.width != w || layer.height != h) {
         layer.resize(w, h, Minecraft.ON_OSX);
      }

      if (layer.filterMode != GL11.GL_LINEAR) {
         layer.setFilterMode(GL11.GL_LINEAR);
      }

      RenderSystem.depthMask(true);
      layer.setClearColor(0, 0, 0, 0);
      layer.clear(Minecraft.ON_OSX);
      layer.copyDepthFrom(m);
      RenderSystem.depthMask(false);
      layer.bindWrite(true);
      small = true;
   }

   /** Devolve a tela pequena para a grande. */
   static void shrunk(double time) {
      small = false;
      Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
      RenderSystem.setShaderTexture(0, layer.getColorTextureId());
      RenderSystem.disableDepthTest();
      begin(LAYER, time, 0, 1, 1, 0, 0);
      quad(cam.add(up.cross(right).scale(1)), right.scale(9), up.scale(9), -1, -1, 1, 1);
      end();
      RenderSystem.enableDepthTest();
   }

   /** Guarda uma copia da tela para o buraco negro e as ondas dobrarem. */
   static boolean copyScreen() {
      RenderTarget m = Minecraft.getInstance().getMainRenderTarget();
      if (copy == null) {
         copy = new TextureTarget(m.width, m.height, false, Minecraft.ON_OSX);
      } else if (copy.width != m.width || copy.height != m.height) {
         copy.resize(m.width, m.height, Minecraft.ON_OSX);
      }

      boolean ok = grab(m, copy);
      RenderSystem.setShaderTexture(0, copy.getColorTextureId());
      return ok;
   }

   /** Copia a cor da tela principal. */
   static boolean grab(RenderTarget m, RenderTarget to) {
      if (Vulkan.ON) {
         return Vulkan.grab(to);
      }

      GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, m.frameBufferId);
      GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
      GlStateManager._glBlitFrameBuffer(0, 0, m.width, m.height, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
      m.bindWrite(false);
      return true;
   }
}
