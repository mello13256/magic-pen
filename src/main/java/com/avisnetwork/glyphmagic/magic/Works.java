package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** As magias da 7.0: as que mexem com o lugar e com voce mesmo, e as sete Obras. */
public final class Works {
   private record Wall(UUID who, List<BlockPos> blocks, Vec3 at, Vec3 face, long until) {
   }

   private static final List<Wall> WALLS = new ArrayList<>();
   private static final Map<UUID, Cast> PHOENIX = new HashMap<>();
   /** Quantas magias dobradas ainda restam no Coracao Eletrico. */
   private static final Map<UUID, int[]> HEART = new HashMap<>();
   /** O elemento extra que o Coracao passa para as magias dobradas. */
   private static final Map<UUID, Rune> SPICE = new HashMap<>();
   private static final Map<Entity, Long> SOFT = new HashMap<>();

   private Works() {
   }

   static void register() {
      Magic.form("T", Works::wall);
      Magic.form("L", Works::beacon);
      Magic.form("S", Works::dive);
      Magic.form("H", Works::hook);
      Magic.form("FM", Works::forged);
      Magic.form("FH", Works::phoenix);
      Magic.form("GV", Works::iceRoad);
      Magic.form("GH", Works::shatter);
      Magic.form("RH", Works::heart);
      Magic.form("VM", Works::magnet);
      Magic.form("TM", Works::catapult);
      Magic.form("FGR", Works::primal);
      Magic.form("FTM", Works::volcano);
      Magic.form("RVA", Works::steps);
      Magic.form("RTM", Works::train);
      Magic.form("VLA", Works::whale);
      Magic.form("LSA", Works::eclipse);
      Magic.form("SAH", Works::eye);
      Obras.register();
   }

   static void clear() {
      WALLS.clear();
      PHOENIX.clear();
      HEART.clear();
      SPICE.clear();
      SOFT.clear();
   }

   private static Vec3 flat(Vec3 v) {
      Vec3 f = v.multiply(1.0, 0.0, 1.0);
      return f.lengthSqr() < 1.0E-5 ? new Vec3(0.0, 0.0, 1.0) : f.normalize();
   }

   // ---- simples ----

   /** Muralha: levanta pedra de verdade. Conjurar de novo olhando para ela arranca a parede e arremessa. */
   private static void wall(Cast c) {
      long now = c.level.getGameTime();
      WALLS.removeIf(w -> w.until <= now);
      for (Wall w : new ArrayList<>(WALLS)) {
         Vec3 to = w.at.subtract(c.eye);
         if (c.repeat == 0 && w.who.equals(c.caster.getUUID()) && to.length() < 16.0 && to.normalize().dot(c.look) > 0.72) {
            WALLS.remove(w);
            hurl(c, w);
            return;
         }
      }

      Vec3 face = flat(c.look), side = new Vec3(-face.z, 0.0, face.x);
      Vec3 mid = c.repeat == 0 ? c.floor(c.caster.position().add(face.scale(3.6)).add(0.0, 1.0, 0.0)) : c.floor(c.eye.add(face.scale(1.0)));
      BlockState stone = Things.FADING_STONE.get().defaultBlockState();
      List<BlockPos> put = new ArrayList<>();
      for (int i = -3; i <= 3; i++) {
         Vec3 foot = c.floor(mid.add(side.scale(i)).add(0.0, 1.5, 0.0));
         int tall = Math.abs(i) == 3 ? 2 : i == 0 ? 4 : 3;
         for (int y = 0; y < tall; y++) {
            BlockPos q = BlockPos.containing(foot.x, foot.y + 0.1 + y, foot.z);
            int d = Math.abs(i);
            if (c.level.getBlockState(q).canBeReplaced() && !put.contains(q)) {
               put.add(q);
               c.delay(1 + d + y, () -> {
                  if (c.level.getBlockState(q).canBeReplaced()) {
                     c.level.setBlock(q, stone, 3);
                  }
               });
            }
         }

         c.fx(FxMsg.CLOUD, foot).size(0.7).color(0x8A8073, 0xCFC6B8).life(20).send(c.level);
      }

      for (LivingEntity e : c.living(mid.add(0.0, 1.0, 0.0), 2.6)) {
         c.hit(e, 4.0);
         c.push(e, face.scale(0.7).add(0.0, 0.6, 0.0));
      }

      WALLS.add(new Wall(c.caster.getUUID(), put, mid.add(0.0, 1.5, 0.0), face, now + 230L));
      c.shake(mid, 0.4);
      c.sound(mid, SoundEvents.DEEPSLATE_PLACE, 2.0, 0.5);
      c.sound(mid, SoundEvents.WARDEN_DIG, 0.7, 1.3);
      c.impact(mid.add(0.0, 0.6, 0.0));
   }

   private static void hurl(Cast c, Wall w) {
      BlockState stone = Things.FADING_STONE.get().defaultBlockState();
      Vec3 dir = c.look.add(0.0, 0.03, 0.0).normalize();
      Set<LivingEntity> done = new HashSet<>();
      int n = 0;
      for (BlockPos q : w.blocks) {
         if (!c.level.getBlockState(q).is(stone.getBlock())) {
            continue;
         }

         c.level.removeBlock(q, false);
         Vec3 from = Vec3.atCenterOf(q);
         Live l = Basics.shoot(c, from, dir.add(c.rand(0.03), 0.05 + c.rand(0.02), c.rand(0.03)), 1.5, 0.6, 34, 3, 0.018, at -> {
            c.fx(FxMsg.CLOUD, at).size(0.8).color(0x8A8073, 0xCFC6B8).life(16).send(c.level);
            c.sound(at, SoundEvents.DEEPSLATE_BREAK, 0.7, 0.7);
         }, (x, e) -> {
            if (done.add(e)) {
               c.hit(e, 9.0);
               c.push(e, dir.scale(1.5).add(0.0, 0.35, 0.0));
               c.impact(Cast.center(e));
            }
         });
         l.show(c.fx(FxMsg.ROCK, from).size(1.0).block(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()).life(40));
         n++;
      }

      c.shake(w.at, 0.6);
      c.sound(w.at, SoundEvents.WARDEN_ATTACK_IMPACT, 1.4, 0.6);
      c.sound(w.at, SoundEvents.ENDER_DRAGON_FLAP, 1.2, 0.6);
      c.fx(FxMsg.SHOCK, w.at).size(5.0).life(12).send(c.level);
   }

