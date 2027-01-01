package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.dev.Director.Clip;
import com.avisnetwork.glyphmagic.magic.Works;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;

/** Os videozinhos das paginas: um por magia, filmados no mesmo campo do trailer. */
final class Script7 {
   private Script7() {
   }

   /** forma -> segundos, inimigos, distancia dos inimigos (perto, longe), largura, camera. */
   private static final Map<String, Object[]> ROLE = new HashMap<>();

   private static void role(String ids, double sec, int foes, double z0, double z1, double wide, String cam) {
      for (String s : ids.split(" ")) {
         ROLE.put(s, new Object[]{sec, foes, z0, z1, wide, cam});
      }
   }

   static {
      // perto: atras do ombro. meio: de lado. ceu: de longe, olhando para cima. eu: de frente para o mago
      role("F G R V M FF FR GG GA RT RL VV VVV RS LS GH AH", 3.0, 5, 8, 11, 4, "perto");
      role("FL FM FV GT TT TS TH GM RM MH LL SM FG", 3.6, 5, 8, 11, 4, "meio");
      role("FA RR LA LM AA SA FGR FTM GS", 4.6, 8, 11, 17, 7, "ceu");
      role("FFF RRR LLL AAA MMM HHH", 6.0, 9, 13, 20, 9, "alto");
      role("LSA", 7.8, 9, 13, 18, 6, "alto");
      role("FGM", 4.0, 7, 9, 15, 6, "objeto");
      role("FSA", 7.0, 8, 9, 17, 8, "objeto");
      role("FVA", 3.4, 7, 13, 21, 4, "cometa");
      role("FAM", 4.6, 9, 10, 17, 7, "fogos");
      role("GVL", 5.5, 6, 6, 12, 8, "aurora");
      role("GVH", 5.0, 8, 9, 15, 6, "objeto");
      role("GTH", 3.6, 9, 9, 19, 5, "manada");
      role("GLS", 5.2, 6, 8, 11, 5, "foto");
      role("RLA", 5.0, 7, 9, 16, 7, "objeto");
      role("RAM", 6.0, 6, 9, 15, 6, "mesa");
      role("VSH", 8.6, 8, 9, 19, 8, "navio");
      role("TLS", 8.0, 9, 8, 15, 6, "mesa");
      role("TLH", 6.0, 6, 6, 12, 7, "arvore");
      role("TSA", 4.3, 9, 10, 15, 6, "boca");
      role("TMH", 5.6, 9, 8, 18, 8, "objeto");
      role("LMH", 6.0, 8, 8, 15, 7, "arvore");
      role("SMH", 6.0, 9, 9, 15, 7, "pendulo");
      role("AMH", 4.4, 6, 9, 14, 6, "objeto");
      role("VLA", 7.0, 8, 14, 20, 9, "baleia");
      role("FT GR", 4.0, 6, 9, 13, 5, "meio");
      role("L", 3.6, 5, 7, 10, 4, "meio");
      role("FS RV VT SH AM TA GL LH TTT GGG", 4.0, 7, 5, 8, 6, "volta");
      role("MM HH VL RH FH VH RA VS", 3.6, 3, 7, 9, 4, "eu");
      role("T S H", 3.6, 4, 9, 11, 4, "lado");
      role("GV", 3.6, 0, 9, 11, 3, "sobe");
      role("TM", 3.6, 0, 9, 11, 3, "salto");
      role("VM", 6.9, 5, 10, 14, 5, "volta");
      role("RVA", 2.4, 6, 8, 12, 6, "lado");
      role("RTM", 3.0, 7, 8, 18, 3, "trilho");
      role("SAH", 5.0, 6, 10, 14, 6, "olho");
      role("SSS TL SS", 5.0, 6, 9, 13, 6, "meio");
      role("A", 3.4, 0, 7, 7, 1, "volta");
      role("VA", 4.0, 0, 7, 7, 1, "portal");
   }

