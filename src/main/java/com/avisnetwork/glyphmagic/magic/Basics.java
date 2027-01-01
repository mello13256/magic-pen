package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** As primeiras oito magias simples e as evolucoes delas (II e III). */
final class Basics {
   private Basics() {
   }

   static void register() {
      Magic.form("F", Basics::fireball);
      Magic.form("G", Basics::lances);
      Magic.form("R", Basics::lightning);
      Magic.form("V", c -> blades(c, 1));
      Magic.form("T", Basics::boulder);
      Magic.form("L", Basics::heal);
      Magic.form("S", Basics::drain);
      Magic.form("A", Lasso::start);
      Magic.form("FF", Basics::dragon);
      Magic.form("GG", Basics::greatLance);
      Magic.form("RR", Basics::thunder);
      Magic.form("VV", c -> blades(c, 2));
      Magic.form("TT", Basics::fist);
      Magic.form("LL", Basics::column);
      Magic.form("SS", Basics::possess);
      Magic.form("AA", Basics::weightless);
      Magic.form("FFF", Basics::sun);
      Magic.form("GGG", Basics::absoluteZero);
      Magic.form("RRR", Basics::wrath);
      Magic.form("VVV", Basics::thousandCuts);
      Magic.form("TTT", Basics::earthquake);
      Magic.form("LLL", Basics::judgement);
      Magic.form("SSS", Basics::army);
      Magic.form("AAA", Basics::moon);
   }

   // ---- pecas usadas por varias magias ----

   static void explode(Cast c, Vec3 at, double r, double damage, Rune look) {
      new Fx(FxMsg.SHOCK, at).size(r * 1.5).color(look.c1, look.c2).life(9 + (int)r).send(c.level);
      new Fx(FxMsg.CLOUD, at).size(r * 0.75).p(look == Rune.FOGO ? 1 : 0).color(look.c1, look.c2).life(16 + (int)(r * 2)).send(c.level);
      new Fx(FxMsg.BURST, at).size(r * 0.55).p(look.style).color(look.c1, look.c2).life(30).send(c.level);
      c.sound(at, SoundEvents.GENERIC_EXPLODE, 0.6 + r * 0.15, 1.35 - Math.min(0.7, r * 0.07));
      c.shake(at, Math.min(1.2, r * 0.14));
      for (LivingEntity e : c.living(at, r)) {
         Vec3 d = Cast.center(e).subtract(at);
         c.poke(e, damage * (1.0 - 0.45 * Math.min(1.0, d.length() / r)));
         Touch.rune(c, look, e, 1.0);
         c.push(e, d.normalize().scale(0.35 + r * 0.05).add(0.0, 0.3, 0.0));
      }

      if (Config.BREAK.get() && r >= 4.0) {
         c.level.explode(c.caster, at.x, at.y, at.z, (float)Math.min(6.0, r * 0.6), Level.ExplosionInteraction.BLOCK);
      }
   }

   static void skyBolt(Cast c, Vec3 to, double width) {
      Vec3 from = to.add(c.rand(4.0), 26.0, c.rand(4.0));
      new Fx(FxMsg.BOLT, from).to(to).size(width).color(Rune.RAIO.c1, c.inf != null ? c.inf.c2 : Rune.RAIO.c2).life(11).send(c.level);
      new Fx(FxMsg.SHOCK, to).size(2.0 + width * 4.0).color(Rune.RAIO.c1, Rune.RAIO.c2).life(12).send(c.level);
      new Fx(FxMsg.BURST, to).size(0.8 + width * 2).p(2).color(Rune.RAIO.c1, Rune.RAIO.c2).life(20).send(c.level);
      c.sound(to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8 + width, 1.1);
      c.sound(to, SoundEvents.TRIDENT_THUNDER, 0.5 + width, 1.0);
   }

   /** Projetil simples: anda, acerta criatura ou parede e chama hit. hits diz quantas criaturas atravessa. */
   static Live shoot(Cast c, Vec3 from, Vec3 dir, double speed, double width, int life, int pierce, double drop, Consumer<Vec3> boom, java.util.function.BiConsumer<Live, LivingEntity> touch) {
      Vec3[] v = {dir.normalize().scale(speed)};
      Set<LivingEntity> done = new HashSet<>();
      return c.live(life, from, l -> {
         v[0] = v[0].add(0.0, -drop, 0.0);
         Vec3 to = l.pos.add(v[0]);
         BlockHitResult wall = c.block(l.pos, to);
         boolean stop = wall.getType() != HitResult.Type.MISS;
         if (stop) {
            to = wall.getLocation();
         }

         for (LivingEntity e : c.along(l.pos, to, width)) {
            if (done.add(e)) {
               if (touch != null) {
                  touch.accept(l, e);
               }

               if (done.size() >= pierce) {
                  l.moveTo(Cast.center(e), v[0]);
                  l.kill();
                  boom.accept(l.pos);
                  return;
               }
            }
         }

         l.moveTo(to, v[0]);
         if (stop) {
            l.kill();
            boom.accept(to.subtract(v[0].normalize().scale(0.3)));
         } else if (l.age >= life - 1) {
            boom.accept(to);
         }
      });
   }

   /** Direcao de saida que faz o projetil da mao cruzar a mira. */
   static Vec3 toward(Cast c, Vec3 from, double range) {
      return c.aim(range).subtract(from).normalize();
   }

