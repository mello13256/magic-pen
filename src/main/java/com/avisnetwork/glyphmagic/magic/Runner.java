package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.blocks.Block;
import com.avisnetwork.glyphmagic.blocks.Program;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Executa os blocos de uma magia criada pelo jogador. */
public final class Runner {
   private final Program program;
   private final Cast root;
   private int steps = 160;

   /** Onde o bloco esta acontecendo. */
   private record At(Vec3 pos, Vec3 dir, LivingEntity who) {
   }

   public Runner(Program program, Cast root) {
      this.program = program;
      this.root = root;
      root.c1 = program.color;
   }

   public void start() {
      Cast c = this.root;
      c.repeat = 0;
      Vec3 at = c.eye.add(c.look.scale(1.7));
      new Fx(FxMsg.CIRCLE, at).to(c.look).size(1.2).p(6).color(this.program.color, 0xFFFFFF).life(24).send(c.level);
      this.run(this.program.blocks, 0, new At(c.eye, c.look, null));
   }

   private Cast with(String rune, At a) {
      Formula f = rune.isEmpty() ? null : Formula.of(rune);
      Cast c = new Cast(this.root.caster, f == null ? this.root.f : f, a.dir, this.program.power * Regalia.power(this.root.caster));
      c.eye = a.pos;
      c.repeat = 1;
      return c;
   }

   private void run(List<Block> l, int i, At a) {
      for (; i < l.size(); i++) {
         if (this.steps-- <= 0 || !this.root.caster.isAlive()) {
            return;
         }

         Block b = l.get(i);
         if (b.kind == Block.Kind.ESPERAR) {
            int next = i + 1;
            this.root.later(b.n * 2, () -> this.run(l, next, this.fresh(a)));
            return;
         }

         if (b.kind == Block.Kind.REPETIR) {
            // Repeticao com um folego curto entre as voltas, para dar para ver cada uma.
            int next = i + 1;
            for (int k = 0; k < b.n; k++) {
               int gap = 1 + k * (4 + wait(b.inside));
               this.root.later(gap, () -> this.run(b.inside, 0, this.fresh(a)));
            }

            this.root.later(1 + b.n * (4 + wait(b.inside)), () -> this.run(l, next, this.fresh(a)));
            return;
         }

         this.one(b, a);
      }
   }

   private static int wait(List<Block> l) {
      int n = 0;
      for (Block b : l) {
         n += b.kind == Block.Kind.ESPERAR ? b.n * 2 : 0;
      }

      return n;
   }

   /** Se ainda estamos na mao do jogador, acompanha a mira dele. */
   private At fresh(At a) {
      if (a.who == null && a.pos.equals(this.root.eye)) {
         this.root.follow();
         return new At(this.root.eye, this.root.look, null);
      }

      return a.who != null ? new At(Cast.center(a.who), a.dir, a.who) : a;
   }

