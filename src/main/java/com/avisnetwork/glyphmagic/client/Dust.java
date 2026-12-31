package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Rune;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.world.phys.Vec3;

/** Particulas proprias do mod: faiscas, brasas, neve, cacos e fumaca, todas desenhadas em poucas chamadas. */
final class Dust {
   static final Random RND = new Random();
   private static final List<P> ALL = new ArrayList<>();
   private static final int MAX = 3200;

   static final class P {
      Vec3 pos, old, v;
      double size, grav, drag, spin, grow;
      int age, life, c1, c2, kind; // 0 ponto, 1 risco de luz, 2 caco, 3 fumaca
      float alpha = 1;
      double seed = RND.nextInt(1000);
   }

   private Dust() {
   }

   static void clear() {
      ALL.clear();
   }

   static double r(double k) {
      return (RND.nextDouble() * 2 - 1) * k;
   }

   static Vec3 ball(double k) {
      Vec3 v = new Vec3(RND.nextGaussian(), RND.nextGaussian(), RND.nextGaussian());
      return v.normalize().scale(k * (0.4 + 0.6 * RND.nextDouble()));
   }

   static P add(int kind, Vec3 at, Vec3 v, double size, int life, int c1, int c2) {
      P p = new P();
      p.kind = kind;
      p.pos = p.old = at;
      p.v = v;
      p.size = size;
      p.life = life;
      p.c1 = Shade.verde(c1);
      p.c2 = Shade.verde(c2);
      p.drag = 0.94;
      if (ALL.size() < MAX) {
         ALL.add(p);
      }

      return p;
   }

   /** Uma particula tipica de cada elemento. */
   static P puff(int style, Vec3 at, Vec3 v, double k, int c1, int c2) {
      int life = 12 + RND.nextInt(14);
      P p;
      switch (style) {
         case 0, 6 -> {
            if (style == 6) {
               p = add(RND.nextInt(3) == 0 ? 3 : 2, at, v, (0.10 + RND.nextDouble() * 0.12) * k, life + 8, c1, c2);
               p.grav = p.kind == 3 ? 0 : 0.05;
               if (p.kind == 3) {
                  p.size *= 5;
                  p.alpha = 0.5F;
                  p.grow = 0.02;
               }
            } else {
               p = add(0, at, v, (0.09 + RND.nextDouble() * 0.13) * k, life, c2, c1);
               p.grav = -0.012;
            }
         }
         case 1 -> {
            p = add(RND.nextInt(3) == 0 ? 0 : 2, at, v, (0.07 + RND.nextDouble() * 0.11) * k, life + 8, c1, c2);
            p.grav = 0.025;
         }
         case 2 -> {
            p = add(1, at, v.scale(1.7), (0.03 + RND.nextDouble() * 0.03) * k, 5 + RND.nextInt(9), c2, c1);
            p.grav = 0.03;
         }
         case 3 -> {
            p = add(RND.nextInt(2) == 0 ? 3 : 0, at, v, (0.10 + RND.nextDouble() * 0.12) * k, life + 8, c1, c2);
            if (p.kind == 3) {
               p.size *= 3.4;
               p.c1 = p.c2 = Shade.verde(0x1A0A2C);
               p.alpha = 0.75F;
               p.grow = 0.015;
            }

            p.grav = -0.006;
         }
         case 5 -> {
            p = add(0, at, v, (0.06 + RND.nextDouble() * 0.10) * k, life + 12, c2, c1);
            p.grav = -0.014;
         }
         case 10 -> { // limalha e faisca
            boolean spark = RND.nextInt(3) == 0;
            p = add(spark ? 1 : 2, at, v.scale(spark ? 1.8 : 1.1), (spark ? 0.03 : 0.05 + RND.nextDouble() * 0.07) * k, life, spark ? 0xFFD9A0 : c1, c2);
            p.grav = 0.045;
         }
         case 11 -> { // gotas
            p = add(0, at, v, (0.05 + RND.nextDouble() * 0.09) * k, life + 6, c1, Dust.mix(c1, 0x200004, 0.6));
            p.grav = 0.05;
         }
         case 7 -> {
            p = add(RND.nextInt(3) == 0 ? 0 : 1, at, v.scale(1.3), (0.035 + RND.nextDouble() * 0.04) * k, 8 + RND.nextInt(8), c2, c1);
         }
         default -> {
            p = add(RND.nextInt(4) == 0 ? 1 : 0, at, v, (0.07 + RND.nextDouble() * 0.10) * k, life + 6, c1, c2);
            p.drag = 0.9;
         }
      }

      return p;
   }

   static void burst(int style, Vec3 at, double size, int c1, int c2) {
      int n = (int)(16 + size * 26);
      for (int i = 0; i < n; i++) {
         puff(style, at.add(ball(size * 0.25)), ball(0.12 + size * 0.17).add(0, size * 0.03, 0), 0.7 + size * 0.45, c1, c2);
      }
   }

