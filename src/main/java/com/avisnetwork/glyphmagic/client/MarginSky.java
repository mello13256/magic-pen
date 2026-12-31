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

/** O ceu da Margem: um rasgo de luz, runas esquecidas girando e um circulo enorme la no alto. */
final class MarginSky extends DimensionSpecialEffects {
   private static final Random R = new Random(12);
   private static final double[][] STARS = new double[170][];

   static {
      for (int i = 0; i < STARS.length; i++) {
         double a = R.nextDouble() * 6.283, h = 0.05 + 0.95 * R.nextDouble();
         STARS[i] = new double[]{a, h, 0.35 + R.nextDouble() * 0.8, R.nextDouble() * 9};
      }
   }

   MarginSky() {
      super(Float.NaN, true, SkyType.NONE, false, false);
   }

   @Override
   public Vec3 getBrightnessDependentFogColor(Vec3 c, float light) {
      return c;
   }

   @Override
   public boolean isFoggyAt(int x, int z) {
      return false;
   }

   @Override
   public float[] getSunriseColor(float a, float b) {
      return null;
   }

   private static Vec3 dir(double a, double h) {
      double r = Math.sqrt(Math.max(0, 1 - h * h));
      return new Vec3(Math.cos(a) * r, h, Math.sin(a) * r).scale(100);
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
      // sois apagados: circulos enormes, bem de leve
      Shade.begin(Shade.CIRCLE, t * 0.12, 3, 1, 0.42, 0x8A6CFF, 0xFFE8C8, 8, 0, 0, 0);
      Vec3 big = dir(0.6, 0.72);
      Shade.plane(c.add(big), big.scale(-1).normalize(), 46);
      Shade.end();
      Shade.begin(Shade.CIRCLE, -t * 0.16, 9, 1, 0.30, 0xE8C27A, 0xFFFFFF, 5, 0, 0, 0);
      Vec3 low = dir(3.5, 0.34);
      Shade.plane(c.add(low), low.scale(-1).normalize(), 24);
      Shade.end();
      // o rasgo: um risco de luz atravessando o ceu
      List<Vec3> rip = new ArrayList<>();
      for (int i = 0; i <= 40; i++) {
         double q = i / 40.0;
         rip.add(c.add(dir(1.9 + q * 2.4, 0.25 + 0.55 * Math.sin(q * Math.PI) + 0.035 * Math.sin(i * 2.7))));
      }

      Shade.begin(Shade.BOLT, t * 0.2, 1, 1, 0.85, 0xB89CFF, 0xFFFFFF);
      Shade.ribbon(rip.subList(0, 21), 0.2, 3.4, 0, 0.01);
      Shade.ribbon(rip.subList(20, 41), 3.4, 0.2, 0, 0.01);
      Shade.end();
      Shade.begin(Shade.DOT, t, 0, 1, 1, 0, 0);
      for (double[] s : STARS) {
         double k = 0.45 + 0.4 * Math.sin(t * 0.8 + s[3]);
         Shade.tint(s[3] > 6 ? 0xFFE0A8 : 0xD8CCFF, k);
         Shade.board(c.add(dir(s[0] + t * 0.002, s[1])), s[2]);
      }

      Shade.end();
      Shade.off();
      RenderSystem.depthMask(true);
      RenderSystem.enableDepthTest();
      return true;
   }

   @Override
   public boolean renderClouds(ClientLevel l, int ticks, float pt, PoseStack pose, double x, double y, double z, Matrix4f proj) {
      return true; // sem nuvens
   }
}
