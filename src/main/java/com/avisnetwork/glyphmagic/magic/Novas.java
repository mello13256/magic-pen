package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Metal e Sangue: as duas runas da 5.0, as evolucoes delas e tudo o que nasce quando se misturam. */
final class Novas {
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

   private Novas() {
   }

   static void register() {
      Magic.form("M", Novas::saws);
      Magic.form("H", Novas::bloodLance);
      Magic.form("MM", Novas::armor);
      Magic.form("HH", Novas::pact);
      Magic.form("MH", Novas::chains);
      Magic.form("MMM", Novas::steelStorm);
      Magic.form("HHH", Novas::bloodMoon);
      Magic.form("FM", Novas::moltenSteel);
      Magic.form("GM", Novas::guillotine);
      Magic.form("RM", Novas::fence);
      Magic.form("VM", Novas::razors);
      Magic.form("TM", Novas::press);
      Magic.form("LM", Novas::orbital);
      Magic.form("SM", Novas::puppets);
      Magic.form("AM", Novas::drones);
      Magic.form("FH", Novas::boil);
      Magic.form("GH", Novas::whiteBleed);
      Magic.form("RH", Novas::circuit);
      Magic.form("VH", Novas::mist);
      Magic.form("TH", Novas::roots);
      Magic.form("LH", Novas::sacrifice);
      Magic.form("SH", Novas::bats);
      Magic.form("AH", Novas::doll);
   }

   private static boolean foe(Cast c, LivingEntity e) {
      return e instanceof Enemy || e instanceof Player || e == c.caster.getLastHurtMob() || e == c.caster.getLastHurtByMob() || e instanceof Mob m && m.getTarget() == c.caster;
   }

   private static LivingEntity need(Cast c, double range) {
      LivingEntity e = c.mark(range);
      if (e == null) {
         c.failed = "Mire numa criatura";
      }

      return e;
   }

   /** Vai, quica e volta para a mao. */
   private static Live boomerang(Cast c, Vec3 from, Vec3 v0, double size, int out, double damage, double curve) {
      Vec3[] v = {v0};
      Map<LivingEntity, Integer> last = new HashMap<>();
      Live l = c.live(out + 70, from, x -> {
         boolean back = x.age > out;
         if (back) {
            Vec3 home = Cast.center(c.caster).subtract(x.pos);
            if (home.length() < 1.5) {
               x.kill();
               c.sound(x.pos, SoundEvents.ARMOR_EQUIP_IRON, 0.8, 1.6);
               return;
            }

            v[0] = v[0].scale(0.74).add(home.normalize().scale(0.44));
         } else {
            v[0] = Basics.spin(v[0], UP, curve);
            for (LivingEntity e : c.nearest(x.pos, 5.0)) { // puxa um pouco para quem ainda nao levou
               if (!last.containsKey(e)) {
                  double n = v[0].length();
                  v[0] = v[0].add(Cast.center(e).subtract(x.pos).normalize().scale(0.16)).normalize().scale(n);
                  break;
               }
            }
         }

         Vec3 to = x.pos.add(v[0]);
         BlockHitResult w = c.block(x.pos, to);
         if (!back && w.getType() != HitResult.Type.MISS) {
            Vec3 n = Vec3.atLowerCornerOf(w.getDirection().getNormal());
            v[0] = v[0].subtract(n.scale(2.0 * v[0].dot(n)));
            to = w.getLocation().add(n.scale(0.25));
            new Fx(FxMsg.BURST, to).size(0.4).p(10).color(0xFFD9A0, 0xFFFFFF).life(12).send(c.level);
            c.sound(to, SoundEvents.ANVIL_HIT, 0.25, 1.9);
         }

         for (LivingEntity e : c.along(x.pos, to, size * 0.75)) {
            if (x.age - last.getOrDefault(e, -99) >= 8) {
               last.put(e, x.age);
               c.hit(e, damage);
               c.impact(Cast.center(e));
               c.burst(Cast.center(e), 0.4);
               c.sound(e.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8, 1.7);
            }
         }

         x.moveTo(to, UP);
      });
      l.show(c.fx(FxMsg.DISC, from).to(UP).size(size).p(c.f.runes.contains(Rune.FOGO) ? 1 : 0).life(out + 74));
      return l;
   }

   private static void saws(Cast c) {
      Vec3 from = c.hand();
      Vec3 aim = Basics.toward(c, from, 26.0);
      for (int side = -1; side <= 1; side += 2) {
         boomerang(c, from, Basics.spin(aim, UP, side * 0.13).scale(1.15), 0.75, 20, 4.2, -side * 0.010);
      }

      c.sound(from, SoundEvents.TRIDENT_THROW, 1.0, 1.4);
      c.sound(from, SoundEvents.ANVIL_PLACE, 0.25, 1.9);
   }

   private static void razors(Cast c) {
      Vec3 at = c.caster.position().add(0.0, 1.1, 0.0);
      int n = 12;
      for (int i = 0; i < n; i++) {
         double a = Math.PI * 2.0 * i / n;
         Vec3 out = new Vec3(Math.cos(a), 0.0, Math.sin(a));
         Set<LivingEntity> gone = new HashSet<>(), came = new HashSet<>();
         Live l = c.live(70, at, x -> {
            Vec3 to;
            if (x.age < 12) {
               to = x.pos.add(out.scale(0.85));
            } else if (x.age < 24) {
               to = x.pos; // parada no ar, girando
            } else {
               Vec3 home = Cast.center(c.caster).subtract(x.pos);
               if (home.length() < 1.3) {
                  x.kill();
                  return;
               }

               to = x.pos.add(home.normalize().scale(Math.min(home.length(), 0.5 + (x.age - 24) * 0.12)));
            }

            for (LivingEntity e : c.along(x.pos, to, 0.4)) {
               if ((x.age < 24 ? gone : came).add(e)) {
                  c.hit(e, 4.6);
                  c.impact(Cast.center(e));
               }
            }

            if (x.age < 12 && c.block(x.pos, to).getType() != HitResult.Type.MISS) {
               to = x.pos;
            }

            x.moveTo(to, UP);
         });
         l.show(c.fx(FxMsg.DISC, at).to(UP).size(0.48).life(74));
      }

      c.fx(FxMsg.SHOCK, at).size(6.0).life(14).send(c.level);
      c.sound(at, SoundEvents.TRIDENT_RIPTIDE_2, 0.8, 1.6);
      c.later(24, () -> c.sound(c.caster.position(), SoundEvents.TRIDENT_RETURN, 1.4, 1.2));
   }

