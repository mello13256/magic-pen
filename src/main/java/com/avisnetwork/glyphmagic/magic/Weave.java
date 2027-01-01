package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A trama: o que uma magia faz com a outra. Toda magia simples deixa um rastro no chao; outra por cima reage e vira a fusao das duas.
 * Uma magia que continua viva carrega o elemento que encostar nela. E a seta guarda qualquer magia no chao, como armadilha.
 */
public final class Weave {
   /** Magias que so fazem sentido na mao de quem conjura: nao cabem em armadilha nem nascem de uma reacao. */
   private static final Set<String> SELF = Set.of("A", "VA", "RL", "SS", "LS", "VL", "MM", "HH", "LH", "VS", "RA", "RH", "FH", "GV", "AH", "VH", "S", "H", "VM", "RVA", "FVA", "GVL", "GLS");
   private static final int REACH = 1200;

   private record Field(Rune rune, Live live) {
   }

   private static final class Trap {
      Cast cast;
      Live live;
      boolean sprung;
   }

   private static final List<Field> FIELDS = new ArrayList<>();
   private static final List<Trap> TRAPS = new ArrayList<>();
   private static final Map<UUID, Long> REACTED = new HashMap<>();

   private Weave() {
   }

   static void clear() {
      FIELDS.clear();
      TRAPS.clear();
      REACTED.clear();
   }

   public static boolean portable(Formula f) {
      return !SELF.contains(f.form);
   }

   public static int traps(LivingEntity who) {
      return (int)TRAPS.stream().filter(t -> !t.live.dead && t.cast.caster == who).count();
   }

   // ---- cada impacto passa por aqui ----

   static void strike(Cast c, Vec3 at) {
      if (!(c.caster instanceof ServerPlayer p)) {
         return;
      }

      for (Trap t : new ArrayList<>(TRAPS)) { // acertar a propria armadilha solta ela na hora
         if (!t.live.dead && t.cast != c && t.cast.caster == c.caster && t.live.age > 10 && t.live.pos.distanceToSqr(at) < 5.3) {
            spring(t, null);
         }
      }

      if (c.repeat == 0) {
         feed(c, at);
         if (!react(p, c, at) && c.f.level() == 1) {
            field(c, c.f.main(), at);
         }
      }
   }

   /** A magia viva que estiver ali engole o elemento novo e passa a usar ele em todo impacto. */
   private static void feed(Cast c, Vec3 at) {
      Rune r = c.f.main();
      Live best = null;
      double near = 16.0;
      for (Live l : Magic.LIVE) {
         if (!l.dead && l.dismissable && l.life >= 90 && l.cast != c && l.cast.caster == c.caster && l.cast.trap == 0 && l.cast.f.level() > 1 && l.cast.inf != r && !l.cast.f.runes.contains(r)) {
            double d = Math.min(l.pos.distanceToSqr(at), l.pos.add(0.0, 2.0, 0.0).distanceToSqr(at));
            if (d < near) {
               near = d;
               best = l;
            }
         }
      }

      if (best != null) {
         Cast big = best.cast;
         big.charge(r);
         new Fx(FxMsg.SHOCK, best.pos).size(5.0).color(r.c1, r.c2).life(14).send(c.level);
         new Fx(FxMsg.BURST, best.pos.add(0.0, 1.0, 0.0)).size(1.8).p(r.style).color(r.c1, r.c2).life(30).send(c.level);
         new Fx(FxMsg.CIRCLE, c.floor(best.pos).add(0.0, 0.08, 0.0)).size(3.2).p(7).color(r.c1, r.c2).life(40).send(c.level);
         c.sound(best.pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.3, 1.3);
         toast(c, big.f.name + " + " + r.title, r.c1);
      }
   }

   // ---- rastros ----

   private static void field(Cast c, Rune r, Vec3 at) {
      Vec3 floor = c.floor(at);
      if (floor.distanceToSqr(at) > 20.0) {
         return;
      }

      FIELDS.removeIf(f -> f.live.dead);
      List<Field> mine = new ArrayList<>(FIELDS);
      mine.removeIf(f -> f.live.cast.caster != c.caster);
      for (Field f : mine) {
         if (f.rune == r && f.live.pos.distanceToSqr(floor) < 4.0) {
            f.live.kill();
         }
      }

      if (mine.size() >= 6) {
         mine.get(0).live.kill();
      }

      Live l = c.live(180, floor, x -> {
         if (x.age % 10 == 0) {
            linger(c, r, x);
         }
      });
      l.dismissable = false;
      l.show(new Fx(FxMsg.FIELD, floor.add(0.0, 0.06, 0.0)).size(2.7).p(r.style).color(r.c1, r.c2).life(184));
      FIELDS.add(new Field(r, l));
   }

