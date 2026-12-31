package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.Mythic;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Os quatro itens miticos: cada um escreve uma palavra no inimigo, e palavras diferentes juntas explodem. */
public final class Marks {
   public static final int BRASA = 0, MARE = 1, VIDRO = 2, TEMPO = 3;
   public static final String[] NAMES = {"Brasa", "Maré", "Vidro", "Tempo"};
   public static final int[] C1 = {0xFF7A1E, 0x2EC4C8, 0xF2B8FF, 0x54D88A}, C2 = {0xFFE28A, 0xC8FFF4, 0xFFF3C4, 0xEFFFF8};
   private static final Map<LivingEntity, long[]> ON = new HashMap<>();
   private static final Formula[] LOOK = {Formula.of("F"), Formula.of("V"), Formula.of("L"), Formula.of("A")};

   private Marks() {
   }

   static void clear() {
      ON.clear();
   }

   /** Quantas palavras diferentes este alvo carrega agora. */
   public static int count(LivingEntity e) {
      long[] t = ON.get(e);
      int n = 0;
      for (int i = 0; t != null && i < 4; i++) {
         n += t[i] > e.level().getGameTime() ? 1 : 0;
      }

      return n;
   }

   private static Cast cast(ServerPlayer p, int kind, double k) {
      Cast c = new Cast(p, LOOK[kind], p.getLookAngle(), k * Boons.power(p, LOOK[kind]));
      c.c1 = C1[kind];
      c.c2 = C2[kind];
      return c;
   }

   /** Escreve a palavra no alvo. Se ja havia outra, as duas reagem; com as quatro, a frase inteira explode e recomeca. */
   public static void write(ServerPlayer p, LivingEntity e, int kind) {
      if (!e.isAlive() || Cast.friend(p, e) || !(e.level() instanceof ServerLevel l)) {
         return;
      }

      long now = l.getGameTime();
      ON.keySet().removeIf(x -> x.isRemoved() || !x.isAlive());
      long[] t = ON.computeIfAbsent(e, k -> new long[4]);
      boolean fresh = t[kind] <= now, set = Mythic.all(p);
      t[kind] = now + (set ? 320 : 180);
      Vec3 at = Cast.center(e);
      Cast c = cast(p, kind, 1);
      new Fx(FxMsg.CIRCLE, e).jade(c.jade).size(0.7 + e.getBbWidth() * 0.6).p(3 + kind).color(C1[kind], C2[kind]).life(26).send(l);
      int n = count(e);
      if (!fresh || n < 2) {
         return;
      }

      double hurt = n == 2 ? 9 : n == 3 ? 18 : 44;
      double r = n == 2 ? 2.2 : n == 3 ? 3.2 : 5.5;
      for (int i = 0; i < 4; i++) {
         if (t[i] > now) {
            new Fx(FxMsg.BURST, at).jade(c.jade).size(0.7 + n * 0.35).p(i == 0 ? 0 : i == 1 ? 1 : i == 2 ? 7 : 4).color(C1[i], C2[i]).life(26).send(l);
         }
      }

      new Fx(FxMsg.SHOCK, at).jade(c.jade).size(r * 1.7).color(C1[kind], C2[kind]).life(14 + n * 3).send(l);
      Fx.sound(l, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6, 0.7 + 0.2 * n);
      Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE, 0.5 + 0.15 * n, 1.5 - 0.2 * n);
      Cast hit = cast(p, kind, 1);
      e.invulnerableTime = 0;
      hit.poke(e, hurt);
      for (LivingEntity o : hit.living(at, r)) {
         if (o != e) {
            hit.poke(o, hurt * 0.5);
         }
      }

