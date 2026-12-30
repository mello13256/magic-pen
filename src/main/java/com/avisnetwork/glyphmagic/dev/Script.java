package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.dev.Director.Clip;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Roteiro do trailer: cada cena, onde acontece e o que a camera faz. */
final class Script {
   private Script() {
   }

   static void write(List<Clip> out, String mode) {
      if (mode.equals("locacoes")) {
         for (Map.Entry<String, BlockPos> p : new TreeMap<>(Director.PLACES).entrySet()) {
            for (int k = 0; k < 4; k++) {
               Clip c = new Clip();
               c.name = "loc_" + p.getKey() + "_" + k;
               c.at = p.getValue();
               c.heading = k * 90.0 + 45.0;
               c.frames = 1;
               c.pre = 4;
               c.time = k % 2 == 0 ? 12700 : 13400;
               boolean big = p.getKey().equals("cidadela");
               c.cam = (t, s) -> {
                  s.pos = c.w(0, big ? 16 : 11, big ? -52 : -34);
                  s.look = c.w(0, 3, 0);
                  s.fov = 60;
               };
               out.add(c);
            }
         }
      }
   }
}