   // ---- simples ----

   private static void fireball(Cast c) {
      Vec3 from = c.hand();
      Vec3[] v = {toward(c, from, 40.0).scale(1.35)};
      int[] jumps = {0};
      Live l = c.live(90, from, x -> { // quica no chao e cada quique explode maior
         v[0] = v[0].add(0.0, jumps[0] == 0 ? 0.0 : -0.055, 0.0);
         Vec3 to = x.pos.add(v[0]);
         BlockHitResult h = c.block(x.pos, to);
         List<LivingEntity> near = c.along(x.pos, to, 0.4);
         boolean wall = h.getType() != HitResult.Type.MISS;
         if (!wall && near.isEmpty()) {
            x.moveTo(to, v[0]);
            return;
         }

         Vec3 at = near.isEmpty() ? h.getLocation().subtract(v[0].normalize().scale(0.3)) : Cast.center(near.get(0));
         near.forEach(e -> c.hit(e, 3.0));
         explode(c, at, 2.5 + 0.55 * jumps[0], 5.0 + jumps[0], Rune.FOGO);
         c.impact(at);
         x.moveTo(at, v[0]);
         if (++jumps[0] > 2) {
            x.kill();
            return;
         }

         // o proximo quique procura o inimigo mais perto
         Vec3 flat = v[0].multiply(1.0, 0.0, 1.0);
         for (LivingEntity o : c.nearest(at, 11.0)) {
            if (!near.contains(o) && o.position().distanceTo(at) > 1.6) {
               flat = o.position().subtract(at).multiply(1.0, 0.0, 1.0);
               break;
            }
         }

         double far = Math.min(8.0, Math.max(3.5, flat.length()));
         v[0] = (flat.lengthSqr() < 1.0E-3 ? new Vec3(1.0, 0.0, 0.0) : flat.normalize()).scale(far / 17.0).add(0.0, 0.47, 0.0);
      });
      l.show(c.fx(FxMsg.ORB, from).p(0).size(0.85).life(60));
      c.sound(from, SoundEvents.BLAZE_SHOOT, 0.7, 0.9);
   }

   private static void lances(Cast c) {
      Vec3 from = c.hand();
      Vec3 aim = toward(c, from, 40.0);
      Vec3 up = c.look.cross(new Vec3(0.0, 1.0, 0.0)).cross(c.look).normalize();
      for (int i = 0; i < 5; i++) {
         double a = (i - 2) * 0.075;
         Vec3 dir = spin(aim, up, a);
         Vec3 start = c.eye.add(spin(c.look, up, (i - 2) * 0.35).scale(1.4)).add(0.0, 0.25 - Math.abs(i - 2) * 0.12, 0.0);
         c.later(1 + i * 2, () -> {
            Live l = shoot(c, start, dir, 1.9, 0.3, 30, 1, 0.004, at -> {
               new Fx(FxMsg.BURST, at).size(0.6).p(1).color(c.c1, c.c2).life(18).send(c.level);
               c.sound(at, SoundEvents.GLASS_BREAK, 0.5, 1.7);
               c.impact(at);
               // crava, cresce e estilhaca um segundo depois
               Vec3 root = c.floor(at);
               if (root.distanceToSqr(at) < 9.0) {
                  c.fx(FxMsg.CRYSTAL, root).to(dir.scale(0.5).add(0.0, 1.0, 0.0).normalize()).size(1.7).p(0).life(22).send(c.level);
                  c.delay(20, () -> {
                     c.blast(root.add(0.0, 0.8, 0.0), 2.2, 2.4);
                     new Fx(FxMsg.BURST, root.add(0.0, 0.8, 0.0)).size(1.0).p(1).color(c.c1, c.c2).life(22).send(c.level);
                     c.sound(root, SoundEvents.GLASS_BREAK, 0.7, 1.2);
                  });
               }
            }, (x, e) -> {
               c.hit(e, 2.6);
               if (e.getTicksFrozen() > 170) {
                  Touch.freeze(c, e, 50);
               }
            });
            l.show(c.fx(FxMsg.CRYSTAL, start).to(dir).size(1.0).p(200).life(34));
            c.sound(start, SoundEvents.SNOWBALL_THROW, 0.7, 1.4);
         });
      }
   }

   static Vec3 spin(Vec3 v, Vec3 axis, double a) {
      Vec3 k = axis.normalize();
      double cs = Math.cos(a), sn = Math.sin(a);
      return v.scale(cs).add(k.cross(v).scale(sn)).add(k.scale(k.dot(v) * (1.0 - cs)));
   }

