package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.network.FxMessage;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Desenha no mundo os efeitos grandes das magias, com quadrados de cor pura (sem textura). */
public final class FxRenderer {
   private static final int MAX = 200;
   private static final List<Fx> LIST = new ArrayList<>();
   private static BufferBuilder buf;
   private static Matrix4f mat;
   private static float cr;
   private static float cg;
   private static float cb;

   private FxRenderer() {
   }

   public static void add(FxMessage m) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         if (LIST.size() >= MAX) {
            LIST.remove(0);
         }

         LIST.add(new Fx(m, level.getGameTime()));
      }
   }

   public static void clear() {
      LIST.clear();
   }

   public static void render(PoseStack pose, Vec3 cam, float pt) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null || LIST.isEmpty()) {
         return;
      }

      double now = level.getGameTime() + pt;
      LIST.removeIf(f -> now > f.start + f.m.ticks || now < f.start - 5.0);
      if (LIST.isEmpty()) {
         return;
      }

      RenderSystem.enableBlend();
      RenderSystem.disableCull();
      RenderSystem.enableDepthTest();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      // Nucleos negros primeiro, com profundidade; o brilho soma por cima.
      RenderSystem.defaultBlendFunc();
      begin();
      for (Fx f : LIST) {
         if (f.m.type == FxMessage.HOLE) {
            place(pose, cam, f, level, pt, () -> core(f, (float)now));
         }
      }

      BufferUploader.drawWithShader(buf.end());
      RenderSystem.depthMask(false);
      RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
      begin();
      for (Fx f : LIST) {
         cr = (f.m.color >> 16 & 0xFF) / 255.0F;
         cg = (f.m.color >> 8 & 0xFF) / 255.0F;
         cb = (f.m.color & 0xFF) / 255.0F;
         if (f.m.type == FxMessage.LINK) {
            link(pose, cam, f, level, pt, (float)now);
         } else {
            place(pose, cam, f, level, pt, () -> glow(f, (float)now, pt));
         }
      }

      BufferUploader.drawWithShader(buf.end());
      RenderSystem.enableCull();
      RenderSystem.depthMask(true);
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableBlend();
   }

   private static void begin() {
      buf = Tesselator.getInstance().getBuilder();
      buf.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
   }

   private static void place(PoseStack pose, Vec3 cam, Fx f, ClientLevel level, float pt, Runnable draw) {
      Vec3 p = f.m.pos;
      if (f.m.entity >= 0) {
         Entity e = level.getEntity(f.m.entity);
         if (e == null) {
            return;
         }

         p = e.getPosition(pt).add(0.0, 0.06, 0.0);
      }

      f.cx = (float)(cam.x - p.x);
      f.cy = (float)(cam.y - p.y);
      f.cz = (float)(cam.z - p.z);
      pose.pushPose();
      pose.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
      mat = pose.last().pose();
      draw.run();
      pose.popPose();
   }

   private static void glow(Fx f, float now, float pt) {
      float age = now - f.start;
      float left = f.m.ticks - age;
      float in = Math.min(1.0F, age / 6.0F);
      float out = Math.min(1.0F, left / 10.0F);
      float a = Math.max(0.0F, Math.min(in, out));
      switch (f.m.type) {
         case FxMessage.SPHERE -> sphere(f, f.m.radius * ease(in), now, a);
         case FxMessage.HOLE -> accretion(f, now, a);
         case FxMessage.DISC -> disc(f, now, Math.min(1.0F, Math.min(age / 3.0F + 0.4F, left / 4.0F)));
         case FxMessage.SLASH -> slash(f, age);
         case FxMessage.RUNE -> rune(f.m.radius * ease(in), now, a);
         case FxMessage.SHOCK -> {
            float t = Math.min(1.0F, age / f.m.ticks);
            float r = f.m.radius * ease(t);
            ring(r, Math.max(0.1F, r * 0.18F), 0.9F * (1.0F - t), 0.0F, 48);
            band(r, 1.2F * (1.0F - t) + 0.1F, 0.5F * (1.0F - t), 48);
         }
         default -> {
         }
      }
   }

   private static float ease(float t) {
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   private static void v(float x, float y, float z, float a) {
      buf.vertex(mat, x, y, z).color(cr, cg, cb, Math.max(0.0F, Math.min(1.0F, a))).endVertex();
   }

   private static void white(float x, float y, float z, float a) {
      buf.vertex(mat, x, y, z).color(0.6F + cr * 0.4F, 0.6F + cg * 0.4F, 0.6F + cb * 0.4F, Math.max(0.0F, Math.min(1.0F, a))).endVertex();
   }

   private static void sphere(Fx f, float r, float now, float strength) {
      int lat = 16;
      int lon = 28;
      float[][][] p = new float[lat + 1][lon + 1][4];
      for (int i = 0; i <= lat; i++) {
         double th = Math.PI * i / lat;
         for (int j = 0; j <= lon; j++) {
            double ph = Math.PI * 2.0 * j / lon + now * 0.01;
            float nx = (float)(Math.sin(th) * Math.cos(ph));
            float ny = (float)Math.cos(th);
            float nz = (float)(Math.sin(th) * Math.sin(ph));
            float vx = nx * r - f.cx;
            float vy = ny * r - f.cy;
            float vz = nz * r - f.cz;
            float len = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
            float facing = len < 1.0E-4F ? 1.0F : Math.abs((nx * vx + ny * vy + nz * vz) / len);
            float rim = 1.0F - facing;
            float wave = (float)Math.max(0.0, Math.sin(th * 9.0 - now * 0.15)) * 0.05F;
            float grid = (float)Math.pow(Math.max(Math.abs(Math.cos(ph * 6.0 - now * 0.06)), 0.0), 24.0) * 0.12F;
            p[i][j] = new float[]{nx * r, ny * r, nz * r, (0.03F + 0.5F * rim * rim * rim + wave + grid) * strength};
         }
      }

      for (int i = 0; i < lat; i++) {
         for (int j = 0; j < lon; j++) {
            for (float[] q : new float[][]{p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]}) {
               v(q[0], q[1], q[2], q[3]);
            }
         }
      }
   }

   /** Esfera preta opaca. */
   private static void core(Fx f, float now) {
      float age = now - f.start;
      float grow = Math.min(1.0F, age / 8.0F) * Math.min(1.0F, Math.max(0.0F, f.m.ticks - age) / 5.0F);
      float r = f.m.radius * 0.16F * grow * (1.0F + 0.04F * (float)Math.sin(now * 0.9F));
      int lat = 14;
      int lon = 22;
      for (int i = 0; i < lat; i++) {
         for (int j = 0; j < lon; j++) {
            for (int[] k : new int[][]{{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
               double th = Math.PI * (i + k[0]) / lat;
               double ph = Math.PI * 2.0 * (j + k[1]) / lon;
               buf.vertex(mat, (float)(Math.sin(th) * Math.cos(ph)) * r, (float)Math.cos(th) * r, (float)(Math.sin(th) * Math.sin(ph)) * r)
                  .color(0.01F, 0.0F, 0.02F, 1.0F)
                  .endVertex();
            }
         }
      }
   }

   /** Anel de luz girando, inclinado, e um halo ao redor do nucleo. */
   private static void accretion(Fx f, float now, float a) {
      float r0 = f.m.radius * 0.19F;
      float r1 = f.m.radius * 0.55F;
      int n = 60;
      int rings = 5;
      for (int k = 0; k < rings; k++) {
         float a0 = r0 + (r1 - r0) * k / rings;
         float a1 = r0 + (r1 - r0) * (k + 1) / rings;
         float f0 = (float)Math.pow(1.0 - (double)k / rings, 1.6);
         float f1 = (float)Math.pow(1.0 - (double)(k + 1) / rings, 1.6);
         for (int i = 0; i < n; i++) {
            double t0 = Math.PI * 2.0 * i / n;
            double t1 = Math.PI * 2.0 * (i + 1) / n;
            swirl(a0, t0, now, f0 * a, k);
            swirl(a0, t1, now, f0 * a, k);
            swirl(a1, t1, now, f1 * a, k + 1);
            swirl(a1, t0, now, f1 * a, k + 1);
         }
      }

      sphere(f, r0 * 1.25F, now, a * 1.4F);
      sphere(f, f.m.radius * (1.0F - now % 24.0F / 24.0F), now, a * 0.35F);
   }

   private static void swirl(float r, double t, float now, float a, int k) {
      float x = (float)Math.cos(t) * r;
      float z = (float)Math.sin(t) * r;
      float bright = 0.55F + 0.45F * (float)Math.sin(t * 3.0 + now * 0.35 + k * 0.9);
      if (k <= 1) {
         white(x, x * 0.28F, z, a * bright);
      } else {
         v(x, x * 0.28F, z, a * bright);
      }
   }

   private static void disc(Fx f, float now, float a) {
      Vec3 d = f.m.dir.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : f.m.dir.normalize();
      Vec3 s = Math.abs(d.y) > 0.95 ? new Vec3(1.0, 0.0, 0.0) : d.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 u = s.cross(d).normalize();
      int n = 40;
      int rings = 6;
      for (int k = 0; k < rings; k++) {
         for (int i = 0; i < n; i++) {
            for (int[] q : new int[][]{{k, i}, {k, i + 1}, {k + 1, i + 1}, {k + 1, i}}) {
               float w = (float)q[0] / rings;
               double t = Math.PI * 2.0 * q[1] / n;
               double r = f.m.radius * w;
               double arm = 0.5 + 0.5 * Math.sin(t * 3.0 + w * 7.0 - now * 0.3);
               float alpha = (float)(0.18 + 0.45 * arm * (0.35 + w) + (w > 0.9 ? 0.5 : 0.0)) * a;
               Vec3 p = s.scale(Math.cos(t) * r * 0.8).add(u.scale(Math.sin(t) * r));
               if (w > 0.9) {
                  white((float)p.x, (float)p.y, (float)p.z, alpha);
               } else {
                  v((float)p.x, (float)p.y, (float)p.z, alpha);
               }
            }
         }
      }
   }

   /** Risco de luz vertical no plano do corte: aparece num estalo e some afinando. */
   private static void slash(Fx f, float age) {
      float t = Math.min(1.0F, age / f.m.ticks);
      float len = f.m.radius * Math.min(1.0F, age / 2.0F + 0.2F);
      float fade = (1.0F - t) * (1.0F - t);
      Vec3 d = f.m.dir.normalize();
      float h = Math.min(4.0F, f.m.radius * 0.35F);
      Vec3 side = new Vec3(-d.z, 0.0, d.x);
      for (int layer = 0; layer < 3; layer++) {
         float height = h * (1.0F - 0.3F * layer);
         float a = fade * (0.35F + 0.3F * layer);
         int n = 24;
         for (int i = 0; i < n; i++) {
            float a0 = (float)i / n;
            float a1 = (float)(i + 1) / n;
            float h0 = height * (float)Math.sin(Math.PI * a0);
            float h1 = height * (float)Math.sin(Math.PI * a1);
            plane(d, len * a0, h0, len * a1, h1, a, layer == 2);
         }
      }

      // Quem conjura ve o plano de quina: laminas de luz atravessadas e a rachadura no chao mostram o corte para ele.
      if (f.m.radius > 8.0F) {
         for (int i = 1; i <= 7; i++) {
            float at = len * i / 7.0F;
            blade(d.scale(at), side, h * (0.55F + 0.45F * (float)Math.sin(Math.PI * i / 8.0)), 0.16F + 0.5F * fade, fade);
         }

         for (float y : new float[]{-1.42F, h * 0.45F, h * 0.95F}) {
            strip(d.scale(len), side, y, 0.12F + 0.4F * fade, fade);
         }
      }

      // Largura minima, para o corte tambem aparecer visto de cima ou de frente.
      float w = 0.10F + 0.35F * fade;
      Vec3 e = d.scale(len);
      v((float)(side.x * w), 0.0F, (float)(side.z * w), 0.0F);
      white(0.0F, 0.0F, 0.0F, fade);
      white((float)e.x, 0.0F, (float)e.z, fade);
      v((float)(e.x + side.x * w), 0.0F, (float)(e.z + side.z * w), 0.0F);
      v((float)(-side.x * w), 0.0F, (float)(-side.z * w), 0.0F);
      white(0.0F, 0.0F, 0.0F, fade);
      white((float)e.x, 0.0F, (float)e.z, fade);
      v((float)(e.x - side.x * w), 0.0F, (float)(e.z - side.z * w), 0.0F);
   }

   private static void blade(Vec3 at, Vec3 side, float h, float w, float a) {
      for (int k = -1; k <= 1; k += 2) {
         float sx = (float)(side.x * w * k);
         float sz = (float)(side.z * w * k);
         white((float)at.x, -1.4F, (float)at.z, a);
         white((float)at.x, h, (float)at.z, a * 0.9F);
         v((float)at.x + sx * 0.2F, h * 1.5F, (float)at.z + sz * 0.2F, 0.0F);
         v((float)at.x + sx, -1.4F, (float)at.z + sz, 0.0F);
      }
   }

   private static void strip(Vec3 end, Vec3 side, float y, float w, float a) {
      for (int k = -1; k <= 1; k += 2) {
         float sx = (float)(side.x * w * k);
         float sz = (float)(side.z * w * k);
         white(0.0F, y, 0.0F, a);
         white((float)end.x, y, (float)end.z, a);
         v((float)end.x + sx, y, (float)end.z + sz, 0.0F);
         v(sx, y, sz, 0.0F);
      }
   }

   private static void plane(Vec3 d, float x0, float h0, float x1, float h1, float a, boolean bright) {
      float ax = (float)d.x * x0;
      float az = (float)d.z * x0;
      float bx = (float)d.x * x1;
      float bz = (float)d.z * x1;
      if (bright) {
         white(ax, -h0 * 0.35F, az, a);
         white(ax, h0, az, a);
         white(bx, h1, bz, a);
         white(bx, -h1 * 0.35F, bz, a);
      } else {
         v(ax, -h0 * 0.35F, az, a);
         v(ax, h0, az, a);
         v(bx, h1, bz, a);
         v(bx, -h1 * 0.35F, bz, a);
      }
   }

   private static void rune(float r, float now, float a) {
      ring(r, 0.09F + r * 0.02F, 0.85F * a, 0.0F, 56);
      ring(r * 0.82F, 0.05F + r * 0.01F, 0.6F * a, 0.0F, 56);
      ring(r * 0.36F, 0.05F + r * 0.01F, 0.6F * a, 0.0F, 32);
      star(r * 0.82F, 3, now * 0.02F, 0.06F + r * 0.012F, 0.7F * a);
      star(r * 0.82F, 3, now * 0.02F + (float)Math.PI, 0.06F + r * 0.012F, 0.7F * a);
      star(r * 0.36F, 4, -now * 0.04F, 0.05F + r * 0.01F, 0.6F * a);
      for (int i = 0; i < 12; i++) {
         double t = Math.PI * 2.0 * i / 12.0 - now * 0.012;
         float x0 = (float)Math.cos(t) * r * 0.85F;
         float z0 = (float)Math.sin(t) * r * 0.85F;
         line(x0, z0, (float)Math.cos(t) * r * 0.97F, (float)Math.sin(t) * r * 0.97F, 0.05F + r * 0.008F, 0.6F * a);
      }

      band(r, 0.5F + r * 0.05F, 0.22F * a, 56);
   }

   private static void star(float r, int corners, float turn, float w, float a) {
      for (int i = 0; i < corners; i++) {
         double t0 = turn + Math.PI * 2.0 * i / corners;
         double t1 = turn + Math.PI * 2.0 * (i + 1) / corners;
         line((float)Math.cos(t0) * r, (float)Math.sin(t0) * r, (float)Math.cos(t1) * r, (float)Math.sin(t1) * r, w, a);
      }
   }

   private static void line(float x0, float z0, float x1, float z1, float w, float a) {
      float dx = x1 - x0;
      float dz = z1 - z0;
      float len = (float)Math.sqrt(dx * dx + dz * dz);
      if (len > 1.0E-4F) {
         float sx = -dz / len * w;
         float sz = dx / len * w;
         v(x0 + sx, 0.0F, z0 + sz, 0.0F);
         white(x0, 0.0F, z0, a);
         white(x1, 0.0F, z1, a);
         v(x1 + sx, 0.0F, z1 + sz, 0.0F);
         v(x0 - sx, 0.0F, z0 - sz, 0.0F);
         white(x0, 0.0F, z0, a);
         white(x1, 0.0F, z1, a);
         v(x1 - sx, 0.0F, z1 - sz, 0.0F);
      }
   }

   private static void ring(float r, float w, float a, float y, int n) {
      for (int i = 0; i < n; i++) {
         double t0 = Math.PI * 2.0 * i / n;
         double t1 = Math.PI * 2.0 * (i + 1) / n;
         float c0 = (float)Math.cos(t0);
         float s0 = (float)Math.sin(t0);
         float c1 = (float)Math.cos(t1);
         float s1 = (float)Math.sin(t1);
         for (float o : new float[]{r - w, r + w}) {
            v(c0 * o, y, s0 * o, 0.0F);
            white(c0 * r, y, s0 * r, a);
            white(c1 * r, y, s1 * r, a);
            v(c1 * o, y, s1 * o, 0.0F);
         }
      }
   }

   /** Parede baixa de luz subindo do circulo. */
   private static void band(float r, float h, float a, int n) {
      for (int i = 0; i < n; i++) {
         double t0 = Math.PI * 2.0 * i / n;
         double t1 = Math.PI * 2.0 * (i + 1) / n;
         v((float)Math.cos(t0) * r, 0.0F, (float)Math.sin(t0) * r, a);
         v((float)Math.cos(t1) * r, 0.0F, (float)Math.sin(t1) * r, a);
         v((float)Math.cos(t1) * r, h, (float)Math.sin(t1) * r, 0.0F);
         v((float)Math.cos(t0) * r, h, (float)Math.sin(t0) * r, 0.0F);
      }
   }

   private static void link(PoseStack pose, Vec3 cam, Fx f, ClientLevel level, float pt, float now) {
      Entity a = level.getEntity(f.m.entity);
      Entity b = level.getEntity(f.m.entity2);
      if (a == null || b == null) {
         return;
      }

      Vec3 p = a.getPosition(pt).add(0.0, a.getBbHeight() * 0.6, 0.0);
      Vec3 q = b.getPosition(pt).add(0.0, b.getBbHeight() * 0.6, 0.0);
      Vec3 way = q.subtract(p);
      pose.pushPose();
      pose.translate(p.x - cam.x, p.y - cam.y, p.z - cam.z);
      mat = pose.last().pose();
      float fade = Math.min(1.0F, (f.m.ticks - (now - f.start)) / 5.0F);
      Vec3 look = cam.subtract(p.add(way.scale(0.5)));
      Vec3 side = way.cross(look);
      side = side.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : side.normalize();
      int n = 20;
      Vec3 last = Vec3.ZERO;
      for (int i = 1; i <= n; i++) {
         double t = (double)i / n;
         double sag = Math.sin(Math.PI * t);
         Vec3 at = way.scale(t).add(side.scale(Math.sin(t * 9.0 + now * 0.35) * 0.12 * sag)).add(0.0, -0.25 * sag, 0.0);
         for (int k = -1; k <= 1; k += 2) {
            Vec3 w = side.scale(0.09 * k);
            v((float)(last.x + w.x), (float)(last.y + w.y), (float)(last.z + w.z), 0.0F);
            white((float)last.x, (float)last.y, (float)last.z, 0.9F * fade);
            white((float)at.x, (float)at.y, (float)at.z, 0.9F * fade);
            v((float)(at.x + w.x), (float)(at.y + w.y), (float)(at.z + w.z), 0.0F);
         }

         last = at;
      }

      pose.popPose();
   }

   private static final class Fx {
      final FxMessage m;
      final long start;
      float cx;
      float cy;
      float cz;

      Fx(FxMessage m, long start) {
         this.m = m;
         this.start = start;
      }
   }
}
