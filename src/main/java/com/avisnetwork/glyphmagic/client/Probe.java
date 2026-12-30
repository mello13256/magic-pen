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

   /** Oito runas, trinta desenhos tremidos de cada: quantos o mod entende? */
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