   static void smoke(Vec3 at, Vec3 v, double size, int life, int color, float alpha) {
      P p = add(3, at, v, size, life, color, color);
      p.alpha = alpha;
      p.grow = size * 0.025;
      p.drag = 0.88;
   }

   static void tick() {
      for (int i = ALL.size() - 1; i >= 0; i--) {
         P p = ALL.get(i);
         if (++p.age >= p.life) {
            ALL.set(i, ALL.get(ALL.size() - 1));
            ALL.remove(ALL.size() - 1);
            continue;
         }

         p.old = p.pos;
         p.v = p.v.scale(p.drag).add(0, -p.grav, 0);
         p.pos = p.pos.add(p.v);
         p.size += p.grow;
      }
   }

   static int count() {
      return ALL.size();
   }

   static boolean any() {
      return !ALL.isEmpty();
   }

   /** Quanta tela a fumaca vai cobrir, contando as camadas; zero se nao tem fumaca a vista. */
   static double cover(float pt) {
      double n = 0;
      for (P p : ALL) {
         if (p.kind == 3) {
            n += Fxs.area(at(p, pt), p.size) + 1.0E-6;
         }
      }

      return n;
   }

   /** So a fumaca. De tras para a frente nao faz falta: e tudo macio. */
   static void fog(double time, float pt) {
      Shade.begin(Shade.SMOKE, time, 0, 1, 1, 0x6A6A6A, 0xFFFFFF, 1, 0, 0, 0);
      for (P p : ALL) {
         if (p.kind == 3) {
            double t = (p.age + pt) / p.life;
            Shade.tint(p.c1, p.alpha * Math.min(1, t * 6) * (1 - t) * near(p, 0.7 + p.size * 0.5));
            double u = p.seed * 4, h = p.size;
            Shade.quad(at(p, pt), Shade.right.scale(h), Shade.up.scale(h), u - 1, -1, u + 1, 1);
         }
      }

      Shade.end();
   }

   static void draw(double time, float pt) {
      Vec3 ahead = Shade.up.cross(Shade.right);
      Shade.begin(Shade.FLAKE, time, 0, 1, 1, 0, 0);
      for (P p : ALL) {
         if (p.kind == 2 && seen(p, ahead)) {
            double t = (p.age + pt) / p.life, an = p.seed + (p.age + pt) * 0.25;
            Shade.tint(mix(p.c1, p.c2, (p.seed % 10) / 10), Math.min(1, (1 - t) * 3));
            Vec3 x = Shade.right.scale(Math.cos(an)).add(Shade.up.scale(Math.sin(an))), y = Shade.right.scale(-Math.sin(an)).add(Shade.up.scale(Math.cos(an)));
            Shade.quad(at(p, pt), x.scale(p.size), y.scale(p.size * 1.4), -1, -1, 1, 1);
         }
      }

      Shade.end();
      Shade.begin(Shade.DOT, time, 0, 1, 1, 0, 0);
      for (P p : ALL) {
         if (p.kind > 1 || !seen(p, ahead)) {
            continue;
         }

         double t = (p.age + pt) / p.life;
         if (p.kind == 0) {
            Shade.tint(mix(p.c1, p.c2, t), 0.75 * Math.min(1, (1 - t) * 2) * near(p, 0.8));
            Shade.board(at(p, pt), p.size * 1.7 * (1 - t * 0.5));
         } else if (p.kind == 1) {
            Shade.tint(mix(p.c1, p.c2, t), Math.min(1, (1 - t) * 2) * near(p, 0.3));
            Vec3 at = at(p, pt), d = p.v.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : p.v.normalize();
            Vec3 s = d.cross(Shade.cam.subtract(at));
            if (s.lengthSqr() > 1.0E-6) {
               Shade.quad(at, s.normalize().scale(p.size * 1.6), d.scale(Math.min(1.2, 0.08 + p.v.length() * 1.3)), -1, -1, 1, 1);
            }
         }
      }

      Shade.end();
   }

   private static boolean seen(P p, Vec3 ahead) {
      return (p.pos.x - Shade.cam.x) * ahead.x + (p.pos.y - Shade.cam.y) * ahead.y + (p.pos.z - Shade.cam.z) * ahead.z > -1.5;
   }

   private static Vec3 at(P p, float pt) {
      return p.old.lerp(p.pos, pt);
   }

   /** Perto demais do olho a particula some, senao vira um clarao na tela. */
   private static double near(P p, double from) {
      return Math.max(0, Math.min(1, (Math.sqrt(p.pos.distanceToSqr(Shade.cam)) - from) / 1.8));
   }

   static int mix(int a, int b, double t) {
      t = Math.max(0, Math.min(1, t));
      int r = (int)((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t), g = (int)((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t), l = (int)((a & 255) * (1 - t) + (b & 255) * t);
      return r << 16 | g << 8 | l;
   }

   static Rune rune(int style) {
      for (Rune r : Rune.ALL) {
         if (r.style == style) {
            return r;
         }
      }

      return Rune.ARCANO;
   }
}
