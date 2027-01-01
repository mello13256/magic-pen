package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** O que cada elemento faz com quem encosta nele, e as reacoes entre elementos. */
public final class Touch {
   private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();

   private record Mark(Rune rune, long until) {
   }

   private Touch() {
   }

   static void clear() {
      MARKS.clear();
   }

   static boolean hit(Cast c, LivingEntity e, double damage, boolean element) {
      if (!e.isAlive() || c.ally(e)) {
         return false;
      }

      double k = damage * c.power * Magic.damage();
      Rune main = c.f.main();
      String reaction = null;
      if (element) {
         Mark m = MARKS.get(e);
         long now = c.level.getGameTime();
         if (m != null && m.until > now && !c.f.runes.contains(m.rune)) {
            Formula r = Formula.of(List.of(m.rune, main));
            if (r != null) {
               reaction = r.name;
               k *= 1.35;
               c.fx(FxMsg.CIRCLE, Cast.center(e)).to(c.look).size(e.getBbHeight() * 0.8).p(5).color(m.rune.c1, main.c2).life(12).send(c.level);
               c.burst(Cast.center(e), 0.8, m.rune);
               MARKS.remove(e);
            }
         } else {
            MARKS.put(e, new Mark(main, now + 100L));
         }
      }

      boolean was = e.isAlive();
      if (!(e instanceof Player)) { // jogador mantem o folego normal entre um golpe e outro
         e.invulnerableTime = 0;
      }

      Vec3 v = e.getDeltaMovement();
      boolean ok = e.hurt(c.level.damageSources().indirectMagic(c.caster, c.caster), (float)k);
      if (!(e instanceof Player)) {
         e.invulnerableTime = 0;
      }

      e.setDeltaMovement(v);
      if (ok) {
         Boons.struck(c, k);
      }

      if (e instanceof com.avisnetwork.glyphmagic.story.Guardian g) {
         g.touched(c.f, element);
      } else if (e instanceof com.avisnetwork.glyphmagic.story.Titan t) {
         t.touched(c.f);
      }

      if (ok && c.caster instanceof ServerPlayer p) {
         Mage.of(p).style(p, c.f, (float)Math.min(k, 24.0), reaction, was && !e.isAlive());
         if (was && !e.isAlive()) {
            com.avisnetwork.glyphmagic.story.Story.killed(p, c.f);
         }
      }

      if (element) {
         rune(c, main, e, 1.0);
         if (c.f.second() != main) {
            rune(c, c.f.second(), e, 0.8);
         }

         if (c.inf != null) {
            c.spiced();
            rune(c, c.inf, e, 1.2);
         }
      }

      return ok;
   }

   /** O elemento extra nao depende de a magia bater: enquanto ela durar, ele estoura sozinho em quem estiver perto. */
   static void spark(Cast c) {
      Live w = c.live(620, c.eye, x -> {
         if (x.age % 8 != 0 || x.age < 16) {
            return;
         }

         boolean boon = Boons.holds(c);
         Vec3 from = boon ? Cast.center(c.caster) : null;
         for (Live l : Magic.LIVE) {
            if (l.cast == c && l != x && !l.dead) {
               from = l.pos;
               break;
            }
         }

         if (from == null && x.age > 40) {
            x.kill();
            return;
         }

         if (c.level.getGameTime() - c.lastExtra < 48L) {
            return;
         }

         List<LivingEntity> near = from == null ? List.of() : c.nearest(from, boon ? 12.0 : 8.0);
         if (near.isEmpty()) {
            near = c.nearest(from == null ? c.ground(30.0) : Cast.center(c.caster), from == null ? 7.0 : 12.0);
         }

         if (!near.isEmpty()) {
            LivingEntity e = near.get(0);
            Vec3 at = Cast.center(e);
            if (from != null && from.distanceTo(at) > 1.5) {
               new Fx(FxMsg.BEAM, from).to(at).size(0.07).color(c.inf.c1, c.inf.c2).life(8).send(c.level);
            }

            impact(c, c.inf, at);
         }
      });
      w.dismissable = false;
   }

