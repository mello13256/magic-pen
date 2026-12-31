package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** O ceu de cada selo: brasas na Caldeira, a superficie que falta no Fundo, e o vitral do Zenite. */
final class SealSky extends DimensionSpecialEffects {
   private final int seal;
   private final double[][] specks;

   SealSky(int seal) {
      super(Float.NaN, true, SkyType.NONE, seal != 2, false);
      this.seal = seal;
      Random r = new Random(77 + seal);
      this.specks = new double[seal == 2 ? 90 : 130][];
      for (int i = 0; i < this.specks.length; i++) {
         this.specks[i] = new double[]{r.nextDouble() * 6.283, 0.04 + 0.96 * r.nextDouble(), 0.3 + r.nextDouble() * 0.8, r.nextDouble() * 9};
      }
   }

   @Override
   public Vec3 getBrightnessDependentFogColor(Vec3 c, float light) {
      return c;
   }

   @Override
   public boolean isFoggyAt(int x, int z) {
      return this.seal != 2;
   }

   @Override
   public float[] getSunriseColor(float a, float b) {
      return null;
   }

   private static Vec3 dir(double a, double h) {
      double r = Math.sqrt(Math.max(0, 1 - h * h));
      return new Vec3(Math.cos(a) * r, h, Math.sin(a) * r).scale(100);
   }

   private static void disc(Vec3 c, Vec3 at, int kind, double t, double seed, double fade, int c1, int c2, double p, double half) {
      Shade.begin(kind, t, seed, 1, fade, c1, c2, p, 0, 0, 0);
      Shade.plane(c.add(at), at.scale(-1).normalize(), half);
      Shade.end();
   }

   @Override
   public boolean renderSky(ClientLevel l, int ticks, float pt, PoseStack pose, Camera cam, Matrix4f proj, boolean foggy, Runnable fog) {
      if (!Shade.ready()) {
         return false;
      }

      fog.run();
      double t = Fxs.time(pt);
      Fxs.setup(cam, pose);
      Vec3 c = Shade.cam;
      RenderSystem.disableDepthTest();
      RenderSystem.depthMask(false);
      Shade.on();
      if (this.seal == 0) { // uma boca de fornalha no alto
         disc(c, dir(4.4, 0.62), Shade.LIGHT, t * 0.3, 2, 0.55, 0xFF6A14, 0xFFC04A, 0, 58);
         disc(c, dir(4.4, 0.62), Shade.CIRCLE, t * 0.10, 5, 0.75, 0xFF7A1E, 0xFFE28A, 9, 34);
         disc(c, dir(1.1, 0.40), Shade.CIRCLE, -t * 0.14, 8, 0.30, 0xB83A10, 0xFFB05A, 6, 22);
      } else if (this.seal == 1) { // a luz do mar visto de baixo
         disc(c, new Vec3(0, 100, 0.01), Shade.LIGHT, t * 0.2, 2, 0.50, 0x2EC4C8, 0xD8FFF6, 0, 80);
         for (int k = 0; k < 7; k++) {
            List<Vec3> ray = new ArrayList<>();
            double a = k * 0.9 + Math.sin(t * 0.07 + k) * 0.12;
            for (int i = 0; i <= 8; i++) {
               ray.add(c.add(dir(a + i * 0.02, 0.98 - i * 0.10)));
            }

            Shade.begin(Shade.SLASH, t * 0.1, k, 1, 0.10 + 0.05 * Math.sin(t * 0.5 + k * 2), 0x2EC4C8, 0xD8FFF6);
            Shade.ribbon(ray, 3, 13, 0, 0.01);
            Shade.end();
         }
      } else { // rosacea
         int[][] col = {{0xFF6E8E, 0xFFD34F}, {0x5AB4FF, 0xF6F0FF}, {0xB07CFF, 0xFFE9A0}};
         for (int k = 0; k < 3; k++) {
            disc(c, dir(4.7, 0.50), Shade.CIRCLE, (k % 2 == 0 ? 1 : -1) * t * 0.07, k * 4, 0.55, col[k][0], col[k][1], 6 + k * 3, 48 - k * 13);
         }

         disc(c, dir(4.7, 0.50), Shade.LIGHT, t * 0.2, 3, 0.8, 0xFFE9A0, 0xFFFFFF, 0, 30);
         disc(c, dir(1.7, 0.30), Shade.CIRCLE, t * 0.1, 12, 0.35, 0x5AB4FF, 0xFFFFFF, 5, 16);
      }

      Shade.begin(Shade.DOT, t, 0, 1, 1, 0, 0);
      for (double[] s : this.specks) {
         double k = 0.30 + 0.35 * Math.sin(t * 0.9 + s[3]);
         double up = this.seal == 2 ? s[1] : (s[1] + (this.seal == 0 ? t * 0.004 : -t * 0.002) + 10) % 1;
         Shade.tint(this.seal == 0 ? 0xFF9A3A : this.seal == 1 ? 0x9CFFF0 : s[3] > 5 ? 0xFFE9A0 : 0xFFFFFF, k * Math.min(1, (1 - up) * 6));
         Shade.board(c.add(dir(s[0] + t * 0.003, up)), s[2]);
      }

      Shade.end();
      Shade.off();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      return true;
   }

   @Override
   public boolean renderClouds(ClientLevel l, int ticks, float pt, PoseStack pose, double x, double y, double z, Matrix4f proj) {
      return true;
   }
}
