package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** As dezoito Obras da 7.1: cada uma tem o seu objeto, o seu ritmo e o seu jeito de jogar. */
final class Obras {
   /** Numeros das pecas montadas no cliente (client/Props). */
   static final int ANVIL = 0, JAWS = 1, TREE = 2, ANCHOR = 3, SCYTHE = 4, SHIP = 5, BELL = 6, MAMMOTH = 7, BUMPER = 8, BOARD = 9, PIECE = 10, DIE = 20;

   private Obras() {
   }

   static void register() {
      Magic.form("FGM", Obras::anvil);
      Magic.form("FSA", Obras::quasar);
      Magic.form("FVA", Obras::comet);
      Magic.form("FAM", Obras::fireworks);
      Magic.form("GVL", Obras::aurora);
      Magic.form("GVH", Obras::bubbles);
      Magic.form("GTH", Obras::stampede);
      Magic.form("GLS", Obras::photo);
      Magic.form("RLA", Obras::stars);
      Magic.form("RAM", Obras::pinball);
      Magic.form("VSH", Obras::ship);
      Magic.form("TLS", Obras::chess);
      Magic.form("TLH", Obras::tree);
      Magic.form("TSA", Obras::devour);
      Magic.form("TMH", Obras::anchor);
      Magic.form("LMH", Obras::bell);
      Magic.form("SMH", Obras::pendulum);
      Magic.form("AMH", Obras::die);
   }

   private static Vec3 flat(Vec3 v) {
      Vec3 f = v.multiply(1.0, 0.0, 1.0);
      return f.lengthSqr() < 1.0E-5 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
   }

   private static Fx prop(Cast c, int what, Vec3 at, Vec3 face, double size, int life) {
      return new Fx(FxMsg.MODEL, at).to(face).p(what).size(size).color(c.c1, c.c2).life(life);
   }

   private static boolean heavy(LivingEntity e) {
      return e.getMaxHealth() > 120.0F || e.getBbWidth() > 2.4F;
   }

   /** Poe alguem numa velocidade certa, sem empurrao acumulado. */
   private static void fling(LivingEntity e, Vec3 v) {
      e.setDeltaMovement(v);
      e.hurtMarked = true;
      e.hasImpulse = true;
      e.fallDistance = 0.0F;
   }

   // ---- Fogo, Gelo e Metal: a Bigorna ----

