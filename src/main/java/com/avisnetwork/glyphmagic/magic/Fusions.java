package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** As 28 fusoes de dois elementos diferentes. */
final class Fusions {
   private Fusions() {
   }

   static void register() {
      Magic.form("FG", Fusions::thermal);
      Magic.form("FR", Fusions::plasma);
      Magic.form("FV", Fusions::fireTornado);
      Magic.form("FT", Fusions::eruption);
      Magic.form("FL", Fusions::solarRay);
      Magic.form("FS", Fusions::wisps);
      Magic.form("FA", Fusions::meteors);
      Magic.form("GR", Fusions::tesla);
      Magic.form("GV", Fusions::blizzard);
      Magic.form("GT", Fusions::fangs);
      Magic.form("GL", Fusions::mirror);
      Magic.form("GS", Fusions::stopTime);
      Magic.form("GA", Fusions::arsenal);
      Magic.form("RV", Fusions::storm);
      Magic.form("RT", Fusions::railgun);
      Magic.form("RL", Fusions::step);
      Magic.form("RS", Fusions::soulThread);
      Magic.form("RA", Fusions::rewind);
      Magic.form("VT", Fusions::belt);
      Magic.form("VL", Fusions::wings);
      Magic.form("VS", Fusions::echo);
      Magic.form("VA", Fusions::portal);
      Magic.form("TL", Fusions::guardian);
      Magic.form("TS", Fusions::hands);
      Magic.form("TA", Fusions::domain);
      Magic.form("LS", Fusions::swap);
      Magic.form("LA", Fusions::stars);
      Magic.form("SA", Fusions::blackHole);
   }