   static void write(List<Clip> l) {
      for (Formula f : Formula.book()) {
         String id = f.form;
         Object[] o = ROLE.getOrDefault(id, new Object[]{3.6, 5, 8.0, 11.0, 4.0, "meio"});
         double sec = (double)o[0];
         String cam = (String)o[5];
         double tz = ((double)o[2] + (double)o[3]) / 2;
         Clip c = Script.field(l, "p_" + id, sec + 0.3, 13050);
         c.heading = 270;
         boolean walk = id.equals("GV");
         Script.mage(c, 0, 0, t -> walk ? new double[]{0, t < 1.2 ? 5 : -30} : id.equals("A") ? t < 0.5 ? new double[]{0, 6} : new double[]{Math.sin((t - 0.5) * 2.6) * 42, -12 - 10 * Math.cos((t - 0.5) * 4)} : Script.aimAt(c, 0, id.equals("TM") ? 3 : 1.0, tz));
         if ((int)o[1] > 0) {
            Script.foes(c, (int)o[1], (double)o[2], (double)o[3], (double)o[4], !cam.equals("lado"));
         }

         c.cue(0.25, () -> Script.cast(c, Director.me(), id, 0, 0.9, tz));
         switch (id) {
            case "A" -> {
               Runnable old = c.setup;
               c.setup = () -> {
                  old.run();
                  net.minecraft.world.entity.Mob pig = EntityType.PIG.create(Director.me().serverLevel());
                  Script.put(c, pig, 0, 7);
                  Script.calm(pig, 400);
               };
            }
            case "T" -> c.cue(1.9, () -> Script.cast(c, Director.me(), id, 0, 1.3, tz));
            case "FH" -> c.cue(1.5, () -> Director.server(() -> Works.reborn(Director.me())));
            case "RH" -> {
               c.cue(1.2, () -> Script.cast(c, Director.me(), "FF", -2, 1, tz));
               c.cue(1.5, () -> Script.cast(c, Director.me(), "FF", 2, 1, tz));
            }
            case "VS" -> {
               c.cue(1.1, () -> Script.cast(c, Director.me(), "G", 0, 1, tz));
               c.cue(2.0, () -> Script.cast(c, Director.me(), "F", 0, 1, tz));
            }
            case "VM" -> {
               for (int i = 0; i < 14; i++) {
                  int k = i;
                  c.cue(0.7 + i * 0.25, () -> Director.server(() -> {
                     Arrow a = new Arrow(Director.me().level(), 0, 0, 0);
                     Vec3 from = c.w(Math.sin(k * 2.3) * 7, 2.5 + k % 3, 13), to = c.w(0, 1.3, 0);
                     a.setPos(from);
                     a.shoot(to.x - from.x, to.y - from.y + 1.6, to.z - from.z, 1.4F, 2);
                     Director.me().level().addFreshEntity(a);
                  }));
               }
            }
            case "FVA" -> {
               Runnable each = c.each;
               c.each = () -> {
                  each.run();
                  Vec3 now = Minecraft.getInstance().player.position();
                  Director.server(() -> Director.me().setPos(now));
               };
            }
            case "GLS" -> {
               c.cue(1.4, () -> Script.cast(c, Director.me(), "VV", 0, 1, tz));
               c.cue(2.3, () -> Script.cast(c, Director.me(), "FF", 0, 1, tz));
            }
            case "GV", "VL" -> {
               Runnable each = c.each;
               c.each = () -> {
                  each.run();
                  LocalPlayer p = Minecraft.getInstance().player;
                  Vec3 now = p.position();
                  Director.server(() -> Director.me().setPos(now));
                  if (Director.sec() > 0.5) {
                     Vec3 v = p.getLookAngle().multiply(1, 0, 1).normalize().scale(0.34);
                     p.setDeltaMovement(v.x, p.getDeltaMovement().y, v.z);
                     if (p.onGround() && Director.sec() > 1.2) {
                        p.setDeltaMovement(v.x, 0.34, v.z);
                     }
                  }
               };
            }
            case "TM" -> {
               Runnable each = c.each;
               c.each = () -> {
                  each.run();
                  LocalPlayer p = Minecraft.getInstance().player;
                  double t = Director.sec();
                  Vec3 now = p.position();
                  Director.server(() -> Director.me().setPos(now));
                  if (t > 0.6 && t < 1.9 && p.onGround()) {
                     Vec3 v = p.getLookAngle().multiply(1, 0, 1).normalize().scale(0.36);
                     p.setDeltaMovement(v.x, p.getDeltaMovement().y, v.z);
                  }
               };
            }
            default -> {
            }
         }

         c.cam = (t, s) -> {
            double k = t / sec;
            switch (cam) {
               case "perto" -> Script.set(c, s, 2.7 - k * 0.5, 2.5, -3.6 + k * 0.6, -0.6, 1.5, 9, 54);
               case "meio" -> Script.set(c, s, 7.6 - k, 3.0, 1.0 + k * 1.2, -0.4, 1.7, tz - 1.6, 56);
               case "ceu" -> Script.set(c, s, 9.5 - k * 1.5, 2.4, -2.5 + k, 0, 4.4, tz, 66);
               case "alto" -> Script.set(c, s, 12 - k * 1.5, 2.0, -5 + k, 0, 7.4, tz, 76);
               case "boca" -> Script.set(c, s, 11.5 - k * 1.5, 4.6, 1.5 + k, 0, 2.4, tz, 68);
               case "fogos" -> Script.set(c, s, 6.5 - k, 1.8, 2.5, 0, 7.4, tz, 84);
               case "manada" -> Script.set(c, s, 11.0 - k * 1.5, 3.0, tz - 1 + k * 3, 0, 2.0, tz - 5 + k * 8, 72);
               case "objeto" -> Script.set(c, s, 9.0 - k * 1.5, 3.4, 2.0 + k, 0, 3.0, tz, 64);
               case "mesa" -> Script.set(c, s, 7.5 - k * 2, 8.5, 1.5 + k, 0, 0.6, tz, 62);
               case "arvore" -> Script.set(c, s, 9.5 - k * 1.5, 3.2, -4.0 + k * 1.5, 0, 4.6, tz - 1, 68);
               case "aurora" -> Script.set(c, s, 3.5 - k * 2, 1.7, -7.5, 0, 6.6, 6, 84);
               case "pendulo" -> Script.set(c, s, 3.5 - k, 2.6, -2.0 + k, 0, 5.0, tz, 76);
               case "navio" -> Script.set(c, s, 2.5, 3.0, 0.5, 9 - k * 15, 4.4, 15, 76);
               case "foto" -> Script.set(c, s, 1.5, 2.2, -1.4 - k * 0.5, 0, 1.6, 7, 82);
               case "cometa" -> Script.set(c, s, 10.0, 2.6, 13.0 + k * 3, 0, 3.0, 3 + k * 20, 78);
               case "baleia" -> Script.set(c, s, 3.0, 2.0, -7, 0, 7.6, tz, 78);
               case "volta" -> Script.set(c, s, Math.sin(2.5 + k * 0.5) * 8, 3.6, Math.cos(2.5 + k * 0.5) * 8, 0, 1.5, 0.8, 54);
               case "eu" -> Script.set(c, s, 3.0 - k * 1.2, 1.5, 4.6, 0, 1.3, 0, 56);
               case "lado" -> Script.set(c, s, 9.5, 2.6, 3.5 + k, 0, 1.5, 6.0, 56);
               case "sobe" -> Script.set(c, s, 7.5, 3.0, 4 + k * 5, 0, 2.0 + k * 1.8, 4 + k * 10, 68);
               case "salto" -> Script.set(c, s, 13, 3.0, 8 + k * 3, 0, 3.0, 7 + k * 4, 62);
               case "trilho" -> Script.set(c, s, 7.0, 2.2, 13 - k, -0.5, 1.9, 3 + k * 9, 66);
               case "olho" -> Script.set(c, s, 7 - k, 2.6, 15, -0.5, 5.4, -1.5, 72);
               default -> Script.set(c, s, 3.4 - k, 2.2, -4.2 + k * 1.5, 0, 1.8, 6, 68);
            }
         };
      }
   }
}