   static void slow(LivingEntity e, int ticks, int level) {
      e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, level, false, false));
   }

   static void rune(Cast c, Rune r, LivingEntity e, double k) {
      if (!e.isAlive()) {
         return;
      }

      switch (r) {
         case FOGO -> Regalia.burn(e, (int)(2 + 2 * k));
         case GELO -> {
            e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 60, e.getTicksFrozen() + (int)(70 * k)));
            slow(e, 50, 1);
         }
         case RAIO -> {
            long now = c.level.getGameTime();
            if (c.chainTick != now) {
               c.chainTick = now;
               c.chain = 0;
            }

            if (c.chain < 2) {
               for (LivingEntity o : c.nearest(Cast.center(e), 5.0)) {
                  if (o != e) {
                     c.chain++;
                     bolt(c, Cast.center(e), Cast.center(o), 0.12);
                     o.invulnerableTime = 0;
                     o.hurt(c.level.damageSources().indirectMagic(c.caster, c.caster), (float)(2.0 * k * c.power * Magic.damage()));
                     break;
                  }
               }
            }
         }
         case VENTO -> c.push(e, new Vec3(0.0, 0.28 * k, 0.0));
         case TERRA -> slow(e, 40, 2);
         case LUZ -> {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
            c.caster.heal((float)(0.6 * k));
            if (e.getMobType() == MobType.UNDEAD) {
               Regalia.burn(e, 3);
            }
         }
         case SOMBRA -> {
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, (int)(60 * k), 1, false, false));
            c.caster.heal((float)(0.5 * k));
         }
         case ARCANO -> {
            if (!(e instanceof Player)) {
               e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, (int)(12 * k), 1, false, false));
            }
         }
         case METAL -> e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int)(70 * k), 0, false, false));
         case SANGUE -> {
            Boons.bleed(c, e, (int)(45 * k));
            c.caster.heal((float)(0.5 * k));
         }
      }
   }

   static void bolt(Cast c, Vec3 a, Vec3 b, double width) {
      new Fx(FxMsg.BOLT, a).to(b).size(width).color(Rune.RAIO.c1, c.f.second() == Rune.RAIO ? Rune.RAIO.c2 : c.c2).life(7).send(c.level);
   }

   /** Congela de verdade: vira estatua por um tempo. */
   static void freeze(Cast c, LivingEntity e, int ticks) {
      if (c.ally(e)) {
         return;
      }

      boolean fresh = !TimeStop.frozen(e);
      TimeStop.freeze(e, e.getMaxHealth() > 150.0F ? ticks / 3 : ticks, false);
      if (fresh) {
         new Fx(FxMsg.CRYSTAL, e.position()).from(e).size(e.getBbHeight() * 1.25).p(100 + e.getBbWidth()).color(Rune.GELO.c1, Rune.GELO.c2).life(ticks).send(c.level);
         c.sound(e.position(), SoundEvents.GLASS_PLACE, 1.0, 0.7);
      }
   }

   static void impact(Cast c, Rune r, Vec3 at) {
      if (r == c.inf) {
         c.spiced();
      }

      Vec3 floor = c.floor(at);
      switch (r) {
         case FOGO -> {
            Basics.explode(c, at, 3.0, 4.0, Rune.FOGO);
         }
         case GELO -> {
            crystals(c, floor, 5, 1.4, 2.2, Rune.GELO);
            for (LivingEntity e : c.living(at, 3.0)) {
               c.poke(e, 2.0);
               freeze(c, e, 45);
            }

            c.sound(at, SoundEvents.GLASS_BREAK, 1.0, 1.2);
         }
         case RAIO -> {
            List<LivingEntity> l = c.nearest(at, 4.0);
            Vec3 to = l.isEmpty() ? floor : Cast.center(l.get(0));
            Basics.skyBolt(c, to, 0.35);
            for (LivingEntity e : c.living(to, 2.5)) {
               c.poke(e, 5.0);
            }
         }
         case VENTO -> {
            c.fx(FxMsg.SHOCK, at).size(4.5).color(Rune.VENTO.c1, Rune.VENTO.c2).life(14).send(c.level);
            c.burst(at, 1.6, Rune.VENTO);
            for (LivingEntity e : c.living(at, 4.5)) {
               Vec3 d = Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0).normalize();
               c.push(e, d.scale(0.7).add(0.0, 0.75, 0.0));
            }

            c.sound(at, SoundEvents.ENDER_DRAGON_FLAP, 1.0, 1.4);
         }
         case TERRA -> {
            crystals(c, floor, 6, 1.9, 2.6, Rune.TERRA);
            for (LivingEntity e : c.living(floor, 3.2)) {
               c.poke(e, 4.0);
               c.push(e, new Vec3(0.0, 0.5, 0.0));
            }

            c.sound(at, SoundEvents.DEEPSLATE_BREAK, 1.6, 0.6);
         }
         case LUZ -> {
            new Fx(FxMsg.PILLAR, floor).size(1.6).p(9).color(Rune.LUZ.c1, Rune.LUZ.c2).life(22).send(c.level);
            for (LivingEntity e : c.allies(at, 9.0)) {
               e.heal(2.5F);
               new Fx(FxMsg.AURA, e).p(Rune.LUZ.style).color(Rune.LUZ.c1, Rune.LUZ.c2).life(16).send(c.level);
            }

            c.sound(at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6, 1.5);
         }
         case SOMBRA -> {
            for (int i = 0; i < 6; i++) {
               new Fx(FxMsg.TENDRIL, c.around(floor, 2.4)).size(1.8 + c.rnd.nextDouble()).color(Rune.SOMBRA.c1, Rune.SOMBRA.c2).life(34).send(c.level);
            }

            for (LivingEntity e : c.living(at, 3.2)) {
               slow(e, 40, 5);
               e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0, false, false));
               if (c.poke(e, 2.5)) {
                  c.caster.heal(1.0F);
               }
            }

            c.sound(at, SoundEvents.SOUL_ESCAPE, 3.0, 0.6);
         }
         case METAL -> {
            for (int i = 0; i < 9; i++) {
               Vec3 d = new Vec3(c.rand(1.0), c.rand(0.6) + 0.35, c.rand(1.0)).normalize();
               new Fx(FxMsg.CRYSTAL, at).to(d).size(0.7 + c.rnd.nextDouble() * 0.6).p(c.rnd.nextInt(90)).color(Rune.METAL.c1, Rune.METAL.c2).life(12).send(c.level);
            }

            c.burst(at, 1.2, Rune.METAL);
            for (LivingEntity e : c.living(at, 3.5)) {
               c.poke(e, 4.0);
               Boons.bleed(c, e, 45);
            }

            c.sound(at, SoundEvents.ANVIL_LAND, 0.35, 1.7);
         }
         case SANGUE -> {
            c.burst(at, 1.6, Rune.SANGUE);
            int n = 0;
            for (LivingEntity e : c.living(at, 4.0)) {
               c.poke(e, 3.0);
               Boons.bleed(c, e, 75);
               if (n++ < 4) {
                  c.caster.heal(0.8F);
                  new Fx(FxMsg.THREAD, Cast.center(e)).to(c.caster).size(0.1).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(12).send(c.level);
               }
            }

            c.sound(at, SoundEvents.HONEY_BLOCK_BREAK, 1.4, 0.6);
         }
         case ARCANO -> {
            Vec3 mid = at.add(0.0, 1.0, 0.0);
            Live l = c.live(18, mid, x -> {
               for (LivingEntity e : c.living(mid, 6.0)) {
                  c.pull(e, mid, 0.5);
               }
            });
            l.show(new Fx(FxMsg.ORB, mid).p(4).size(0.9).color(Rune.ARCANO.c1, Rune.ARCANO.c2).life(18));
            l.onEnd(() -> {
               for (LivingEntity e : c.living(mid, 3.0)) {
                  c.poke(e, 3.0);
               }

               c.burst(mid, 1.4, Rune.ARCANO);
            });
            c.sound(at, SoundEvents.ILLUSIONER_PREPARE_MIRROR, 0.7, 1.4);
         }
      }
   }

   static void crystals(Cast c, Vec3 at, int n, double r, double h, Rune look) {
      for (int i = 0; i < n; i++) {
         double a = Math.PI * 2.0 * i / n + c.rand(0.3), d = r * (0.35 + 0.65 * c.rnd.nextDouble());
         Vec3 off = new Vec3(Math.cos(a) * d, 0.0, Math.sin(a) * d);
         new Fx(FxMsg.CRYSTAL, c.floor(at.add(off))).to(off.scale(0.35 / r).add(0.0, 1.0, 0.0)).size(h * (0.6 + 0.6 * c.rnd.nextDouble())).p(c.rnd.nextInt(90)).color(look.c1, look.c2).life(30 + c.rnd.nextInt(10)).send(c.level);
      }
   }
}