   private static void bloodLance(Cast c) {
      Vec3 from = c.hand();
      Vec3 dir = Basics.toward(c, from, 44.0);
      Live l = Basics.shoot(c, from, dir, 2.1, 0.55, 28, 99, 0.0, at -> {
         new Fx(FxMsg.BURST, at).size(1.0).p(11).color(c.c1, c.c2).life(24).send(c.level);
         c.sound(at, SoundEvents.HONEY_BLOCK_BREAK, 1.2, 0.7);
         c.impact(at);
      }, (x, e) -> {
         c.hit(e, 9.0);
         Boons.bleed(c, e, 80);
         c.caster.heal(2.0F);
         c.fx(FxMsg.THREAD, c.caster).to(e).size(0.12).p(1).life(12).send(c.level);
         c.impact(Cast.center(e));
      });
      l.show(c.fx(FxMsg.CRYSTAL, from).to(dir).size(2.3).p(200).life(32));
      c.sound(from, SoundEvents.TRIDENT_THROW, 1.0, 0.7);
   }

   private static void armor(Cast c) {
      UUID id = c.caster.getUUID();
      Cast old = Boons.ARMOR.put(id, c);
      Live l = c.live(500, c.caster.position(), x -> {
         x.pos = c.caster.position();
         if (x.age % 40 == 0) {
            c.caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1, false, false));
            c.caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, false, false));
         }
      });
      if (old == null) {
         c.caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 500, 2, false, false));
      }

      for (int i = 0; i < 6; i++) { // placas girando em volta do corpo
         double phase = Math.PI * 2.0 * i / 6.0;
         Live p = c.live(500, c.caster.position(), x -> {
            double a = phase + x.age * 0.07, r = 1.45;
            Vec3 o = new Vec3(Math.cos(a), 0.0, Math.sin(a));
            x.moveTo(c.caster.position().add(o.scale(r)).add(0.0, 0.45 + 0.18 * Math.sin(phase * 3.0 + x.age * 0.05), 0.0), o.scale(0.25).add(0.0, 1.0, 0.0));
            if (l.dead) {
               x.kill();
            }
         });
         p.show(c.fx(FxMsg.SWORD, c.caster.position()).to(UP).size(0.7).life(504));
      }

      l.show(c.fx(FxMsg.CIRCLE, c.caster).size(1.5).p(6).life(500));
      Runnable off = () -> Boons.ARMOR.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(off);
      c.sound(c.eye, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.6, 0.8);
      c.sound(c.eye, SoundEvents.ANVIL_USE, 0.5, 1.3);
      c.shock(c.caster.position().add(0.0, 0.8, 0.0), 4.0);
   }

   private static void pact(Cast c) {
      UUID id = c.caster.getUUID();
      Boons.PACT.put(id, c);
      Live l = c.live(400, c.caster.position(), x -> {
         x.pos = c.caster.position();
         if (x.age % 25 == 0) {
            c.sound(x.pos, SoundEvents.WARDEN_HEARTBEAT, 1.4, 1.2);
         }

         if (c.inf != null && x.age % 60 == 59) {
            c.impact(c.floor(x.pos));
         }
      });
      l.show(c.fx(FxMsg.AURA, c.caster).p(11).size(1.3).life(400));
      l.show(c.fx(FxMsg.CIRCLE, c.caster).size(1.9).p(5).life(400));
      Runnable off = () -> Boons.PACT.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(off);
      c.burst(Cast.center(c.caster), 2.0);
      c.shock(Cast.center(c.caster), 5.0);
      for (LivingEntity e : c.living(c.eye, 5.0)) {
         c.hit(e, 5.0);
      }

      c.sound(c.eye, SoundEvents.WITHER_SPAWN, 0.3, 1.8);
   }

   private static void chains(Cast c) {
      Vec3 at = c.ground(36.0);
      List<LivingEntity> all = c.nearest(at, 11.0);
      all = new ArrayList<>(all.subList(0, Math.min(6, all.size())));
      if (all.isEmpty()) {
         c.failed = "Ninguém ao alcance das correntes";
         return;
      }

      Vec3 hub = at.add(0.0, 2.6, 0.0);
      List<LivingEntity> prey = all;
      Live l = c.live(70, hub, x -> {
         for (LivingEntity e : prey) {
            if (e.isAlive()) {
               c.pull(e, hub.add(0.0, -1.6, 0.0), x.age < 30 ? 0.55 : 0.3);
               if (x.age % 12 == 6) {
                  c.poke(e, 2.0);
                  Boons.bleed(c, e, 60);
               }
            }
         }

         if (x.age % 14 == 0) {
            c.sound(hub, SoundEvents.CHAIN_PLACE, 1.6, 0.6);
         }
      });
      l.show(new Fx(FxMsg.ORB, hub).p(10).size(1.0).color(Rune.METAL.c1, Rune.METAL.c2).life(74));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(4.0).p(6).life(70));
      for (LivingEntity e : prey) {
         l.show(new Fx(FxMsg.CHAIN, hub).to(e).size(1.0).color(c.inf == null ? Rune.SANGUE.c1 : c.inf.c1, Rune.METAL.c2).life(74));
      }

      l.onEnd(() -> {
         for (LivingEntity e : prey) {
            if (e.isAlive()) {
               c.hit(e, 13.0);
               c.caster.heal(1.5F);
               c.impact(Cast.center(e));
               new Fx(FxMsg.BURST, Cast.center(e)).size(1.2).p(11).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(24).send(c.level);
            }
         }

         c.shock(hub, 7.0);
         c.shake(hub, 0.7);
         c.sound(hub, SoundEvents.CHAIN_BREAK, 2.0, 0.5);
         c.sound(hub, SoundEvents.ANVIL_LAND, 0.6, 0.6);
      });
      c.sound(hub, SoundEvents.TRIDENT_THROW, 1.4, 0.6);
   }

   private static void steelStorm(Cast c) {
      Vec3 at = c.ground(44.0);
      Vec3 mid = at.add(0.0, 1.0, 0.0);
      for (int i = 0; i < 40; i++) {
         double h = 0.15 + 0.85 * ((i * 17 % 40) / 40.0), a = i * 2.39996, r = 11.0;
         Vec3 p = mid.add(Math.cos(a) * Math.sqrt(1.0 - h * h) * r, h * r + 1.0, Math.sin(a) * Math.sqrt(1.0 - h * h) * r);
         int wait = 24 + i;
         Vec3 look = mid.subtract(p).normalize();
         Live w = c.live(wait, p, null);
         w.dismissable = true;
         w.show(c.fx(FxMsg.SWORD, p).to(look).size(2.0).life(wait + 4));
         w.onEnd(() -> {
            Vec3 land = c.floor(c.around(at, 2.4).add(0.0, 1.0, 0.0));
            Live s = Basics.shoot(c, p, land.subtract(p), 2.6, 0.6, 20, 1, 0.0, q -> {
               c.fx(FxMsg.BURST, q).size(0.6).p(10).life(14).send(c.level);
               c.impact(q);
               for (LivingEntity e : c.living(q, 2.2)) {
                  c.poke(e, 2.4);
               }

               c.sound(q, SoundEvents.ANVIL_LAND, 0.18, 1.8);
            }, (x, e) -> c.hit(e, 3.4));
            s.show(c.fx(FxMsg.SWORD, p).to(land.subtract(p).normalize()).size(2.0).life(24));
         });
      }

      Live l = c.live(70, at, null);
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(5.0).p(8).life(70));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 12.5, 0.0)).size(8.0).p(8).life(70));
      l.onEnd(() -> {
         c.shock(mid, 11.0);
         c.shake(mid, 1.2);
         c.blast(mid, 6.0, 12.0);
         c.sound(at, SoundEvents.ANVIL_LAND, 1.2, 0.5);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.2, 0.7);
      });
      c.sound(at, SoundEvents.ANVIL_USE, 1.4, 0.5);
   }

   private static void bloodMoon(Cast c) {
      Vec3 at = c.ground(44.0);
      Vec3 sky = at.add(0.0, 15.0, 0.0);
      Live l = c.live(200, sky, x -> {
         if (x.age > 14 && x.age % 10 == 0) {
            int n = 0;
            for (LivingEntity e : c.living(at.add(0.0, 2.0, 0.0), 11.0)) {
               if (x.age % 30 == 0) {
                  c.hit(e, 2.6);
               } else {
                  c.poke(e, 2.0);
               }

               Boons.bleed(c, e, 40);
               if (n++ < 5) {
                  c.caster.heal(0.8F);
                  c.fx(FxMsg.THREAD, Cast.center(e)).to(sky).size(0.1).life(11).send(c.level);
               }
            }

            if (n > 0) {
               c.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2.0, 0.7);
            }
         }

         if (x.age % 50 == 40) {
            c.living(at.add(0.0, 2.0, 0.0), 11.0).stream().findAny().ifPresent(e -> c.impact(Cast.center(e)));
         }
      });
      l.show(c.fx(FxMsg.ORB, sky).p(11).size(5.0).life(204));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(10.5).p(7).life(200));
      l.show(c.fx(FxMsg.ZONE, at.add(0.0, 2.0, 0.0)).p(11).size(9.0).life(200));
      l.onEnd(() -> {
         c.blast(at.add(0.0, 1.0, 0.0), 11.0, 16.0);
         c.burst(sky, 4.0);
         c.fx(FxMsg.PILLAR, at).size(4.0).p(16).life(22).send(c.level);
         c.shock(at.add(0.0, 0.4, 0.0), 14.0);
         c.shake(at, 1.0);
         c.sound(at, SoundEvents.WITHER_BREAK_BLOCK, 1.0, 0.6);
      });
      c.sound(at, SoundEvents.WITHER_SPAWN, 0.5, 0.7);
   }

   private static void moltenSteel(Cast c) {
      Live l = c.live(44, c.eye, x -> {
         c.follow();
         x.pos = c.eye;
         if (x.age % 3 == 0) {
            Vec3 from = c.hand();
            Vec3 dir = c.look.add(c.rand(0.05), 0.08 + c.rand(0.04), c.rand(0.05));
            Live g = Basics.shoot(c, from, dir, 1.05, 0.45, 40, 1, 0.035, at -> puddle(c, c.floor(at)), (y, e) -> {
               c.hit(e, 2.8);
               e.setSecondsOnFire(5);
               Touch.slow(e, 60, 2);
            });
            g.show(new Fx(FxMsg.ORB, from).p(11).size(0.42).color(0xFF7A1E, 0xFFE9A0).life(44));
            if (x.age % 9 == 0) {
               c.sound(from, SoundEvents.LAVA_POP, 1.6, 0.8);
               c.sound(from, SoundEvents.FIRECHARGE_USE, 0.4, 0.7);
            }
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, c.eye.add(c.look.scale(2.0))).to(c.look).size(0.5).p(5).life(16));
   }

   private static void puddle(Cast c, Vec3 at) {
      Live p = c.live(70, at, x -> {
         if (x.age % 10 == 0) {
            for (LivingEntity e : c.living(at, 1.7)) {
               c.poke(e, 1.2);
               e.setSecondsOnFire(3);
            }
         }
      });
      p.dismissable = false;
      p.show(new Fx(FxMsg.ZONE, at.add(0.0, 0.2, 0.0)).p(0).size(1.2).color(0xFF6A14, 0xFFE9A0).life(70));
      new Fx(FxMsg.BURST, at).size(0.5).p(10).color(0xFF9A3A, 0xFFE9A0).life(14).send(c.level);
      c.impact(at);
   }

   private static void guillotine(Cast c) {
      LivingEntity e = c.mark(36.0);
      Vec3 at = e != null ? c.floor(e.position()) : c.ground(36.0);
      Vec3 top = at.add(0.0, 11.0, 0.0);
      Live l = c.live(24, top, x -> {
         if (x.age >= 14) {
            double k = (x.age - 13) / 10.0;
            Vec3 goal = e != null && e.isAlive() ? c.floor(e.position()) : at;
            x.moveTo(new Vec3(goal.x, top.y + (at.y + 1.6 - top.y) * k * k, goal.z), new Vec3(0.0, -1.0, 0.0));
         } else if (x.age % 5 == 0) {
            c.sound(at, SoundEvents.CHAIN_PLACE, 1.4, 0.8 + x.age * 0.05);
         }

         if (e != null && e.isAlive()) {
            Touch.slow(e, 8, 5);
         }
      });
      l.show(new Fx(FxMsg.SWORD, top).to(new Vec3(0.0, -1.0, 0.0)).size(7.5).color(Rune.GELO.c1, Rune.METAL.c2).life(40));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(2.4).p(4).life(30));
      l.show(c.fx(FxMsg.CIRCLE, top.add(0.0, 1.0, 0.0)).size(3.2).p(6).life(30));
      l.onEnd(() -> {
         Vec3 b = new Vec3(l.pos.x, at.y, l.pos.z);
         for (LivingEntity o : c.living(b.add(0.0, 1.0, 0.0), 3.0)) {
            boolean weak = o.getHealth() < o.getMaxHealth() * 0.3F && o.getMaxHealth() < 150.0F;
            c.hit(o, weak ? 60.0 : 16.0);
            Touch.freeze(c, o, 40);
         }

         Touch.crystals(c, b, 7, 2.6, 2.6, Rune.GELO);
         c.shock(b.add(0.0, 0.3, 0.0), 6.0);
         c.shake(b, 0.9);
         c.sound(b, SoundEvents.ANVIL_LAND, 1.2, 0.5);
         c.sound(b, SoundEvents.GLASS_BREAK, 1.6, 0.6);
         c.impact(b);
      });
   }

   private static void fence(Cast c) {
      Vec3 at = c.ground(36.0);
      Vec3[] post = new Vec3[3];
      double turn = c.rnd.nextDouble() * 6.0;
      for (int i = 0; i < 3; i++) {
         double a = turn + Math.PI * 2.0 * i / 3.0;
         post[i] = c.floor(at.add(Math.cos(a) * 4.6, 2.0, Math.sin(a) * 4.6));
      }

      Live l = c.live(220, at, x -> {
         if (x.age < 8) {
            return;
         }

         if (x.age % 5 == 0) {
            for (int i = 0; i < 3; i++) {
               Vec3 a = post[i], b = post[(i + 1) % 3];
               for (double h = 0.6; h < 3.0; h += 1.1) {
                  if ((x.age / 5 + i + (int)h) % 2 == 0) {
                     Touch.bolt(c, a.add(0.0, h, 0.0), b.add(0.0, h, 0.0), 0.13);
                  }

                  for (LivingEntity e : c.along(a.add(0.0, h, 0.0), b.add(0.0, h, 0.0), 0.5)) {
                     c.hit(e, 3.6);
                     c.push(e, at.subtract(e.position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.55).add(0.0, 0.12, 0.0));
                     c.impact(Cast.center(e));
                  }
               }
            }
         }

         if (x.age % 24 == 0) {
            c.sound(at, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4, 1.8);
            for (LivingEntity e : c.living(at.add(0.0, 1.0, 0.0), 4.0)) {
               c.poke(e, 2.0);
               Touch.bolt(c, post[c.rnd.nextInt(3)].add(0.0, 3.0, 0.0), Cast.center(e), 0.16);
            }
         }
      });
      for (Vec3 p : post) {
         l.show(new Fx(FxMsg.CRYSTAL, p).size(3.0).p(12).color(Rune.METAL.c1, Rune.METAL.c2).life(220));
         l.show(new Fx(FxMsg.ORB, p.add(0.0, 3.1, 0.0)).p(2).size(0.5).color(Rune.RAIO.c1, Rune.RAIO.c2).life(220));
         c.sound(p, SoundEvents.ANVIL_LAND, 0.5, 0.8);
      }

      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(4.6).p(3).life(220));
   }

   private static void press(Cast c) {
      LivingEntity e = c.mark(36.0);
      Vec3 at = e != null ? c.floor(e.position()) : c.ground(36.0);
      Vec3 side = Basics.across(c.look.multiply(1.0, 0.0, 1.0).normalize(), 0.0);
      net.minecraft.world.level.block.state.BlockState s = Blocks.IRON_BLOCK.defaultBlockState(), g = c.soil(at);
      for (int w = -1; w <= 1; w += 2) {
         for (int i = 0; i < 9; i++) {
            Vec3 cell = c.look.multiply(1.0, 0.0, 1.0).normalize().scale((i % 3 - 1) * 1.15).add(0.0, 0.7 + i / 3 * 1.15, 0.0);
            Vec3 start = at.add(side.scale(w * 6.0)).add(cell), end = at.add(side.scale(w * 0.7)).add(cell);
            Live p = c.live(34, start, x -> {
               double k = x.age < 12 ? 0.0 : Math.min(1.0, (x.age - 12) / 7.0);
               x.moveTo(start.add(end.subtract(start).scale(k * k * k)).add(0.0, x.age < 8 ? (x.age - 8) * 0.35 : 0.0, 0.0));
            });
            p.show(c.fx(FxMsg.ROCK, start).size(1.42).block(i % 2 == 0 ? s : g).life(260));
         }
      }

      Live l = c.live(19, at, x -> {
         for (LivingEntity o : c.living(at.add(0.0, 1.5, 0.0), 4.5)) {
            c.pull(o, at.add(0.0, 1.0, 0.0), 0.35);
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(3.4).p(4).life(34));
      l.onEnd(() -> {
         for (LivingEntity o : c.living(at.add(0.0, 1.5, 0.0), 3.6)) {
            c.hit(o, 17.0);
            Touch.slow(o, 80, 3);
            c.impact(Cast.center(o));
         }

         c.shock(at.add(0.0, 1.5, 0.0), 7.0);
         new Fx(FxMsg.CLOUD, at.add(0.0, 1.0, 0.0)).size(2.0).color(0x8A8073, 0xCFC6B8).life(22).send(c.level);
         new Fx(FxMsg.BURST, at.add(0.0, 1.6, 0.0)).size(1.8).p(10).color(0xFFD9A0, Rune.METAL.c2).life(26).send(c.level);
         c.shake(at, 1.1);
         c.sound(at, SoundEvents.ANVIL_LAND, 1.6, 0.5);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.0, 0.7);
      });
      c.sound(at, SoundEvents.PISTON_EXTEND, 1.6, 0.5);
   }

   private static void orbital(Cast c) {
      Vec3[] at = {c.ground(48.0)};
      Live l = c.live(120, at[0], x -> {
         c.follow();
         Vec3 want = c.ground(48.0);
         Vec3 d = want.subtract(at[0]);
         at[0] = c.floor(at[0].add(d.normalize().scale(Math.min(d.length(), x.age < 18 ? 3.0 : 0.42))).add(0.0, 1.5, 0.0));
         x.moveTo(at[0]);
         if (x.age >= 18 && x.age % 4 == 0) {
            for (LivingEntity e : c.living(at[0].add(0.0, 1.2, 0.0), 2.5)) {
               if (x.age % 12 == 0) {
                  c.hit(e, 4.4);
               } else {
                  c.poke(e, 3.4);
               }
            }

            c.fx(FxMsg.BURST, at[0].add(0.0, 0.3, 0.0)).size(0.8).p(5).life(12).send(c.level);
            if (x.age % 12 == 0) {
               c.shake(at[0], 0.35);
               c.impact(at[0].add(0.0, 0.4, 0.0));
               c.sound(at[0], SoundEvents.BEACON_AMBIENT, 2.0, 1.9);
               c.sound(at[0], SoundEvents.FIRE_EXTINGUISH, 0.35, 0.6);
            }
         }
      });
      l.show(c.fx(FxMsg.PILLAR, at[0]).size(1.5).p(34).color(Rune.LUZ.c1, c.c2).life(124));
      Live mark = c.live(120, at[0], x -> {
         x.moveTo(at[0].add(0.0, 0.08, 0.0), UP);
         if (l.dead) {
            x.kill();
         }
      });
      mark.dismissable = false;
      mark.show(c.fx(FxMsg.CIRCLE, at[0].add(0.0, 0.08, 0.0)).size(3.0).p(6).life(124));
      Live sat = c.live(120, at[0].add(0.0, 32.0, 0.0), x -> {
         x.moveTo(at[0].add(0.0, 32.0, 0.0), UP);
         if (l.dead) {
            x.kill();
         }
      });
      sat.dismissable = false;
      sat.show(new Fx(FxMsg.DISC, sat.pos).to(UP).size(4.0).color(Rune.METAL.c1, Rune.METAL.c2).life(124));
      c.sound(at[0], SoundEvents.BEACON_ACTIVATE, 2.0, 1.6);
   }

   private static void puppets(Cast c) {
      Vec3 at = c.ground(36.0);
      List<Mob> all = new ArrayList<>();
      for (LivingEntity e : c.nearest(at, 10.0)) {
         if (e instanceof Mob m && !(e instanceof com.avisnetwork.glyphmagic.story.Guardian) && !(e instanceof com.avisnetwork.glyphmagic.story.Titan) && !(e instanceof net.minecraft.world.entity.boss.wither.WitherBoss) && !(e instanceof net.minecraft.world.entity.monster.warden.Warden) && all.size() < 6) {
            all.add(m);
         }
      }

      if (all.isEmpty()) {
         c.failed = "Nenhuma criatura para controlar";
         return;
      }

      Vec3 hand = at.add(0.0, 9.0, 0.0);
      Live l = c.live(300, hand, x -> {
         all.removeIf(m -> !m.isAlive());
         if (all.isEmpty()) {
            x.kill();
            return;
         }

         for (Mob m : all) {
            if (m.getTarget() == null || m.getTarget() == c.caster || !m.getTarget().isAlive() || x.age % 60 == 0) {
               LivingEntity best = null;
               for (LivingEntity o : c.nearest(m.position(), 16.0)) {
                  if (o != m) {
                     best = o;
                     break;
                  }
               }

               m.setLastHurtByMob(best);
               m.setTarget(best);
            }

            if (m.getTarget() != null && x.age % 20 == m.getId() % 20 && m.distanceTo(m.getTarget()) < 2.4F + m.getBbWidth()) {
               c.poke(m.getTarget(), 4.0); // o golpe e do fio: vale ate para quem nao sabe bater
               m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
               c.impact(Cast.center(m.getTarget()));
            } else if (m.getTarget() != null && x.age % 10 == 0) {
               m.getNavigation().moveTo(m.getTarget(), 1.25);
            }
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, hand).size(3.0).p(6).life(300));
      for (Mob m : all) {
         c.hit(m, 2.0);
         l.show(new Fx(FxMsg.THREAD, hand).to(m).size(0.07).color(c.c1, Rune.METAL.c2).life(300));
         l.show(c.fx(FxMsg.AURA, m).p(3).size(0.7).life(300));
      }

      Runnable off = () -> all.forEach(m -> m.setTarget(null));
      c.onDismiss(l, off);
      l.onEnd(off);
      c.sound(at, SoundEvents.EVOKER_PREPARE_WOLOLO, 1.0, 0.7);
   }

   private static void drones(Cast c) {
      for (int i = 0; i < 4; i++) {
         double phase = Math.PI * 0.5 * i;
         int turn = i * 5;
         Live l = c.live(400, c.eye, x -> {
            double a = phase + x.age * 0.05;
            Vec3 want = c.caster.position().add(Math.cos(a) * 1.9, 2.1 + Math.sin(x.age * 0.09 + phase) * 0.25, Math.sin(a) * 1.9);
            x.moveTo(x.pos.add(want.subtract(x.pos).scale(0.35)), UP);
            if (x.age > 12 && (x.age + turn) % 20 == 0) {
               for (LivingEntity e : c.nearest(c.caster.position(), 20.0)) {
                  if (foe(c, e) && c.block(x.pos, Cast.center(e)).getType() == HitResult.Type.MISS) {
                     c.fx(FxMsg.BEAM, x.pos).to(Cast.center(e)).size(0.13).life(7).send(c.level);
                     c.hit(e, 3.2);
                     c.impact(Cast.center(e));
                     c.sound(x.pos, SoundEvents.AMETHYST_BLOCK_HIT, 1.0, 1.9);
                     break;
                  }
               }
            }
         });
         l.show(c.fx(FxMsg.ORB, c.eye).p(10).size(0.42).life(404));
      }

      c.sound(c.eye, SoundEvents.BEACON_ACTIVATE, 1.0, 1.9);
      c.fx(FxMsg.CIRCLE, c.eye.add(0.0, 0.6, 0.0)).size(2.2).p(4).life(24).send(c.level);
   }

   private static void boil(Cast c) {
      LivingEntity e = need(c, 32.0);
      if (e != null) {
         boil(c, e, 0);
         c.sound(e.position(), SoundEvents.LAVA_AMBIENT, 2.0, 0.8);
      }
   }

   private static void boil(Cast c, LivingEntity e, int jumps) {
      Live l = c.live(100, Cast.center(e), x -> {
         x.pos = Cast.center(e);
         if (!e.isAlive()) {
            x.kill();
            return;
         }

         if (x.age % 10 == 0) {
            c.poke(e, 2.0 + x.age * 0.02);
            e.setSecondsOnFire(2);
         }
      });
      l.show(c.fx(FxMsg.AURA, e).p(11).size(1.0).life(100));
      l.show(new Fx(FxMsg.AURA, e).p(0).size(0.8).color(Rune.FOGO.c1, Rune.FOGO.c2).life(100));
      c.hit(e, 4.0);
      l.onEnd(() -> {
         Vec3 at = l.pos;
         boolean died = !e.isAlive();
         new Fx(FxMsg.BURST, at).size(died ? 2.4 : 1.0).p(11).color(Rune.SANGUE.c1, Rune.FOGO.c2).life(30).send(c.level);
         c.impact(at);
         if (died) {
            c.fx(FxMsg.SHOCK, at).size(6.0).life(14).send(c.level);
            c.sound(at, SoundEvents.GENERIC_EXPLODE, 0.9, 1.2);
            int n = 0;
            for (LivingEntity o : c.nearest(at, 5.0)) {
               c.hit(o, 7.0);
               if (jumps < 4 && n++ < 3) {
                  boil(c, o, jumps + 1);
               }
            }
         }
      });
   }

   private static void whiteBleed(Cast c) {
      LivingEntity e = need(c, 32.0);
      if (e == null) {
         return;
      }

      List<LivingEntity> all = new ArrayList<>(List.of(e));
      for (LivingEntity o : c.nearest(Cast.center(e), 4.0)) {
         if (o != e && all.size() < 4) {
            all.add(o);
         }
      }

      for (LivingEntity o : all) {
         c.hit(o, 3.0);
         Touch.freeze(c, o, 42);
         Live l = c.live(40, Cast.center(o), x -> x.pos = Cast.center(o));
         l.show(c.fx(FxMsg.CIRCLE, o).size(1.4).p(6).life(40));
         l.onEnd(() -> {
            if (!o.isAlive()) {
               return;
            }

            TimeStop.release(o);
            double lost = 1.0 - o.getHealth() / o.getMaxHealth();
            c.hit(o, 9.0 + 9.0 * lost);
            Boons.bleed(c, o, 100);
            Vec3 at = Cast.center(o);
            for (int i = 0; i < 9; i++) {
               Vec3 d = new Vec3(c.rand(1.0), c.rand(0.8) + 0.2, c.rand(1.0)).normalize();
               new Fx(FxMsg.CRYSTAL, at.subtract(d.scale(0.2))).to(d).size(1.1 + c.rnd.nextDouble() * 0.8).p(c.rnd.nextInt(90)).color(Rune.SANGUE.c1, Rune.GELO.c2).life(22).send(c.level);
            }

            new Fx(FxMsg.BURST, at).size(1.4).p(11).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(26).send(c.level);
            c.sound(at, SoundEvents.GLASS_BREAK, 1.4, 0.7);
            c.impact(at);
         });
      }

      c.sound(e.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.4, 0.7);
   }

   private static void circuit(Cast c) {
      LivingEntity e = need(c, 32.0);
      if (e == null) {
         return;
      }

      Set<LivingEntity> done = new HashSet<>();
      LivingEntity[] at = {e};
      Vec3[] from = {c.hand()};
      c.live(42, Cast.center(e), x -> {
         if (x.age % 4 != 0) {
            return;
         }

         if (at[0] == null || done.size() >= 10) {
            x.kill();
            return;
         }

         LivingEntity o = at[0];
         done.add(o);
         Vec3 to = Cast.center(o);
         new Fx(FxMsg.BOLT, from[0]).to(to).size(0.26).color(Rune.SANGUE.c1, Rune.RAIO.c2).life(10).send(c.level);
         c.hit(o, 6.5);
         c.caster.heal(1.2F);
         c.fx(FxMsg.AURA, c.caster).p(11).size(0.8).life(6).send(c.level);
         c.sound(to, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5, 1.2 + done.size() * 0.08);
         c.impact(to);
         from[0] = to;
         at[0] = null;
         for (LivingEntity n : c.nearest(to, 9.0)) {
            if (!done.contains(n)) {
               at[0] = n;
               break;
            }
         }
      });
   }

   private static void mist(Cast c) {
      UUID id = c.caster.getUUID();
      Boons.MIST.put(id, c);
      Map<LivingEntity, Integer> last = new HashMap<>();
      Live l = c.live(80, c.caster.position(), x -> {
         Vec3 mid = Cast.center(c.caster);
         x.moveTo(mid);
         c.caster.resetFallDistance();
         c.caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 6, 0, false, false));
         c.caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 6, 3, false, false));
         c.caster.addEffect(new MobEffectInstance(MobEffects.JUMP, 6, 1, false, false));
         for (LivingEntity e : c.living(mid, 1.9)) {
            if (x.age - last.getOrDefault(e, -99) >= 12) {
               last.put(e, x.age);
               c.hit(e, 5.0);
               c.caster.heal(2.0F);
               Boons.bleed(c, e, 60);
               c.burst(Cast.center(e), 0.7);
               c.impact(Cast.center(e));
               c.sound(mid, SoundEvents.HONEY_DRINK, 1.0, 0.7);
            }
         }

         if (x.age % 3 == 0) {
            new Fx(FxMsg.CLOUD, mid).size(0.7).color(Rune.SANGUE.c1, 0x3A0410).life(18).send(c.level);
         }
      });
      l.show(c.fx(FxMsg.ZONE, l.pos).p(11).size(1.0).life(80));
      Runnable off = () -> Boons.MIST.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(() -> {
         off.run();
         c.burst(Cast.center(c.caster), 1.4);
      });
      c.burst(Cast.center(c.caster), 1.6);
      c.sound(c.eye, SoundEvents.PHANTOM_FLAP, 1.4, 0.6);
   }

   private static void roots(Cast c) {
      Vec3 at = c.ground(36.0);
      Live l = c.live(130, at, x -> {
         int n = 0;
         for (LivingEntity e : c.living(at.add(0.0, 1.0, 0.0), 6.0)) {
            Touch.slow(e, 8, 7);
            e.setDeltaMovement(e.getDeltaMovement().multiply(0.2, 1.0, 0.2));
            if (x.age % 12 == 6) {
               if (x.age % 36 == 6) {
                  c.hit(e, 2.6);
                  new Fx(FxMsg.TENDRIL, c.floor(c.around(e.position(), 1.0).add(0.0, 1.0, 0.0))).to(e).size(e.getBbHeight() + 0.7).color(Rune.SANGUE.c1, c.inf == null ? Rune.TERRA.c1 : c.inf.c1).life(40).send(c.level);
               } else {
                  c.poke(e, 2.0);
               }

               if (n++ < 5) {
                  c.caster.heal(0.8F);
                  c.fx(FxMsg.THREAD, Cast.center(e)).to(c.caster).size(0.1).life(12).send(c.level);
               }
            }
         }

         if (x.age % 40 == 30) {
            c.impact(c.floor(c.around(at, 4.0).add(0.0, 1.0, 0.0)));
         }

         if (x.age % 20 == 0) {
            c.sound(at, SoundEvents.ROOTED_DIRT_BREAK, 2.0, 0.6);
         }
      });
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(6.0).p(5).color(Rune.SANGUE.c1, Rune.TERRA.c2).life(130));
      for (int i = 0; i < 16; i++) {
         l.show(new Fx(FxMsg.TENDRIL, c.floor(c.around(at, 5.5).add(0.0, 1.0, 0.0))).size(1.4 + c.rnd.nextDouble() * 2.2).color(i % 3 == 0 ? Rune.TERRA.c1 : Rune.SANGUE.c1, c.c2).life(130));
      }

      c.sound(at, SoundEvents.WARDEN_DIG, 1.2, 1.2);
   }

   private static void sacrifice(Cast c) {
      LivingEntity me = c.caster;
      float give = me.getHealth() * 0.5F;
      if (!(me instanceof Player p && p.isCreative())) {
         me.setHealth(Math.max(1.0F, me.getHealth() - give));
      }

      Vec3 at = me.position().add(0.0, 1.0, 0.0);
      for (LivingEntity e : c.allies(at, 16.0)) {
         if (e != me) {
            e.heal(e.getMaxHealth());
            c.fx(FxMsg.THREAD, me).to(e).size(0.2).life(24).send(c.level);
            c.fx(FxMsg.AURA, e).p(5).life(40).send(c.level);
         }
      }

      c.caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, false, false));
      new Fx(FxMsg.BURST, at).size(2.2).p(11).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(34).send(c.level);
      Live l = c.live(10, at, null);
      l.show(c.fx(FxMsg.ORB, at.add(0.0, 1.8, 0.0)).p(5).size(1.6).life(12));
      l.show(c.fx(FxMsg.CIRCLE, me.position().add(0.0, 0.08, 0.0)).size(4.0).p(8).life(40));
      l.onEnd(() -> {
         c.fx(FxMsg.PILLAR, me.position()).size(2.6).p(18).color(Rune.LUZ.c1, Rune.SANGUE.c1).life(24).send(c.level);
         c.shock(at, 11.0);
         c.shake(at, 0.9);
         for (LivingEntity e : c.living(at, 9.0)) {
            c.hit(e, 9.0 + Math.min(16.0, give));
            c.push(e, Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(0.7).add(0.0, 0.35, 0.0));
            c.impact(Cast.center(e));
         }

         c.sound(at, SoundEvents.BEACON_POWER_SELECT, 1.8, 0.8);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 0.8, 1.3);
      });
      c.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2.0, 0.6);
   }

   private static void bats(Cast c) {
      Vec3 aim = c.aim(30.0);
      for (int i = 0; i < 14; i++) {
         LivingEntity[] prey = {null};
         Vec3 start = c.eye.add(c.rand(0.8), c.rand(0.6), c.rand(0.8));
         Vec3[] v = {c.look.scale(0.6).add(c.rand(0.4), 0.25 + c.rand(0.25), c.rand(0.4))};
         int k = i;
         int[] bites = {0}, load = {0};
         Live l = c.live(170, start, x -> {
            if (load[0] > 0) { // volta para o dono com o sangue
               Vec3 home = Cast.center(c.caster).subtract(x.pos);
               v[0] = v[0].scale(0.7).add(home.normalize().scale(0.34));
               if (home.length() < 1.4) {
                  c.caster.heal(1.0F);
                  load[0] = 0;
                  if (++bites[0] >= 3) {
                     x.kill();
                  }
               }
            } else {
               if (prey[0] == null || !prey[0].isAlive()) {
                  List<LivingEntity> near = c.nearest(x.age < 30 ? aim : c.caster.position(), 15.0);
                  prey[0] = near.isEmpty() ? null : near.get(k % Math.min(5, near.size()));
               }

               Vec3 want = prey[0] != null ? Cast.center(prey[0]) : c.caster.position().add(Math.cos(x.age * 0.15 + k) * 3.0, 2.4, Math.sin(x.age * 0.15 + k) * 3.0);
               Vec3 d = want.subtract(x.pos);
               v[0] = v[0].scale(0.8).add(d.normalize().scale(0.2)).add(c.rand(0.07), c.rand(0.09), c.rand(0.07));
               if (prey[0] != null && d.length() < 1.0 + prey[0].getBbWidth() * 0.5) {
                  c.hit(prey[0], 2.6);
                  c.impact(x.pos);
                  new Fx(FxMsg.BURST, x.pos).size(0.3).p(11).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(10).send(c.level);
                  load[0] = 1;
               }
            }

            x.moveTo(x.pos.add(v[0]), v[0]);
         });
         l.show(new Fx(FxMsg.ORB, start).p(3).size(0.34).color(i % 3 == 0 ? Rune.SANGUE.c1 : Rune.SOMBRA.c1, c.inf == null ? Rune.SANGUE.c2 : c.inf.c2).life(174));
      }

      c.sound(c.eye, SoundEvents.BAT_TAKEOFF, 1.6, 0.7);
      c.sound(c.eye, SoundEvents.PHANTOM_FLAP, 1.2, 1.3);
   }

   private static void doll(Cast c) {
      LivingEntity e = need(c, 32.0);
      if (e == null) {
         return;
      }

      UUID id = c.caster.getUUID();
      Boons.Doll d = new Boons.Doll(c, e);
      Boons.DOLL.put(id, d);
      Live l = c.live(240, Cast.center(e), x -> {
         x.pos = Cast.center(e);
         if (!e.isAlive() || e.level() != c.level) {
            x.kill();
         } else if (x.age % 30 == 10) {
            c.poke(e, 2.0); // as agulhas
            c.sound(e.position(), SoundEvents.SOUL_ESCAPE, 1.5, 1.6);
         }
      });
      l.show(c.fx(FxMsg.THREAD, c.caster).to(e).size(0.09).life(240));
      l.show(c.fx(FxMsg.CIRCLE, e).size(1.5).p(6).life(240));
      l.show(c.fx(FxMsg.AURA, e).p(11).size(0.7).life(240));
      Runnable off = () -> Boons.DOLL.remove(id, d);
      c.onDismiss(l, off);
      l.onEnd(off);
      c.hit(e, 3.0);
      c.sound(e.position(), SoundEvents.EVOKER_PREPARE_ATTACK, 1.0, 0.6);
   }
}