   /** O que o rastro faz com quem pisa. */
   private static void linger(Cast c, Rune r, Live x) {
      if (r == Rune.LUZ) {
         for (LivingEntity e : c.allies(x.pos, 2.9)) {
            e.heal(0.5F);
         }
      }

      for (LivingEntity e : c.living(x.pos.add(0.0, 0.6, 0.0), 2.5)) {
         switch (r) {
            case FOGO -> Regalia.burn(e, 2);
            case GELO -> {
               e.setTicksFrozen(Math.min(300, e.getTicksFrozen() + 22));
               Touch.slow(e, 14, 1);
            }
            case RAIO -> {
               if (x.age % 20 == 0) {
                  c.poke(e, 1.2);
                  Touch.bolt(c, x.pos, Cast.center(e), 0.1);
               }
            }
            case VENTO -> c.push(e, new Vec3(0.0, 0.22, 0.0));
            case TERRA -> Touch.slow(e, 14, 3);
            case LUZ -> e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false));
            case SOMBRA -> e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false));
            case ARCANO -> c.pull(e, x.pos.add(0.0, 1.0, 0.0), 0.16);
            case METAL -> Boons.bleed(c, e, 30);
            case SANGUE -> {
               if (c.poke(e, 0.5)) {
                  c.caster.heal(0.4F);
               }
            }
         }
      }
   }

   private static boolean react(ServerPlayer p, Cast c, Vec3 at) {
      Rune r = c.f.main();
      long now = c.level.getGameTime();
      for (Field f : new ArrayList<>(FIELDS)) {
         if (f.live.dead || f.rune == r || f.live.cast == c || f.live.cast.caster != c.caster || f.live.pos.distanceToSqr(at) > 11.5) {
            continue;
         }

         if (now - REACTED.getOrDefault(p.getUUID(), -99L) < 16L) {
            return true;
         }

         REACTED.put(p.getUUID(), now);
         Vec3 spot = f.live.pos;
         f.live.kill();
         FIELDS.remove(f);
         Formula both = Formula.of(List.of(f.rune, r));
         new Fx(FxMsg.CIRCLE, spot.add(0.0, 0.1, 0.0)).size(3.4).p(8).color(f.rune.c1, r.c1).life(22).send(c.level);
         new Fx(FxMsg.SHOCK, spot).size(5.5).color(f.rune.c1, r.c1).life(14).send(c.level);
         new Fx(FxMsg.BURST, spot.add(0.0, 0.6, 0.0)).size(1.4).p(f.rune.style).color(f.rune.c1, f.rune.c2).life(28).send(c.level);
         new Fx(FxMsg.BURST, spot.add(0.0, 0.6, 0.0)).size(1.4).p(r.style).color(r.c1, r.c2).life(28).send(c.level);
         c.sound(spot, SoundEvents.ILLUSIONER_CAST_SPELL, 1.1, 1.5);
         c.sound(spot, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.4, 0.8);
         if (portable(both)) {
            launch(c, both, spot, 0.6, 1, null);
         } else {
            Touch.impact(c, f.rune, spot);
            Touch.impact(c, r, spot);
         }

         Mage.of(p).gain(6.0);
         toast(c, "Reação: " + both.name, Rune.ALL[both.runes.get(0).ordinal()].c1);
         learn(p, both);
         return true;
      }

      return false;
   }

   /** Solta uma magia de um ponto do mundo, na direcao do inimigo mais perto. */
   private static void launch(Cast c, Formula f, Vec3 at, double k, int repeat, LivingEntity prey) {
      if (prey == null) {
         List<LivingEntity> l = c.nearest(at.add(0.0, 1.0, 0.0), 13.0);
         prey = l.isEmpty() ? null : l.get(0);
      }

      Vec3 eye = at.add(0.0, 1.5, 0.0), flat = c.look.multiply(1.0, 0.0, 1.0);
      Vec3 dir = prey != null ? Cast.center(prey).subtract(eye) : flat.lengthSqr() < 1.0E-4 ? new Vec3(0.0, -1.0, 0.1) : flat.normalize().add(0.0, -0.35, 0.0);
      if (dir.lengthSqr() < 0.02) {
         dir = new Vec3(0.0, -1.0, 0.01);
      }

      Cast n = new Cast(c.caster, f, dir, k * Regalia.power(c.caster));
      n.eye = eye;
      n.repeat = repeat;
      n.prey = prey;
      n.strokes = c.strokes;
      Magic.cast(n);
   }

   // ---- armadilhas ----

   /** Devolve o motivo se nao der. */
   public static String trap(ServerPlayer p, Cast c) {
      if (!portable(c.f)) {
         return c.f.name + " não cabe numa armadilha";
      }

      net.minecraft.world.phys.BlockHitResult h = c.block(c.eye, c.eye.add(c.look.scale(16.0)));
      Vec3 at = c.floor(h.getLocation().subtract(c.look.scale(0.2)));
      TRAPS.removeIf(t -> t.live.dead);
      List<Trap> mine = new ArrayList<>(TRAPS);
      mine.removeIf(t -> t.cast.caster != p);
      if (mine.size() >= 6) {
         mine.get(0).live.kill();
         mine.remove(0);
      }

      Trap t = new Trap();
      t.cast = c;
      c.trap = 1;
      t.live = c.live(REACH * 3, at, x -> {
         if (x.age > 16 && x.age % 2 == 0) {
            for (LivingEntity e : c.living(at.add(0.0, 1.0, 0.0), 2.1)) {
               spring(t, e);
               return;
            }
         }
      });
      t.live.show(c.fx(FxMsg.TRAP, at.add(0.0, 0.05, 0.0)).size(1.35).p(2 + c.f.level()).life(REACH * 3));
      for (Trap o : mine) { // armadilhas proximas se ligam: uma solta a outra
         if (o.live.pos.distanceTo(at) < 10.0) {
            t.live.show(new Fx(FxMsg.THREAD, at.add(0.0, 0.12, 0.0)).to(o.live.pos.add(0.0, 0.12, 0.0)).size(0.035).color(c.c1, o.cast.c1).life(REACH * 3));
         }
      }

      TRAPS.add(t);
      c.sound(at, SoundEvents.TRIPWIRE_ATTACH, 1.2, 0.8);
      c.sound(at, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.6, 1.6);
      return null;
   }

   private static void spring(Trap t, LivingEntity e) {
      if (t.sprung) {
         return;
      }

      t.sprung = true;
      Cast c = t.cast;
      Vec3 at = t.live.pos;
      t.live.kill();
      TRAPS.remove(t);
      new Fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(2.6).p(3 + c.f.level()).color(c.c1, c.c2).life(18).send(c.level);
      new Fx(FxMsg.PILLAR, at).size(0.8).p(5).color(c.c1, c.c2).life(12).send(c.level);
      c.sound(at, SoundEvents.TRIPWIRE_CLICK_ON, 1.5, 0.7);
      c.sound(at, SoundEvents.EVOKER_CAST_SPELL, 1.1, 1.5);
      launch(c, c.f, at, 1.25, 2, e);
      int n = 1;
      for (Trap o : new ArrayList<>(TRAPS)) {
         if (!o.live.dead && !o.sprung && o.cast.caster == c.caster && o.live.pos.distanceTo(at) < 10.0) {
            c.delay(5 * n++, () -> spring(o, e != null && e.isAlive() && e.position().distanceTo(o.live.pos) < 12.0 ? e : null));
         }
      }
   }

   // ---- o que o jogador aprende ----

   private static void toast(Cast c, String s, int color) {
      if (c.caster instanceof ServerPlayer p) {
         CompoundTag g = new CompoundTag();
         g.putString("t", s);
         g.putInt("c", color);
         Net.toPlayer(p, "estilo", g);
      }
   }

   /** Anota a magia no livro. Devolve falso se ja estava la. */
   public static boolean learn(ServerPlayer p, Formula f) {
      Mage m = Mage.of(p);
      Formula base = f.infusion == null ? f : Formula.of(f.form);
      boolean fresh = m.found.add(base.id);
      if (f != base) {
         m.found.add(f.id);
      }

      if (fresh) {
         m.sync(p);
      }

      if (fresh && base.level() > 1) {
         CompoundTag t = new CompoundTag();
         t.putString("t", base.name);
         t.putString("id", base.id);
         Net.toPlayer(p, "nova", t);
      }

      return fresh;
   }
}