   private static void thermal(Cast c) {
      Vec3 from = c.hand();
      Vec3 dir = Basics.toward(c, from, 44.0);
      Vec3 axisA = Basics.across(dir, 0.0), axisB = Basics.across(dir, Math.PI / 2.0);
      Live[] twin = new Live[1];
      Live fire = Basics.shoot(c, from, dir, 1.15, 0.5, 48, 1, 0.0, at -> {
         twin[0].kill();
         c.fx(FxMsg.SHOCK, at).size(8.0).life(18).send(c.level);
         new Fx(FxMsg.CLOUD, at).size(3.6).color(0xB8C4CC, 0xFFFFFF).life(44).send(c.level);
         c.burst(at, 2.0);
         c.shake(at, 0.8);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.2, 0.8);
         c.sound(at, SoundEvents.LAVA_EXTINGUISH, 1.6, 0.7);
         c.blast(at, 5.0, 13.0);
         for (LivingEntity e : c.living(at, 6.0)) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false));
            Touch.slow(e, 60, 1);
         }

         c.impact(at);
      }, (l, e) -> c.hit(e, 3.0));
      fire.show(c.fx(FxMsg.ORB, from).p(0).size(0.7).p(0).color(Rune.FOGO.c1, Rune.FOGO.c2).to(new Vec3(0.55, 0.0, 0.0)).life(60));
      twin[0] = c.live(60, from, l -> l.moveTo(fire.pos, dir));
      twin[0].show(new Fx(FxMsg.ORB, from).p(1).size(0.7).color(Rune.GELO.c1, Rune.GELO.c2).to(new Vec3(0.55, Math.PI, 0.0)).life(60));
   }

   private static void plasma(Cast c) {
      Vec3 from = c.hand();
      double[] len = {0.0};
      Live l = c.live(60, c.aim(30.0), x -> {
         c.follow();
         len[0] = Math.min(30.0, len[0] + 4.0);
         Vec3 a = c.hand();
         Vec3 to = c.wall(len[0]);
         x.moveTo(to, a);
         if (x.age % 4 == 0) {
            for (LivingEntity e : c.along(a, to, 0.55)) {
               if (x.age % 12 == 0) {
                  c.hit(e, 3.0);
               } else {
                  c.poke(e, 2.2);
               }

               c.push(e, c.look.scale(0.1));
            }

            c.sound(to, SoundEvents.FIRE_EXTINGUISH, 0.25, 1.8);
            c.sound(a, SoundEvents.BLAZE_BURN, 0.8, 1.6);
         }

         if (x.age % 14 == 13) {
            c.impact(to);
         }

         if (x.age % 3 == 0) {
            c.fx(FxMsg.BURST, to).size(0.6).p(0).life(14).send(c.level);
         }
      });
      l.show(c.fx(FxMsg.BEAM, from).from(c.caster).to(from).size(0.55).p(1).life(62));
      c.sound(from, SoundEvents.BLAZE_SHOOT, 1.0, 0.6);
   }

   private static void fireTornado(Cast c) {
      Vec3 dir = c.look.multiply(1.0, 0.0, 1.0).normalize();
      Vec3 at = c.floor(c.eye.add(dir.scale(3.5)));
      Live l = c.live(130, at, x -> {
         Vec3 next = c.floor(x.pos.add(dir.scale(0.2)).add(Basics.across(dir, 0.0).scale(Math.sin(x.age * 0.09) * 0.12)).add(0.0, 1.0, 0.0));
         if (c.block(x.pos.add(0.0, 1.5, 0.0), next.add(0.0, 1.5, 0.0)).getType() == HitResult.Type.MISS) {
            x.moveTo(next);
         }

         whirl(c, x, 7.5, 0.38);
         if (x.age % 10 == 0) {
            for (LivingEntity e : c.living(x.pos.add(0.0, 2.5, 0.0), 3.8)) {
               c.hit(e, 3.4);
            }

            c.sound(x.pos, SoundEvents.FIRE_AMBIENT, 2.0, 0.7);
            c.sound(x.pos, SoundEvents.ELYTRA_FLYING, 0.25, 1.3);
         }

         if (x.age % 26 == 25) {
            c.impact(x.pos.add(0.0, 0.8, 0.0));
         }
      });
      l.show(c.fx(FxMsg.WHIRL, at).size(2.7).p(8.5).life(134));
      l.show(new Fx(FxMsg.ZONE, at).size(2.0).p(0).color(Rune.FOGO.c1, Rune.FOGO.c2).life(130));
      c.sound(at, SoundEvents.BLAZE_SHOOT, 1.4, 0.5);
   }

   /** Suga e gira quem estiver perto. */
   private static void whirl(Cast c, Live x, double r, double force) {
      for (LivingEntity e : c.living(x.pos.add(0.0, 2.0, 0.0), r)) {
         Vec3 d = x.pos.subtract(e.position()).multiply(1.0, 0.0, 1.0);
         double n = Math.max(0.6, d.length());
         Vec3 in = d.scale(force * 0.45 / n), turn = new Vec3(-d.z, 0.0, d.x).scale(force / n);
         double up = n < 3.0 ? Math.min(0.3, Math.max(-0.1, (x.pos.y + 4.5 - e.getY()) * 0.09)) : e.getDeltaMovement().y;
         e.setDeltaMovement(in.add(turn).add(0.0, up, 0.0));
         e.hurtMarked = true;
         e.fallDistance = 0.0F;
      }
   }

   private static void eruption(Cast c) {
      Vec3 at = c.ground(40.0);
      c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(5.0).p(5).life(60).send(c.level);
      c.live(56, at, x -> {
         if (x.age % 9 == 6) {
            List<LivingEntity> l = c.living(at, 7.5);
            Vec3 p = l.isEmpty() ? c.floor(c.around(at, 4.0)) : c.floor(l.get(c.rnd.nextInt(l.size())).position());
            geyser(c, p);
         }
      });
      c.sound(at, SoundEvents.WARDEN_DIG, 1.4, 0.8);
   }

   private static void geyser(Cast c, Vec3 p) {
      new Fx(FxMsg.PILLAR, p).size(1.7).p(9).color(Rune.FOGO.c1, Rune.FOGO.c2).life(20).send(c.level);
      new Fx(FxMsg.CLOUD, p.add(0.0, 1.0, 0.0)).size(1.5).p(1).color(Rune.FOGO.c1, Rune.FOGO.c2).life(26).send(c.level);
      new Fx(FxMsg.BURST, p.add(0.0, 0.5, 0.0)).size(2.0).p(0).color(Rune.FOGO.c1, Rune.FOGO.c2).life(40).send(c.level);
      BlockState s = net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState();
      for (int i = 0; i < 6; i++) {
         c.fx(FxMsg.ROCK, p).to(p.add(c.rand(3.5), 2.0 + c.rnd.nextDouble() * 2.5, c.rand(3.5))).size(0.35 + c.rnd.nextDouble() * 0.4).block(i % 2 == 0 ? s : c.soil(p)).life(-18).send(c.level);
      }

      c.sound(p, SoundEvents.GENERIC_EXPLODE, 0.9, 0.7);
      c.sound(p, SoundEvents.LAVA_POP, 2.0, 0.6);
      c.shake(p, 0.5);
      for (LivingEntity e : c.living(p.add(0.0, 1.5, 0.0), 2.8)) {
         c.hit(e, 8.0);
         c.push(e, new Vec3(0.0, 0.8, 0.0));
      }

      c.impact(p.add(0.0, 0.5, 0.0));
   }

   private static void solarRay(Cast c) {
      Live w = c.live(18, c.hand(), x -> {
         c.follow();
         x.moveTo(c.eye.add(c.look.scale(1.8)), c.look);
      });
      w.show(c.fx(FxMsg.CIRCLE, c.eye.add(c.look.scale(1.8))).to(c.look).size(1.5).p(8).life(56));
      w.show(c.fx(FxMsg.ORB, w.pos).p(5).size(1.3).life(20));
      c.sound(c.eye, SoundEvents.BEACON_ACTIVATE, 1.4, 1.8);
      w.onEnd(() -> {
         Vec3 from = c.eye.add(c.look.scale(1.8));
         Vec3 to = c.wall(56.0);
         for (LivingEntity e : c.along(from, to, 1.3)) {
            c.hit(e, 18.0);
            c.push(e, c.look.scale(0.8));
         }

         c.fx(FxMsg.CIRCLE, from).to(c.look).size(1.8).p(8).life(22).send(c.level);
         c.fx(FxMsg.BEAM, from).to(to).size(1.5).life(26).send(c.level);
         for (int i = 1; i < 4; i++) {
            c.fx(FxMsg.SHOCK, from.add(c.look.scale(i * 4.0))).to(c.look).p(1).size(3.4 - i * 0.6).life(14 + i * 2).send(c.level);
         }

         c.burst(to, 2.0);
         c.shock(to, 5.0);
         c.shake(from, 0.9);
         c.sound(from, SoundEvents.WARDEN_SONIC_BOOM, 0.8, 1.5);
         c.sound(to, SoundEvents.GENERIC_EXPLODE, 1.0, 1.0);
         c.impact(to);
      });
   }

   private static void wisps(Cast c) {
      for (int i = 0; i < 6; i++) {
         double phase = Math.PI * 2.0 * i / 6.0;
         Vec3 start = c.eye;
         LivingEntity[] prey = {null};
         Vec3[] v = {Vec3.ZERO};
         int wait = 14 + i * 5;
         Live l = c.live(260, start, x -> {
            if (prey[0] != null && !prey[0].isAlive()) {
               prey[0] = null;
            }

            if (prey[0] == null && x.age > wait) {
               List<LivingEntity> near = c.nearest(c.caster.position(), 16.0);
               near.removeIf(e -> !(e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Player || e == c.caster.getLastHurtMob()));
               if (!near.isEmpty()) {
                  prey[0] = near.get(x.cast.rnd.nextInt(Math.min(3, near.size())));
               }
            }

            Vec3 want;
            if (prey[0] == null) {
               double a = phase + x.age * 0.11;
               want = c.caster.position().add(Math.cos(a) * 1.7, 1.2 + Math.sin(x.age * 0.1 + phase) * 0.4, Math.sin(a) * 1.7);
               v[0] = want.subtract(x.pos).scale(0.4);
            } else {
               want = Cast.center(prey[0]);
               v[0] = v[0].scale(0.84).add(want.subtract(x.pos).normalize().scale(0.16));
            }

            x.moveTo(x.pos.add(v[0]), v[0]);
            if (prey[0] != null && x.pos.distanceTo(want) < 0.9 + prey[0].getBbWidth() * 0.5) {
               c.hit(prey[0], 4.5);
               c.caster.heal(1.0F);
               c.burst(x.pos, 0.8);
               c.sound(x.pos, SoundEvents.SOUL_ESCAPE, 2.0, 1.6);
               c.impact(x.pos);
               x.kill();
            }
         });
         l.show(new Fx(FxMsg.ORB, start).p(0).size(0.5).color(i % 2 == 0 ? 0x2FD0FF : Rune.SOMBRA.c1, i % 2 == 0 ? 0xC8FFF4 : Rune.SOMBRA.c2).life(264));
      }

      c.sound(c.eye, SoundEvents.SOUL_ESCAPE, 3.0, 0.9);
   }

   private static void meteors(Cast c) {
      Vec3 at = c.ground(48.0);
      Vec3 sky = at.add(-c.look.x * 7.0, 22.0, -c.look.z * 7.0);
      Live l = c.live(72, sky, x -> {
         if (x.age % 9 == 8 && x.age < 66) {
            List<LivingEntity> near = c.living(at, 9.0);
            Vec3 to = near.isEmpty() || c.rnd.nextInt(3) == 0 ? c.floor(c.around(at, 5.5)) : near.get(c.rnd.nextInt(near.size())).position();
            Vec3 from = sky.add(c.rand(3.5), 0.0, c.rand(3.5));
            Live m = Basics.shoot(c, from, to.subtract(from), 1.55, 0.8, 40, 1, 0.0, p -> {
               Basics.explode(c, p, 3.8, 10.0, Rune.FOGO);
               for (int i = 0; i < 4; i++) {
                  c.fx(FxMsg.ROCK, p).to(p.add(c.rand(3.0), 1.0 + c.rnd.nextDouble() * 2.0, c.rand(3.0))).size(0.4).block(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState()).life(-14).send(c.level);
               }

               c.impact(p);
            }, null);
            m.show(c.fx(FxMsg.ORB, from).p(0).size(1.6).life(46));
            m.show(c.fx(FxMsg.CIRCLE, to.add(0.0, 0.08, 0.0)).size(1.6).p(3).life(20));
            c.sound(from, SoundEvents.FIRECHARGE_USE, 2.0, 0.5);
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, sky).to(at.subtract(sky).normalize()).size(6.0).p(6).life(76));
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(5.5).p(3).color(c.c1, c.c2).life(70));
   }

   private static void tesla(Cast c) {
      Vec3 at = c.ground(24.0);
      Vec3 tip = at.add(0.0, 2.7, 0.0);
      Live l = c.live(300, tip, x -> {
         if (x.age > 10 && x.age % 13 == 0) {
            int n = 0;
            Vec3 from = tip;
            for (LivingEntity e : c.nearest(at, 11.0)) {
               if (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof Player || e == c.caster.getLastHurtMob()) {
                  Touch.bolt(c, from, Cast.center(e), 0.2);
                  c.hit(e, 3.6);
                  from = Cast.center(e);
                  if (n == 0) {
                     c.impact(from);
                  }

                  if (++n >= 3) {
                     break;
                  }
               }
            }

            if (n > 0) {
               c.sound(tip, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4, 1.9);
            }
         }
      });
      l.show(new Fx(FxMsg.CRYSTAL, at).size(3.0).p(12).color(Rune.GELO.c1, Rune.GELO.c2).life(300));
      l.show(new Fx(FxMsg.CRYSTAL, at).to(new Vec3(0.5, 1.0, 0.2)).size(1.5).p(40).color(Rune.GELO.c1, Rune.GELO.c2).life(300));
      l.show(new Fx(FxMsg.CRYSTAL, at).to(new Vec3(-0.4, 1.0, 0.4)).size(1.3).p(70).color(Rune.GELO.c1, Rune.GELO.c2).life(300));
      l.show(c.fx(FxMsg.ORB, tip.add(0.0, 0.7, 0.0)).p(2).size(0.8).color(Rune.RAIO.c1, c.c2).life(300));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.06, 0.0)).size(2.4).p(6).life(300));
      c.sound(at, SoundEvents.GLASS_PLACE, 1.6, 0.6);
   }

   private static void blizzard(Cast c) {
      Vec3 at = c.ground(36.0);
      Live l = c.live(150, at.add(0.0, 1.0, 0.0), x -> {
         for (LivingEntity e : c.living(at, 8.0)) {
            c.push(e, new Vec3(Math.cos(x.age * 0.05), 0.0, Math.sin(x.age * 0.05)).scale(0.025));
            if (x.age % 10 == 0) {
               if (x.age % 30 == 0) {
                  c.hit(e, 2.4);
               } else {
                  c.poke(e, 1.5);
               }

               Touch.slow(e, 25, 2);
               e.setTicksFrozen(e.getTicksFrozen() + 45);
               if (e.getTicksFrozen() > 200) {
                  Touch.freeze(c, e, 60);
                  e.setTicksFrozen(40);
               }
            }
         }

         if (x.age % 40 == 39) {
            c.impact(c.living(at, 8.0).stream().findAny().map(Cast::center).orElse(c.around(at, 5.0)));
         }

         if (x.age % 20 == 0) {
            c.sound(at, SoundEvents.ELYTRA_FLYING, 0.5, 0.9);
            c.sound(at, SoundEvents.POWDER_SNOW_FALL, 2.0, 0.7);
         }
      });
      l.show(c.fx(FxMsg.ZONE, at.add(0.0, 2.6, 0.0)).p(8).size(8.0).life(150));
      l.show(new Fx(FxMsg.CLOUD, at.add(0.0, 8.5, 0.0)).p(2).size(7.0).color(0x8FA6C0, 0xF2F8FF).life(150));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(8.0).p(6).life(150));
   }

   private static void fangs(Cast c) {
      Vec3 dir = c.look.multiply(1.0, 0.0, 1.0).normalize();
      Vec3 start = c.floor(c.eye.add(dir.scale(1.5)));
      Vec3 side = Basics.across(dir, 0.0);
      Set<LivingEntity> done = new HashSet<>();
      c.live(16, start, x -> {
         double d = x.age * 1.15;
         Vec3 p = c.floor(start.add(dir.scale(d)).add(0.0, 1.2, 0.0));
         x.pos = p;
         double h = 1.7 + x.age * 0.11;
         for (int i = -1; i <= 1; i++) {
            Vec3 q = c.floor(p.add(side.scale(i * (0.7 + x.age * 0.05) + c.rand(0.2))).add(0.0, 1.0, 0.0));
            new Fx(FxMsg.CRYSTAL, q).to(dir.scale(0.45).add(side.scale(i * 0.35)).add(0.0, 1.0, 0.0)).size(h * (i == 0 ? 1.2 : 0.8) + c.rand(0.3)).p(c.rnd.nextInt(90)).color(c.c1, Rune.GELO.c2).life(34).send(c.level);
         }

         if (x.age % 2 == 0) {
            new Fx(FxMsg.CLOUD, p).size(0.8).color(0xA8C4D8, 0xFFFFFF).life(16).send(c.level);
            c.sound(p, SoundEvents.GLASS_BREAK, 0.8, 0.6 + x.age * 0.04);
         }

         for (LivingEntity e : c.living(p.add(0.0, 1.0, 0.0), 2.2)) {
            if (done.add(e)) {
               c.hit(e, 11.0);
               c.push(e, new Vec3(0.0, 0.75, 0.0));
               c.impact(p);
               c.later(8, () -> Touch.freeze(c, e, 50));
            }
         }
      });
   }

   private static void mirror(Cast c) {
      UUID id = c.caster.getUUID();
      Mirrors.ON.put(id, c);
      Live l = c.live(200, Cast.center(c.caster), x -> {
         x.pos = Cast.center(c.caster);
         for (Projectile e : c.level.getEntitiesOfClass(Projectile.class, new AABB(x.pos, x.pos).inflate(4.0), e -> e.getOwner() != c.caster && !e.onGround())) {
            if (e.position().distanceTo(x.pos) < 3.4) {
               Entity foe = e.getOwner();
               Vec3 v = foe != null ? Cast.center(foe).subtract(e.position()).normalize().scale(Math.max(1.2, e.getDeltaMovement().length() * 1.4)) : e.getDeltaMovement().scale(-1.3);
               e.setOwner(c.caster);
               e.setDeltaMovement(v);
               e.hurtMarked = true;
               c.fx(FxMsg.SHOCK, e.position()).to(v.normalize()).p(1).size(1.2).life(10).send(c.level);
               c.sound(e.position(), SoundEvents.AMETHYST_BLOCK_HIT, 1.8, 1.6);
            }
         }
      });
      l.show(c.fx(FxMsg.DOME, c.caster).size(1.9).p(1).life(200));
      Runnable off = () -> Mirrors.ON.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(off);
      c.sound(c.eye, SoundEvents.BEACON_ACTIVATE, 1.0, 1.9);
   }

   private static void stopTime(Cast c) {
      Vec3 at = c.caster.position();
      Set<Entity> held = new HashSet<>();
      Live l = c.live(120, at, x -> {
         if (x.age < 100) {
            for (Entity e : c.level.getEntities(c.caster, new AABB(at, at).inflate(10.0), e -> !(e instanceof ArmorStand) && !c.ally(e) && !(e instanceof PortalEntity) && !(e instanceof ItemEntity))) {
               if (e.position().distanceTo(at) < 10.0 && held.add(e)) {
                  TimeStop.freeze(e, 120 - x.age, true);
                  if (e instanceof LivingEntity) {
                     c.fx(FxMsg.CIRCLE, Cast.center(e)).to(e.getLookAngle()).size(e.getBbHeight() * 0.8).p(9).life(120 - x.age).send(c.level);
                  }
               }
            }
         }

         if (x.age % 20 == 0) {
            c.sound(at, SoundEvents.NOTE_BLOCK_HAT.value(), 1.5, x.age % 40 == 0 ? 0.6 : 0.9);
         }
      });
      l.show(c.fx(FxMsg.DOME, at).size(10.0).p(2).life(120));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(9.0).p(9).life(120));
      c.fx(FxMsg.SHOCK, at.add(0.0, 1.0, 0.0)).size(14.0).life(22).send(c.level);
      c.sound(at, SoundEvents.BELL_BLOCK, 2.0, 0.5);
      c.onDismiss(l, () -> held.forEach(TimeStop::release));
      l.onEnd(() -> {
         held.forEach(TimeStop::release);
         for (Entity e : held) {
            if (e instanceof LivingEntity v && v.isAlive()) {
               c.hit(v, 7.0);
               c.impact(Cast.center(e));
            }
         }

         c.shock(at.add(0.0, 1.0, 0.0), 11.0);
         c.sound(at, SoundEvents.GLASS_BREAK, 2.0, 0.6);
      });
   }

   private static void arsenal(Cast c) {
      for (int i = 0; i < 8; i++) {
         int n = i;
         int wait = 16 + (i % 2 == 0 ? i / 2 : 7 - i / 2) * 6;
         double a = Math.PI * (0.08 + 0.84 * i / 7.0);
         Live w = c.live(wait, c.eye, x -> {
            c.follow();
            Vec3 side = Basics.across(c.look.multiply(1.0, 0.0, 1.0).normalize(), 0.0);
            Vec3 p = c.eye.subtract(c.look.multiply(1.0, 0.0, 1.0).normalize().scale(0.7)).add(side.scale(Math.cos(a) * 2.6)).add(0.0, 0.3 + Math.sin(a) * 1.6 + Math.sin((x.age + n * 5) * 0.2) * 0.06, 0.0);
            x.moveTo(p, c.aim(48.0).subtract(p).normalize());
         });
         w.show(c.fx(FxMsg.SWORD, c.eye).to(c.look).size(1.7).life(wait + 4));
         w.onEnd(() -> {
            Vec3 dir = Basics.toward(c, w.pos, 48.0);
            Live l = Basics.shoot(c, w.pos, dir, 2.6, 0.35, 30, 1, 0.0, at -> {
               new Fx(FxMsg.BURST, at).size(0.8).p(1).color(c.c1, c.c2).life(18).send(c.level);
               c.sound(at, SoundEvents.GLASS_BREAK, 0.8, 1.4);
               c.impact(at);
            }, (x, e) -> c.hit(e, 4.2));
            l.show(c.fx(FxMsg.SWORD, w.pos).to(dir).size(1.7).life(34));
            c.fx(FxMsg.SHOCK, w.pos).to(dir).p(1).size(1.0).life(9).send(c.level);
            c.sound(w.pos, SoundEvents.TRIDENT_THROW, 1.0, 1.3);
         });
      }

      c.fx(FxMsg.CIRCLE, c.eye.subtract(c.look)).to(c.look).size(2.6).p(8).life(66).send(c.level);
      c.sound(c.eye, SoundEvents.GLASS_PLACE, 1.4, 0.8);
   }

   private static void storm(Cast c) {
      Live l = c.live(200, c.caster.position(), x -> {
         x.moveTo(c.caster.position());
         Vec3 mid = Cast.center(c.caster);
         for (LivingEntity e : c.living(mid, 5.0)) {
            Vec3 d = Cast.center(e).subtract(mid);
            double n = Math.max(0.5, d.length());
            if (n < 3.6) {
               c.push(e, d.multiply(1.0, 0.0, 1.0).scale(0.22 / n).add(new Vec3(-d.z, 0.35, d.x).scale(0.09 / n)));
            }
         }

         if (x.age % 11 == 5) {
            List<LivingEntity> near = c.living(mid, 8.0);
            if (!near.isEmpty()) {
               LivingEntity e = near.get(c.rnd.nextInt(near.size()));
               Vec3 from = mid.add(c.rand(1.6), 1.6, c.rand(1.6));
               Touch.bolt(c, from, Cast.center(e), 0.22);
               c.hit(e, 4.2);
               c.impact(Cast.center(e));
               c.sound(mid, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.5, 1.6);
            }
         }

         if (x.age % 24 == 0) {
            c.sound(mid, SoundEvents.ELYTRA_FLYING, 0.3, 1.4);
         }
      });
      l.show(new Fx(FxMsg.WHIRL, c.caster).size(2.6).p(3.6).color(0x59688C, c.c2).life(200));
      l.show(c.fx(FxMsg.AURA, c.caster).p(2).size(2.2).life(200));
      c.sound(c.eye, SoundEvents.TRIDENT_THUNDER, 1.0, 1.2);
   }

   private static void railgun(Cast c) {
      Vec3 ground = c.floor(c.eye.add(c.look.multiply(1.0, 0.0, 1.0).normalize().scale(1.8)));
      BlockState s = c.soil(ground);
      Live w = c.live(15, ground, x -> {
         c.follow();
         Vec3 to = c.eye.add(c.look.scale(1.9)).add(0.0, -0.2, 0.0);
         x.moveTo(x.pos.add(to.subtract(x.pos).scale(0.35)), c.look);
         if (x.age % 3 == 0) {
            Touch.bolt(c, x.pos.add(c.rand(0.9), c.rand(0.9), c.rand(0.9)), x.pos, 0.07);
         }
      });
      w.show(c.fx(FxMsg.ROCK, ground).size(0.8).block(s).life(20));
      w.show(c.fx(FxMsg.CIRCLE, c.eye.add(c.look.scale(2.4))).to(c.look).size(0.01).life(1));
      c.sound(c.eye, SoundEvents.TRIDENT_RETURN, 1.4, 0.6);
      w.onEnd(() -> {
         Vec3 from = w.pos;
         Vec3 to = c.wall(70.0);
         for (LivingEntity e : c.along(from, to, 0.7)) {
            c.hit(e, 17.0);
            c.push(e, c.look.scale(1.2).add(0.0, 0.2, 0.0));
            c.impact(Cast.center(e));
         }

         c.fx(FxMsg.BEAM, from).to(to).size(0.5).life(18).send(c.level);
         Touch.bolt(c, from, to, 0.3);
         for (int i = 0; i < 4; i++) {
            c.fx(FxMsg.SHOCK, from.add(c.look.scale(1.0 + i * 3.0))).to(c.look).p(1).size(2.2 - i * 0.35).life(12 + i * 2).send(c.level);
         }

         for (int i = 0; i < 7; i++) {
            c.fx(FxMsg.ROCK, to).to(to.add(c.rand(2.5), c.rnd.nextDouble() * 2.0, c.rand(2.5))).size(0.3).block(s).life(-12).send(c.level);
         }

         c.shock(to, 4.0);
         c.burst(to, 1.4);
         c.shake(from, 0.9);
         c.sound(from, SoundEvents.WARDEN_SONIC_BOOM, 0.7, 1.9);
         c.sound(to, SoundEvents.DEEPSLATE_BREAK, 2.0, 0.5);
         c.push(c.caster, c.look.scale(-0.35));
         c.impact(to);
      });
   }

   private static void step(Cast c) {
      Vec3 from = c.caster.position();
      Vec3 to = c.block(c.eye, c.eye.add(c.look.scale(26.0))).getLocation().subtract(c.look.scale(0.8));
      Vec3 feet = to.subtract(0.0, c.caster.getEyeHeight() * 0.6, 0.0);
      for (int i = 0; i < 12 && !free(c, feet); i++) {
         feet = i < 4 ? feet.add(0.0, 0.5, 0.0) : feet.subtract(c.look.scale(0.8));
      }

      if (!free(c, feet)) {
         c.failed = "Não cabe você ali";
         return;
      }

      Vec3 a = Cast.center(c.caster), b = feet.add(0.0, 1.0, 0.0);
      for (LivingEntity e : c.along(a, b, 1.2)) {
         c.hit(e, 7.0);
         c.impact(Cast.center(e));
      }

      c.fx(FxMsg.BOLT, a).to(b).size(0.5).life(12).send(c.level);
      c.burst(a, 1.0);
      c.burst(b, 1.0);
      c.fx(FxMsg.SHOCK, b).size(2.6).life(12).send(c.level);
      c.caster.teleportTo(feet.x, feet.y, feet.z);
      c.caster.resetFallDistance();
      c.caster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false));
      c.sound(from, SoundEvents.TRIDENT_THUNDER, 0.8, 1.8);
      c.sound(feet, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8, 1.5);
   }

   private static boolean free(Cast c, Vec3 feet) {
      return c.level.noCollision(c.caster, c.caster.getDimensions(c.caster.getPose()).makeBoundingBox(feet));
   }

   private static void soulThread(Cast c) {
      LivingEntity first = c.mark(30.0);
      if (first == null) {
         c.failed = "Mire numa criatura";
         return;
      }

      List<LivingEntity> all = new ArrayList<>(List.of(first));
      for (LivingEntity e : c.nearest(Cast.center(first), 14.0)) {
         if (e != first && all.size() < 6) {
            all.add(e);
         }
      }

      Links.Knot k = new Links.Knot(c, all);
      all.forEach(e -> Links.ON.put(e, k));
      Live l = c.live(300, Cast.center(first), x -> {
         LivingEntity live = all.stream().filter(LivingEntity::isAlive).findFirst().orElse(null);
         if (live == null) {
            x.kill();
         } else {
            x.pos = Cast.center(live);
         }

         // Ninguem foge: os fios seguram quem se afasta demais.
         for (LivingEntity e : all) {
            if (e.isAlive() && live != null && e.distanceTo(live) > 9.0F) {
               c.pull(e, Cast.center(live), 0.3);
            }
         }
      });
      for (int i = 0; i < all.size(); i++) {
         l.show(c.fx(FxMsg.AURA, all.get(i)).p(3).size(0.7).life(300));
         if (i > 0) {
            l.show(c.fx(FxMsg.THREAD, all.get(i - 1)).to(all.get(i)).size(0.13).life(300));
         }
      }

      if (all.size() > 2) {
         l.show(c.fx(FxMsg.THREAD, all.get(all.size() - 1)).to(first).size(0.13).life(300));
      }

      c.hit(first, 4.0);
      Runnable off = () -> all.forEach(e -> Links.ON.remove(e, k));
      c.onDismiss(l, off);
      l.onEnd(off);
      c.sound(first.position(), SoundEvents.SOUL_ESCAPE, 3.0, 0.8);
   }

   private static void rewind(Cast c) {
      Rewind.Shot s = Rewind.first(c.caster);
      if (s == null) {
         c.failed = "Ainda não há passado para voltar";
         return;
      }

      List<Rewind.Shot> path = Rewind.path(c.caster);
      for (int i = 1; i < path.size(); i += 2) {
         c.fx(FxMsg.THREAD, path.get(i - 1).pos().add(0.0, 1.0, 0.0)).to(path.get(i).pos().add(0.0, 1.0, 0.0)).size(0.12).life(24).send(c.level);
         if (i % 4 == 1) {
            c.fx(FxMsg.GHOST, path.get(i).pos()).to(new Vec3(path.get(i).yaw(), 0.0, 0.0)).size(1.8).life(12 + i).send(c.level);
         }
      }

      for (LivingEntity e : c.living(c.eye, 14.0)) {
         Rewind.Shot o = Rewind.first(e);
         if (o != null && o.pos().distanceTo(e.position()) < 40.0 && !(e instanceof Player)) {
            c.fx(FxMsg.THREAD, Cast.center(e)).to(o.pos().add(0.0, 1.0, 0.0)).size(0.08).life(16).send(c.level);
            e.teleportTo(o.pos().x, o.pos().y, o.pos().z);
         }
      }

      Vec3 at = s.pos();
      c.burst(Cast.center(c.caster), 1.4);
      c.caster.teleportTo(at.x, at.y, at.z);
      c.caster.setHealth(Math.max(c.caster.getHealth(), s.health()));
      c.caster.clearFire();
      c.caster.resetFallDistance();
      Rewind.forget(c.caster);
      c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(2.6).p(9).life(40).send(c.level);
      c.fx(FxMsg.SHOCK, at.add(0.0, 1.0, 0.0)).size(5.0).life(16).send(c.level);
      c.sound(at, SoundEvents.BELL_RESONATE, 1.6, 1.8);
      c.sound(at, SoundEvents.ENDERMAN_TELEPORT, 0.8, 0.6);
   }

   private static void belt(Cast c) {
      BlockState s = c.soil(c.floor(c.eye));
      int n = 9;
      for (int i = 0; i < n; i++) {
         double phase = Math.PI * 2.0 * i / n;
         int left = 110 + i * 4;
         Live l = c.live(left, c.floor(c.eye), x -> {
            double a = phase + x.age * 0.19;
            double r = Math.min(2.5, 0.6 + x.age * 0.16);
            x.moveTo(c.caster.position().add(Math.cos(a) * r, 0.7 + Math.sin(x.age * 0.13 + phase * 3.0) * 0.5, Math.sin(a) * r));
            for (LivingEntity e : c.living(x.pos, 0.9)) {
               if (x.age % 5 == 0) {
                  c.hit(e, 3.2);
                  c.push(e, e.position().subtract(c.caster.position()).normalize().scale(0.45).add(0.0, 0.15, 0.0));
               }
            }

            for (Projectile p : c.level.getEntitiesOfClass(Projectile.class, new AABB(x.pos, x.pos).inflate(0.8), p -> p.getOwner() != c.caster)) {
               p.discard();
               c.sound(x.pos, SoundEvents.DEEPSLATE_HIT, 1.0, 1.2);
            }
         });
         l.show(c.fx(FxMsg.ROCK, l.pos).size(0.75).block(s).life(left + 4));
         l.onEnd(() -> {
            c.follow();
            Vec3 dir = Basics.toward(c, l.pos, 40.0);
            Live g = Basics.shoot(c, l.pos, dir, 1.7, 0.45, 34, 1, 0.01, at -> {
               new Fx(FxMsg.CLOUD, at).size(0.9).color(0x8A8073, 0xCFC6B8).life(16).send(c.level);
               c.fx(FxMsg.BURST, at).size(0.8).p(6).life(18).send(c.level);
               c.sound(at, SoundEvents.DEEPSLATE_BREAK, 1.2, 0.7);
               c.impact(at);
            }, (x, e) -> {
               c.hit(e, 4.5);
               c.push(e, dir.scale(0.5));
            });
            g.show(c.fx(FxMsg.ROCK, l.pos).size(0.75).block(s).life(40));
         });
      }

      c.sound(c.eye, SoundEvents.DEEPSLATE_BREAK, 1.6, 0.5);
      c.fx(FxMsg.CIRCLE, c.caster).size(2.6).p(4).life(110).send(c.level);
   }

   private static void wings(Cast c) {
      if (!(c.caster instanceof ServerPlayer p)) {
         c.push(c.caster, new Vec3(0.0, 0.9, 0.0));
         return;
      }

      boolean own = p.getAbilities().mayfly && !p.getPersistentData().getBoolean("glyphmagic_asas");
      if (!own) {
         p.getPersistentData().putBoolean("glyphmagic_asas", true);
         p.getAbilities().mayfly = true;
         p.getAbilities().flying = true;
         p.onUpdateAbilities();
      }

      p.setDeltaMovement(p.getDeltaMovement().add(0.0, 0.7, 0.0));
      p.hurtMarked = true;
      Live l = c.live(600, p.position(), x -> {
         x.pos = p.position();
         p.resetFallDistance();
         if (!own && !p.getAbilities().mayfly) {
            p.getAbilities().mayfly = true;
            p.onUpdateAbilities();
         }

         if (x.age == 540) {
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("§eSuas asas somem em 3 segundos"), true);
         }

         if (c.inf != null && x.age % 50 == 49) {
            c.impact(c.floor(p.position()));
         }
      });
      l.show(c.fx(FxMsg.WINGS, p).size(1.0).life(600));
      Runnable off = () -> {
         if (!own) {
            dropWings(p);
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, false, false));
         }
      };
      c.onDismiss(l, off);
      l.onEnd(off);
      c.sound(p.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2, 1.3);
      c.sound(p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 2.0, 1.4);
   }

   static void dropWings(ServerPlayer p) {
      p.getPersistentData().remove("glyphmagic_asas");
      if (!p.isCreative() && !p.isSpectator()) {
         p.getAbilities().mayfly = false;
         p.getAbilities().flying = false;
      }

      p.onUpdateAbilities();
   }

   private static void echo(Cast c) {
      Vec3 at = c.floor(c.caster.position().add(Basics.across(c.look.multiply(1.0, 0.0, 1.0).normalize(), 0.0).scale(1.8)).add(0.0, 1.0, 0.0));
      List<Live> mine = Echoes.ON.computeIfAbsent(c.caster.getUUID(), k -> new ArrayList<>());
      if (mine.size() >= 2) {
         mine.get(0).kill();
      }

      Live l = c.live(500, at, x -> {
         if (x.age % 30 == 0) {
            c.sound(at, SoundEvents.SOUL_ESCAPE, 1.0, 0.6);
         }
      });
      l.show(c.fx(FxMsg.GHOST, at).to(new Vec3(c.caster.getYRot(), 0.0, 0.0)).size(c.caster.getBbHeight()).p(1).life(500));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.06, 0.0)).size(1.3).p(5).life(500));
      l.show(c.fx(FxMsg.ZONE, at.add(0.0, 0.8, 0.0)).p(3).size(0.6).life(500));
      mine.add(l);
      Runnable off = () -> mine.remove(l);
      c.onDismiss(l, off);
      l.onEnd(() -> {
         off.run();
         c.burst(at.add(0.0, 1.0, 0.0), 1.4);
      });
      c.sound(at, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4, 0.7);
   }

   private static void portal(Cast c) {
      if (c.caster instanceof ServerPlayer p) {
         PortalEntity.ask(p, c);
      }
   }

   private static void guardian(Cast c) {
      Vec3 at = c.floor(c.eye.add(c.look.multiply(1.0, 0.0, 1.0).normalize().scale(3.0)));
      c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(2.6).p(8).life(44).send(c.level);
      c.fx(FxMsg.PILLAR, at).size(1.8).p(14).color(Rune.LUZ.c1, Rune.LUZ.c2).life(30).send(c.level);
      c.sound(at, SoundEvents.BEACON_POWER_SELECT, 1.4, 1.2);
      c.later(12, () -> {
         IronGolem g = EntityType.IRON_GOLEM.create(c.level);
         if (g != null) {
            g.setPlayerCreated(true);
            Summons.add(c, g, at, 800, 120.0, 13.0, Rune.LUZ);
            c.fx(FxMsg.WINGS, g).size(1.5).color(Rune.LUZ.c1, c.inf != null ? c.inf.c1 : Rune.LUZ.c2).life(800).send(c.level);
            c.shock(at.add(0.0, 0.3, 0.0), 5.0);
         }
      });
   }

   private static void hands(Cast c) {
      Vec3 at = c.ground(36.0);
      List<LivingEntity> prey = c.nearest(at, 8.0);
      if (prey.size() > 8) {
         prey = prey.subList(0, 8);
      }

      List<LivingEntity> all = prey;
      Live l = c.live(90, at, x -> {
         for (LivingEntity e : all) {
            if (e.isAlive()) {
               e.setDeltaMovement(0.0, Math.min(0.0, e.getDeltaMovement().y), 0.0);
               e.hurtMarked = true;
               Touch.slow(e, 10, 9);
               if (x.age % 10 == 9) {
                  if (x.age % 30 == 9) {
                     c.hit(e, 2.6);
                  } else {
                     c.poke(e, 2.0);
                  }
               }
            }
         }

         if (x.age % 30 == 29) {
            all.stream().filter(LivingEntity::isAlive).findAny().ifPresent(e -> c.impact(Cast.center(e)));
         }

         if (x.age % 25 == 0) {
            c.sound(at, SoundEvents.WARDEN_HEARTBEAT, 2.0, 0.7);
         }
      });
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(8.0).p(7).color(Rune.SOMBRA.c1, c.c2).life(90));
      l.show(new Fx(FxMsg.ZONE, at).p(3).size(7.0).color(Rune.SOMBRA.c1, Rune.SOMBRA.c2).life(90));
      for (LivingEntity e : all) {
         for (int i = 0; i < 4; i++) {
            double a = Math.PI * 0.5 * i + c.rand(0.4);
            Vec3 p = c.floor(e.position().add(Math.cos(a) * (0.7 + e.getBbWidth() * 0.5), 1.0, Math.sin(a) * (0.7 + e.getBbWidth() * 0.5)));
            l.show(new Fx(FxMsg.TENDRIL, p).to(e).size(e.getBbHeight() + 0.8).color(Rune.SOMBRA.c1, c.c2).life(90));
         }
      }

      for (int i = 0; i < 12; i++) {
         l.show(new Fx(FxMsg.TENDRIL, c.floor(c.around(at, 7.0).add(0.0, 1.0, 0.0))).size(1.2 + c.rnd.nextDouble() * 1.8).color(Rune.SOMBRA.c1, c.c2).life(90));
      }

      l.onEnd(() -> {
         for (LivingEntity e : all) {
            if (e.isAlive()) {
               c.hit(e, 8.0);
               c.push(e, new Vec3(0.0, -0.8, 0.0));
               new Fx(FxMsg.BURST, e.position()).size(1.3).p(3).color(Rune.SOMBRA.c1, Rune.SOMBRA.c2).life(24).send(c.level);
            }
         }

         c.shake(at, 0.5);
         c.sound(at, SoundEvents.WARDEN_DIG, 1.6, 0.8);
      });
      c.sound(at, SoundEvents.WARDEN_EMERGE, 0.8, 1.6);
   }

   private static void domain(Cast c) {
      Vec3 at = c.caster.position();
      Live l = c.live(260, at, x -> {
         if (c.caster instanceof ServerPlayer p && p.position().distanceTo(at) < 13.0) {
            Mage.of(p).freeFor(3);
         }

         if (x.age % 10 == 0) {
            for (LivingEntity e : c.living(at, 13.0)) {
               Touch.slow(e, 14, 1);
               e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 14, 0, false, false));
               // Ninguem sai do dominio.
               if (e.position().distanceTo(at) > 11.0) {
                  c.pull(e, at.add(0.0, 1.0, 0.0), 0.5);
               }
            }
         }

         if (x.age > 24 && x.age % 16 == 0) {
            List<LivingEntity> near = c.living(at, 13.0);
            if (!near.isEmpty()) {
               LivingEntity e = near.get(c.rnd.nextInt(near.size()));
               Vec3 to = Cast.center(e);
               double a = c.rnd.nextDouble() * Math.PI * 2.0;
               Vec3 from = at.add(Math.cos(a) * 9.0, 8.0, Math.sin(a) * 9.0);
               Live s = Basics.shoot(c, from, to.subtract(from), 1.9, 0.6, 20, 1, 0.0, p -> {
                  c.burst(p, 0.9);
                  c.impact(p);
               }, (y, o) -> c.hit(o, 5.0));
               s.show(c.fx(FxMsg.SWORD, from).to(to.subtract(from).normalize()).size(2.6).life(24));
               c.fx(FxMsg.CIRCLE, from).to(to.subtract(from).normalize()).size(1.1).p(5).life(12).send(c.level);
               c.sound(from, SoundEvents.TRIDENT_THROW, 1.4, 0.8);
            }
         }
      });
      l.show(c.fx(FxMsg.DOME, at).size(13.0).life(260));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 0.08, 0.0)).size(12.5).p(8).life(260));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, 11.0, 0.0)).size(6.0).p(6).life(260));
      l.show(c.fx(FxMsg.ZONE, at.add(0.0, 3.0, 0.0)).p(4).size(11.0).life(260));
      c.shock(at.add(0.0, 0.3, 0.0), 15.0);
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 2.0, 0.5);
      c.sound(at, SoundEvents.BELL_RESONATE, 2.0, 0.6);
   }

   private static void swap(Cast c) {
      LivingEntity e = c.mark(40.0);
      if (e == null) {
         c.failed = "Mire numa criatura";
         return;
      }

      Vec3 a = c.caster.position(), b = e.position();
      double mine = c.caster.getHealth() / c.caster.getMaxHealth(), his = e.getHealth() / e.getMaxHealth();
      if (e.getMaxHealth() <= 200.0F && his > mine) {
         c.caster.setHealth((float)(his * c.caster.getMaxHealth()));
         e.setHealth((float)Math.max(1.0, mine * e.getMaxHealth()));
      }

      c.fx(FxMsg.THREAD, a.add(0.0, 1.0, 0.0)).to(b.add(0.0, 1.0, 0.0)).size(0.3).life(22).send(c.level);
      c.caster.teleportTo(b.x, b.y, b.z);
      e.teleportTo(a.x, a.y, a.z);
      c.caster.resetFallDistance();
      for (Vec3 p : List.of(a, b)) {
         c.fx(FxMsg.CIRCLE, p.add(0.0, 0.08, 0.0)).size(1.6).p(5).life(24).send(c.level);
         c.burst(p.add(0.0, 1.0, 0.0), 1.2);
         c.sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.0, 1.2);
      }

      c.hit(e, 3.0);
      c.impact(Cast.center(e));
   }

   private static void stars(Cast c) {
      Vec3 at = c.ground(48.0);
      Vec3 sky = at.add(0.0, 19.0, 0.0);
      Live l = c.live(76, sky, x -> {
         if (x.age >= 12 && x.age % 3 == 0 && x.age < 74) {
            Vec3 from = sky.add(c.rand(8.0), c.rand(1.0), c.rand(8.0));
            List<LivingEntity> near = c.living(at, 11.0);
            LivingEntity prey = near.isEmpty() ? null : near.get(c.rnd.nextInt(near.size()));
            Vec3 floor = c.floor(c.around(at, 7.0));
            Vec3[] v = {new Vec3(c.rand(0.4), -0.9, c.rand(0.4))};
            Live s = c.live(40, from, y -> {
               Vec3 to = prey != null && prey.isAlive() ? Cast.center(prey) : floor;
               Vec3 d = to.subtract(y.pos);
               v[0] = v[0].scale(0.78).add(d.normalize().scale(0.34));
               if (d.length() < 1.5) {
                  y.kill();
                  y.moveTo(to, v[0]);
                  c.fx(FxMsg.BURST, to).size(0.9).p(5).life(20).send(c.level);
                  c.fx(FxMsg.SHOCK, to).size(2.2).life(10).send(c.level);
                  c.sound(to, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.2, 1.2 + c.rnd.nextDouble() * 0.6);
                  for (LivingEntity e : c.living(to, 1.8)) {
                     c.hit(e, 3.6);
                  }

                  c.impact(to);
               } else {
                  y.moveTo(y.pos.add(v[0]), v[0]);
               }
            });
            s.show(c.fx(FxMsg.ORB, from).p(5).size(1.2).life(44));
         }
      });
      l.show(c.fx(FxMsg.CIRCLE, sky).size(9.0).p(5).life(80));
      l.show(c.fx(FxMsg.ZONE, sky).p(5).size(8.0).life(80));
      c.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 3.0, 0.7);
   }

   private static void blackHole(Cast c) {
      Vec3 aim = c.aim(40.0);
      Vec3 floor = c.floor(aim);
      Vec3 at = aim.y - floor.y < 4.0 ? floor.add(0.0, 4.2, 0.0) : aim;
      Live l = c.live(120, at, x -> {
         double r = Math.min(13.0, 5.0 + x.age * 0.2);
         for (LivingEntity e : c.living(at, r)) {
            double near = Cast.center(e).distanceTo(at);
            c.pull(e, at, 0.32 + 0.3 * (1.0 - near / r));
            if (near < 2.6 && x.age % 6 == 0) {
               c.poke(e, 2.6);
            }
         }

         for (Entity e : c.level.getEntities((Entity)null, new AABB(at, at).inflate(r), e -> e instanceof ItemEntity || e instanceof Projectile || e instanceof net.minecraft.world.entity.item.FallingBlockEntity)) {
            e.setDeltaMovement(e.getDeltaMovement().scale(0.8).add(at.subtract(e.position()).normalize().scale(0.3)));
            e.hurtMarked = true;
         }

         if (x.age % 3 == 0 && x.age < 100) {
            Vec3 from = c.floor(c.around(at, 9.0));
            c.fx(FxMsg.ROCK, from).to(at).size(0.45 + c.rnd.nextDouble() * 0.5).block(c.soil(from)).life(-22).send(c.level);
         }

         if (x.age % 40 == 20) {
            c.impact(at);
         }

         if (x.age % 18 == 0) {
            c.sound(at, SoundEvents.WARDEN_HEARTBEAT, 3.0, 0.5);
            c.sound(at, SoundEvents.PORTAL_AMBIENT, 1.4, 0.5);
         }
      });
      l.show(c.fx(FxMsg.HOLE, at).size(2.1).to(new Vec3(c.rand(0.35), 1.0, c.rand(0.35))).life(124));
      c.sound(at, SoundEvents.END_PORTAL_SPAWN, 0.6, 0.6);
      l.onEnd(() -> {
         c.shock(at, 15.0);
         c.burst(at, 3.2);
         c.fx(FxMsg.SHOCK, at).size(9.0).life(16).send(c.level);
         c.shake(at, 1.5);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 2.0, 0.5);
         c.sound(at, SoundEvents.WARDEN_SONIC_BOOM, 1.0, 0.6);
         c.blast(at, 7.5, 17.0);
         for (LivingEntity e : c.living(at, 7.5)) {
            c.push(e, Cast.center(e).subtract(at).normalize().scale(1.0).add(0.0, 0.3, 0.0));
         }

         c.impact(at);
      });
   }
}