   private static void lightning(Cast c) {
      Vec3 from = c.hand();
      LivingEntity e = c.mark(32.0);
      Vec3 to = e != null ? Cast.center(e) : c.wall(32.0);
      Touch.bolt(c, from, to, 0.34);
      List<LivingEntity> way = new ArrayList<>();
      c.sound(from, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5, 1.7);
      c.burst(to, 0.8);
      Set<LivingEntity> done = new HashSet<>();
      LivingEntity at = e;
      double dmg = 7.0;
      while (at != null && done.size() < 5) {
         done.add(at);
         way.add(at);
         c.hit(at, dmg);
         dmg *= 0.82;
         LivingEntity next = null;
         for (LivingEntity o : c.nearest(Cast.center(at), 7.0)) {
            if (!done.contains(o)) {
               next = o;
               break;
            }
         }

         if (next != null) {
            Touch.bolt(c, Cast.center(at), Cast.center(next), 0.22);
         }

         at = next;
      }

      for (int i = way.size() - 1; i >= 0; i--) { // a carga volta pelo mesmo caminho
         LivingEntity o = way.get(i), from2 = i + 1 < way.size() ? way.get(i + 1) : null;
         c.delay(10 + 2 * (way.size() - i), () -> {
            if (o.isAlive()) {
               if (from2 != null) {
                  Touch.bolt(c, Cast.center(from2), Cast.center(o), 0.2);
               } else {
                  skyBolt(c, o.position(), 0.3);
               }

               c.poke(o, 4.0);
               c.burst(Cast.center(o), 0.6);
               c.sound(o.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4, 1.9);
            }
         });
      }

      c.impact(to);
   }

   /** Corte(s) que voam no angulo exato do que foi riscado. */
   private static void blades(Cast c, int n) {
      double size = n == 1 ? 2.3 : 3.4;
      Vec3 dir = c.look;
      for (int i = 0; i < n; i++) {
         double roll = roll(c, i, n == 1 ? 0.35 : i == 0 ? 0.785 : -0.785);
         Vec3 from = c.eye.add(dir.scale(1.2)).add(0.0, -0.15, 0.0);
         Vec3 across = across(dir, roll);
         Set<LivingEntity> done = new HashSet<>();
         Vec3 v = dir.scale(n == 1 ? 1.7 : 1.55);
         Live l = c.live(n == 1 ? 24 : 30, from, x -> {
            Vec3 to = x.pos.add(v);
            for (double k = -1.0; k <= 1.0; k += 0.25) {
               for (LivingEntity e : c.along(x.pos.add(across.scale(k * size)), to.add(across.scale(k * size)), 0.25)) {
                  if (done.add(e)) {
                     c.hit(e, n == 1 ? 6.0 : 8.0);
                     c.push(e, dir.scale(0.25).add(0.0, n == 1 ? 0.75 : 0.35, 0.0));
                     c.impact(Cast.center(e));
                     new Fx(FxMsg.BURST, Cast.center(e)).size(0.7).p(7).color(c.c1, c.c2).life(14).send(c.level);
                     c.sound(e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.0, 1.3);
                  }
               }
            }

            boolean wall = c.block(x.pos, to).getType() != HitResult.Type.MISS;
            x.moveTo(to, v);
            if (wall) {
               x.kill();
               c.burst(to, size * 0.5);
               c.impact(to);
            }
         });
         l.show(c.fx(FxMsg.SLASH, from).to(dir).size(size).p(roll).life(n == 1 ? 26 : 32));
      }

      c.sound(c.eye, SoundEvents.PLAYER_ATTACK_SWEEP, 1.2, n == 1 ? 1.4 : 0.8);
      c.sound(c.eye, SoundEvents.TRIDENT_RIPTIDE_1, 0.6, 1.6);
   }

   /** Angulo do risco i em volta da direcao do olhar. */
   static double roll(Cast c, int i, double other) {
      if (i >= c.strokes.size()) {
         return other;
      }

      Vec3[] s = c.strokes.get(i);
      Vec3 d = s[1].subtract(s[0]);
      if (d.lengthSqr() < 1.0E-5) {
         return other;
      }

      Vec3 right = across(c.look, 0.0);
      Vec3 up = right.cross(c.look).normalize();
      return Math.atan2(d.dot(up), d.dot(right));
   }

   static Vec3 across(Vec3 dir, double roll) {
      Vec3 right = dir.cross(new Vec3(0.0, 1.0, 0.0));
      right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
      Vec3 up = right.cross(dir).normalize();
      return right.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
   }

   private static void boulder(Cast c) {
      Vec3 ground = c.floor(c.eye.add(c.look.multiply(1.0, 0.0, 1.0).normalize().scale(2.2)));
      BlockState s = c.soil(ground);
      Vec3 up = c.eye.add(c.look.scale(2.2)).add(0.0, 0.4, 0.0);
      new Fx(FxMsg.CLOUD, ground).size(1.0).color(0x8A8073, 0xCFC6B8).life(18).send(c.level);
      c.sound(ground, SoundEvents.DEEPSLATE_BREAK, 1.5, 0.5);
      Live rise = c.live(9, ground, l -> l.moveTo(ground.add(up.subtract(ground).scale(Math.min(1.0, (l.age + 1) / 7.0)))));
      rise.show(c.fx(FxMsg.ROCK, ground).size(1.5).block(s).life(12));
      rise.onEnd(() -> {
         c.follow();
         Vec3 dir = toward(c, up, 40.0).add(0.0, 0.06, 0.0);
         Live l = shoot(c, up, dir, 1.35, 0.7, 50, 1, 0.022, at -> {
            explode(c, at, 2.8, 5.0, Rune.TERRA);
            c.impact(at);
            c.sound(at, SoundEvents.DEEPSLATE_BREAK, 2.0, 0.5);
         }, (x, e) -> {
            c.hit(e, 6.0);
            c.push(e, dir.scale(0.9));
         });
         l.show(c.fx(FxMsg.ROCK, up).size(1.5).block(s).life(60));
         c.sound(up, SoundEvents.ENDER_DRAGON_FLAP, 0.8, 0.7);
      });
   }

