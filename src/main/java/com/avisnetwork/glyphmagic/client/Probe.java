package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Rune;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Usado so pelos testes: risca o ar como um jogador faria. */
public final class Probe {
   private Probe() {
   }

   public static void draw(String key) {
      Minecraft mc = Minecraft.getInstance();
      Draw.hold = true;
      Draw.active = true;
      Draw.Mark m = new Draw.Mark();
      Draw.MARKS.add(m);
      double off = Draw.MARKS.size() == 1 ? -22 : 6;
      Vec3 eye = mc.player.getEyePosition();
      for (double[] p : dense(Mine.drawing(key), 0, new Random(1))) {
         Draw.add(m, mc.player.getYRot() + (float)(off + p[0] * 17), mc.player.getXRot() + (float)(p[1] * 17 - 12), eye);
      }

      m.done = true;
      Draw.read(m);
   }

   private static double sofar;

   /** Risca ate a fracao q do i-esimo desenho, saindo do olho dado. */
   public static void stroke(int i, String key, double q, Vec3 eye, float yaw, float pitch, double size) {
      if (Draw.MARKS.size() > i && Draw.MARKS.get(i).done) {
         return;
      }

      Draw.hold = true;
      Draw.active = true;
      if (Draw.MARKS.size() <= i) {
         Draw.MARKS.add(new Draw.Mark());
         sofar = 0;
      }

      Draw.Mark m = Draw.MARKS.get(i);
      if (m.done) {
         return;
      }

      for (double k = sofar; k <= q + 1.0E-9; k += 0.01) {
         double[] p = point(key, k);
         Draw.add(m, yaw + (float)(p[0] * size), pitch + (float)(p[1] * size), eye);
         sofar = k + 0.01;
      }

      if (q >= 1) {
         m.done = true;
         Draw.read(m);
      }
   }

   /** Solta a tecla: conjura de verdade, com os riscos feitos. */
   public static void cast() {
      Draw.hold = false;
   }

   // ---- para filmar: a mao do jogador, quadro a quadro ----

   public static void key(boolean down) {
      Draw.hold = down;
   }

   public static void button(boolean down) {
      Draw.mouse(0, down ? 1 : 0);
   }

   public static void sample() {
      Draw.sample(1.0F);
   }

   /** Ponto do desenho da runa em q (0..1), por comprimento. */
   public static double[] point(String key, double q) {
      List<double[]> l = key.equals("coroa") ? com.avisnetwork.glyphmagic.recognizer.RuneShapes.points(com.avisnetwork.glyphmagic.recognizer.RuneShapes.COROA).stream().map(p -> new double[]{p[0] * 1.6 - 0.8, p[1] * 1.2 - 0.6}).toList() : Mine.drawing(key);
      double len = 0;
      for (int i = 1; i < l.size(); i++) {
         len += Math.hypot(l.get(i)[0] - l.get(i - 1)[0], l.get(i)[1] - l.get(i - 1)[1]);
      }

      double want = Math.max(0, Math.min(1, q)) * len;
      for (int i = 1; i < l.size(); i++) {
         double[] a = l.get(i - 1), b = l.get(i);
         double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
         if (want <= d || i == l.size() - 1) {
            double k = d < 1.0E-6 ? 0 : Math.min(1, want / d);
            return new double[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k};
         }

         want -= d;
      }

      return l.get(0);
   }

   /** Risca varias runas lado a lado e deixa prontas para soltar. "^" e a seta. */
   public static void sketch(String keys) {
      Minecraft mc = Minecraft.getInstance();
      Draw.hold = true;
      Draw.active = true;
      Draw.MARKS.clear();
      for (int i = 0; i < keys.length(); i++) {
         Draw.Mark m = new Draw.Mark();
         Draw.MARKS.add(m);
         java.util.List<double[]> l = keys.charAt(i) == '^' ? com.avisnetwork.glyphmagic.recognizer.RuneShapes.points(com.avisnetwork.glyphmagic.recognizer.RuneShapes.SETA) : Mine.drawing(String.valueOf(keys.charAt(i)));
         for (int k = 0; k < l.size() - 1; k++) {
            double[] a = l.get(k), b = l.get(k + 1);
            for (int q = 0; q < 8; q++) {
               double x = a[0] + (b[0] - a[0]) * q / 8, y = a[1] + (b[1] - a[1]) * q / 8;
               Draw.add(m, mc.player.getYRot() + (float)((i - 1) * 17 + (x - 0.5) * 12), mc.player.getXRot() + (float)((y - 0.5) * 12), mc.player.getEyePosition());
            }
         }

         m.done = true;
         Draw.read(m);
      }
   }

   public static void stop() {
      Draw.hold = false;
      Draw.MARKS.clear();
      Draw.active = false;
   }

   public static void screen(int i) {
      Minecraft mc = Minecraft.getInstance();
      if (i == 0) {
         mc.setScreen(new PadScreen(null, "SA"));
      } else {
         net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
         net.minecraft.nbt.ListTag l = new net.minecraft.nbt.ListTag();
         l.add(com.avisnetwork.glyphmagic.world.PortalEntity.place("Minha cama", net.minecraft.world.level.Level.OVERWORLD, new Vec3(812, 70, -340), 0));
         l.add(com.avisnetwork.glyphmagic.world.PortalEntity.place("Início do mundo", net.minecraft.world.level.Level.OVERWORLD, new Vec3(0, 70, 0), 0));
         l.add(com.avisnetwork.glyphmagic.world.PortalEntity.place("Fortaleza do Nether", net.minecraft.world.level.Level.NETHER, new Vec3(80, 70, 90), 0));
         t.put("lugares", l);
         t.putInt("fixos", 2);
         mc.setScreen(new PortalScreen(t));
      }
   }

   private static List<double[]> dense(List<double[]> l, double mess, Random r) {
      List<double[]> o = new ArrayList<>();
      double wx = r.nextDouble() * 6, wy = r.nextDouble() * 6;
      for (int i = 0; i < l.size() - 1; i++) {
         double[] a = l.get(i), b = l.get(i + 1);
         int n = Math.max(1, (int)(Math.hypot(a[0] - b[0], a[1] - b[1]) * 30));
         for (int k = 0; k < n; k++) {
            double q = k / (double)n, x = a[0] + (b[0] - a[0]) * q, y = a[1] + (b[1] - a[1]) * q;
            o.add(new double[]{x + Math.sin(y * 7 + wx) * mess, y + Math.sin(x * 6 + wy) * mess});
         }
      }

      o.add(l.get(l.size() - 1).clone());
      return o;
   }

   /** Dez runas, trinta desenhos tremidos de cada: quantos o mod entende? */
   public static String accuracy() {
      Random r = new Random(7);
      StringBuilder s = new StringBuilder();
      int good = 0;
      for (Rune u : Rune.ALL) {
         String k = String.valueOf(u.letter);
         int ok = 0;
         for (int i = 0; i < 30; i++) {
            List<double[]> l = dense(Mine.drawing(k), 0.05, r);
            double sx = 0.8 + r.nextDouble() * 0.4, tilt = (r.nextDouble() - 0.5) * 0.4;
            for (double[] p : l) {
               double x = p[0] * sx, y = p[1];
               p[0] = x * Math.cos(tilt) - y * Math.sin(tilt);
               p[1] = x * Math.sin(tilt) + y * Math.cos(tilt);
            }

            ok += k.equals(Mine.recognize(l)) ? 1 : 0;
         }

         good += ok;
         s.append(k).append('=').append(ok).append(' ');
      }

      return (good >= 216 ? "ok     " : "FALHOU ") + s + "de 30";
   }
}