   private static void anvil(Cast c) {
      Vec3 at = c.ground(38.0);
      Live l = c.live(84, at, x -> {
         if (x.age == 8) {
            c.blast(at, 4.6, 14.0);
            c.shock(at, 9.0);
            c.shake(at, 1.2);
            c.impact(at);
            c.sound(at, SoundEvents.ANVIL_LAND, 2.0, 0.4);
            c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.4, 0.6);
         }

         int i = x.age == 30 ? 0 : x.age == 48 ? 1 : x.age == 66 ? 2 : -1;
         if (i >= 0) { // ferro quente, tempera, ferro quente
            boolean cold = i == 1;
            Rune r = cold ? Rune.GELO : Rune.FOGO;
            double reach = 6.5 + 2.0 * i;
            Vec3 top = at.add(0.0, 3.3, 0.0);
            new Fx(FxMsg.SHOCK, at.add(0.0, 0.3, 0.0)).size(reach * 1.5).color(r.c1, r.c2).life(18).send(c.level);
            c.burst(top, 2.2, r);
            c.burst(top, 1.4, Rune.METAL);
            for (LivingEntity e : c.living(at, reach)) {
               c.hit(e, 9.0 + 2.0 * i);
               c.push(e, Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(0.3).add(0.0, 0.5, 0.0));
               if (cold) {
                  Touch.freeze(c, e, 30);
               } else {
                  Regalia.burn(e, 6);
               }
            }

            c.shake(at, 1.0);
            c.impact(at);
            c.sound(at, SoundEvents.ANVIL_USE, 2.4, 0.5 + 0.1 * i);
            c.sound(at, cold ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.BLAZE_SHOOT, 1.6, 0.6);
         }
      });
      l.show(prop(c, ANVIL, at, flat(c.look), 1.0, 88));
      c.fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(5.0).p(8).life(20).send(c.level);
   }

   // ---- Fogo, Sombra e Arcano: o Quasar ----

   private static void quasar(Cast c) {
      Vec3 at = c.ground(32.0).add(0.0, 2.6, 0.0);
      Map<LivingEntity, Integer> last = new HashMap<>();
      Live[] jet = new Live[2];
      for (int i = 0; i < 2; i++) {
         int s = i == 0 ? 1 : -1;
         jet[i] = c.live(160, at, x -> {
            double a = Math.pow(x.age / 160.0, 1.7) * 22.0, len = 15.0 * Math.min(1.0, x.age / 14.0);
            Vec3 d = new Vec3(Math.cos(a), -0.06, Math.sin(a)).scale(s);
            Vec3 end = at.add(d.scale(len));
            x.moveTo(at, end);
            for (LivingEntity e : c.along(at, end, 0.7)) {
               if (x.age - last.getOrDefault(e, -99) > 7) {
                  last.put(e, x.age);
                  c.hit(e, 7.0);
                  c.push(e, d.scale(0.45).add(0.0, 0.18, 0.0));
                  c.impact(Cast.center(e));
               }
            }
         });
         jet[i].show(new Fx(FxMsg.BEAM, at).to(at.add(0.0, 0.1, 0.0)).size(0.55).color(0xFF8A2E, 0xFFF1C4).life(164));
      }

      Live core = c.live(162, at, x -> {
         for (LivingEntity e : c.living(at, 7.0)) {
            c.pull(e, at, 0.10);
            if (x.age % 10 == 0 && Cast.center(e).distanceTo(at) < 2.4) {
               c.poke(e, 4.0);
            }
         }

         if (x.age % 20 == 0) {
            c.sound(at, SoundEvents.BEACON_AMBIENT, 2.0, 0.5 + x.age / 110.0);
         }
      });
      core.show(new Fx(FxMsg.HOLE, at).size(1.15).to(new Vec3(0.15, 1.0, 0.1)).color(0xFF8A2E, 0xFFF1C4).life(166));
      core.onEnd(() -> {
         c.shock(at, 14.0);
         c.burst(at, 3.2, Rune.FOGO);
         c.burst(at, 3.0, Rune.ARCANO);
         c.blast(at, 7.0, 20.0);
         c.shake(at, 1.3);
         c.impact(at);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 2.0, 0.6);
         c.sound(at, SoundEvents.WARDEN_SONIC_BOOM, 1.2, 1.5);
      });
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 2.0, 0.5);
   }

   // ---- Fogo, Vento e Arcano: o Cometa ----

   private static void comet(Cast c) {
      UUID id = c.caster.getUUID();
      Boons.MIST.put(id, c);
      Set<LivingEntity> done = new HashSet<>();
      LivingEntity p = c.caster;
      fling(p, new Vec3(0.0, 0.7, 0.0));
      Works.soft(p, 120);
      Live l = c.live(64, Cast.center(p), x -> {
         p.fallDistance = 0.0F;
         Vec3 from = x.pos, now = Cast.center(p);
         if (x.age > 5) {
            c.follow();
            fling(p, c.look.scale(Math.min(1.75, 0.8 + x.age * 0.05)));
         }

         x.moveTo(now, c.look);
         if (x.age > 3 && from.distanceTo(now) > 0.2) { // a cauda
            boolean hot = x.age % 2 == 0;
            new Fx(FxMsg.BEAM, from).to(now).size(hot ? 0.85 : 0.5).color(hot ? 0x5A8CFF : 0xFF9A3C, hot ? 0xBFE0FF : 0xFFF0C0).life(22).send(c.level);
         }

         for (LivingEntity e : c.along(from, now.add(c.look), 1.7)) {
            if (done.add(e)) {
               c.hit(e, 9.0);
               c.push(e, c.look.scale(1.1).add(0.0, 0.6, 0.0));
               c.impact(Cast.center(e));
            }
         }

         if (x.age % 4 == 0) {
            c.sound(now, SoundEvents.BLAZE_SHOOT, 0.7, 0.5);
         }

         if (x.age > 9 && (p.horizontalCollision || p.verticalCollision || p.isInWater() || p.isShiftKeyDown())) {
            x.kill();
         }
      });
      l.show(new Fx(FxMsg.ORB, l.pos).p(0).size(1.9).color(0x8FC4FF, 0xFFFFFF).life(68));
      l.show(new Fx(FxMsg.AURA, p).p(0).size(1.2).color(Rune.FOGO.c1, 0x8FC4FF).life(68));
      Runnable off = () -> Boons.MIST.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(() -> {
         off.run();
         fling(p, new Vec3(0.0, 0.45, 0.0));
         Vec3 at = c.floor(Cast.center(p));
         Basics.explode(c, at.add(0.0, 0.6, 0.0), 6.5, 22.0, Rune.FOGO);
         c.shock(at, 14.0);
         c.shake(at, 1.5);
         c.impact(at);
         for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8.0;
            Vec3 q = c.floor(at.add(Math.cos(a) * 2.4, 1.0, Math.sin(a) * 2.4));
            new Fx(FxMsg.ROCK, q).to(q.add(Math.cos(a) * 3.0, 0.3, Math.sin(a) * 3.0)).block(c.soil(q)).size(1.0).life(-26).send(c.level);
         }

         c.sound(at, SoundEvents.GENERIC_EXPLODE, 2.4, 0.5);
      });
      c.sound(c.eye, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2.0, 0.5);
      c.sound(c.eye, SoundEvents.ENDER_DRAGON_FLAP, 2.0, 0.6);
   }

   // ---- Fogo, Arcano e Metal: Fogos de Artificio ----

   private static final int[] SPARK = {0xFF4E5E, 0xFFC23C, 0x5CE0FF, 0xC07CFF, 0x6DFF9C, 0xFF8AE0, 0xFFF0B0};

   private static void fireworks(Cast c) {
      Vec3 at = c.ground(36.0);
      List<LivingEntity> l = c.nearest(at, 11.0);
      for (int i = 0; i < 9; i++) {
         LivingEntity e = i < l.size() ? l.get(i) : null;
         Vec3 from = e == null ? c.floor(c.around(at, 7.0).add(0.0, 1.0, 0.0)) : e.position();
         int k = i, one = SPARK[i % 7], two = SPARK[(i * 3 + 2) % 7];
         boolean ride = e != null && !heavy(e);
         c.delay(2 + i * 5, () -> {
            double[] y = {0.0};
            Vec3 base = e != null && e.isAlive() ? e.position() : from;
            Vec3 lean = new Vec3(c.rand(0.10), 0.0, c.rand(0.10));
            c.sound(base, SoundEvents.FIREWORK_ROCKET_LAUNCH, 2.0, 0.8 + 0.05 * k);
            Live r = c.live(17 + c.rnd.nextInt(5), base, x -> {
               y[0] += 0.45 + x.age * 0.03;
               Vec3 q = base.add(lean.scale(x.age)).add(0.0, y[0], 0.0);
               x.moveTo(q.add(0.0, 1.0, 0.0), new Vec3(0.0, 1.0, 0.0));
               if (ride && e.isAlive()) {
                  fling(e, q.subtract(e.position()).scale(0.7));
               }

               new Fx(FxMsg.BURST, q).size(0.28).p(5).color(0xFFD27A, one).life(14).send(c.level);
            });
            r.show(new Fx(FxMsg.ORB, base).p(5).size(0.42).color(one, 0xFFFFFF).life(26));
            r.onEnd(() -> {
               Vec3 q = r.pos;
               for (int s = 0; s < 3; s++) {
                  new Fx(FxMsg.BURST, q).size(3.4 - s * 0.8).p(s == 1 ? 7 : 5).color(s == 1 ? two : one, s == 2 ? 0xFFFFFF : two).life(44).send(c.level);
               }

               new Fx(FxMsg.SHOCK, q).size(7.0).color(one, two).life(14).send(c.level);
               if (e != null && e.isAlive()) {
                  c.hit(e, 18.0);
               }

               for (LivingEntity o : c.living(q, 4.0)) {
                  if (o != e) {
                     c.poke(o, 7.0);
                  }
               }

               c.impact(q);
               c.sound(q, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 3.0, 0.8 + c.rnd.nextDouble() * 0.4);
               c.sound(q, SoundEvents.FIREWORK_ROCKET_TWINKLE, 2.0, 1.0);
            });
         });
      }
   }

   // ---- Gelo, Vento e Luz: Aurora Boreal ----

   private static void aurora(Cast c) {
      Vec3 at = c.floor(c.caster.position().add(0.0, 0.5, 0.0));
      Live l = c.live(340, at, x -> {
         if (x.age % 20 == 10) {
            for (LivingEntity e : c.allies(at, 15.0)) {
               e.heal(1.5F);
               e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 1, false, false));
               if (e instanceof ServerPlayer p) {
                  Mage.of(p).gain(4);
               }
            }
         }

         if (x.age % 12 == 0) {
            for (LivingEntity e : c.living(at, 15.0)) {
               e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 60, e.getTicksFrozen() + 40));
               Touch.slow(e, 30, 1);
               if (x.age % 72 == 0) {
                  c.hit(e, 6.0);
                  Touch.freeze(c, e, 34);
                  new Fx(FxMsg.PILLAR, c.floor(e.position())).size(0.5).p(14).color(0x6CFFC0, 0xC07CFF).life(18).send(c.level);
               }
            }
         }

         if (x.age % 72 == 0) {
            c.impact(c.nearest(at, 15.0).stream().findFirst().map(Cast::center).orElse(at));
         }

         if (x.age % 50 == 5) {
            c.sound(at, SoundEvents.AMETHYST_BLOCK_RESONATE, 2.4, 0.5 + c.rnd.nextDouble() * 0.5);
         }
      });
      l.show(new Fx(FxMsg.AURORA, at).to(flat(c.look)).size(15.0).color(0x4CFFB0, 0xB06CFF).life(344));
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 1.4, 1.4);
   }

   // ---- Gelo, Vento e Sangue: Bolhas ----

   private static void bubbles(Cast c) {
      Vec3 at = c.ground(34.0);
      List<LivingEntity> l = c.nearest(at, 9.5);
      if (l.isEmpty()) {
         c.failed = "Mire perto de alguém";
         return;
      }

      int n = 0;
      for (LivingEntity e : l) {
         if (n++ >= 10) {
            break;
         }

         if (heavy(e)) { // grande demais para caber: estouram em cima dele
            for (int i = 0; i < 4; i++) {
               c.delay(6 + 8 * i, () -> {
                  Vec3 q = Cast.center(e).add(c.rand(1.5), c.rand(1.0), c.rand(1.5));
                  new Fx(FxMsg.DOME, q).size(1.6).color(0x9FE8FF, 0xFFC4EE).life(10).send(c.level);
                  c.hit(e, 6.0);
                  c.impact(q);
               });
            }

            continue;
         }

         int late = n * 3;
         double y0 = e.getY(), top = 4.0 + c.rnd.nextDouble() * 3.0, drift = c.rnd.nextDouble() * 6.0;
         float[] had = {e.getHealth()};
         Live b = c.live(112 + late * 2, Cast.center(e), x -> {
            if (!e.isAlive()) {
               x.kill();
               return;
            }

            double want = y0 + top * Math.min(1.0, x.age / 40.0) + 0.35 * Math.sin(x.age * 0.11 + drift);
            fling(e, new Vec3(0.05 * Math.sin(x.age * 0.05 + drift), Math.max(-0.3, Math.min(0.3, (want - e.getY()) * 0.3)), 0.05 * Math.cos(x.age * 0.06 + drift)));
            if (x.age == 20) {
               had[0] = e.getHealth();
            }

            if (x.age > 20 && e.getHealth() < had[0] - 0.5F) { // alguem acertou: estoura antes
               x.kill();
            }
         });
         b.show(new Fx(FxMsg.DOME, e).size(Math.max(1.25, e.getBbHeight() * 0.78)).color(0x9FE8FF, 0xFFC4EE).life(122 + late * 2));
         b.onEnd(() -> {
            if (!e.isAlive()) {
               return;
            }

            Vec3 q = Cast.center(e);
            new Fx(FxMsg.BURST, q).size(1.3).p(1).color(0x9FE8FF, 0xFFC4EE).life(20).send(c.level);
            c.sound(q, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 2.0, 0.7);
            c.sound(q, SoundEvents.GENERIC_SPLASH, 0.8, 1.5);
            fling(e, new Vec3(0.0, -1.5, 0.0));
            Live f = c.live(24, q, x -> {
               if (e.onGround() || !e.isAlive()) {
                  x.kill();
               }
            });
            f.onEnd(() -> {
               Vec3 g = c.floor(e.position().add(0.0, 0.4, 0.0));
               e.fallDistance = 0.0F;
               c.hit(e, 14.0);
               c.living(g, 2.8).forEach(o -> c.poke(o, 5.0));
               new Fx(FxMsg.SHOCK, g).size(4.2).color(0x9FE8FF, 0xFFC4EE).life(12).send(c.level);
               c.impact(g);
               c.sound(g, SoundEvents.GENERIC_SPLASH, 1.3, 0.7);
            });
         });
      }

      c.sound(at, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 2.0, 0.8);
   }

   // ---- Gelo, Terra e Sangue: Estouro da Manada ----

   private static void stampede(Cast c) {
      Vec3 dir = flat(c.look), side = new Vec3(-dir.z, 0.0, dir.x), home = c.floor(c.caster.position().subtract(dir.scale(9.0)).add(0.0, 2.0, 0.0));
      Map<LivingEntity, Integer> last = new HashMap<>();
      double[][] herd = {{0.0, 0.0, 1.25}, {-3.4, -2.6, 1.0}, {3.3, -3.4, 1.05}, {-1.4, -6.4, 0.8}, {5.8, -6.6, 0.85}, {-6.2, -5.8, 0.9}};
      for (int i = 0; i < herd.length; i++) {
         double[] h = herd[i];
         int k = i;
         Vec3 from = c.floor(home.add(side.scale(h[0])).add(dir.scale(h[1])).add(0.0, 2.0, 0.0));
         Live l = c.live(70, from, x -> {
            Vec3 to = x.pos.add(dir.scale(Math.min(0.95, 0.3 + x.age * 0.05))), g = c.floor(to.add(0.0, 2.4, 0.0));
            to = new Vec3(to.x, Math.abs(g.y - to.y) < 3.4 ? to.y + (g.y - to.y) * 0.4 : to.y, to.z);
            for (LivingEntity e : c.along(x.pos.add(0.0, 1.2, 0.0), to.add(dir.scale(1.6)).add(0.0, 1.2, 0.0), 1.1 * h[2])) {
               if (x.age - last.getOrDefault(e, -99) > 9) {
                  last.put(e, x.age);
                  c.hit(e, 11.0);
                  c.push(e, dir.scale(0.9).add(side.scale(c.rand(0.5))).add(0.0, 0.75, 0.0));
                  Touch.freeze(c, e, 12);
                  c.impact(Cast.center(e));
                  c.sound(e.position(), SoundEvents.RAVAGER_ATTACK, 1.2, 0.8);
               }
            }

            x.moveTo(to, dir);
            if ((x.age + k * 3) % 9 == 0) {
               new Fx(FxMsg.CLOUD, to).size(0.9).color(0xCFE8F4, 0xFFFFFF).life(20).send(c.level);
               c.sound(to, SoundEvents.RAVAGER_STEP, 1.8, 0.6);
               c.shake(to, 0.28);
            }
         });
         l.show(prop(c, MAMMOTH, from, dir, h[2], 74));
      }

      c.sound(c.eye, SoundEvents.RAVAGER_ROAR, 2.4, 0.5);
      c.sound(c.eye, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(2).value(), 1.2, 0.7);
   }

   // ---- Gelo, Luz e Sombra: a Foto ----

   private static void photo(Cast c) {
      Vec3 dir = c.look, side = Basics.across(dir, 0.0), up = side.cross(dir).normalize(), eye = c.eye;
      up = up.y < 0.0 ? up.scale(-1.0) : up;
      Vec3 mid = eye.add(dir.scale(7.0)), u = up;
      Vec3[] k = {mid.add(side.scale(5.2)).add(u.scale(3.0)), mid.add(side.scale(-5.2)).add(u.scale(3.0)), mid.add(side.scale(-5.2)).add(u.scale(-2.6)), mid.add(side.scale(5.2)).add(u.scale(-2.6))};
      List<LivingEntity> in = new ArrayList<>();
      for (LivingEntity e : c.nearest(eye, 28.0)) {
         Vec3 to = Cast.center(e).subtract(eye);
         if (to.normalize().dot(dir) > 0.76 && c.block(eye, Cast.center(e)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
            in.add(e);
         }
      }

      for (int i = 0; i < 4; i++) {
         c.live(92, k[i], null).show(new Fx(FxMsg.BEAM, k[i]).to(k[(i + 1) % 4]).size(0.24).color(0xFFFFFF, 0xFFF6DC).life(94));
      }

      new Fx(FxMsg.SHOCK, mid).size(14.0).color(0xFFFFFF, 0xFFFFFF).life(9).send(c.level);
      new Fx(FxMsg.BURST, c.hand()).size(2.4).p(5).color(0xFFFFFF, 0xFFF6DC).life(12).send(c.level);
      for (LivingEntity e : in) {
         TimeStop.freeze(e, 92, true);
         new Fx(FxMsg.CIRCLE, e).size(0.7 + e.getBbWidth()).p(6).color(0xFFFFFF, 0xB9B4C8).life(92).send(c.level);
      }

      c.sound(eye, SoundEvents.SPYGLASS_USE, 2.0, 1.6);
      c.sound(eye, SoundEvents.DISPENSER_DISPENSE, 2.0, 1.9);
      c.sound(eye, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0, 1.9);
      Live rip = c.live(90, mid, x -> {
         if (x.age == 30 || x.age == 60) {
            c.sound(mid, SoundEvents.NOTE_BLOCK_HAT.value(), 1.5, 1.0);
         }
      });
      rip.dismissable = false;
      rip.onEnd(() -> { // rasga a foto: quem esta nela rasga junto
         for (Vec3 q : k) {
            new Fx(FxMsg.BURST, q).size(1.2).p(5).color(0xFFFFFF, 0xFFF6DC).life(20).send(c.level);
         }

         c.fx(FxMsg.SLASH, mid).to(dir).size(6.5).p(0.7).color(0xFFFFFF, 0xB9B4C8).life(-14).send(c.level);
         c.sound(mid, SoundEvents.BOOK_PAGE_TURN, 2.4, 0.5);
         c.sound(mid, SoundEvents.GLASS_BREAK, 1.6, 0.8);
         for (LivingEntity e : in) {
            if (e.isAlive()) {
               c.delay(2, () -> {
                  c.hit(e, 15.0);
                  c.fx(FxMsg.SLASH, Cast.center(e)).to(dir).size(1.8).p(0.7).color(0xFFFFFF, 0xB9B4C8).life(-10).send(c.level);
                  c.impact(Cast.center(e));
               });
            }
         }
      });
   }

   // ---- Raio, Luz e Arcano: a Constelacao ----

   private static void stars(Cast c) {
      Vec3 at = c.ground(36.0);
      List<Vec3> pts = new ArrayList<>();
      for (LivingEntity e : c.nearest(at, 12.0)) {
         if (pts.size() < 7) {
            pts.add(e.position());
         }
      }

      for (int i = 0; pts.size() < 5; i++) {
         double a = i * 2.4 + 0.5;
         pts.add(c.floor(at.add(Math.cos(a) * 6.0, 1.5, Math.sin(a) * 6.0)));
      }

      // em volta do meio, para a figura nao se cruzar
      Vec3 mid = pts.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / pts.size());
      pts.sort(java.util.Comparator.comparingDouble(p -> Math.atan2(p.z - mid.z, p.x - mid.x)));
      int n = pts.size();
      List<Vec3> sky = new ArrayList<>();
      for (int i = 0; i < n; i++) {
         Vec3 s = pts.get(i).add(0.0, 7.0 + 1.3 * Math.sin(i * 2.1), 0.0);
         sky.add(s);
         c.delay(1 + i * 4, () -> {
            c.live(108, s, null).show(new Fx(FxMsg.ORB, s).p(5).size(0.75).color(Rune.LUZ.c1, 0xFFFFFF).life(112));
            c.sound(s, SoundEvents.AMETHYST_BLOCK_CHIME, 3.0, 0.7 + 0.1 * sky.indexOf(s));
         });
      }

      for (int i = 0; i < n; i++) { // liga uma na outra
         Vec3 a = sky.get(i), b = sky.get((i + 1) % n);
         c.delay(n * 4 + 4 + i * 4, () -> {
            c.live(70, a, null).show(new Fx(FxMsg.BEAM, a).to(b).size(0.10).color(Rune.RAIO.c1, 0xFFFFFF).life(74));
            Touch.bolt(c, a, b, 0.2);
            c.sound(b, SoundEvents.NOTE_BLOCK_CHIME.value(), 2.0, 1.2);
         });
      }

      for (int w = 0; w < 3; w++) { // a figura inteira desce tres vezes
         int k = w;
         c.delay(n * 8 + 10 + w * 15, () -> {
            for (int i = 0; i < n; i++) {
               Vec3 a = sky.get(i), g = pts.get(i);
               Touch.bolt(c, a, g, 0.34);
               for (LivingEntity e : c.living(g, 2.6)) {
                  c.hit(e, 7.0 + 2.0 * k);
               }

               Vec3 h = pts.get((i + 1) % n);
               Touch.bolt(c, g.add(0.0, 0.4, 0.0), h.add(0.0, 0.4, 0.0), 0.16);
               for (LivingEntity e : c.along(g.add(0.0, 0.8, 0.0), h.add(0.0, 0.8, 0.0), 0.5)) {
                  c.poke(e, 5.0);
                  c.push(e, new Vec3(0.0, 0.35, 0.0));
               }

               c.impact(g);
            }

            c.fx(FxMsg.SHOCK, mid).size(12.0).life(14).send(c.level);
            c.shake(mid, 0.7);
            c.sound(mid, SoundEvents.TRIDENT_THUNDER, 1.6, 1.2 + 0.15 * k);
         });
      }
   }

   // ---- Raio, Arcano e Metal: Fliperama ----

   private static void pinball(Cast c) {
      Vec3 at = c.ground(32.0);
      List<Vec3> post = new ArrayList<>();
      for (int i = 0; i < 6; i++) {
         double a = i * Math.PI / 3.0;
         Vec3 p = c.floor(at.add(Math.cos(a) * 6.2, 1.5, Math.sin(a) * 6.2));
         post.add(p);
         c.live(170, p, null).show(prop(c, BUMPER, p, new Vec3(0.0, 0.0, 1.0), 1.0, 174));
      }

      post.add(at);
      c.live(170, at, null).show(prop(c, BUMPER, at, new Vec3(0.0, 0.0, 1.0), 1.35, 174));
      Map<LivingEntity, Integer> goal = new HashMap<>(), since = new HashMap<>();
      int[] score = {0};
      Live l = c.live(170, at, x -> {
         for (LivingEntity e : c.living(at, 8.5)) {
            if (heavy(e)) {
               if (x.age % 14 == 0) {
                  Vec3 p = post.get(c.rnd.nextInt(6)).add(0.0, 1.2, 0.0);
                  Touch.bolt(c, p, Cast.center(e), 0.2);
                  c.hit(e, 5.0);
                  c.impact(Cast.center(e));
                  score[0] += 100;
               }

               continue;
            }

            int g = goal.computeIfAbsent(e, q -> c.rnd.nextInt(7));
            Vec3 to = post.get(g).add(0.0, 1.0, 0.0), d = to.subtract(Cast.center(e));
            int t = since.merge(e, 1, Integer::sum);
            if (d.length() < 1.9 || t > 24) {
               c.hit(e, 4.5);
               score[0] += g == 6 ? 500 : 100;
               since.put(e, 0);
               int next = c.rnd.nextInt(7);
               goal.put(e, next == g ? (g + 3) % 7 : next);
               new Fx(FxMsg.SHOCK, to).size(2.6).color(SPARK[g], 0xFFFFFF).life(9).send(c.level);
               new Fx(FxMsg.BURST, to).size(0.8).p(7).color(SPARK[g], 0xFFFFFF).life(16).send(c.level);
               c.sound(to, SoundEvents.NOTE_BLOCK_BIT.value(), 1.6, 0.7 + 0.18 * g);
               c.sound(to, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0, 1.0 + 0.1 * g);
               c.impact(to);
            } else {
               fling(e, d.normalize().scale(0.95));
            }
         }

         if (x.age % 10 == 0 && c.caster instanceof ServerPlayer p) {
            Casting.say(p, "§e★ §f" + String.format("%06d", score[0]) + " §e★");
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(7.6).p(7).life(174));
      l.onEnd(() -> {
         c.shock(at, 12.0);
         for (LivingEntity e : c.living(at, 9.0)) {
            c.hit(e, 8.0);
            c.push(e, Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(1.3).add(0.0, 0.7, 0.0));
         }

         c.sound(at, SoundEvents.PLAYER_LEVELUP, 1.6, 0.8);
      });
      c.sound(at, SoundEvents.NOTE_BLOCK_PLING.value(), 2.0, 1.0);
      c.sound(at, SoundEvents.PISTON_EXTEND, 1.6, 0.8);
   }

   // ---- Vento, Sombra e Sangue: o Navio Fantasma ----

   private static void ship(Cast c) {
      Vec3 look = flat(c.look), dir = new Vec3(-look.z, 0.0, look.x), mid = c.ground(26.0);
      if (mid.distanceTo(c.caster.position()) < 9.0) {
         mid = c.floor(c.caster.position().add(look.scale(11.0)).add(0.0, 2.0, 0.0));
      }

      Vec3 goal = mid, from = mid.subtract(dir.scale(23.0));
      Map<LivingEntity, Integer> last = new HashMap<>();
      Live l = c.live(180, from, x -> {
         double q = x.age / 180.0;
         Vec3 to = from.add(dir.scale(46.0 * q));
         to = new Vec3(to.x, goal.y + 1.1 + 0.35 * Math.sin(x.age * 0.06), to.z);
         for (LivingEntity e : c.along(to.subtract(dir.scale(6.0)).add(0.0, 0.4, 0.0), to.add(dir.scale(7.0)).add(0.0, 0.4, 0.0), 2.0)) {
            if (x.age - last.getOrDefault(e, -99) > 20) {
               last.put(e, x.age);
               c.hit(e, 11.0);
               c.push(e, dir.scale(0.8).add(0.0, 0.7, 0.0));
               c.impact(Cast.center(e));
            }
         }

         x.moveTo(to, dir);
         if (x.age > 30 && x.age < 160 && x.age % 7 == 0) { // um canhao por vez, dos dois bordos
            List<LivingEntity> near = c.nearest(to, 22.0);
            double port = x.age / 7 % 5 * 2.0 - 4.0;
            LivingEntity e = near.isEmpty() ? null : near.get(c.rnd.nextInt(Math.min(5, near.size())));
            double s = e == null ? c.rnd.nextBoolean() ? 1.0 : -1.0 : Cast.center(e).subtract(to).dot(look) > 0.0 ? 1.0 : -1.0;
            Vec3 gun = to.add(dir.scale(port)).add(look.scale(2.1 * s)).add(0.0, 1.0, 0.0);
            Vec3 aim = e == null ? c.floor(gun.add(look.scale(11.0 * s)).add(c.rand(3.0), 0.0, c.rand(3.0))) : Cast.center(e);
            Live b = Basics.shoot(c, gun, aim.subtract(gun).normalize().add(0.0, 0.05, 0.0), 1.5, 0.5, 26, 1, 0.012, p -> {
               Basics.explode(c, p, 2.6, 7.5, Rune.SOMBRA);
               c.impact(p);
            }, null);
            b.show(new Fx(FxMsg.ROCK, gun).size(0.6).block(Blocks.BLACK_CONCRETE.defaultBlockState()).life(30));
            new Fx(FxMsg.CLOUD, gun).size(0.7).color(0x9FF5E6, 0xE8FFFA).life(20).send(c.level);
            new Fx(FxMsg.BURST, gun).size(0.7).p(0).color(0x54F0D0, 0xFFFFFF).life(12).send(c.level);
            c.sound(gun, SoundEvents.GENERIC_EXPLODE, 1.3, 1.3);
            c.sound(gun, SoundEvents.FIREWORK_ROCKET_BLAST, 1.6, 0.5);
         }

         if (x.age % 40 == 2) {
            c.sound(to, SoundEvents.SOUL_ESCAPE, 5.0, 0.5);
            c.sound(to, SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.6, 0.4);
         }

         if (x.age % 3 == 0) {
            new Fx(FxMsg.CLOUD, c.floor(to).add(c.rand(3.0), 0.0, c.rand(3.0))).size(0.9).color(0x2E6E6A, 0x9FF5E6).life(28).send(c.level);
         }
      });
      l.show(prop(c, SHIP, from, dir, 1.0, 184));
      c.sound(c.eye, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), 1.6, 0.5);
      c.sound(c.eye, SoundEvents.BELL_BLOCK, 1.4, 0.5);
   }

   // ---- Terra, Luz e Sombra: Xeque-Mate ----

   private static void chess(Cast c) {
      Vec3 at = c.ground(36.0), dir = flat(c.look), side = new Vec3(-dir.z, 0.0, dir.x);
      double sq = 1.6;
      Live l = c.live(176, at, x -> {
         int i = (x.age - 16) / 14;
         if (x.age >= 16 && (x.age - 16) % 14 == 0 && i < 8) {
            List<LivingEntity> near = c.nearest(at, 8.5);
            Vec3 to = near.isEmpty() ? at.add(c.rand(5.5), 0.0, c.rand(5.5)) : near.get(c.rnd.nextInt(Math.min(4, near.size()))).position();
            Vec3 d = to.subtract(at);
            double a = (Math.floor(d.dot(side) / sq) + 0.5) * sq, b = (Math.floor(d.dot(dir) / sq) + 0.5) * sq;
            Vec3 g = at.add(side.scale(a)).add(dir.scale(b));
            g = new Vec3(g.x, c.floor(g.add(0.0, 1.5, 0.0)).y, g.z);
            land(c, g, PIECE + i % 2 * 5 + (i < 4 ? 0 : 1 + c.rnd.nextInt(3)), dir, 1.0, 1.9, 12.0, 32);
         }

         if (x.age == 138) { // o rei fecha o jogo
            LivingEntity e = c.nearest(at, 8.5).stream().max(java.util.Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
            land(c, e == null ? at : c.floor(e.position().add(0.0, 0.5, 0.0)), PIECE + 4, dir, 2.2, 5.5, 26.0, 36);
         }
      });
      l.show(prop(c, BOARD, at, dir, sq, 180));
      c.sound(at, SoundEvents.STONE_PLACE, 2.0, 0.5);
      c.sound(at, SoundEvents.BELL_RESONATE, 1.4, 0.8);
   }

   private static void land(Cast c, Vec3 g, int piece, Vec3 dir, double size, double r, double hurt, int life) {
      new Fx(FxMsg.CIRCLE, g.add(0.0, 0.14, 0.0)).size(r).p(6).color(Rune.LUZ.c1, Rune.SOMBRA.c1).life(12).send(c.level);
      prop(c, piece, g, dir, size, life).send(c.level);
      c.delay(8, () -> {
         for (LivingEntity e : c.living(g.add(0.0, 0.6, 0.0), r)) {
            c.hit(e, hurt);
            c.push(e, Cast.center(e).subtract(g).multiply(1.0, 0.0, 1.0).normalize().scale(0.45 * size).add(0.0, 0.5, 0.0));
         }

         new Fx(FxMsg.SHOCK, g.add(0.0, 0.2, 0.0)).size(r * 2.0).color(Rune.LUZ.c1, Rune.SOMBRA.c1).life(12).send(c.level);
         new Fx(FxMsg.CLOUD, g).size(0.6 * size).color(0xB9B4C8, 0xF2EEFF).life(18).send(c.level);
         c.impact(g);
         c.shake(g, 0.35 * size);
         c.sound(g, SoundEvents.STONE_PLACE, 2.4, 0.5);
         c.sound(g, SoundEvents.ANVIL_LAND, 0.5 * size, 0.6);
         if (size > 2.0) {
            c.sound(g, SoundEvents.BELL_BLOCK, 3.0, 0.5);
            c.sound(g, SoundEvents.GENERIC_EXPLODE, 1.6, 0.6);
         }
      });
   }

   // ---- Terra, Luz e Sangue: a Arvore da Vida ----

   private static void tree(Cast c) {
      Vec3 at = c.ground(18.0);
      Live l = c.live(400, at, x -> {
         if (x.age < 30) {
            return;
         }

         Vec3 crown = at.add(0.0, 7.0, 0.0);
         if (x.age % 24 == 0) {
            for (LivingEntity e : c.allies(at, 12.0)) {
               if (e.getHealth() < e.getMaxHealth()) {
                  e.heal(2.0F);
                  new Fx(FxMsg.THREAD, crown).to(e).size(0.07).color(Rune.LUZ.c1, 0x8CFF7A).life(14).send(c.level);
               }
            }
         }

         if (x.age % 90 == 45) { // a fruta cai na mao de quem e amigo
            for (LivingEntity e : c.allies(at, 12.0)) {
               e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1, false, false));
               new Fx(FxMsg.BURST, Cast.center(e)).size(0.9).p(5).color(0xFFC94A, 0xFF6E6E).life(20).send(c.level);
               c.sound(e.position(), SoundEvents.GENERIC_EAT, 1.0, 1.0);
            }
         }

         if (x.age % 11 == 0) { // raiz em quem chegar perto
            List<LivingEntity> near = c.nearest(at, 12.0);
            if (!near.isEmpty()) {
               LivingEntity e = near.get(c.rnd.nextInt(Math.min(4, near.size())));
               Vec3 g = c.floor(e.position().add(0.0, 0.4, 0.0));
               for (int i = 0; i < 3; i++) {
                  new Fx(FxMsg.TENDRIL, c.around(g, 0.9)).to(e).size(e.getBbHeight() + 0.5).color(0x6B4A2A, 0x8CFF7A).life(30).send(c.level);
               }

               c.hit(e, 6.5);
               Touch.slow(e, 30, 5);
               Boons.bleed(c, e, 30);
               c.impact(g);
               c.sound(g, SoundEvents.ROOTED_DIRT_BREAK, 1.5, 0.6);
            }
         }
      });
      l.show(prop(c, TREE, at, flat(c.look), 1.0, 404));
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(6.0).p(4).color(0x8CFF7A, Rune.LUZ.c1).life(404));
      c.sound(at, SoundEvents.WARDEN_EMERGE, 0.8, 1.6);
      c.sound(at, SoundEvents.BONE_MEAL_USE, 2.0, 0.5);
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 1.0, 1.2);
   }

   // ---- Terra, Sombra e Arcano: Devorador de Mundos ----

   private static void devour(Cast c) {
      Vec3 at = c.ground(36.0);
      List<LivingEntity> eaten = new ArrayList<>();
      Live l = c.live(76, at, x -> {
         if (x.age < 24) {
            for (LivingEntity e : c.living(at, 10.0)) {
               c.pull(e, at.add(0.0, 0.3, 0.0), 0.30);
            }

            if (x.age % 4 == 0) {
               Vec3 q = c.floor(c.around(at, 5.0).add(0.0, 1.0, 0.0));
               new Fx(FxMsg.ROCK, q).to(at.add(0.0, -0.5, 0.0)).block(c.soil(q)).size(0.7).life(-16).send(c.level);
               c.shake(at, 0.4);
            }
         } else if (x.age == 27) { // fecha a boca
            for (LivingEntity e : c.living(at.add(0.0, 1.0, 0.0), 6.0)) {
               c.hit(e, 12.0);
               if (!heavy(e) && e.isAlive()) {
                  eaten.add(e);
                  TimeStop.freeze(e, 32, false);
                  e.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 32, 0, false, false));
               }
            }

            c.shock(at, 11.0);
            c.shake(at, 1.8);
            c.impact(at);
            c.sound(at, SoundEvents.WARDEN_ATTACK_IMPACT, 2.4, 0.5);
            c.sound(at, SoundEvents.EVOKER_FANGS_ATTACK, 2.0, 0.5);
         } else if (x.age == 42 || x.age == 50) {
            eaten.forEach(e -> c.poke(e, 5.0));
            c.sound(at, SoundEvents.GENERIC_EAT, 3.0, 0.4);
            c.shake(at, 0.5);
         } else if (x.age == 60) { // cospe
            for (LivingEntity e : eaten) {
               TimeStop.release(e);
               e.removeEffect(MobEffects.INVISIBILITY);
               c.hit(e, 9.0);
               fling(e, new Vec3(c.rand(0.6), 1.25, c.rand(0.6)));
            }

            c.living(at, 5.0).stream().filter(e -> heavy(e)).forEach(e -> c.hit(e, 14.0));
            new Fx(FxMsg.BURST, at.add(0.0, 1.0, 0.0)).size(4.5).p(3).color(Rune.SOMBRA.c1, Rune.ARCANO.c1).life(30).send(c.level);
            new Fx(FxMsg.CLOUD, at).size(1.6).color(0x3A2C4E, 0x8C6AD0).life(26).send(c.level);
            c.impact(at.add(0.0, 1.0, 0.0));
            c.sound(at, SoundEvents.PLAYER_BURP, 3.0, 0.35);
            c.sound(at, SoundEvents.LLAMA_SPIT, 2.0, 0.5);
         }
      });
      l.show(prop(c, JAWS, at, flat(c.look), 1.5, 80));
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(7.0).p(3).color(Rune.ARCANO.c1, Rune.SOMBRA.c1).life(30));
      Runnable free = () -> eaten.forEach(TimeStop::release);
      c.onDismiss(l, free);
      c.sound(at, SoundEvents.WARDEN_EMERGE, 1.6, 0.8);
      c.sound(at, SoundEvents.ENDER_DRAGON_GROWL, 1.2, 0.5);
   }

   // ---- Terra, Metal e Sangue: a Ancora ----

   private static void anchor(Cast c) {
      Vec3 at = c.ground(38.0), ring = at.add(0.0, 3.6, 0.0);
      List<LivingEntity> held = new ArrayList<>();
      Live l = c.live(108, at, x -> {
         if (x.age == 9) {
            c.blast(at, 4.5, 15.0);
            c.shock(at, 10.0);
            c.shake(at, 1.4);
            c.impact(at);
            Touch.crystals(c, at, 8, 2.6, 2.2, Rune.TERRA);
            c.sound(at, SoundEvents.ANVIL_LAND, 2.4, 0.4);
            c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.8, 0.5);
         }

         if (x.age >= 16 && x.age <= 40 && x.age % 3 == 0 && held.size() < 9) {
            for (LivingEntity e : c.nearest(at, 17.0)) {
               if (!held.contains(e)) {
                  held.add(e);
                  c.live(100 - x.age, ring, null).show(new Fx(FxMsg.CHAIN, ring).to(e).size(0.13).color(Rune.METAL.c1, Rune.SANGUE.c1).life(104 - x.age));
                  c.hit(e, 4.0);
                  Boons.bleed(c, e, 50);
                  c.sound(e.position(), SoundEvents.CHAIN_PLACE, 2.0, 0.6);
                  c.sound(e.position(), SoundEvents.TRIDENT_HIT, 0.8, 0.7);
                  break;
               }
            }
         }

         if (x.age > 40) {
            for (LivingEntity e : held) {
               if (e.isAlive()) {
                  c.pull(e, at.add(0.0, 0.8, 0.0), 0.34);
                  if (x.age % 12 == 0) {
                     c.poke(e, 3.5);
                     c.impact(Cast.center(e));
                  }
               }
            }

            if (x.age % 9 == 0) {
               c.sound(ring, SoundEvents.CHAIN_STEP, 2.4, 0.5);
            }
         }
      });
      l.show(prop(c, ANCHOR, at, flat(c.look), 1.0, 112));
      l.onEnd(() -> {
         c.shock(at, 8.0);
         c.burst(at.add(0.0, 1.0, 0.0), 2.6, Rune.SANGUE);
         for (LivingEntity e : c.living(at, 4.5)) {
            c.hit(e, 13.0);
            c.push(e, new Vec3(0.0, 0.8, 0.0));
         }

         c.impact(at);
         c.sound(at, SoundEvents.ANVIL_DESTROY, 1.6, 0.6);
      });
   }

   // ---- Luz, Metal e Sangue: o Sino ----

   private static void bell(Cast c) {
      Vec3 at = c.ground(26.0);
      Live l = c.live(132, at, x -> {
         int i = x.age == 20 ? 0 : x.age == 50 ? 1 : x.age == 80 ? 2 : x.age == 110 ? 3 : -1;
         if (i < 0) {
            return;
         }

         double r = 7.0 + 3.5 * i;
         Vec3 mouth = at.add(0.0, 4.2, 0.0);
         for (int w = 0; w < 3; w++) {
            new Fx(FxMsg.SHOCK, at.add(0.0, 0.3 + 1.6 * w, 0.0)).size(r * (1.9 - 0.25 * w)).color(Rune.LUZ.c1, w == 1 ? Rune.SANGUE.c1 : 0xFFF6DC).life(20 + 2 * i).send(c.level);
         }

         c.burst(mouth, 1.4, Rune.LUZ);
         for (LivingEntity e : c.living(at, r)) {
            c.hit(e, (6.0 + 3.0 * i) * (e.getMobType() == MobType.UNDEAD ? 1.5 : 1.0));
            TimeStop.freeze(e, 14, false);
            Touch.slow(e, 40, 2);
            c.impact(Cast.center(e));
         }

         c.shake(at, 0.6 + 0.3 * i);
         c.impact(at);
         c.sound(mouth, SoundEvents.BELL_BLOCK, 5.0, 0.5);
         c.sound(mouth, SoundEvents.BELL_RESONATE, 4.0, 0.5 + 0.08 * i);
         c.sound(mouth, SoundEvents.ANVIL_LAND, 0.7, 0.5);
      });
      l.show(prop(c, BELL, at, flat(c.look), 1.0, 136));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(4.0).p(5).life(136));
      c.sound(at, SoundEvents.CHAIN_PLACE, 2.0, 0.5);
   }

   // ---- Sombra, Metal e Sangue: o Pendulo ----

   private static void pendulum(Cast c) {
      Vec3 mid = c.ground(32.0), dir = flat(c.look), side = new Vec3(-dir.z, 0.0, dir.x);
      Map<LivingEntity, Integer> last = new HashMap<>();
      Vec3[] was = {null};
      Live l = c.live(150, mid, x -> {
         Vec3 foot = mid.add(dir.scale((x.age - 20) * 0.035));
         double a = 1.3 * Math.cos(x.age * 0.15);
         Vec3 blade = foot.add(0.0, 11.2, 0.0).add(side.scale(Math.sin(a) * 10.2)).add(0.0, -Math.cos(a) * 10.2, 0.0);
         x.moveTo(foot, side);
         if (was[0] != null && x.age > 8) {
            Vec3 v = blade.subtract(was[0]);
            for (LivingEntity e : c.along(was[0], blade, 1.7)) {
               if (x.age - last.getOrDefault(e, -99) > 12) {
                  last.put(e, x.age);
                  c.hit(e, 14.0);
                  Boons.bleed(c, e, 70);
                  c.push(e, v.normalize().scale(0.8).add(0.0, 0.35, 0.0));
                  c.fx(FxMsg.SLASH, Cast.center(e)).to(v.normalize()).size(2.4).p(c.rand(0.5)).color(Rune.SANGUE.c1, 0xFFFFFF).life(-10).send(c.level);
                  c.impact(Cast.center(e));
                  c.sound(e.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1.6, 0.6);
               }
            }
         }

         was[0] = blade;
         if (Math.abs(Math.cos(x.age * 0.15)) < 0.08) { // passa por baixo
            c.sound(foot, SoundEvents.PLAYER_ATTACK_SWEEP, 2.6, 0.4);
            c.sound(foot, SoundEvents.ENDER_DRAGON_FLAP, 1.6, 0.6);
            c.shake(foot, 0.25);
         }
      });
      l.show(prop(c, SCYTHE, mid, side, 1.0, 154));
      l.show(c.fx(FxMsg.CIRCLE, mid.add(0.0, 11.4, 0.0)).size(2.6).p(3).life(154));
      c.sound(mid, SoundEvents.CHAIN_PLACE, 2.4, 0.4);
      c.sound(mid, SoundEvents.WITHER_AMBIENT, 0.7, 0.5);
   }

   // ---- Arcano, Metal e Sangue: o Dado ----

   private static void die(Cast c) {
      Vec3 at = c.ground(28.0);
      int n = 1 + c.rnd.nextInt(6);
      prop(c, DIE + n, at, flat(c.look), 1.0, 66).send(c.level);
      c.sound(at, SoundEvents.NOTE_BLOCK_SNARE.value(), 1.6, 0.8);
      for (int t : new int[]{12, 20, 26}) {
         c.delay(t, () -> {
            c.sound(at, SoundEvents.BONE_BLOCK_HIT, 2.4, 0.5 + t * 0.01);
            c.blast(at, 2.6, 4.0);
            c.shake(at, 0.4);
         });
      }

      c.delay(36, () -> {
         if (c.caster instanceof ServerPlayer p) {
            Casting.say(p, "§6Deu " + n + "§7 — " + new String[]{"azar: cura um pouco e mais nada", "gelo em volta", "três raios", "chuva de meteoros", "arsenal inteiro", "SORTE: uma obra de graça"}[n - 1]);
         }

         Vec3 top = at.add(0.0, 2.6, 0.0);
         new Fx(FxMsg.BURST, top).size(n == 6 ? 3.0 : 1.5).p(n == 1 ? 3 : 5).color(SPARK[n - 1], 0xFFFFFF).life(28).send(c.level);
         new Fx(FxMsg.SHOCK, at).size(4.0 + n).color(SPARK[n - 1], 0xFFFFFF).life(14).send(c.level);
         c.sound(at, n == 1 ? SoundEvents.VILLAGER_NO : n == 6 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.NOTE_BLOCK_PLING.value(), 2.0, n == 1 ? 0.7 : 0.8 + 0.1 * n);
         c.impact(at);
         switch (n) {
            case 1 -> c.caster.heal(6.0F);
            case 2 -> {
               Touch.crystals(c, at, 12, 5.0, 3.0, Rune.GELO);
               for (LivingEntity e : c.living(at, 9.0)) {
                  c.hit(e, 9.0);
                  Touch.freeze(c, e, 70);
               }
            }
            case 3 -> {
               List<LivingEntity> near = c.nearest(at, 14.0);
               for (int i = 0; i < 3; i++) {
                  Vec3 q = near.isEmpty() ? c.floor(c.around(at, 5.0).add(0.0, 1.0, 0.0)) : near.get(i % near.size()).position();
                  c.delay(1 + i * 6, () -> {
                     Basics.skyBolt(c, q, 0.6);
                     c.blast(q, 3.0, 16.0);
                     c.impact(q);
                  });
               }
            }
            default -> {
               String id = n == 4 ? "FA" : n == 5 ? "GA" : new String[]{"FTM", "LSA", "RTM", "VLA", "TSA", "SMH"}[c.rnd.nextInt(6)];
               Cast free = new Cast(c.caster, Formula.of(id), at.add(0.0, 1.0, 0.0).subtract(c.caster.getEyePosition()), c.power * (n == 6 ? 1.15 : 1.0));
               free.repeat = 1;
               Magic.cast(free);
            }
         }
      });
   }
}