   private static void heal(Cast c) {
      LivingEntity who = c.caster;
      for (LivingEntity e : c.allies(c.eye.add(c.look.scale(6.0)), 7.0)) {
         Vec3 to = Cast.center(e).subtract(c.eye);
         if (e != c.caster && to.normalize().dot(c.look) > 0.93) {
            who = e;
         }
      }

      LivingEntity w = who;
      Live l = c.live(40, Cast.center(w), x -> {
         x.pos = Cast.center(w);
         if (x.age % 10 == 0) {
            w.heal(2.0F);
         }
      });
      l.show(c.fx(FxMsg.AURA, w).p(5).size(1.2).life(40));
      l.show(c.fx(FxMsg.CIRCLE, w).size(1.5).p(6).life(40));
      w.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
      w.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
      w.clearFire();
      for (LivingEntity e : c.living(Cast.center(w), 6.0)) {
         if (e.getMobType() == MobType.UNDEAD) {
            c.hit(e, 5.0);
            c.fx(FxMsg.BEAM, Cast.center(w)).to(Cast.center(e)).size(0.14).life(10).send(c.level);
         }
      }

      c.sound(w.position(), SoundEvents.PLAYER_LEVELUP, 0.5, 1.7);
      c.impact(Cast.center(w));
   }

   private static void drain(Cast c) {
      LivingEntity e = c.mark(24.0);
      if (e == null) {
         c.failed = "Mire numa criatura";
         return;
      }

      Live l = c.live(44, Cast.center(e), x -> {
         if (!e.isAlive() || e.distanceTo(c.caster) > 30.0F) {
            x.kill();
            return;
         }

         x.pos = Cast.center(e);
         Touch.slow(e, 8, 2);
         if (x.age % 6 == 0 && c.poke(e, 1.6)) {
            c.caster.heal(1.0F);
            c.sound(e.position(), SoundEvents.SOUL_ESCAPE, 1.5, 0.8);
            if (x.age == 0) {
               Touch.rune(c, Rune.SOMBRA, e, 0.6);
            }
         }
      });
      l.show(c.fx(FxMsg.THREAD, c.caster).to(e).size(0.2).p(1).life(44));
      l.show(c.fx(FxMsg.AURA, e).p(3).size(0.9).life(44));
      l.onEnd(() -> c.impact(Cast.center(e)));
   }

   // ---- evolucao II ----

   private static void dragon(Cast c) {
      Vec3 from = c.eye.add(c.look.scale(2.0)).add(0.0, 0.8, 0.0);
      Vec3 goal = c.aim(48.0);
      LivingEntity prey = c.mark(48.0);
      Vec3[] v = {c.look.scale(0.9)};
      Set<LivingEntity> bitten = new HashSet<>();
      Live l = c.live(90, from, x -> {
         Vec3 to = prey != null && prey.isAlive() ? Cast.center(prey) : goal;
         Vec3 want = to.subtract(x.pos);
         double left = want.length();
         Vec3 side = across(want.normalize(), x.age * 0.42).scale(Math.min(0.6, left * 0.05));
         v[0] = v[0].scale(0.82).add(want.normalize().scale(0.22).add(side.scale(0.3)));
         double n = v[0].length();
         v[0] = v[0].scale(Math.min(1.25, Math.max(0.75, n)) / Math.max(0.01, n));
         Vec3 next = x.pos.add(v[0]);
         for (LivingEntity e : c.along(x.pos, next, 0.9)) {
            if (bitten.add(e) && e != prey) {
               c.hit(e, 6.0);
               c.impact(Cast.center(e));
            }
         }

         x.moveTo(next, v[0]);
         if (x.age % 8 == 0) {
            c.sound(next, SoundEvents.BLAZE_SHOOT, 0.6, 0.6);
         }

         if (left < 1.6 || x.age > 12 && c.block(x.pos.subtract(v[0]), next).getType() != HitResult.Type.MISS && left < 5.0 || x.age >= 88) {
            x.kill();
            explode(c, next, 5.0, 14.0, Rune.FOGO);
            c.impact(next);
         }
      });
      l.show(c.fx(FxMsg.DRAGON, from).to(v[0]).size(1.0).life(100));
      c.sound(from, SoundEvents.ENDER_DRAGON_GROWL, 0.5, 1.6);
   }

   private static void greatLance(Cast c) {
      Vec3 at = c.eye.add(c.look.scale(2.4)).add(0.0, 1.3, 0.0);
      Live wait = c.live(12, at, l -> {
         c.follow();
         l.moveTo(c.eye.add(c.look.scale(2.4)).add(0.0, 1.3, 0.0), toward(c, l.pos, 48.0));
      });
      wait.show(c.fx(FxMsg.CRYSTAL, at).to(c.look).size(4.4).p(201).life(16));
      c.sound(at, SoundEvents.GLASS_PLACE, 1.6, 0.5);
      wait.onEnd(() -> {
         Vec3 from = wait.pos;
         Vec3 dir = toward(c, from, 48.0);
         Live l = shoot(c, from, dir, 2.3, 0.9, 40, 99, 0.0, end -> {
            Vec3 f = c.floor(end);
            Touch.crystals(c, f, 9, 3.4, 3.8, Rune.GELO);
            c.shock(f.add(0.0, 0.2, 0.0), 5.0);
            c.shake(f, 0.6);
            c.sound(f, SoundEvents.GLASS_BREAK, 2.0, 0.6);
            for (LivingEntity e : c.living(f, 4.5)) {
               c.hit(e, 7.0);
               Touch.freeze(c, e, 70);
            }

            c.impact(f);
         }, (x, e) -> {
            c.hit(e, 11.0);
            Touch.freeze(c, e, 70);
            c.impact(Cast.center(e));
         });
         l.show(c.fx(FxMsg.CRYSTAL, from).to(dir).size(4.4).p(201).life(44));
         c.sound(from, SoundEvents.TRIDENT_RIPTIDE_2, 1.2, 0.9);
      });
   }