      Mage.of(p).gain(set ? 8 * n : 4 * n);
      CompoundTag g = new CompoundTag();
      g.putString("t", n == 4 ? "Frase inteira!" : n == 3 ? "Três palavras" : "Duas palavras");
      g.putInt("c", C1[kind]);
      com.avisnetwork.glyphmagic.net.Net.toPlayer(p, "estilo", g);
      if (n == 4) {
         new Fx(FxMsg.PILLAR, e.position()).jade(c.jade).size(2.4).p(18).color(0x54D88A, 0xFFFFFF).life(26).send(l);
         new Fx(FxMsg.SHAKE, at).size(0.9).life(14).send(l);
         com.avisnetwork.glyphmagic.story.Story.award(p, "frase");
         ON.remove(e);
      }
   }

   private static boolean cool(ServerPlayer p, Mythic m, int ticks) {
      if (p.getCooldowns().isOnCooldown(m)) {
         return false;
      }

      p.getCooldowns().addCooldown(m, Mythic.all(p) ? ticks * 4 / 5 : ticks);
      return true;
   }

   /** Malho: salta e afunda o chao. */
   public static void slam(ServerPlayer p, Mythic m) {
      if (!cool(p, m, 130)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Vec3 d = p.getLookAngle().multiply(1, 0, 1).normalize();
      p.setDeltaMovement(d.scale(0.75).add(0, 0.78, 0));
      p.hurtMarked = true;
      p.fallDistance = 0;
      Fx.sound(l, p.position(), SoundEvents.BLAZE_SHOOT, 0.8, 0.6);
      Cast c = cast(p, BRASA, 1);
      boolean[] down = {false};
      c.live(60, p.position(), x -> {
         p.fallDistance = 0;
         if (x.age == 9) {
            p.setDeltaMovement(p.getDeltaMovement().add(0, -1.3, 0));
            p.hurtMarked = true;
         }

         if (x.age > 5 && (p.onGround() || p.isInWater()) && !down[0]) {
            down[0] = true;
            x.kill();
            Vec3 at = p.position().add(0, 0.2, 0);
            new Fx(FxMsg.SHOCK, at).jade(c.jade).size(8.5).color(C1[0], C2[0]).life(18).send(l);
            new Fx(FxMsg.CLOUD, at).jade(c.jade).size(2.6).p(1).color(C1[0], C2[0]).life(22).send(l);
            new Fx(FxMsg.SHAKE, at).size(0.8).life(12).send(l);
            for (int i = 0; i < 10; i++) {
               double a = i * Math.PI / 5;
               Vec3 q = c.floor(at.add(Math.cos(a) * 3.4, 1, Math.sin(a) * 3.4));
               new Fx(FxMsg.ROCK, q).to(q.add(Math.cos(a) * 1.3, 0.2, Math.sin(a) * 1.3)).block(c.soil(q)).size(0.9).life(-24).send(l);
            }

            Fx.sound(l, at, SoundEvents.ANVIL_LAND, 0.9, 0.5);
            Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE, 0.9, 0.7);
            for (LivingEntity e : c.living(at, 5.5)) {
               c.poke(e, 13);
               e.setSecondsOnFire(5);
               c.push(e, Cast.center(e).subtract(at).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.55, 0));
               write(p, e, BRASA);
            }
         }
      });
   }

   /** Fisga: agarra de longe. Bicho leve vem ate voce; parede ou bicho pesado leva voce ate la. */
   public static void hook(ServerPlayer p, Mythic m) {
      if (!cool(p, m, 50)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, MARE, 1);
      LivingEntity e = c.mark(30);
      Fx.sound(l, p.position(), SoundEvents.TRIDENT_THROW, 1.0, 0.8);
      if (e == null) {
         BlockHitResult h = c.block(c.eye, c.eye.add(c.look.scale(30)));
         if (h.getType() == HitResult.Type.MISS) {
            new Fx(FxMsg.THREAD, p).to(h.getLocation()).jade(c.jade).size(0.12).color(C1[1], C2[1]).life(8).send(l);
            return;
         }

         new Fx(FxMsg.THREAD, p).to(h.getLocation()).jade(c.jade).size(0.14).color(C1[1], C2[1]).life(16).send(l);
         reel(p, h.getLocation());
         return;
      }

      new Fx(FxMsg.THREAD, p).to(e).jade(c.jade).size(0.16).color(C1[1], C2[1]).life(16).send(l);
      new Fx(FxMsg.BURST, Cast.center(e)).jade(c.jade).size(0.6).p(1).color(C1[1], C2[1]).life(16).send(l);
      Fx.sound(l, e.position(), SoundEvents.TRIDENT_HIT, 1.0, 0.8);
      c.poke(e, 9);
      write(p, e, MARE);
      if (e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) > 0.5) {
         reel(p, Cast.center(e));
      } else {
         Vec3 d = p.position().add(p.getLookAngle().scale(1.6)).subtract(e.position());
         e.setDeltaMovement(d.scale(0.17).add(0, 0.28 + Math.max(0, d.y * 0.06), 0));
         e.hurtMarked = true;
      }
   }

   private static void reel(ServerPlayer p, Vec3 to) {
      Vec3 d = to.subtract(p.position());
      p.setDeltaMovement(d.scale(0.155).add(0, 0.30, 0));
      p.hurtMarked = true;
      p.fallDistance = 0;
      Cast c = cast(p, MARE, 1);
      c.live(50, p.position(), x -> {
         p.fallDistance = 0;
         if (x.age > 4 && p.onGround()) {
            x.kill();
         }
      });
   }

   /** Arco de vitral: a flecha atravessa, marca e se parte em cacos que procuram outros. */
   public static void shoot(ServerPlayer p, double pull) {
      ServerLevel l = p.serverLevel();
      Cast c = cast(p, VIDRO, 1);
      Vec3 from = c.hand(), dir = Basics.toward(c, from, 64);
      Fx.sound(l, from, SoundEvents.ARROW_SHOOT, 0.9, 0.7 + pull * 0.5);
      Fx.sound(l, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4, 0.8 + pull * 0.6);
      boolean full = pull > 0.95;
      double hurt = 4 + 11 * pull;
      Live[] fly = {null};
      fly[0] = Basics.shoot(c, from, dir, 1.6 + 2.0 * pull, 0.35, 50, full ? 4 : 1, 0.004, at -> {
         new Fx(FxMsg.BURST, at).jade(c.jade).size(0.9).p(1).color(C1[2], C2[2]).life(20).send(l);
         Fx.sound(l, at, SoundEvents.GLASS_BREAK, 1.0, 1.3);
         if (full) {
            int n = 0;
            for (LivingEntity o : c.nearest(at, 9)) {
               if (n++ < 4) {
                  Vec3 to = Cast.center(o);
                  Live s = Basics.shoot(c, at.add(0, 0.4, 0), to.subtract(at).add(0, 0.2, 0), 1.1, 0.4, 16, 1, 0, q -> {
                  }, (x, e) -> {
                     c.poke(e, hurt * 0.35);
                     write(p, e, VIDRO);
                  });
                  s.show(new Fx(FxMsg.CRYSTAL, at).to(to.subtract(at).normalize()).jade(c.jade).size(0.5).p(200).color(C1[2], C2[2]).life(20));
               }
            }
         }
      }, (x, e) -> {
         c.poke(e, hurt);
         write(p, e, VIDRO);
      });
      fly[0].show(new Fx(FxMsg.CRYSTAL, from).to(dir).jade(c.jade).size(1.2).p(200).color(C1[2], C2[2]).life(54));
   }

   /** Ampulheta: para o tempo em volta, escreve em todos e devolve os outros tres itens. */
   public static void turn(ServerPlayer p, Mythic m) {
      if (!cool(p, m, 460)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, TEMPO, 1);
      Vec3 at = Cast.center(p);
      new Fx(FxMsg.DOME, p).jade(c.jade).size(10).p(1).color(C1[3], C2[3]).life(60).send(l);
      new Fx(FxMsg.CIRCLE, p.position().add(0, 0.1, 0)).jade(c.jade).size(9).p(8).color(C1[3], C2[3]).life(60).send(l);
      Fx.sound(l, at, SoundEvents.BELL_RESONATE, 1.4, 0.7);
      Fx.sound(l, at, SoundEvents.SAND_BREAK, 1.6, 0.5);
      for (LivingEntity e : c.living(at, 10)) {
         TimeStop.freeze(e, 60, true);
         write(p, e, TEMPO);
      }

      for (InteractionHand h : InteractionHand.values()) {
         p.swing(h, true);
      }

      for (Mythic o : Mythic.ITEMS) {
         if (o != m) {
            p.getCooldowns().removeCooldown(o);
         }
      }

      p.heal(6);
   }

   static List<LivingEntity> marked() {
      return new ArrayList<>(ON.keySet());
   }

   static Rune rune(int kind) {
      return LOOK[kind].main();
   }
}
