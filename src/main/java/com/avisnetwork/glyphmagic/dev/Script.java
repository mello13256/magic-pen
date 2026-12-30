package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.dev.Director.Clip;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Magic;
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
               boolean big = p.getKey().equals("cidadela"), tall = p.getKey().equals("torre");
               c.cam = (t, s) -> {
                  s.pos = c.w(0, big ? 18 : tall ? 26 : 11, big ? -50 : -34);
                  s.look = c.w(0, big ? 6 : tall ? 18 : 4, 0);
                  s.fov = 60;
               };
               out.add(c);
            }
         }

         Clip c = new Clip();
         c.name = "teste";
         c.at = Director.PLACES.get("vento");
         c.heading = 45;
         c.frames = 75;
         c.setup = () -> Director.me().teleportTo(Director.me().serverLevel(), c.w(0, 2, 4).x, c.at.getY() + 2, c.w(0, 2, 4).z, 45, 0);
         c.cue(0.3, () -> Director.server(() -> Magic.cast(new Cast(Director.me(), Formula.of("SA") == null ? Formula.all().get(42) : Formula.of("SA"), c.w(0, 5, 14).subtract(Director.me().getEyePosition()), 1.0))));
         c.cam = (t, s) -> {
            s.pos = c.w(-7 + t * 2, 4, -9 + t);
            s.look = c.w(0, 4, 8);
         };
         out.add(c);
      }
   }
}