   private void one(Block b, At a) {
      LivingEntity me = this.root.caster;
      Cast c = this.with(b.kind.pick == Block.Pick.RUNA ? b.choice : "", a);
      Rune r = c.f.main();
      switch (b.kind) {
         case PROJETIL -> {
            Vec3 from = a.pos.add(a.dir.scale(a.who == null ? 0.9 : 0.4 + a.who.getBbWidth()));
            Vec3 dir = a.who == null && a.pos.equals(this.root.eye) ? c.aim(44.0).subtract(from).normalize() : a.dir;
            boolean[] done = {false};
            LivingEntity[] got = {null};
            Live l = Basics.shoot(c, from, this.spread == null ? dir : this.spread, 0.7 + b.n * 0.5, 0.35, 60, 1, 0.0, at -> {
               if (!done[0]) {
                  done[0] = true;
                  c.burst(at, 0.8);
                  this.run(b.inside, 0, new At(at, dir, got[0]));
               }
            }, (x, e) -> got[0] = e);
            l.show(c.fx(FxMsg.ORB, from).p(r.style == 7 || r.style == 6 ? 4 : r.style).size(0.7).color(r.c1, r.c2).life(66));
         }
         case FEIXE -> {
            c.look = this.spread == null ? a.dir : this.spread;
            LivingEntity e = this.spread == null ? c.mark(b.n) : null;
            Vec3 to = e != null ? Cast.center(e) : c.wall(b.n);
            if (e == null) {
               List<LivingEntity> hit = c.along(a.pos, to, 0.4);
               if (!hit.isEmpty()) {
                  e = hit.get(0);
                  to = Cast.center(e);
               }
            }

            c.fx(r == Rune.RAIO ? FxMsg.BOLT : FxMsg.BEAM, a.pos.add(a.dir.scale(0.9)).add(0.0, -0.25, 0.0)).to(to).size(0.3).life(12).send(c.level);
            c.burst(to, 0.7);
            this.run(b.inside, 0, new At(to, c.look, e));
         }
         case CEU -> {
            Vec3 to = a.pos.equals(this.root.eye) ? c.ground(44.0) : c.floor(a.pos);
            Vec3 from = to.add(this.spread == null ? 0.0 : this.spread.x * 6.0, 20.0, this.spread == null ? 0.0 : this.spread.z * 6.0);
            Vec3 land = this.spread == null ? to : c.floor(to.add(this.spread.x * 4.0, 2.0, this.spread.z * 4.0));
            LivingEntity[] got = {null};
            Live l = Basics.shoot(c, from, land.subtract(from), 0.8 + b.n * 0.5, 0.6, 60, 1, 0.0, at -> this.run(b.inside, 0, new At(at, new Vec3(0.0, -1.0, 0.0), got[0])), (x, e) -> got[0] = e);
            l.show(c.fx(FxMsg.ORB, from).p(r.style == 7 || r.style == 6 ? 4 : r.style).size(1.0).color(r.c1, r.c2).life(66));
            l.show(c.fx(FxMsg.CIRCLE, land.add(0.0, 0.08, 0.0)).size(1.3).p(4).life(40));
         }
         case MIM -> this.run(b.inside, 0, new At(Cast.center(me), this.root.look, me));
         case AREA -> {
            Vec3 at = a.who == null && a.pos.equals(this.root.eye) ? Cast.center(me) : a.pos;
            c.fx(FxMsg.SHOCK, at).size(b.n).color(this.program.color, 0xFFFFFF).life(14).send(c.level);
            int n = 0;
            for (LivingEntity e : c.nearest(at, b.n)) {
               if (++n > 10) {
                  break;
               }

               this.run(b.inside, 0, new At(Cast.center(e), Cast.center(e).subtract(at).normalize(), e));
            }
         }
         case ESPALHAR -> {
            Vec3 old = this.spread;
            for (int k = 0; k < b.n; k++) {
               double x = (k - (b.n - 1) / 2.0) * 0.2;
               this.spread = Basics.spin(a.dir, new Vec3(0.0, 1.0, 0.0), x);
               this.run(b.inside, 0, new At(a.pos, this.spread, a.who));
            }

            this.spread = old;
         }
         case SE -> {
            boolean ok = switch (b.choice) {
               case "0" -> a.who != null && a.who != me;
               case "1" -> me.getHealth() < me.getMaxHealth() * 0.4F;
               case "2" -> c.level.isNight();
               case "3" -> !me.onGround();
               case "4" -> c.rnd.nextBoolean();
               case "5" -> a.who != null && a.who.isOnFire();
               default -> a.who != null && (TimeStop.frozen(a.who) || a.who.getTicksFrozen() > 60);
            };
            if (ok) {
               this.run(b.inside, 0, a);
            }
         }
         case DANO -> {
            if (a.who != null && a.who != me) {
               c.hit(a.who, b.n * 1.3);
               c.burst(a.pos, 0.6);
            } else {
               c.blast(a.pos, 1.8, b.n * 1.3);
            }
         }
         case EXPLODIR -> {
            if (r == Rune.FOGO || r == Rune.TERRA) {
               Basics.explode(c, a.pos, b.n, 3.0 + b.n * 1.7, r);
            } else {
               c.fx(FxMsg.SHOCK, a.pos).size(b.n * 1.4).color(r.c1, r.c2).life(12 + b.n).send(c.level);
               c.burst(a.pos, 0.6 + b.n * 0.3);
               Touch.impact(c, r, a.pos);
               c.blast(a.pos, b.n, 2.0 + b.n * 1.5);
               c.sound(a.pos, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 0.8, 1.4);
            }
         }
         case CONGELAR -> this.each(c, a, e -> Touch.freeze(c, e, b.n * 20));
         case EMPURRAR -> this.each(c, a, e -> c.push(e, away(e, a, me).scale(0.35 * b.n).add(0.0, 0.15, 0.0)));
         case PUXAR -> this.each(c, a, e -> c.push(e, me.position().subtract(e.position()).normalize().scale(0.45 * b.n).add(0.0, 0.2, 0.0)));
         case LEVANTAR -> {
            if (a.who == me) {
               c.push(me, new Vec3(0.0, 0.35 + 0.22 * b.n, 0.0));
            } else {
               this.each(c, a, e -> c.push(e, new Vec3(0.0, 0.3 + 0.25 * b.n, 0.0)));
            }
         }
         case CURAR -> {
            me.heal((float)(b.n * this.program.power));
            new Fx(FxMsg.AURA, me).p(5).color(Rune.LUZ.c1, Rune.LUZ.c2).life(26).send(c.level);
            c.sound(me.position(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1.4, 1.5);
         }
         case TELEPORTAR -> {
            Vec3 to = c.floor(a.pos.equals(this.root.eye) ? c.wall(24.0) : a.pos).add(0.0, 0.05, 0.0);
            if (c.level.noCollision(me, me.getDimensions(me.getPose()).makeBoundingBox(to))) {
               c.burst(Cast.center(me), 1.0);
               me.teleportTo(to.x, to.y, to.z);
               me.resetFallDistance();
               c.burst(to.add(0.0, 1.0, 0.0), 1.0);
               c.sound(to, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, 0.8, 1.4);
            }
         }
         case ESCUDO -> {
            me.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, Math.max(0, b.n / 2 - 1), false, false));
            c.fx(FxMsg.DOME, me).size(1.7).p(1).color(this.program.color, 0xFFFFFF).life(40).send(c.level);
         }
         case MAGIA -> {
            Formula f = Formula.of(b.choice);
            if (f != null) {
               Cast m = new Cast(me, f, this.spread == null ? a.dir : this.spread, this.program.power * Regalia.power(me));
               m.repeat = 1;
               m.eye = a.who == me ? me.getEyePosition() : a.pos.equals(this.root.eye) ? a.pos : a.pos.subtract(a.dir.scale(1.2));
               m.prey = a.who == me ? null : a.who;
               Magic.cast(m);
            }
         }
         default -> {
         }
      }
   }

   private Vec3 spread;

   private void each(Cast c, At a, java.util.function.Consumer<LivingEntity> f) {
      if (a.who != null) {
         if (a.who != c.caster) {
            f.accept(a.who);
         }
      } else {
         c.living(a.pos, 2.2).forEach(f);
      }
   }

   private static Vec3 away(LivingEntity e, At a, LivingEntity me) {
      Vec3 d = e.position().subtract(a.who == e ? me.position() : a.pos);
      return d.lengthSqr() < 0.01 ? a.dir : d.normalize();
   }
}
