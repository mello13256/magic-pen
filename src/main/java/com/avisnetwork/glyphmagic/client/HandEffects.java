package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.client.DrawingController.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

final class HandEffects {
   static final List<HandEffects.Wisp> WISPS = new ArrayList();
   private static final Random RANDOM = new Random();
   private static double spawnAcc;

   private HandEffects() {
   }

   static void update(double dt) {
      float fdt = (float)dt;
      Iterator<HandEffects.Wisp> it = WISPS.iterator();

      while (it.hasNext()) {
         HandEffects.Wisp w = (HandEffects.Wisp)it.next();
         w.age += fdt;
         if (w.age >= w.life) {
            it.remove();
         } else {
            w.u = w.u + w.vu * fdt;
            w.v = w.v + w.vv * fdt;
            w.vv -= 0.05F * fdt;
         }
      }

      if (DrawingController.mode() == Mode.DRAWING && FloatingHandRenderer.tipValid) {
         spawnAcc += dt * 40.0;

         while (spawnAcc >= 1.0) {
            spawnAcc--;
            HandEffects.Wisp w = new HandEffects.Wisp();
            w.u = FloatingHandRenderer.wristU + (RANDOM.nextFloat() - 0.5F) * 0.02F;
            w.v = FloatingHandRenderer.wristV + (RANDOM.nextFloat() - 0.5F) * 0.02F;
            w.vu = (RANDOM.nextFloat() - 0.5F) * 0.06F;
            w.vv = (RANDOM.nextFloat() - 0.5F) * 0.06F - 0.02F;
            w.life = 0.4F + RANDOM.nextFloat() * 0.5F;
            w.size = 2.0F + RANDOM.nextFloat() * 3.0F;
            WISPS.add(w);
         }
      }
   }

   static final class Wisp {
      float u;
      float v;
      float vu;
      float vv;
      float age;
      float life;
      float size;
   }
}