   /** Farol: uma luz parada que cura voce, mostra os inimigos e queima os mortos. */
   private static void beacon(Cast c) {
      Vec3 at = c.floor(c.wall(12.0)).add(0.0, 2.4, 0.0);
      c.caster.heal(3.0F);
      Live l = c.live(260, at, x -> {
         if (x.age % 20 == 4) {
            for (LivingEntity e : c.allies(at, 6.0)) {
               if (e.getHealth() < e.getMaxHealth()) {
                  e.heal(1.5F);
                  c.fx(FxMsg.THREAD, at).to(e).size(0.07).life(14).send(c.level);
               }
            }

            for (LivingEntity e : c.living(at, 7.0)) {
               e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
               if (e.getMobType() == MobType.UNDEAD) {
                  c.hit(e, 3.5);
                  c.fx(FxMsg.BEAM, at).to(Cast.center(e)).size(0.12).life(9).send(c.level);
               }
            }
         }

         if (x.age % 60 == 30) {
            c.impact(at);
         }
      });
      l.show(c.fx(FxMsg.ORB, at).p(5).size(1.7).life(264));
      l.show(c.fx(FxMsg.CIRCLE, at.add(0.0, -2.3, 0.0)).size(3.0).p(6).life(264));
      c.fx(FxMsg.PILLAR, at.add(0.0, -2.4, 0.0)).size(0.9).p(7).life(20).send(c.level);
      c.sound(at, SoundEvents.BEACON_ACTIVATE, 0.9, 1.6);
      c.impact(at.add(0.0, -2.0, 0.0));
   }

