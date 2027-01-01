package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.Mythic;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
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
      THROWN.clear();
      HEAT.clear();
      ROPES.clear();
      AIMED.clear();
      MOMENTS.clear();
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

   // ---- Malho: arremessa, chama de volta, e cada golpe esquenta ----

   private static final class Thrown {
      Live live;
      boolean stuck, back;
      final Map<LivingEntity, Integer> hit = new HashMap<>();
   }

   private static final Map<UUID, Thrown> THROWN = new HashMap<>();
   private static final Map<UUID, Integer> HEAT = new HashMap<>();
   private static final int HOT = 8;

   /** Cada golpe do malho esquenta; cheio, o proximo mergulho abre um vulcao. */
   public static void heat(ServerPlayer p, int n) {
      int h = Math.min(HOT, HEAT.getOrDefault(p.getUUID(), 0) + n);
      HEAT.put(p.getUUID(), h);
      StringBuilder b = new StringBuilder("§6Brasa ");
      for (int i = 0; i < HOT; i++) {
         b.append(i < h ? "§6▮" : "§8▮");
      }

      Casting.say(p, b.append(h == HOT ? " §eAgachado + botão direito: vulcão" : "").toString());
   }

   /** Esconde o item da mao enquanto ele voa; se algo der errado, volta a aparecer sozinho. */
   private static void away(ServerPlayer p, Mythic m, int ticks) {
      for (InteractionHand h : InteractionHand.values()) {
         ItemStack s = p.getItemInHand(h);
         if (s.getItem() == m) {
            s.getOrCreateTag().putLong("Longe", p.level().getGameTime() + ticks);
         }
      }

      if (ticks <= 0) {
         p.getInventory().items.stream().filter(s -> s.getItem() == m).forEach(s -> s.removeTagKey("Longe"));
         p.getInventory().offhand.stream().filter(s -> s.getItem() == m).forEach(s -> s.removeTagKey("Longe"));
      }
   }

   public static void hurl(ServerPlayer p, Mythic m) {
      Thrown old = THROWN.get(p.getUUID());
      if (old != null && !old.live.dead) {
         if (!old.back) {
            old.back = true;
            old.hit.clear();
            Fx.sound(p.serverLevel(), old.live.pos, SoundEvents.TRIDENT_RETURN, 1.6, 0.6);
         }

         return;
      }

      if (!cool(p, m, 12)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, BRASA, 1);
      Thrown t = new Thrown();
      Vec3 from = c.hand(), dir = Basics.toward(c, from, 40);
      int[] out = {0};
      t.live = c.live(200, from, x -> {
         if (t.back) {
            Vec3 d = Cast.center(p).subtract(x.pos);
            if (d.length() < 1.8 || !p.isAlive()) {
               x.kill();
               Fx.sound(l, p.position(), SoundEvents.ANVIL_PLACE, 0.6, 1.4);
               new Fx(FxMsg.SHOCK, Cast.center(p)).jade(c.jade).size(2.4).color(C1[0], C2[0]).life(10).send(l);
               return;
            }

            Vec3 next = x.pos.add(d.normalize().scale(Math.min(2.4, d.length())));
            smash(c, t, x, next, 11);
            x.moveTo(next, d.normalize());
         } else if (t.stuck) {
            if (x.age % 10 == 0) {
               for (LivingEntity e : c.living(x.pos, 3.4)) {
                  c.poke(e, 3);
                  Regalia.burn(e, 3);
               }
            }

            if (x.age - out[0] > 120) {
               t.back = true;
               t.hit.clear();
            }
         } else {
            Vec3 next = x.pos.add(dir.scale(1.9));
            smash(c, t, x, next, 15);
            BlockHitResult h = c.block(x.pos, next);
            if (h.getType() != HitResult.Type.MISS || x.age > 18) {
               Vec3 at = h.getType() != HitResult.Type.MISS ? h.getLocation().subtract(dir.scale(0.3)) : next;
               t.stuck = true;
               out[0] = x.age;
               x.moveTo(at, dir);
               crater(c, c.floor(at), 4.2, 12);
            } else {
               x.moveTo(next, dir);
            }
         }
      });
      t.live.dismissable = false;
      t.live.show(new Fx(FxMsg.ITEM, from).to(dir).p(0).size(1.5).color(C1[0], C2[0]).life(204));
      t.live.onEnd(() -> {
         THROWN.remove(p.getUUID(), t);
         away(p, m, 0);
      });
      THROWN.put(p.getUUID(), t);
      away(p, m, 204);
      Fx.sound(l, from, SoundEvents.TRIDENT_THROW, 1.4, 0.5);
      Fx.sound(l, from, SoundEvents.BLAZE_SHOOT, 0.7, 0.6);
   }

   private static void smash(Cast c, Thrown t, Live x, Vec3 next, double hurt) {
      for (LivingEntity e : c.along(x.pos, next, 1.1)) {
         if (t.hit.put(e, x.age) == null) {
            c.poke(e, hurt);
            Regalia.burn(e, 4);
            c.push(e, next.subtract(x.pos).normalize().scale(0.9).add(0, 0.35, 0));
            new Fx(FxMsg.BURST, Cast.center(e)).jade(c.jade).size(0.9).p(0).color(C1[0], C2[0]).life(18).send(c.level);
            Fx.sound(c.level, e.position(), SoundEvents.ANVIL_LAND, 0.6, 0.8);
            write((ServerPlayer)c.caster, e, BRASA);
            heat((ServerPlayer)c.caster, 1);
         }
      }
   }

   /** O chao afunda em volta: onda, pedras e fogo. */
   private static void crater(Cast c, Vec3 at, double r, double hurt) {
      ServerLevel l = c.level;
      new Fx(FxMsg.SHOCK, at).jade(c.jade).size(r * 1.8).color(C1[0], C2[0]).life(16).send(l);
      new Fx(FxMsg.CLOUD, at).jade(c.jade).size(r * 0.5).p(1).color(C1[0], C2[0]).life(22).send(l);
      new Fx(FxMsg.FIELD, at.add(0, 0.07, 0)).jade(c.jade).size(r * 0.8).p(0).color(C1[0], C2[0]).life(60).send(l);
      new Fx(FxMsg.SHAKE, at).size(0.8).life(12).send(l);
      int n = (int)(r * 2.6);
      for (int i = 0; i < n; i++) {
         double a = i * Math.PI * 2 / n;
         Vec3 q = c.floor(at.add(Math.cos(a) * r * 0.62, 1, Math.sin(a) * r * 0.62));
         new Fx(FxMsg.ROCK, q).to(q.add(Math.cos(a) * 1.3, 0.2, Math.sin(a) * 1.3)).block(c.soil(q)).size(0.9).life(-24).send(l);
      }

      Fx.sound(l, at, SoundEvents.ANVIL_LAND, 0.9, 0.5);
      Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE, 0.9, 0.7);
      for (LivingEntity e : c.living(at, r)) {
         c.poke(e, hurt);
         Regalia.burn(e, 5);
         c.push(e, Cast.center(e).subtract(at).multiply(1, 0, 1).normalize().scale(0.5).add(0, 0.55, 0));
         write((ServerPlayer)c.caster, e, BRASA);
      }
   }

   /** Agachado: salta e afunda o chao. Com a brasa cheia, abre um vulcao onde cair. */
   public static void slam(ServerPlayer p, Mythic m) {
      if (THROWN.containsKey(p.getUUID()) || !cool(p, m, 110)) {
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
            crater(c, at, 5.5, 14);
            if (HEAT.getOrDefault(p.getUUID(), 0) >= HOT) {
               HEAT.remove(p.getUUID());
               Cast v = new Cast(p, Formula.of("FTM"), new Vec3(d.x, -0.25, d.z), 0.8 * Regalia.power(p));
               Magic.cast(v);
            } else {
               heat(p, 2);
            }
         }
      });
   }

   // ---- Fisga: corda de verdade ----

   private static final Map<UUID, Live> ROPES = new HashMap<>();

   /** Segurando: na parede, voce balanca; num bicho leve, ele vira mangual; num pesado, voce voa ate ele. */
   public static void rope(ServerPlayer p, Mythic m) {
      Cast c = cast(p, MARE, 1);
      ServerLevel l = p.serverLevel();
      Vec3 wall = anchor(p);
      LivingEntity e = c.mark(28);
      if (e != null && wall != null && wall.distanceTo(c.eye) < Cast.center(e).distanceTo(c.eye) - 1) {
         e = null;
      }

      Fx.sound(l, p.position(), SoundEvents.CHAIN_PLACE, 1.4, 0.7);
      Fx.sound(l, p.position(), SoundEvents.TRIDENT_THROW, 1.0, 0.8);
      if (e == null) {
         if (wall == null) {
            return;
         }

         Works.soft(p, 60);
         Live r = c.live(1200, wall, x -> {
            p.fallDistance = 0;
            Works.soft(p, 60);
            if (!p.isUsingItem()) {
               x.kill();
            }
         });
         r.dismissable = false;
         r.show(new Fx(FxMsg.CHAIN, p).to(wall).jade(c.jade).size(0.11).color(C1[1], C2[1]).life(1204));
         ROPES.put(p.getUUID(), r);
         return;
      }

      c.poke(e, 8);
      write(p, e, MARE);
      Fx.sound(l, e.position(), SoundEvents.TRIDENT_HIT, 1.0, 0.8);
      LivingEntity held = e;
      boolean heavy = e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) > 0.5 || e.getMaxHealth() > 120;
      Map<LivingEntity, Integer> last = new HashMap<>();
      double[] spin = {Math.atan2(e.getZ() - p.getZ(), e.getX() - p.getX())};
      Live r = c.live(heavy ? 30 : 140, e.position(), x -> {
         p.fallDistance = 0;
         if (!held.isAlive() || !p.isUsingItem()) {
            x.kill();
            return;
         }

         if (heavy) {
            Vec3 d = Cast.center(held).subtract(Cast.center(p));
            if (d.length() < 2.6 + held.getBbWidth() * 0.5) {
               c.poke(held, 12);
               new Fx(FxMsg.SHOCK, Cast.center(held)).jade(c.jade).size(4).color(C1[1], C2[1]).life(12).send(l);
               p.setDeltaMovement(d.normalize().scale(-0.5).add(0, 0.5, 0));
               p.hurtMarked = true;
               x.kill();
            } else {
               p.setDeltaMovement(d.normalize().scale(1.5));
               p.hurtMarked = true;
            }

            return;
         }

         // mangual: acelera ate uma volta a cada meio segundo
         spin[0] += Math.min(0.62, 0.15 + x.age * 0.02);
         double rad = 3.6;
         Vec3 to = p.position().add(Math.cos(spin[0]) * rad, 1.1 + 0.35 * Math.sin(spin[0] * 0.5), Math.sin(spin[0]) * rad);
         Vec3 v = to.subtract(held.position());
         held.setDeltaMovement(v.scale(0.8));
         held.hurtMarked = true;
         held.fallDistance = 0;
         x.pos = held.position();
         for (LivingEntity o : c.living(Cast.center(held), 1.7)) {
            if (o != held && x.age - last.getOrDefault(o, -99) > 9) {
               last.put(o, x.age);
               c.poke(o, 8);
               c.poke(held, 2);
               c.push(o, v.normalize().scale(1.1).add(0, 0.35, 0));
               write(p, o, MARE);
               new Fx(FxMsg.BURST, Cast.center(o)).jade(c.jade).size(0.8).p(1).color(C1[1], C2[1]).life(16).send(l);
               Fx.sound(l, o.position(), SoundEvents.PLAYER_ATTACK_STRONG, 1.0, 0.7);
            }
         }

         if (x.age % 10 == 0) {
            Fx.sound(l, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.9, 0.6);
         }
      });
      r.dismissable = false;
      r.show(new Fx(FxMsg.CHAIN, p).to(e).jade(c.jade).size(0.11).color(C1[1], C2[1]).life(heavy ? 34 : 144));
      if (!heavy) {
         r.onEnd(() -> fling(p, held));
      }

      ROPES.put(p.getUUID(), r);
   }

   /** Onde a corda prende: o mesmo calculo no servidor e no cliente. */
   public static Vec3 anchor(net.minecraft.world.entity.player.Player p) {
      Vec3 a = p.getEyePosition(), b = a.add(p.getLookAngle().scale(42));
      BlockHitResult h = p.level().clip(new net.minecraft.world.level.ClipContext(a, b, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
      return h.getType() == HitResult.Type.MISS ? null : h.getLocation();
   }

   /** Solta o mangual: o bicho vira projetil. */
   private static void fling(ServerPlayer p, LivingEntity e) {
      if (!e.isAlive() || !p.isAlive()) {
         return;
      }

      Cast c = cast(p, MARE, 1);
      Vec3 dir = c.aim(40).subtract(Cast.center(e)).normalize();
      Fx.sound(c.level, e.position(), SoundEvents.ENDER_DRAGON_FLAP, 1.2, 0.8);
      Live f = c.live(26, Cast.center(e), x -> {
         if (!e.isAlive()) {
            x.kill();
            return;
         }

         e.setDeltaMovement(dir.scale(1.8));
         e.hurtMarked = true;
         x.moveTo(Cast.center(e));
         boolean hit = c.living(x.pos, 1.8).stream().anyMatch(o -> o != e);
         if (x.age > 2 && (e.horizontalCollision || hit || e.onGround() && x.age > 6)) {
            x.kill();
         }
      });
      f.onEnd(() -> {
         Vec3 at = f.pos;
         new Fx(FxMsg.WHIRL, c.floor(at)).jade(c.jade).size(2.2).p(5).color(C1[1], C2[1]).life(22).send(c.level);
         new Fx(FxMsg.SHOCK, at).jade(c.jade).size(6).color(C1[1], C2[1]).life(14).send(c.level);
         Fx.sound(c.level, at, SoundEvents.GENERIC_SPLASH, 1.6, 0.7);
         Fx.sound(c.level, at, SoundEvents.GENERIC_EXPLODE, 0.7, 1.1);
         for (LivingEntity o : c.living(at, 4)) {
            c.poke(o, o == e ? 10 : 12);
            c.push(o, new Vec3(0, 0.65, 0));
            write(p, o, MARE);
         }
      });
   }

   /** Agachado: o Leviata sai do chao, mergulha e volta tres vezes atras da presa. */
   public static void leviathan(ServerPlayer p, Mythic m) {
      if (!cool(p, m, 260)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, MARE, 1);
      LivingEntity prey = c.mark(36);
      Vec3 goal = prey != null ? prey.position() : c.ground(30), from = c.floor(p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2)));
      Vec3 dir = goal.subtract(from).multiply(1, 0, 1), flat = dir.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : dir.normalize();
      double far = Math.max(10, dir.length()) + 7;
      Map<LivingEntity, Integer> bit = new HashMap<>();
      Vec3 side = new Vec3(-flat.z, 0, flat.x);
      Live s = c.live(66, from, x -> {
         double q = x.age / 66.0, h = Math.sin(q * Math.PI * 3);
         Vec3 at = from.add(flat.scale(far * q)).add(side.scale(Math.sin(q * 9) * 1.6));
         at = new Vec3(at.x, c.floor(at.add(0, 3, 0)).y - 0.8 + Math.abs(h) * (2.6 + 2.4 * q), at.z);
         Vec3 v = at.subtract(x.pos);
         Vec3 low = c.floor(at.add(0, 3, 0)).add(0, 1, 0);
         for (LivingEntity e : c.living(low, 2.9)) {
            if (x.age - bit.getOrDefault(e, -99) > 14) {
               bit.put(e, x.age);
               c.poke(e, 13);
               c.push(e, v.normalize().scale(0.7).add(0, 0.8, 0));
               write(p, e, MARE);
            }
         }

         if (x.age % 11 == 1) {
            new Fx(FxMsg.SHOCK, c.floor(at)).jade(c.jade).size(4.5).color(C1[1], C2[1]).life(12).send(l);
            Fx.sound(l, at, SoundEvents.GENERIC_SPLASH, 1.5, 0.6);
         }

         x.moveTo(at, v.lengthSqr() < 1.0E-4 ? flat : v.normalize());
      });
      s.show(new Fx(FxMsg.DRAGON, from).to(flat).jade(c.jade).size(1.5).p(1).color(C1[1], C2[1]).life(80));
      s.onEnd(() -> {
         Vec3 at = c.floor(s.pos);
         new Fx(FxMsg.WHIRL, at).jade(c.jade).size(3.4).p(10).color(C1[1], C2[1]).life(36).send(l);
         new Fx(FxMsg.SHOCK, at).jade(c.jade).size(10).color(C1[1], C2[1]).life(18).send(l);
         c.blast(at, 6, 15);
         Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE, 1.2, 0.8);
      });
      Fx.sound(l, from, SoundEvents.ELDER_GUARDIAN_CURSE, 0.8, 0.7);
      Fx.sound(l, from, SoundEvents.ENDER_DRAGON_GROWL, 0.9, 1.3);
   }

   // ---- Arco: mira em varios de uma vez ----

   private static final Map<UUID, List<LivingEntity>> AIMED = new HashMap<>();
   private static final int[] GLASS = {0xFF6E8E, 0xFFC23C, 0x6CE8FF, 0xB98CFF, 0x7DFFB0, 0xFFF3C4, 0xFF8AD8};

   /** Com a corda no fim, cada inimigo que passar pela mira fica marcado. */
   public static void aim(ServerPlayer p, int ticks) {
      List<LivingEntity> l = AIMED.computeIfAbsent(p.getUUID(), k -> new ArrayList<>());
      if (ticks <= 1) {
         l.clear();
      }

      if (ticks < 16 || ticks % 3 != 0 || l.size() >= 7) {
         return;
      }

      Cast c = cast(p, VIDRO, 1);
      l.removeIf(e -> !e.isAlive());
      for (LivingEntity e : c.nearest(c.eye.add(c.look.scale(22)), 24)) {
         Vec3 d = Cast.center(e).subtract(c.eye);
         if (!l.contains(e) && d.normalize().dot(c.look) > 0.965 && c.block(c.eye, Cast.center(e)).getType() == HitResult.Type.MISS) {
            l.add(e);
            new Fx(FxMsg.CIRCLE, e).size(0.8 + e.getBbWidth()).p(5).color(GLASS[l.size() % 7], 0xFFFFFF).life(70).send(c.level);
            Fx.sound(c.level, p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4, 0.7 + 0.12 * l.size());
            return;
         }
      }
   }

   public static void shoot(ServerPlayer p, double pull) {
      if (p.isShiftKeyDown() && pull > 0.95) {
         glassRain(p);
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, VIDRO, 1);
      Vec3 from = c.hand(), dir = Basics.toward(c, from, 64);
      Fx.sound(l, from, SoundEvents.ARROW_SHOOT, 0.9, 0.7 + pull * 0.5);
      Fx.sound(l, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4, 0.8 + pull * 0.6);
      double hurt = 4 + 12 * pull;
      Live fly = Basics.shoot(c, from, dir, 1.6 + 2.0 * pull, 0.35, 50, pull > 0.95 ? 4 : 1, 0.004, at -> {
         new Fx(FxMsg.BURST, at).jade(c.jade).size(0.9).p(1).color(C1[2], C2[2]).life(20).send(l);
         Fx.sound(l, at, SoundEvents.GLASS_BREAK, 1.0, 1.3);
      }, (x, e) -> {
         c.poke(e, hurt);
         write(p, e, VIDRO);
      });
      fly.show(new Fx(FxMsg.CRYSTAL, from).to(dir).jade(c.jade).size(1.2).p(200).color(C1[2], C2[2]).life(54));
      List<LivingEntity> locked = AIMED.remove(p.getUUID());
      if (locked == null || pull < 0.95) {
         return;
      }

      int i = 0;
      for (LivingEntity e : locked) { // um caco para cada alvo marcado: abre em leque e fecha em cima dele
         int k = i++;
         if (!e.isAlive()) {
            continue;
         }

         double a = (k - (locked.size() - 1) / 2.0) * 0.5;
         Vec3 s = Basics.across(dir, 0), up = s.cross(dir).normalize();
         Vec3[] v = {dir.scale(0.5).add(s.scale(Math.sin(a) * 1.1)).add(up.scale(0.75 + 0.25 * Math.cos(a * 2)))};
         int color = GLASS[k % 7];
         Live m = c.live(46, from, x -> {
            Vec3 want = Cast.center(e).subtract(x.pos);
            double turn = Math.min(1, x.age / 14.0);
            v[0] = v[0].scale(1 - 0.35 * turn).add(want.normalize().scale(0.35 * turn * 2.1));
            Vec3 next = x.pos.add(v[0]);
            if (!e.isAlive() || want.length() < v[0].length() + 0.9) {
               x.kill();
               if (e.isAlive()) {
                  e.invulnerableTime = 0;
                  c.poke(e, 11);
                  write(p, e, VIDRO);
               }

               new Fx(FxMsg.BURST, x.pos).size(0.9).p(1).color(color, 0xFFFFFF).life(20).send(l);
               Fx.sound(l, x.pos, SoundEvents.GLASS_BREAK, 0.9, 1.2 + 0.08 * k);
            } else {
               x.moveTo(next, v[0].normalize());
            }
         });
         m.show(new Fx(FxMsg.CRYSTAL, from).to(v[0].normalize()).size(1.0).p(200).color(color, 0xFFFFFF).life(50));
         m.show(new Fx(FxMsg.ORB, from).p(5).size(0.28).color(color, 0xFFFFFF).life(50));
      }
   }

   /** Agachado, carga cheia: um vitral abre no ceu e se quebra em cima da mira. */
   private static void glassRain(ServerPlayer p) {
      Mythic m = (Mythic)com.avisnetwork.glyphmagic.world.Things.BOW.get();
      if (!cool(p, m, 220)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, VIDRO, 1);
      Vec3 at = c.ground(44), sky = at.add(0, 15, 0);
      Live r = c.live(110, sky, x -> {
         if (x.age < 16) {
            return;
         }

         for (int i = 0; i < 2; i++) {
            List<LivingEntity> near = c.nearest(at, 7);
            Vec3 to = !near.isEmpty() && c.rnd.nextInt(3) > 0 ? near.get(c.rnd.nextInt(near.size())).position() : c.around(at, 6.5), from = new Vec3(to.x + c.rand(1.5), sky.y, to.z + c.rand(1.5));
            int color = GLASS[c.rnd.nextInt(7)];
            Live s = Basics.shoot(c, from, to.subtract(from), 1.9, 0.5, 12, 1, 0, q -> {
               new Fx(FxMsg.BURST, q).size(0.6).p(1).color(color, 0xFFFFFF).life(16).send(l);
               c.living(q, 1.8).forEach(e -> {
                  c.poke(e, 5);
                  write(p, e, VIDRO);
               });
               if (c.rnd.nextInt(3) == 0) {
                  Fx.sound(l, q, SoundEvents.GLASS_BREAK, 0.8, 1 + c.rnd.nextDouble() * 0.6);
               }
            }, null);
            s.show(new Fx(FxMsg.CRYSTAL, from).to(new Vec3(0, -1, 0)).size(1.3).p(200).color(color, 0xFFFFFF).life(14));
         }
      });
      r.show(new Fx(FxMsg.CIRCLE, sky).size(8).p(12).color(0xFF6E8E, 0xFFF3C4).life(112));
      r.show(new Fx(FxMsg.CIRCLE, sky.add(0, 0.2, 0)).size(5).p(7).color(0x6CE8FF, 0xB98CFF).life(112));
      r.show(new Fx(FxMsg.CIRCLE, at.add(0, 0.1, 0)).size(6.8).p(3).color(0xFFC23C, 0xFFFFFF).life(112));
      new Fx(FxMsg.BEAM, c.hand()).to(sky).size(0.3).color(C1[2], C2[2]).life(14).send(l);
      Fx.sound(l, p.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 1.6, 0.6);
      Fx.sound(l, p.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1.2, 1.2);
   }

   // ---- Ampulheta: marca um instante e volta para ele ----

   private static final class Moment {
      Vec3 at;
      float yaw, pitch, health;
      Live live;
      boolean done;
      final Map<LivingEntity, Double> dealt = new HashMap<>();
   }

   private static final Map<UUID, Moment> MOMENTS = new HashMap<>();

   /** Tudo o que voce causar com um instante marcado fica anotado. */
   static void dealt(LivingEntity e, net.minecraft.world.entity.Entity who, double n) {
      if (who instanceof ServerPlayer p && e != p) {
         Moment m = MOMENTS.get(p.getUUID());
         if (m != null && !m.done) {
            m.dealt.merge(e, n, Double::sum);
         }
      }
   }

   public static void moment(ServerPlayer p, Mythic m) {
      Moment o = MOMENTS.get(p.getUUID());
      if (o != null) {
         rewind(p, m, o);
         return;
      }

      if (!cool(p, m, 10)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, TEMPO, 1);
      Moment n = new Moment();
      n.at = p.position();
      n.yaw = p.getYRot();
      n.pitch = p.getXRot();
      n.health = p.getHealth();
      n.live = c.live(240, n.at, x -> {
         if (x.age % 20 == 0) {
            Fx.sound(l, p.position(), SoundEvents.NOTE_BLOCK_HAT.value(), 0.8, x.age % 40 == 0 ? 0.7 : 1.0);
            if (x.age >= 160) {
               Fx.sound(l, p.position(), SoundEvents.NOTE_BLOCK_BELL.value(), 0.6, 0.5 + (x.age - 160) / 100.0);
            }
         }
      });
      n.live.dismissable = false;
      n.live.show(new Fx(FxMsg.GHOST, n.at).to(new Vec3(n.yaw, 0, 0)).jade(c.jade).size(p.getBbHeight()).p(1).color(C1[3], C2[3]).life(244));
      n.live.show(new Fx(FxMsg.CIRCLE, n.at.add(0, 0.1, 0)).jade(c.jade).size(1.7).p(12).color(C1[3], C2[3]).life(244));
      n.live.onEnd(() -> { // acabou a areia: volta sozinho
         if (!n.done && p.isAlive()) {
            rewind(p, m, n);
         } else {
            MOMENTS.remove(p.getUUID(), n);
         }
      });
      MOMENTS.put(p.getUUID(), n);
      Casting.say(p, "§aInstante marcado. Use de novo para voltar; tudo o que você causar até lá acontece outra vez");
      Fx.sound(l, n.at, SoundEvents.BELL_BLOCK, 1.0, 1.4);
      Fx.sound(l, n.at, SoundEvents.SAND_BREAK, 1.6, 0.6);
   }

   private static void rewind(ServerPlayer p, Mythic m, Moment n) {
      if (n.done) {
         return;
      }

      n.done = true;
      MOMENTS.remove(p.getUUID(), n);
      n.live.kill();
      if (n.live.cast.level != p.level()) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, TEMPO, 1);
      Vec3 left = Cast.center(p);
      new Fx(FxMsg.SHOCK, left).jade(c.jade).size(7).color(C1[3], C2[3]).life(16).send(l);
      new Fx(FxMsg.BURST, left).jade(c.jade).size(1.8).p(7).color(C1[3], C2[3]).life(30).send(l);
      Basics.shoot(c, left, n.at.subtract(left), 3, 0.2, 20, 1, 0, q -> {
      }, null).show(new Fx(FxMsg.ORB, left).p(4).size(0.5).jade(c.jade).color(C1[3], C2[3]).life(22));
      p.teleportTo(l, n.at.x, n.at.y, n.at.z, n.yaw, n.pitch);
      p.fallDistance = 0;
      p.setHealth(Math.max(p.getHealth(), n.health));
      p.clearFire();
      int k = 0;
      for (Map.Entry<LivingEntity, Double> e : n.dealt.entrySet()) {
         LivingEntity x = e.getKey();
         if (x.isAlive() && x.level() == l) { // o dano acontece de novo, um alvo depois do outro
            c.delay(6 + 3 * k++, () -> {
               if (x.isAlive()) {
                  x.invulnerableTime = 0;
                  c.poke(x, Math.min(60, e.getValue() * 0.6));
                  write(p, x, TEMPO);
                  new Fx(FxMsg.CIRCLE, x).jade(c.jade).size(1.2 + x.getBbWidth()).p(12).color(C1[3], C2[3]).life(16).send(l);
                  new Fx(FxMsg.BURST, Cast.center(x)).jade(c.jade).size(1.1).p(7).color(C1[3], C2[3]).life(22).send(l);
                  Fx.sound(l, x.position(), SoundEvents.GLASS_BREAK, 1.0, 0.7);
               }
            });
         }
      }

      Fx.sound(l, n.at, SoundEvents.BELL_RESONATE, 1.6, 1.4);
      Fx.sound(l, n.at, SoundEvents.ENDERMAN_TELEPORT, 0.8, 0.6);
      p.getCooldowns().addCooldown(m, Mythic.all(p) ? 200 : 260);
   }

   /** Agachado: meia-noite. O tempo para em volta e os outros tres ficam prontos de novo. */
   public static void turn(ServerPlayer p, Mythic m) {
      if (!cool(p, m, 460)) {
         return;
      }

      ServerLevel l = p.serverLevel();
      Cast c = cast(p, TEMPO, 1);
      Vec3 at = Cast.center(p);
      new Fx(FxMsg.DOME, p).jade(c.jade).size(12).p(1).color(C1[3], C2[3]).life(80).send(l);
      new Fx(FxMsg.CIRCLE, p.position().add(0, 0.1, 0)).jade(c.jade).size(11).p(12).color(C1[3], C2[3]).life(80).send(l);
      for (int i = 0; i < 12; i++) { // doze badaladas
         c.delay(1 + i * 3, () -> Fx.sound(l, at, SoundEvents.BELL_BLOCK, 1.2, 0.6));
      }

      Fx.sound(l, at, SoundEvents.SAND_BREAK, 1.6, 0.5);
      for (LivingEntity e : c.living(at, 12)) {
         TimeStop.freeze(e, 80, true);
         write(p, e, TEMPO);
      }

      for (Mythic o : Mythic.ITEMS) {
         if (o != m) {
            p.getCooldowns().removeCooldown(o);
         }
      }

      HEAT.put(p.getUUID(), HOT);
      p.heal(6);
   }

   static List<LivingEntity> marked() {
      return new ArrayList<>(ON.keySet());
   }

   static Rune rune(int kind) {
      return LOOK[kind].main();
   }
}