   private static void thunder(Cast c) {
      Vec3 at = c.ground(48.0);
      Live w = c.live(12, at, null);
      w.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 14.0, 0.0)).size(5.0).p(5).life(22));
      w.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(3.4).p(4).life(18));
      c.sound(at, SoundEvents.TRIDENT_RETURN, 1.5, 0.5);
      w.onEnd(() -> {
         skyBolt(c, at, 1.0);
         c.shock(at.add(0.0, 0.2, 0.0), 8.0);
         c.shake(at, 1.0);
         c.sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.2, 1.0);
         c.blast(at.add(0.0, 0.5, 0.0), 4.5, 15.0);
         c.impact(at);
         int i = 0;
         for (LivingEntity e : c.nearest(at, 14.0)) {
            if (++i > 5) {
               break;
            }

            c.later(3 + i * 3, () -> {
               skyBolt(c, Cast.center(e), 0.35);
               c.hit(e, 6.0);
               c.impact(Cast.center(e));
            });
         }
      });
   }

   private static void fist(Cast c) {
      Vec3 at = c.ground(36.0);
      BlockState s = c.soil(at);
      Live w = c.live(8, at, null);
      w.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(3.0).p(4).life(20));
      c.sound(at, SoundEvents.WARDEN_DIG, 1.2, 1.4);
      w.onEnd(() -> {
         Fx f = c.fx(FxMsg.FIST, at).to(c.look.multiply(1.0, 0.0, 1.0).normalize()).size(1.5).block(s).life(48);
         f.send(c.level);
         c.shock(at.add(0.0, 0.2, 0.0), 6.0);
         new Fx(FxMsg.CLOUD, at).size(2.4).color(0x8A8073, 0xCFC6B8).life(26).send(c.level);
         new Fx(FxMsg.BURST, at).size(2.0).p(6).color(0x9A8E7C, 0xD8CCB8).life(34).send(c.level);
         c.shake(at, 1.0);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.4, 0.6);
         c.sound(at, SoundEvents.DEEPSLATE_BREAK, 2.0, 0.4);
         for (LivingEntity e : c.living(at.add(0.0, 2.5, 0.0), 4.6)) {
            c.hit(e, 13.0);
            c.push(e, new Vec3(0.0, 1.35, 0.0));
         }

         c.impact(at.add(0.0, 0.6, 0.0));
      });
   }

   private static void column(Cast c) {
      Vec3 at = c.ground(40.0);
      Live l = c.live(60, at, x -> {
         if (x.age == 8) {
            c.shock(at.add(0.0, 0.2, 0.0), 5.5);
            c.sound(at, SoundEvents.BEACON_POWER_SELECT, 1.6, 1.4);
            c.shake(at, 0.5);
         }

         if (x.age >= 8 && x.age % 8 == 0) {
            for (LivingEntity e : c.living(at.add(0.0, 2.0, 0.0), 4.0)) {
               if (x.age == 8) {
                  c.hit(e, 7.0);
               } else {
                  c.poke(e, 2.2);
               }
            }

            for (LivingEntity e : c.allies(at.add(0.0, 2.0, 0.0), 4.5)) {
               e.heal(1.5F);
            }

            if (x.age % 24 == 8) {
               c.impact(at.add(0.0, 0.5, 0.0));
            }
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(3.8).p(8).life(60));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 18.0, 0.0)).size(5.0).p(6).life(60));
      c.later(7, () -> {
         if (!l.dead) {
            l.show(c.fx(FxMsg.PILLAR, at).size(3.2).p(19).life(53));
         }
      });
   }

   private static void possess(Cast c) {
      LivingEntity e = c.mark(28.0);
      if (e == null) {
         c.failed = "Mire numa criatura";
      } else if (!Possession.enter(c, e, 900)) {
         c.failed = "Essa criatura é forte demais para possuir";
      }
   }

   private static void weightless(Cast c) {
      Vec3 at = c.ground(36.0);
      Vec3 mid = at.add(0.0, 3.0, 0.0);
      BlockState s = c.soil(at);
      Live l = c.live(90, mid, x -> {
         for (LivingEntity e : c.living(mid, 7.0)) {
            double bob = Math.sin((x.age + e.getId() * 7) * 0.12) * 0.03;
            double lift = Math.max(-0.12, Math.min(0.22, (at.y + 3.4 + e.getId() % 3 * 0.6 - e.getY()) * 0.09)) + bob;
            Vec3 d = mid.subtract(e.position()).multiply(1.0, 0.0, 1.0);
            Vec3 orbit = new Vec3(-d.z, 0.0, d.x).scale(0.035);
            e.setDeltaMovement(orbit.add(d.scale(0.02)).add(0.0, lift, 0.0));
            e.hurtMarked = true;
            e.fallDistance = 0.0F;
            if (x.age % 20 == 10) {
               c.poke(e, 1.0);
               c.impact(Cast.center(e));
            }
         }

         for (Entity e : c.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(mid, mid).inflate(7.0))) {
            e.setDeltaMovement(e.getDeltaMovement().add(0.0, 0.05, 0.0));
         }
      });
      l.show(c.fx(FxMsg.DOME, at).size(7.0).life(90));
      l.show(c.fx(FxMsg.ZONE, mid).p(4).size(6.0).life(90));
      for (int i = 0; i < 9; i++) {
         Vec3 from = c.floor(c.around(at, 5.5));
         l.show(c.fx(FxMsg.ROCK, from).to(from.add(0.0, 2.0 + c.rnd.nextDouble() * 3.0, 0.0)).size(0.4 + c.rnd.nextDouble() * 0.6).block(s).from(null).life(-92));
      }

      c.sound(at, SoundEvents.BEACON_ACTIVATE, 1.4, 0.6);
      l.onEnd(() -> {
         for (LivingEntity e : c.living(mid, 8.0)) {
            e.setDeltaMovement(0.0, -2.2, 0.0);
            e.hurtMarked = true;
            c.hit(e, 11.0);
         }

         c.shock(at.add(0.0, 0.2, 0.0), 8.0);
         new Fx(FxMsg.CLOUD, at).size(3.0).color(0x8A8073, 0xCFC6B8).life(24).send(c.level);
         c.shake(at, 1.0);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.3, 0.5);
         c.impact(at.add(0.0, 0.5, 0.0));
      });
   }

   // ---- evolucao III ----

   private static void sun(Cast c) {
      Vec3 floor = c.ground(44.0);
      Vec3 at = floor.add(0.0, 16.0, 0.0);
      Live l = c.live(90, at, x -> {
         if (x.age >= 74) {
            double k = (x.age - 73) / 16.0;
            x.moveTo(at.add(0.0, -14.0 * k * k, 0.0));
         } else if (x.age % 10 == 0) {
            for (LivingEntity e : c.living(floor.add(0.0, 2.0, 0.0), 10.0)) {
               c.poke(e, 1.6);
               Regalia.burn(e, 4);
               new Fx(FxMsg.BEAM, x.pos).to(Cast.center(e)).size(0.25).color(Rune.FOGO.c1, Rune.FOGO.c2).life(9).send(c.level);
            }

            c.sound(floor, SoundEvents.FIRE_AMBIENT, 2.0, 0.6);
         }
      });
      l.show(c.fx(FxMsg.ORB, at).p(6).size(9.0).life(96).to(new Vec3(70.0, 0.0, 0.0)));
      l.show(c.fx(FxMsg.CIRCLE, floor.add(0.0, 0.08, 0.0)).size(9.0).p(8).life(92));
      l.onEnd(() -> {
         Vec3 b = floor.add(0.0, 1.0, 0.0);
         explode(c, b, 10.0, 28.0, Rune.FOGO);
         new Fx(FxMsg.PILLAR, floor).size(5.0).p(26).color(Rune.FOGO.c1, Rune.LUZ.c2).life(26).send(c.level);
         c.later(4, () -> c.shock(b, 16.0));
         c.sound(b, SoundEvents.DRAGON_FIREBALL_EXPLODE, 3.0, 0.5);
         c.shake(b, 1.6);
         c.impact(b);
      });
      c.onDismiss(l, null);
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 3.0, 0.5);
   }

   private static void absoluteZero(Cast c) {
      Vec3 at = c.caster.position();
      Set<LivingEntity> held = new HashSet<>();
      double[] r = {1.0};
      Live l = c.live(100, at, x -> {
         if (r[0] < 15.0) {
            r[0] += 0.9;
            for (LivingEntity e : c.living(at, r[0])) {
               if (held.add(e)) {
                  Touch.freeze(c, e, 101 - x.age);
                  c.poke(e, 3.0);
               }
            }

            if (x.age % 2 == 0) {
               for (int i = 0; i < 4; i++) {
                  double a = c.rnd.nextDouble() * Math.PI * 2.0;
                  Vec3 p = c.floor(at.add(Math.cos(a) * r[0], 1.0, Math.sin(a) * r[0]));
                  c.fx(FxMsg.CRYSTAL, p).to(new Vec3(Math.cos(a) * 0.5, 1.0, Math.sin(a) * 0.5)).size(0.8 + c.rnd.nextDouble() * 1.6).p(c.rnd.nextInt(90)).life(98 - x.age).send(c.level);
               }
            }
         }
      });
      l.show(c.fx(FxMsg.ZONE, at.add(0.0, 2.0, 0.0)).p(1).size(13.0).life(100));
      c.shock(at.add(0.0, 0.3, 0.0), 16.0);
      c.sound(at, SoundEvents.GLASS_PLACE, 3.0, 0.4);
      c.sound(at, SoundEvents.POWDER_SNOW_BREAK, 3.0, 0.5);
      l.onEnd(() -> {
         for (LivingEntity e : held) {
            if (e.isAlive()) {
               TimeStop.release(e);
               c.hit(e, 20.0);
               new Fx(FxMsg.BURST, Cast.center(e)).size(1.5).p(1).color(c.c1, c.c2).life(30).send(c.level);
               c.impact(Cast.center(e));
            }
         }

         c.shock(at.add(0.0, 0.3, 0.0), 15.0);
         c.shake(at, 0.9);
         c.sound(at, SoundEvents.GLASS_BREAK, 3.0, 0.5);
      });
   }

   private static void wrath(Cast c) {
      Vec3 at = c.ground(48.0);
      Live l = c.live(160, at, x -> {
         if (x.age > 14 && x.age % 5 == 0) {
            List<LivingEntity> list = c.living(at, 13.0);
            Vec3 to = list.isEmpty() || c.rnd.nextInt(4) == 0 ? c.floor(c.around(at, 11.0)) : Cast.center(list.get(c.rnd.nextInt(list.size())));
            skyBolt(c, to, 0.45);
            for (LivingEntity e : c.living(to, 2.6)) {
               c.hit(e, 6.5);
            }

            c.impact(to);
            if (x.age % 20 == 0) {
               c.shake(to, 0.4);
               c.sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, 1.4, 0.9);
            }
         }
      });
      l.show(new Fx(FxMsg.CLOUD, at.add(0.0, 15.0, 0.0)).size(12.0).p(2).color(0x1E2138, 0x6C7AA8).life(160));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 13.0, 0.0)).size(11.0).p(6).life(160));
      c.sound(at, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0, 0.7);
   }

   private static void thousandCuts(Cast c) {
      Vec3 aim = c.ground(36.0).add(0.0, 1.4, 0.0);
      Live l = c.live(66, aim, x -> {
         for (int k = 0; k < 2; k++) {
            int i = (x.age * 2 + k) % 3;
            double roll = roll(c, i, i * 1.05) + c.rand(0.22);
            Vec3 p = c.around(aim, 5.5).add(0.0, c.rand(1.8), 0.0);
            Vec3 dir = spin(c.look, new Vec3(0.0, 1.0, 0.0), c.rand(0.9));
            c.fx(FxMsg.SLASH, p).to(dir).size(1.8 + c.rnd.nextDouble() * 2.4).p(roll).life(-7).send(c.level);
         }

         if (x.age % 3 == 0) {
            c.sound(aim, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0, 1.0 + c.rnd.nextDouble() * 0.8);
         }

         if (x.age % 4 == 0) {
            for (LivingEntity e : c.living(aim, 6.5)) {
               e.setDeltaMovement(e.getDeltaMovement().multiply(0.2, 1.0, 0.2));
               if (x.age % 16 == 0) {
                  c.hit(e, 2.4);
                  c.impact(Cast.center(e));
               } else {
                  c.poke(e, 1.9);
               }
            }
         }
      });
      l.show(c.fx(FxMsg.ZONE, aim).p(7).size(5.5).life(66));
      l.onEnd(() -> {
         for (int i = 0; i < 3; i++) {
            c.fx(FxMsg.SLASH, aim).to(c.look).size(8.0).p(roll(c, i, i * 1.05)).life(-13).send(c.level);
         }

         c.blast(aim, 7.0, 8.0);
         c.shock(aim, 8.0);
         c.shake(aim, 0.8);
         c.sound(aim, SoundEvents.TRIDENT_RIPTIDE_3, 1.4, 0.7);
      });
   }

   private static void earthquake(Cast c) {
      Vec3 at = c.floor(c.caster.position().add(0.0, 0.5, 0.0));
      BlockState s = c.soil(at);
      Set<LivingEntity> done = new HashSet<>();
      Live l = c.live(44, at, x -> {
         double r = 1.0 + x.age * 0.42;
         int n = (int)(5 + r * 1.1);
         for (int i = 0; i < n && x.age % 2 == 0; i++) {
            double a = Math.PI * 2.0 * (i + c.rnd.nextDouble()) / n;
            Vec3 p = c.floor(at.add(Math.cos(a) * r, 1.5, Math.sin(a) * r));
            c.fx(FxMsg.ROCK, p).to(p.add(Math.cos(a) * 0.4, 0.7 + c.rnd.nextDouble() * 0.9, Math.sin(a) * 0.4)).size(0.9 + c.rnd.nextDouble() * 0.5).block(c.soil(p)).life(-14).send(c.level);
         }

         for (LivingEntity e : c.living(at, r + 0.8)) {
            if (done.add(e)) {
               c.hit(e, 17.0);
               c.push(e, e.position().subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(0.35).add(0.0, 1.05, 0.0));
               c.impact(e.position());
            }
         }

         if (x.age % 6 == 0) {
            c.shake(at, 0.9);
            c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.2, 0.5);
            c.sound(at, SoundEvents.DEEPSLATE_BREAK, 2.0, 0.4);
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(4.0).p(4).life(30));
      c.shock(at.add(0.0, 0.3, 0.0), 19.0);
   }

   private static void judgement(Cast c) {
      Vec3 at = c.ground(48.0);
      Vec3 sky = at.add(0.0, 27.0, 0.0);
      Live l = c.live(38, sky, x -> {
         if (x.age >= 26) {
            double k = (x.age - 25) / 12.0;
            x.moveTo(sky.add(0.0, -21.0 * k * k, 0.0), new Vec3(0.0, -1.0, 0.0));
         } else if (x.age % 8 == 0) {
            c.sound(at, SoundEvents.BELL_RESONATE, 1.6, 0.8 + x.age * 0.02);
         }
      });
      l.show(c.fx(FxMsg.SWORD, sky).to(new Vec3(0.0, -1.0, 0.0)).size(19.0).life(60));
      l.show(c.fx(FxMsg.CIRCLE, sky.add(0.0, 3.0, 0.0)).size(9.0).p(8).life(70));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(7.0).p(8).life(70));
      l.onEnd(() -> {
         c.fx(FxMsg.SWORD, at.add(0.0, 6.0, 0.0)).to(new Vec3(0.0, -1.0, 0.0)).size(19.0).life(34).send(c.level);
         c.fx(FxMsg.PILLAR, at).size(4.4).p(34).life(34).send(c.level);
         c.shock(at.add(0.0, 0.3, 0.0), 14.0);
         c.burst(at.add(0.0, 1.0, 0.0), 3.5);
         c.shake(at, 1.6);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 2.0, 0.5);
         c.sound(at, SoundEvents.BEACON_POWER_SELECT, 2.0, 0.6);
         c.blast(at.add(0.0, 1.0, 0.0), 9.0, 30.0);
         for (LivingEntity e : c.allies(at, 24.0)) {
            e.heal(e.getMaxHealth());
            c.fx(FxMsg.AURA, e).p(5).life(30).send(c.level);
         }

         c.impact(at.add(0.0, 0.5, 0.0));
      });
   }

   private static void army(Cast c) {
      Vec3 at = c.caster.position();
      List<EntityType<?>> kinds = new ArrayList<>();
      for (LivingEntity e : c.nearest(at, 24.0)) {
         if (e instanceof Mob m && m.getAttribute(Attributes.ATTACK_DAMAGE) != null && e.getMaxHealth() <= 120.0F) {
            kinds.add(e.getType());
         }
      }

      while (kinds.size() < 3) {
         kinds.add(EntityType.WITHER_SKELETON);
      }

      for (int i = 0; i < 6; i++) {
         EntityType<?> t = kinds.get(i % kinds.size());
         double a = Math.PI * 2.0 * i / 6.0;
         Vec3 p = c.floor(at.add(Math.cos(a) * 3.2, 1.0, Math.sin(a) * 3.2));
         for (int k = 0; k < 3; k++) {
            c.fx(FxMsg.TENDRIL, c.around(p, 0.6)).size(1.8).life(26).send(c.level);
         }

         c.later(8 + i * 2, () -> {
            if (t.create(c.level) instanceof Mob m) {
               if (m.getType() == EntityType.WITHER_SKELETON) {
                  m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
               }

               Summons.add(c, m, p, 800, 40.0, 7.0, Rune.SOMBRA);
               c.burst(Cast.center(m), 1.0);
               c.sound(p, SoundEvents.SOUL_ESCAPE, 3.0, 0.5);
            }
         });
      }

      c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(4.6).p(6).life(40).send(c.level);
      c.sound(at, SoundEvents.WITHER_SPAWN, 0.4, 1.5);
   }

   private static void moon(Cast c) {
      Vec3 floor = c.ground(44.0);
      Vec3 at = floor.add(0.0, 13.0, 0.0);
      BlockState s = c.soil(floor);
      Live l = c.live(100, at, x -> {
         if (x.age < 78) {
            for (LivingEntity e : c.living(at.add(0.0, -6.0, 0.0), 13.0)) {
               c.pull(e, at.add(0.0, -3.4, 0.0), 0.42);
               if (x.age % 16 == 8) {
                  c.poke(e, 1.0);
               }
            }

            if (x.age % 2 == 0 && x.age < 60) {
               Vec3 from = c.floor(c.around(floor, 9.0));
               c.fx(FxMsg.ROCK, from).to(at).size(0.8 + c.rnd.nextDouble() * 0.7).block(c.soil(from)).p(0).block(c.soil(from)).life(-20).send(c.level);
            }

            if (x.age % 14 == 0) {
               c.sound(floor, SoundEvents.DEEPSLATE_BREAK, 2.0, 0.4);
               c.shake(floor, 0.3);
            }
         } else {
            double k = (x.age - 77) / 22.0;
            x.moveTo(at.add(0.0, -11.0 * k * k, 0.0));
         }
      });
      l.show(c.fx(FxMsg.MOON, at).size(5.0).block(s).life(104));
      l.show(c.fx(FxMsg.ORB, at).p(4).size(3.0).life(104));
      l.show(c.fx(FxMsg.CIRCLE, floor.add(0.0, 0.08, 0.0)).size(9.0).p(7).life(100));
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 3.0, 0.4);
      l.onEnd(() -> {
         Vec3 b = floor.add(0.0, 1.0, 0.0);
         explode(c, b, 9.5, 30.0, Rune.TERRA);
         for (int i = 0; i < 26; i++) {
            Vec3 p = b.add(c.rand(2.5), 1.0 + c.rnd.nextDouble() * 2.0, c.rand(2.5));
            c.fx(FxMsg.ROCK, p).to(p.add(c.rand(9.0), c.rnd.nextDouble() * 4.0 - 1.0, c.rand(9.0))).size(0.6 + c.rnd.nextDouble() * 0.8).block(s).life(-16).send(c.level);
         }

         c.shock(b, 17.0);
         c.shake(b, 1.8);
         c.impact(b);
      });
   }
}