   /** Mergulho: voce vira sombra, atravessa quem estiver na frente e sai do outro lado. */
   private static void dive(Cast c) {
      UUID id = c.caster.getUUID();
      Vec3 dir = c.look.y > 0.5 ? flat(c.look).add(0.0, 0.55, 0.0).normalize() : c.look.add(0.0, 0.04, 0.0).normalize();
      Boons.MIST.put(id, c);
      Set<LivingEntity> done = new HashSet<>();
      c.caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 9, 0, false, false));
      c.burst(Cast.center(c.caster), 1.2);
      Live l = c.live(8, Cast.center(c.caster), x -> {
         Vec3 from = x.pos;
         c.caster.setDeltaMovement(dir.scale(1.75));
         c.caster.hurtMarked = true;
         c.caster.fallDistance = 0.0F;
         Vec3 to = Cast.center(c.caster);
         x.moveTo(to);
         for (LivingEntity e : c.along(from, to.add(dir), 1.2)) {
            if (done.add(e)) {
               c.hit(e, 6.0);
               c.caster.heal(1.5F);
               new Fx(FxMsg.TENDRIL, c.floor(e.position())).to(e).size(2.0).color(c.c1, c.c2).life(30).send(c.level);
               Touch.slow(e, 30, 4);
            }
         }

         new Fx(FxMsg.TENDRIL, c.floor(to)).size(1.3 + c.rnd.nextDouble() * 0.6).color(c.c1, c.c2).life(22).send(c.level);
         new Fx(FxMsg.GHOST, from.subtract(0.0, 0.9, 0.0)).to(new Vec3(c.caster.getYRot(), 0.0, 0.0)).size(c.caster.getBbHeight()).color(c.c1, c.c2).life(14 + x.age).send(c.level);
      });
      l.show(c.fx(FxMsg.ORB, l.pos).p(3).size(1.0).life(12));
      Runnable off = () -> Boons.MIST.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(() -> {
         off.run();
         c.caster.setDeltaMovement(c.caster.getDeltaMovement().scale(0.25));
         c.caster.hurtMarked = true;
         Vec3 at = Cast.center(c.caster);
         c.burst(at, 1.3);
         c.fx(FxMsg.SHOCK, at).size(3.5).life(12).send(c.level);
         c.impact(at);
      });
      c.sound(c.eye, SoundEvents.ENDERMAN_TELEPORT, 0.6, 0.6);
      c.sound(c.eye, SoundEvents.SOUL_ESCAPE, 3.0, 0.8);
   }

   /** Gancho Rubro: fisga parede e leva voce; fisga bicho e traz ele. */
   private static void hook(Cast c) {
      LivingEntity e = c.mark(30.0);
      if (e != null) {
         c.hit(e, 4.0);
         Boons.bleed(c, e, 60);
         boolean heavy = e.getMaxHealth() > 120.0F || e.getBbWidth() > 1.8F;
         Live l = c.live(14, Cast.center(e), x -> {
            LivingEntity moved = heavy ? c.caster : e;
            Vec3 goal = heavy ? Cast.center(e) : c.caster.getEyePosition().add(c.caster.getLookAngle().scale(2.2));
            Vec3 d = goal.subtract(Cast.center(moved));
            moved.fallDistance = 0.0F;
            if (d.length() < 2.0 || !e.isAlive()) {
               moved.setDeltaMovement(moved.getDeltaMovement().scale(0.3));
               moved.hurtMarked = true;
               x.kill();
            } else {
               moved.setDeltaMovement(d.normalize().scale(Math.min(1.7, d.length() * 0.35)));
               moved.hurtMarked = true;
            }
         });
         l.show(c.fx(FxMsg.CHAIN, c.caster).to(e).size(0.10).life(18));
         c.fx(FxMsg.THREAD, c.caster).to(e).size(0.10).life(10).send(c.level);
         l.onEnd(() -> c.impact(Cast.center(e)));
      } else {
         BlockHitResult h = c.block(c.eye, c.eye.add(c.look.scale(34.0)));
         if (h.getType() == HitResult.Type.MISS) {
            c.failed = "O gancho não achou onde prender";
            return;
         }

         Vec3 to = h.getLocation();
         Live l = c.live(36, to, x -> {
            Vec3 d = to.subtract(c.caster.position().add(0.0, 1.0, 0.0));
            c.caster.fallDistance = 0.0F;
            if (d.length() < 1.9 || x.age > 4 && c.caster.isShiftKeyDown()) {
               c.caster.setDeltaMovement(c.caster.getDeltaMovement().scale(0.45).add(0.0, 0.38, 0.0));
               c.caster.hurtMarked = true;
               x.kill();
            } else {
               c.caster.setDeltaMovement(c.caster.getDeltaMovement().scale(0.35).add(d.normalize().scale(1.05)));
               c.caster.hurtMarked = true;
            }
         });
         l.show(c.fx(FxMsg.CHAIN, c.caster).to(to).size(0.10).life(40));
         soft(c.caster, 90);
         c.fx(FxMsg.BURST, to).size(0.8).p(11).life(18).send(c.level);
         c.impact(to);
      }

      c.sound(c.eye, SoundEvents.CHAIN_PLACE, 1.6, 0.7);
      c.sound(c.eye, SoundEvents.TRIDENT_THROW, 1.0, 0.7);
   }

   /** Ate quando esta pessoa nao se machuca ao cair. */
   static void soft(Entity e, int ticks) {
      SOFT.put(e, e.level().getGameTime() + ticks);
   }

   public static boolean lands(Entity e) {
      SOFT.keySet().removeIf(x -> x.isRemoved());
      Long t = SOFT.get(e);
      return t != null && t > e.level().getGameTime();
   }

   // ---- fusoes ----

   /** Lamina Forjada: uma espada em brasa que obedece ao olhar. */
   private static void forged(Cast c) {
      Vec3 start = c.eye.add(c.look.scale(3.0));
      int[] next = {12};
      int[] side = {1};
      Live l = c.live(240, start, x -> {
         c.follow();
         LivingEntity e = c.mark(18.0);
         Vec3 goal = e != null ? Cast.center(e).add(0.0, 1.3, 0.0) : c.eye.add(c.look.scale(4.2)).add(0.0, 0.3 + 0.12 * Math.sin(x.age * 0.15), 0.0);
         Vec3 at = x.pos.add(goal.subtract(x.pos).scale(0.34));
         double swing = Math.max(0.0, 1.0 - (x.age - next[0] + 12) / 9.0);
         Vec3 tip = flat(c.look).scale(0.25 + swing * 1.6).add(Basics.across(flat(c.look), 0.0).scale(side[0] * swing * 1.2)).add(0.0, 1.0 - swing * 1.5, 0.0).normalize();
         x.moveTo(at, tip);
         if (x.age >= next[0] && e != null && at.distanceTo(Cast.center(e)) < 4.6) {
            next[0] = x.age + 12;
            side[0] = -side[0];
            double roll = side[0] * 0.7 + c.rand(0.3);
            c.fx(FxMsg.SLASH, Cast.center(e).subtract(c.look.scale(0.8))).to(c.look).size(2.5).p(roll).life(-9).send(c.level);
            for (LivingEntity o : c.living(Cast.center(e), 3.2)) {
               c.hit(o, 7.0);
               Regalia.burn(o, 4);
               c.push(o, c.look.scale(0.25).add(0.0, 0.12, 0.0));
            }

            c.impact(Cast.center(e));
            c.sound(at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.1, 0.7);
            c.sound(at, SoundEvents.BLAZE_SHOOT, 0.4, 1.4);
         }
      });
      l.show(c.fx(FxMsg.SWORD, start).to(new Vec3(0.0, 1.0, 0.0)).size(5.2).color(0xFF7A1E, 0xFFE9A0).life(244));
      l.onEnd(() -> c.burst(l.pos, 1.5));
      c.sound(start, SoundEvents.ANVIL_USE, 0.8, 0.7);
      c.sound(start, SoundEvents.LAVA_EXTINGUISH, 1.0, 0.8);
   }

   /** Fenix: se voce morrer nos proximos quarenta segundos, renasce no fogo. Uma vez so. */
   private static void phoenix(Cast c) {
      UUID id = c.caster.getUUID();
      PHOENIX.put(id, c);
      Live l = c.live(800, c.caster.position(), x -> {
         x.pos = c.caster.position();
         if (PHOENIX.get(id) != c) {
            x.kill();
         }
      });
      l.show(c.fx(FxMsg.AURA, c.caster).p(0).size(1.0).life(804));
      Runnable off = () -> PHOENIX.remove(id, c);
      c.onDismiss(l, off);
      l.onEnd(off);
      c.burst(Cast.center(c.caster), 2.0);
      c.fx(FxMsg.WINGS, c.caster).size(1.1).life(50).send(c.level);
      c.sound(c.eye, SoundEvents.BLAZE_AMBIENT, 1.2, 1.6);
      c.sound(c.eye, SoundEvents.TOTEM_USE, 0.35, 1.5);
   }

   /** Verdadeiro se a morte foi cancelada. */
   public static boolean reborn(LivingEntity e) {
      Cast c = PHOENIX.remove(e.getUUID());
      if (c == null) {
         return false;
      }

      e.setHealth(Math.max(1.0F, e.getMaxHealth() * 0.6F));
      e.removeAllEffects();
      e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
      e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3));
      e.fallDistance = 0.0F;
      Vec3 at = Cast.center(e);
      c.fx(FxMsg.WINGS, e).size(1.9).life(90).send(c.level);
      c.fx(FxMsg.PILLAR, e.position()).size(2.6).p(22).life(34).send(c.level);
      c.shock(at, 13.0);
      c.burst(at, 3.0);
      c.shake(at, 1.3);
      c.blast(at, 8.0, 22.0);
      for (LivingEntity o : c.living(at, 8.0)) {
         Regalia.burn(o, 8);
         c.push(o, Cast.center(o).subtract(at).normalize().scale(1.3).add(0.0, 0.5, 0.0));
      }

      if (c.inf != null) { // o elemento extra renasce junto: cinco golpes em volta e mais seis em quem ficar perto
         for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 0.4;
            Touch.impact(c, c.inf, c.floor(e.position().add(Math.cos(a) * 4.0, 1.0, Math.sin(a) * 4.0)).add(0.0, 0.5, 0.0));
         }

         for (int i = 1; i <= 6; i++) {
            c.delay(i * 12, () -> {
               List<LivingEntity> near = c.nearest(Cast.center(e), 9.0);
               if (e.isAlive() && !near.isEmpty()) {
                  Touch.impact(c, c.inf, Cast.center(near.get(c.rnd.nextInt(near.size()))));
               }
            });
         }
      }

      c.sound(at, SoundEvents.TOTEM_USE, 1.4, 0.8);
      c.sound(at, SoundEvents.ENDER_DRAGON_GROWL, 0.8, 1.7);
      return true;
   }

   /** Estrada de Gelo: por doze segundos o gelo nasce embaixo do pe, ate por cima do ar e da agua. */
   private static void iceRoad(Cast c) {
      int[] y = {(int)Math.floor(c.caster.getY() - 0.2)};
      BlockState ice = Things.FADING_ICE.get().defaultBlockState();
      Live l = c.live(240, c.caster.position(), x -> {
         LivingEntity p = c.caster;
         Vec3 at = p.position();
         x.moveTo(at);
         p.fallDistance = 0.0F;
         p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 10, 3, false, false));
         float up = p.getXRot();
         if (p.onGround() || at.y < y[0] + 0.5) {
            y[0] = (int)Math.floor(at.y - 0.2);
         }

         int level = p.isShiftKeyDown() ? y[0] - 1 : y[0];
         Vec3 f = flat(p.getLookAngle()), s = new Vec3(-f.z, 0.0, f.x);
         for (int i = 0; i <= 3; i++) {
            int rise = up < -22 && i > 0 ? i : up > 32 && i > 1 ? -1 : 0;
            for (int k = -1; k <= 1; k++) {
               BlockPos q = BlockPos.containing(at.x + f.x * i + s.x * k, level + rise * (up < -22 ? 0.5 : 1), at.z + f.z * i + s.z * k);
               BlockState b = c.level.getBlockState(q);
               if (b.canBeReplaced() && !b.is(ice.getBlock())) {
                  c.level.setBlock(q, ice, 3);
               }
            }
         }

         for (LivingEntity e : c.living(at, 2.2)) {
            if (x.age % 8 == 0) {
               c.hit(e, 4.0);
               Touch.freeze(c, e, 24);
               c.impact(Cast.center(e));
            }
         }
      });
      l.show(c.fx(FxMsg.ZONE, l.pos).p(1).size(1.6).life(244));
      soft(c.caster, 280);
      c.sound(c.eye, SoundEvents.GLASS_PLACE, 1.5, 0.6);
      c.sound(c.eye, SoundEvents.PLAYER_HURT_FREEZE, 1.0, 1.4);
   }

   /** Reacao em Cadeia: o alvo congela e estilhaca, e cada caco congela o proximo. */
   private static void shatter(Cast c) {
      LivingEntity e = c.mark(34.0);
      if (e == null) {
         c.failed = "Mire numa criatura";
         return;
      }

      crack(c, e, new HashSet<>(), 0);
   }

   private static void crack(Cast c, LivingEntity e, Set<LivingEntity> done, int deep) {
      if (!e.isAlive() || !done.add(e) || done.size() > 12) {
         return;
      }

      Touch.freeze(c, e, 26);
      c.delay(deep == 0 ? 20 : 12, () -> {
         Vec3 at = Cast.center(e);
         c.hit(e, 9.0);
         c.fx(FxMsg.SHOCK, at).size(3.6).life(11).send(c.level);
         new Fx(FxMsg.BURST, at).size(1.5).p(1).color(Rune.GELO.c1, Rune.SANGUE.c1).life(24).send(c.level);
         c.sound(at, SoundEvents.GLASS_BREAK, 1.4, 0.8 + 0.1 * deep);
         c.impact(at);
         int n = 0;
         for (LivingEntity o : c.nearest(at, 9.0)) {
            if (!done.contains(o) && n++ < 3) {
               Vec3 d = Cast.center(o).subtract(at);
               Live l = Basics.shoot(c, at, d, 1.6, 0.3, 12, 1, 0.0, q -> {
               }, null);
               l.show(new Fx(FxMsg.CRYSTAL, at).to(d.normalize()).size(1.1).p(200).color(Rune.GELO.c1, Rune.SANGUE.c1).life(14));
               c.delay(Math.max(1, (int)(d.length() / 1.6)), () -> crack(c, o, done, deep + 1));
            }
         }
      });
   }

   /** Coracao Eletrico: as proximas cinco magias saem de graca e em dobro. */
   private static void heart(Cast c) {
      UUID id = c.caster.getUUID();
      int[] left = {5};
      HEART.put(id, left);
      if (c.inf != null) {
         SPICE.put(id, c.inf);
      } else {
         SPICE.remove(id);
      }

      Live l = c.live(500, c.caster.position(), x -> {
         x.pos = c.caster.position();
         if (HEART.get(id) != left || left[0] <= 0) {
            x.kill();
         } else if (x.age % Math.max(8, 30 - 4 * left[0]) == 0) {
            Vec3 m = Cast.center(c.caster), a = m.add(c.rand(0.8), c.rand(0.9), c.rand(0.8));
            Touch.bolt(c, a, m.add(c.rand(0.8), c.rand(0.9), c.rand(0.8)), 0.06);
            c.sound(m, SoundEvents.WARDEN_HEARTBEAT, 1.0, 1.5);
         }
      });
      l.show(c.fx(FxMsg.AURA, c.caster).p(2).size(1.0).life(504));
      Runnable off = () -> HEART.remove(id, left);
      c.onDismiss(l, off);
      l.onEnd(off);
      c.caster.hurt(c.level.damageSources().magic(), 2.0F);
      c.burst(Cast.center(c.caster), 1.6);
      Basics.skyBolt(c, c.caster.position(), 0.3);
   }

   /** As magias do Coracao carregado saem com o elemento dele. */
   static Cast spice(Cast c) {
      Rune r = SPICE.get(c.caster.getUUID());
      if (r != null && c.inf == null && !c.f.runes.contains(r)) {
         c.charge(r);
      }

      return c;
   }

   static boolean charged(LivingEntity e) {
      int[] n = HEART.get(e.getUUID());
      return n != null && n[0]-- > 0;
   }

   /** Ima: flechas, itens e projeteis param em orbita de voce; no fim, tudo sai para a mira junto com estilhacos. */
   private static void magnet(Cast c) {
      List<Entity> held = new ArrayList<>();
      int[] caught = {0};
      Live l = c.live(130, Cast.center(c.caster), x -> {
         Vec3 mid = Cast.center(c.caster);
         x.moveTo(mid);
         for (Entity e : c.level.getEntities((Entity)null, new AABB(mid, mid).inflate(8.0), e -> e instanceof Projectile || e instanceof ItemEntity)) {
            if (!held.contains(e) && held.size() < 24 && !(e instanceof Projectile q && q.getOwner() == c.caster && q.tickCount < 30)) {
               held.add(e);
               caught[0]++;
               c.sound(mid, SoundEvents.CHAIN_HIT, 0.8, 1.6);
            }
         }

         held.removeIf(Entity::isRemoved);
         for (int i = 0; i < held.size(); i++) {
            Entity e = held.get(i);
            double a = x.age * 0.16 + i * Math.PI * 2.0 / Math.max(1, held.size()), r = 2.0 + 0.3 * (i % 3);
            Vec3 to = mid.add(Math.cos(a) * r, 0.5 * Math.sin(a * 2.0 + i), Math.sin(a) * r);
            e.setDeltaMovement(to.subtract(e.position()).scale(0.5));
            e.hurtMarked = true;
            e.setNoGravity(true);
         }

         if (x.age % 10 == 0) {
            for (LivingEntity e : c.living(mid, 9.0)) {
               if (e.getArmorValue() > 0) {
                  c.pull(e, mid, 0.35);
               }
            }
         }
      });
      l.show(c.fx(FxMsg.DOME, c.caster).size(2.9).p(1).life(134));
      l.show(c.fx(FxMsg.CIRCLE, c.caster).size(2.4).p(6).life(134));
      Runnable drop = () -> held.forEach(e -> e.setNoGravity(false));
      c.onDismiss(l, drop);
      l.onEnd(() -> {
         drop.run();
         c.follow();
         Vec3 aim = c.aim(44.0), mid = Cast.center(c.caster);
         for (Entity e : held) {
            if (e instanceof Projectile q) {
               q.setOwner(c.caster);
            }

            e.setDeltaMovement(aim.subtract(e.position()).normalize().scale(2.6));
            e.hurtMarked = true;
         }

         for (int i = 0; i < 10 + Math.min(14, caught[0] * 2); i++) {
            Vec3 from = mid.add(c.rand(1.8), c.rand(0.9) + 0.3, c.rand(1.8));
            c.delay(1 + i / 2, () -> {
               Live s = Basics.shoot(c, from, aim.subtract(from).add(c.rand(0.9), c.rand(0.9), c.rand(0.9)), 2.1, 0.3, 26, 2, 0.0, c::impact, (q, e) -> c.hit(e, 4.0));
               s.show(new Fx(FxMsg.CRYSTAL, from).to(aim.subtract(from).normalize()).size(0.9).p(200).color(Rune.METAL.c1, Rune.METAL.c2).life(28));
            });
         }

         c.sound(mid, SoundEvents.TRIDENT_RIPTIDE_3, 1.2, 1.1);
         c.fx(FxMsg.SHOCK, mid).size(5.0).life(12).send(c.level);
      });
      c.sound(c.eye, SoundEvents.BEACON_POWER_SELECT, 1.0, 0.7);
   }

   /** Catapulta: uma placa que arremessa quem pisar para onde voce estava olhando. */
   private static void catapult(Cast c) {
      Vec3 at = c.floor(c.wall(9.0));
      Vec3 fly = flat(c.look).scale(1.5).add(0.0, 1.1 + Math.max(0.0, c.look.y) * 0.7, 0.0);
      Map<Entity, Integer> last = new HashMap<>();
      Live l = c.live(900, at, x -> {
         for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.3, 0.9, 1.3))) {
            if (x.age > 8 && x.age - last.getOrDefault(e, -99) > 14) {
               last.put(e, x.age);
               e.setDeltaMovement(fly);
               e.hurtMarked = true;
               e.fallDistance = 0.0F;
               if (c.ally(e)) {
                  soft(e, 120);
               } else {
                  c.hit(e, 5.0);
                  c.impact(at.add(0.0, 0.5, 0.0));
               }

               c.fx(FxMsg.SHOCK, at.add(0.0, 0.2, 0.0)).size(3.4).life(10).send(c.level);
               c.fx(FxMsg.CLOUD, at).size(0.8).color(0x9AA6B2, 0xDDE6EE).life(16).send(c.level);
               c.sound(at, SoundEvents.PISTON_EXTEND, 1.6, 0.7);
               c.sound(at, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0, 0.8);
            }
         }
      });
      l.show(c.fx(FxMsg.TRAP, at.add(0.0, 0.05, 0.0)).to(flat(c.look)).size(1.5).p(8).life(904));
      c.sound(at, SoundEvents.ANVIL_PLACE, 0.6, 1.3);
   }

   // ---- as Obras ----

   /** Tempestade Primordial: fogo, gelo e raio giram num olho so, cada vez mais rapido. */
   private static void primal(Cast c) {
      Vec3 at = c.ground(40.0);
      Rune[] three = {Rune.FOGO, Rune.GELO, Rune.RAIO};
      Live l = c.live(200, at, x -> {
         double q = x.age / 200.0, r = 9.0 - 3.0 * q;
         for (LivingEntity e : c.living(at.add(0.0, 3.0, 0.0), r + 2.0)) {
            Vec3 d = Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0);
            c.push(e, new Vec3(-d.z, 0.0, d.x).normalize().scale(0.16 + 0.1 * q).add(d.normalize().scale(-0.09)).add(0.0, 0.07, 0.0));
         }

         if (x.age % Math.max(4, 14 - x.age / 18) == 0) {
            Rune u = three[x.age / 4 % 3];
            double a = x.age * 0.21;
            List<LivingEntity> near = c.nearest(at, r + 2.0);
            Vec3 to = near.isEmpty() ? c.floor(at.add(Math.cos(a) * r * 0.8, 2.0, Math.sin(a) * r * 0.8)) : near.get(c.rnd.nextInt(near.size())).position();
            if (u == Rune.RAIO) {
               Basics.skyBolt(c, to, 0.45);
               c.living(to, 2.8).forEach(e -> c.poke(e, 7.0));
            } else {
               Vec3 from = at.add(Math.cos(a) * r, 15.0, Math.sin(a) * r);
               Live m = Basics.shoot(c, from, to.subtract(from), 1.5, 0.6, 24, 1, 0.0, p -> {
                  if (u == Rune.FOGO) {
                     Basics.explode(c, p, 3.0, 8.0, Rune.FOGO);
                  } else {
                     Touch.crystals(c, c.floor(p), 5, 1.5, 2.4, Rune.GELO);
                     c.living(p, 3.0).forEach(e -> {
                        c.poke(e, 6.0);
                        Touch.freeze(c, e, 20);
                     });
                     c.sound(p, SoundEvents.GLASS_BREAK, 1.2, 0.8);
                  }
               }, null);
               m.show(u == Rune.FOGO ? new Fx(FxMsg.ORB, from).p(0).size(1.0).color(u.c1, u.c2).life(26) : new Fx(FxMsg.CRYSTAL, from).to(to.subtract(from).normalize()).size(2.2).p(200).color(u.c1, u.c2).life(26));
            }
         }
      });
      l.show(new Fx(FxMsg.WHIRL, at).size(6.5).p(15.0).color(Rune.FOGO.c1, Rune.RAIO.c2).life(204));
      l.show(new Fx(FxMsg.WHIRL, at).size(4.2).p(12.0).color(Rune.GELO.c1, Rune.GELO.c2).life(204));
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(9.5).p(3).color(Rune.RAIO.c1, Rune.FOGO.c2).life(204));
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 15.0, 0.0)).size(8.0).p(9).color(Rune.GELO.c1, Rune.FOGO.c1).life(204));
      l.onEnd(() -> {
         c.shock(at, 16.0);
         for (Rune u : three) {
            new Fx(FxMsg.BURST, at.add(0.0, 1.5, 0.0)).size(3.4).p(u.style).color(u.c1, u.c2).life(40).send(c.level);
         }

         c.blast(at.add(0.0, 1.0, 0.0), 9.0, 26.0);
         c.shake(at, 1.6);
         c.sound(at, SoundEvents.GENERIC_EXPLODE, 3.0, 0.5);
      });
      c.sound(at, SoundEvents.ENDER_DRAGON_GROWL, 1.6, 0.6);
   }

   /** Vulcao: uma montanha em brasa nasce na mira e cospe pedra. */
   private static void volcano(Cast c) {
      Vec3 at = c.ground(40.0);
      for (LivingEntity e : c.living(at, 4.5)) {
         c.hit(e, 8.0);
         c.push(e, Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(0.9).add(0.0, 0.8, 0.0));
      }

      Live l = c.live(240, at, x -> {
         Vec3 top = at.add(0.0, 7.6, 0.0);
         if (x.age > 24 && x.age % 7 == 0) {
            List<LivingEntity> near = c.nearest(at, 16.0);
            Vec3 to = near.isEmpty() ? c.around(at, 11.0) : near.get(c.rnd.nextInt(Math.min(4, near.size()))).position().add(c.rand(1.2), 0.0, c.rand(1.2));
            Vec3 d = to.subtract(top);
            double time = 24.0;
            Vec3 v = new Vec3(d.x / time, d.y / time + 0.5 * 0.05 * time, d.z / time);
            Live r = Basics.shoot(c, top, v, v.length(), 0.6, 44, 1, 0.05, p -> {
               Basics.explode(c, p, 2.8, 8.0, Rune.FOGO);
               c.impact(p);
            }, null);
            r.show(c.fx(FxMsg.ROCK, top).size(0.9).block(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState()).life(48));
            new Fx(FxMsg.BURST, top).size(0.8).p(0).color(Rune.FOGO.c1, Rune.FOGO.c2).life(20).send(c.level);
            c.sound(top, SoundEvents.BLAZE_SHOOT, 1.4, 0.5);
         }

         if (x.age % 10 == 0) {
            for (LivingEntity e : c.living(at, 6.0)) {
               c.poke(e, 2.5);
               Regalia.burn(e, 4);
            }
         }

         if (x.age % 40 == 25) {
            c.shake(at, 0.5);
            c.sound(at, SoundEvents.GENERIC_EXPLODE, 1.4, 0.5);
         }
      });
      l.show(c.fx(FxMsg.VOLCANO, at).size(1.0).life(244));
      l.show(new Fx(FxMsg.CIRCLE, at.add(0.0, 0.1, 0.0)).size(7.0).p(6).color(c.c1, c.c2).life(244));
      c.shake(at, 1.4);
      c.sound(at, SoundEvents.WARDEN_EMERGE, 1.6, 0.6);
      c.sound(at, SoundEvents.GENERIC_EXPLODE, 2.0, 0.5);
   }

   /** Mil Passos: voce some e reaparece em cada inimigo, um corte por vez, e volta para onde estava. */
   private static void steps(Cast c) {
      List<LivingEntity> all = c.nearest(c.aim(26.0), 14.0);
      if (all.isEmpty()) {
         c.failed = "Não tem ninguém para alcançar";
         return;
      }

      UUID id = c.caster.getUUID();
      Vec3 home = c.caster.position();
      Boons.MIST.put(id, c);
      int hits = Math.max(6, Math.min(12, all.size() * 2));
      Vec3[] last = {Cast.center(c.caster)};
      Live l = c.live(hits * 4 + 4, home, x -> {
         c.caster.fallDistance = 0.0F;
         c.caster.setDeltaMovement(Vec3.ZERO);
         c.caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 6, 0, false, false));
         int i = x.age / 4;
         if (x.age % 4 != 0 || i >= hits) {
            return;
         }

         all.removeIf(e -> !e.isAlive());
         if (all.isEmpty()) {
            x.kill();
            return;
         }

         LivingEntity e = all.get(i % all.size());
         Vec3 at = Cast.center(e);
         double a = i * 2.4;
         Vec3 stand = e.position().add(Math.cos(a) * 1.6, 0.1, Math.sin(a) * 1.6);
         if (c.level.noCollision(c.caster.getBoundingBox().move(stand.subtract(c.caster.position())))) {
            c.caster.teleportTo(stand.x, stand.y, stand.z);
         }

         Touch.bolt(c, last[0], at, 0.22);
         last[0] = at;
         c.fx(FxMsg.SLASH, at).to(at.subtract(stand).normalize()).size(2.2).p(c.rand(1.4)).life(-9).send(c.level);
         c.fx(FxMsg.SLASH, at).to(at.subtract(stand).normalize()).size(1.7).p(c.rand(1.4)).life(-11).send(c.level);
         c.burst(at, 0.8);
         c.hit(e, 9.0);
         c.impact(at);
         c.sound(at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0, 1.5);
         c.sound(at, SoundEvents.ENDERMAN_TELEPORT, 0.35, 1.8);
      });
      Runnable off = () -> {
         Boons.MIST.remove(id, c);
         c.caster.teleportTo(home.x, home.y, home.z);
         c.caster.fallDistance = 0.0F;
      };
      c.onDismiss(l, off);
      l.onEnd(() -> {
         off.run();
         Vec3 m = Cast.center(c.caster);
         Touch.bolt(c, last[0], m, 0.3);
         c.burst(m, 1.6);
         c.shock(m, 5.0);
         for (LivingEntity e : all) {
            if (e.isAlive()) {
               c.poke(e, 8.0);
               c.burst(Cast.center(e), 0.9);
            }
         }

         c.sound(m, SoundEvents.TRIDENT_THUNDER, 0.8, 1.5);
      });
   }

   /** Locomotiva: um trem de ferro e raio sai do nada, passa por cima de todo mundo e some. */
   private static void train(Cast c) {
      Vec3 dir = flat(c.look), from = c.floor(c.caster.position().subtract(dir.scale(9.0)).add(0.0, 2.0, 0.0));
      Vec3[] at = {from};
      Map<LivingEntity, Integer> last = new HashMap<>();
      Live l = c.live(66, from, x -> {
         Vec3 to = at[0].add(dir.scale(Math.min(1.5, 0.4 + x.age * 0.08)));
         Vec3 g = c.floor(to.add(0.0, 2.2, 0.0));
         to = new Vec3(to.x, Math.abs(g.y - at[0].y) < 3.2 ? at[0].y + (g.y - at[0].y) * 0.4 : at[0].y, to.z);
         at[0] = to;
         x.moveTo(to, dir);
         for (LivingEntity e : c.along(to.subtract(dir.scale(9.0)).add(0.0, 1.2, 0.0), to.add(dir.scale(1.5)).add(0.0, 1.2, 0.0), 1.4)) {
            if (x.age - last.getOrDefault(e, -99) > 10) {
               last.put(e, x.age);
               c.hit(e, 16.0);
               Vec3 s = new Vec3(-dir.z, 0.0, dir.x).scale(c.rnd.nextBoolean() ? 0.8 : -0.8);
               c.push(e, dir.scale(1.3).add(s).add(0.0, 0.8, 0.0));
               c.impact(Cast.center(e));
               c.sound(to, SoundEvents.ANVIL_LAND, 0.7, 0.6);
               c.shake(to, 0.5);
            }
         }

         if (x.age % 5 == 0) {
            c.sound(to, SoundEvents.PISTON_CONTRACT, 1.6, 0.5 + 0.02 * Math.min(20, x.age));
            Touch.bolt(c, to.add(c.rand(2.0), 3.2, c.rand(2.0)), c.floor(to.add(c.rand(3.5), 1.0, c.rand(3.5))), 0.12);
         }
      });
      l.show(c.fx(FxMsg.TRAIN, from).to(dir).size(1.0).life(70));
      l.onEnd(() -> {
         c.burst(at[0].add(0.0, 1.5, 0.0), 3.0);
         c.shock(at[0], 8.0);
         c.blast(at[0], 6.0, 14.0);
         c.sound(at[0], SoundEvents.GENERIC_EXPLODE, 1.6, 0.7);
      });
      c.fx(FxMsg.CIRCLE, from.add(0.0, 2.0, 0.0)).to(dir).size(3.6).p(8).life(40).send(c.level);
      for (double p : new double[]{0.55, 0.7, 0.83}) {
         c.sound(c.eye, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 3.0, p * 2.0);
         c.sound(c.eye, SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(), 0.6, p);
      }
   }

   /** Baleia Celeste: uma constelacao em forma de baleia nada pelo ceu. Onde a sombra passa, chove estrela e voce se cura. */
   private static void whale(Cast c) {
      // passa de lado para quem conjurou: da para ver ela inteira
      Vec3 mid = c.ground(44.0), side = flat(c.look), dir = new Vec3(-side.z, 0.0, side.x);
      Vec3 from = mid.subtract(dir.scale(25.0)).add(side.scale(2.0)).add(0.0, 15.0, 0.0);
      Live l = c.live(210, from, x -> {
         double q = x.age / 210.0;
         Vec3 at = from.add(dir.scale(q * 50.0)).add(side.scale(Math.sin(q * 6.0) * 4.0)).add(0.0, Math.sin(q * 9.0) * 1.6 - 5.0 * Math.sin(q * Math.PI), 0.0);
         x.moveTo(at, at.subtract(x.pos).lengthSqr() < 1.0E-4 ? dir : at.subtract(x.pos).normalize());
         if (x.age % 3 == 0) {
            List<LivingEntity> near = c.nearest(new Vec3(at.x, mid.y, at.z), 9.0);
            Vec3 to = near.isEmpty() || c.rnd.nextInt(3) == 0 ? c.floor(new Vec3(at.x + c.rand(7.0), at.y - 3.0, at.z + c.rand(7.0))) : near.get(c.rnd.nextInt(near.size())).position();
            Vec3 s = at.add(c.rand(3.0), -1.0, c.rand(3.0));
            Live m = Basics.shoot(c, s, to.subtract(s), 1.9, 0.5, 18, 1, 0.0, p -> {
               c.blast(p, 2.2, 6.0);
               new Fx(FxMsg.BURST, p).size(0.8).p(5).color(c.c1, c.c2).life(20).send(c.level);
               c.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8, 0.8 + c.rnd.nextDouble() * 0.8);
               c.impact(p);
            }, null);
            m.show(c.fx(FxMsg.ORB, s).p(5).size(0.34).life(20));
         }

         if (x.age % 20 == 0) {
            for (LivingEntity e : c.allies(at.add(0.0, -9.0, 0.0), 16.0)) {
               e.heal(2.0F);
            }
         }

         if (x.age % 70 == 20) {
            c.sound(at, SoundEvents.ELDER_GUARDIAN_AMBIENT, 4.0, 0.5);
            c.sound(at, SoundEvents.CONDUIT_AMBIENT, 4.0, 0.6);
         }
      });
      l.show(c.fx(FxMsg.WHALE, from).to(dir).size(1.9).color(0x7FCBFF, 0xFFF6D8).life(214));
      c.sound(c.eye, SoundEvents.ELDER_GUARDIAN_AMBIENT, 3.0, 0.5);
      c.sound(c.eye, SoundEvents.CONDUIT_ACTIVATE, 2.0, 0.5);
   }

   /** Eclipse: o sol apaga. Cada inimigo marcado vira o centro de um anel, e todos os aneis fecham juntos. */
   private static void eclipse(Cast c) {
      Vec3 at = c.ground(36.0), sun = at.add(0.0, 21.0, 0.0);
      Map<LivingEntity, Live> marked = new HashMap<>();
      Live l = c.live(130, sun, x -> {
         if (x.age % 10 == 0 && x.age < 100) {
            for (LivingEntity e : c.nearest(at, 18.0)) {
               if (marked.size() < 14 && !marked.containsKey(e)) {
                  Live m = c.live(130 - x.age, e.position(), q -> q.pos = e.position());
                  m.dismissable = false;
                  m.show(c.fx(FxMsg.CIRCLE, e).size(1.5 + e.getBbWidth()).p(6).life(134 - x.age));
                  m.show(new Fx(FxMsg.THREAD, e).to(sun).size(0.05).color(0xFFB84A, 0x2A0E4A).life(134 - x.age));
                  marked.put(e, m);
                  c.sound(e.position(), SoundEvents.BELL_RESONATE, 0.5, 1.6);
                  break;
               }
            }
         }

         for (LivingEntity e : marked.keySet()) {
            Touch.slow(e, 8, 1 + x.age / 40);
            if (x.age % 20 == 0) {
               c.poke(e, 2.0);
               e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            }
         }

         if (x.age % 26 == 0) {
            c.sound(at, SoundEvents.WARDEN_HEARTBEAT, 3.0, 0.5);
         }
      });
      l.show(new Fx(FxMsg.HOLE, sun).size(2.6).to(new Vec3(0.2, 1.0, 0.1)).color(0xFFB84A, 0xFFF3C4).life(134));
      l.show(new Fx(FxMsg.CIRCLE, sun).to(new Vec3(0.0, 1.0, 0.0)).size(13.0).p(12).color(0xFFB84A, 0x7A35D6).life(134));
      l.onEnd(() -> {
         marked.keySet().forEach(e -> {
            if (e.isAlive()) {
               new Fx(FxMsg.BEAM, sun).to(Cast.center(e)).size(0.9).color(0xFFB84A, 0xFFFFFF).life(16).send(c.level);
               c.hit(e, 30.0);
               c.fx(FxMsg.SHOCK, Cast.center(e)).size(6.0).life(14).send(c.level);
               c.burst(Cast.center(e), 1.6);
            }
         });
         c.shock(at, 18.0);
         c.shake(at, 1.6);
         c.impact(at);
         c.sound(at, SoundEvents.WARDEN_SONIC_BOOM, 3.0, 0.6);
         c.sound(at, SoundEvents.BELL_BLOCK, 3.0, 0.5);
      });
      c.sound(c.eye, SoundEvents.BELL_RESONATE, 2.0, 0.5);
   }

   /** Olho do Abismo: um olho abre no ceu e olha para onde voce olhar. Quem ele encara vai virando pedra. */
   private static void eye(Cast c) {
      Vec3 at = c.caster.position().add(0.0, 9.0, 0.0).subtract(flat(c.look).scale(3.0));
      Map<LivingEntity, Integer> seen = new HashMap<>();
      Live l = c.live(200, at, x -> {
         c.follow();
         Vec3 to = c.aim(48.0);
         x.moveTo(at, to.subtract(at).normalize());
         if (x.age < 16) {
            return;
         }

         if (x.age % 4 == 0) {
            c.fx(FxMsg.CIRCLE, c.floor(to).add(0.0, 0.1, 0.0)).size(2.8).p(9).life(8).send(c.level);
            for (LivingEntity e : c.living(to, 3.2)) {
               int n = seen.merge(e, 1, Integer::sum);
               c.poke(e, 2.2);
               c.caster.heal(0.3F);
               Touch.slow(e, 20, Math.min(5, n / 2));
               if (n == 12) {
                  c.hit(e, 20.0);
                  Touch.crystals(c, e.position(), 7, 1.2, 2.8, Rune.SANGUE);
                  c.burst(Cast.center(e), 1.8);
                  c.impact(Cast.center(e));
                  c.sound(e.position(), SoundEvents.WARDEN_ROAR, 0.9, 1.5);
                  seen.put(e, -6);
               }
            }
         }

         if (x.age % 30 == 0) {
            c.sound(at, SoundEvents.WARDEN_HEARTBEAT, 3.0, 0.6);
         }
      });
      l.show(c.fx(FxMsg.EYE, at).to(c.look).size(6.0).life(204));
      l.onEnd(() -> c.burst(at, 2.6));
      c.sound(at, SoundEvents.ELDER_GUARDIAN_CURSE, 1.2, 0.6);
      c.sound(at, SoundEvents.WARDEN_EMERGE, 1.2, 1.4);
   }
}
