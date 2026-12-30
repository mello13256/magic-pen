package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.spell.Particles;
import com.avisnetwork.glyphmagic.spell.ShieldManager;
import com.avisnetwork.glyphmagic.spell.Sounds;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellBlocks;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** O que cada magia faz quando e a base do feitico. */
final class Cores {
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

   private Cores() {
   }

   static void prepare(MagicCast c) {
      switch (c.core()) {
         case GRAVIDADE -> set(c, 6.0, 90);
         case SINGULARIDADE -> set(c, 8.0, 80);
         case PORTAL -> set(c, 1.4, 1200);
         case CORTE -> set(c, 24.0, 20);
         case TEMPO -> set(c, 9.0, 90);
         case RETROCESSO -> set(c, 4.0, 12);
         case ECO -> set(c, 2.0, 400);
         case POSSESSAO -> set(c, 4.0, 400);
         case FIO -> set(c, 7.0, 200);
         case TROCA -> set(c, 3.0, 12);
         case ESPELHO -> set(c, 3.0, 120);
         case ARMADILHA -> set(c, 1.5, 1);
         case PUNHO -> set(c, 2.6, 24);
         case DOMINIO -> set(c, 14.0, 300);
      }
   }

   private static void set(MagicCast c, double radius, int duration) {
      c.radius = radius;
      c.duration = duration;
   }

   static void start(MagicCast c) {
      ServerLevel level = c.level;
      int color = c.color();
      switch (c.core()) {
         case GRAVIDADE -> {
            // Conjurar de novo por cima derruba na hora o que ja estava flutuando.
            for (MagicCast other : new ArrayList<>(MagicEngine.activeCasts())) {
               if (other.core() == Spell.GRAVIDADE && other.caster == c.caster && other.level == level && other.pos.distanceTo(c.pos) < 10.0) {
                  other.done = true;
                  c.done = true;
               }
            }

            if (!c.done) {
               Fx.rune(level, c.pos, c.radius, color, c.duration);
               Fx.sphere(level, c.pos.add(0.0, 2.0, 0.0), c.radius, color, c.duration);
               SpellCaster.sound(level, c.pos, SoundEvents.BEACON_ACTIVATE, 1.4F, 0.6F);
            }
         }
         case SINGULARIDADE -> {
            c.pos = c.pos.add(0.0, 2.2, 0.0);
            Fx.hole(level, c.pos, c.radius, color, c.duration);
            SpellCaster.sound(level, c.pos, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.6F);
            SpellCaster.sound(level, c.pos, SoundEvents.PORTAL_AMBIENT, 1.5F, 0.5F);
         }
         case PORTAL -> Portals.open(c);
         case CORTE -> {
            // O silencio antes do corte.
            Vec3 flat = new Vec3(c.look.x, 0.0, c.look.z);
            c.data = flat.lengthSqr() < 1.0E-3 ? Vec3.directionFromRotation(0.0F, c.caster.getYRot()) : flat.normalize();
            c.pos = c.pos.subtract(((Vec3)c.data).scale(Math.min(12.0, horizontal(c.pos, c.caster.position()) - 1.5)));
            SpellCaster.sound(level, c.caster.position(), SoundEvents.TRIDENT_RIPTIDE_1, 0.5F, 1.9F);
            Fx.slash(level, c.pos.add(0.0, 1.5, 0.0), (Vec3)c.data, 0.6, color, 18);
         }
         case TEMPO -> {
            c.pos = c.caster.position();
            Fx.sphere(level, c.pos.add(0.0, 1.0, 0.0), c.radius, color, c.duration);
            Fx.rune(level, c.pos, c.radius, color, c.duration);
            SpellCaster.sound(level, c.pos, SoundEvents.BELL_RESONATE, 2.0F, 0.6F);
            SpellCaster.sound(level, c.pos, SoundEvents.BEACON_DEACTIVATE, 1.5F, 0.5F);
         }
         case RETROCESSO -> Rewind.go(c);
         case ECO -> {
            Echoes.give(c);
            Fx.runeOn(c.caster, 1.4, color, 40);
            SpellCaster.sound(level, c.pos, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.2F, 0.8F);
         }
         case POSSESSAO -> {
            c.target = Aim.target(c, 5.0);
            if (!Possession.enter(c, c.target)) {
               miss(c);
            }
         }
         case FIO -> {
            LivingEntity first = Aim.target(c, 6.0);
            c.target = first;
            if (first == null) {
               miss(c);
            } else {
               List<LivingEntity> near = c.living(first.position(), c.radius);
               near.sort((a, b) -> Double.compare(a.distanceToSqr(first), b.distanceToSqr(first)));
               List<LivingEntity> group = near.subList(0, Math.min(5, near.size()));
               SoulLinks.link(group, c.duration, color, 0.75F);
               for (LivingEntity e : new ArrayList<>(group)) {
                  c.hit(e, 0.0F);
               }

               SpellCaster.sound(level, first.position(), SoundEvents.CHAIN_PLACE, 1.5F, 0.7F);
               SpellCaster.sound(level, first.position(), Sounds.RESONATE, 1.2F, 0.7F);
            }
         }
         case TROCA -> {
            c.target = Aim.target(c, 5.0);
            if (c.target == null) {
               miss(c);
            } else {
               swapFates(c, c.target);
            }
         }
         case ESPELHO -> {
            ShieldManager.activate(c.caster, c.duration);
            Mirrors.give(c, c.duration, 1.0F, true);
         }
         case ARMADILHA -> {
            Traps.place(c.caster, level, c.pos, c.formula.infusions().isEmpty() ? null : c.formula, c.power);
            c.done = true;
         }
         case PUNHO -> {
            c.target = Aim.target(c, 6.0);
            if (c.target != null) {
               c.pos = Aim.ground(level, c.target.position().add(0.0, 0.3, 0.0));
            }

            Fx.rune(level, c.pos, 2.2, color, 14);
            SpellCaster.sound(level, c.pos, SoundEvents.WARDEN_DIG, 1.6F, 0.8F);
         }
         case DOMINIO -> {
            c.pos = c.caster.position();
            Fx.sphere(level, c.pos, c.radius, color, c.duration);
            Fx.rune(level, c.pos, c.radius * 0.8, color, c.duration);
            Fx.shock(level, c.pos, c.radius, color, 20);
            SpellCaster.sound(level, c.pos, SoundEvents.END_PORTAL_SPAWN, 1.5F, 0.7F);
            SpellCaster.sound(level, c.pos, SoundEvents.WITHER_SPAWN, 0.6F, 1.6F);
         }
      }
   }

   private static double horizontal(Vec3 a, Vec3 b) {
      return Mc.horizontalDistance(a.subtract(b));
   }

   private static void miss(MagicCast c) {
      Mc.actionBar(c.caster, Mc.tr("message.glyphmagic.no_target").withStyle(ChatFormatting.GRAY));
      SpellCaster.fizzle(c.level, c.caster.getEyePosition().add(c.look));
      c.done = true;
   }

   static void tick(MagicCast c) {
      ServerLevel level = c.level;
      switch (c.core()) {
         case GRAVIDADE -> {
            for (Entity e : around(c, c.pos.add(0.0, 2.0, 0.0), c.radius)) {
               lift(e, c.pos.y + 4.0 + Math.sin((c.age + e.getId() * 7) * 0.12) * 0.6);
               if (e instanceof LivingEntity l) {
                  c.hit(l, 0.0F);
               }
            }

            if (c.age % 2 == 0) {
               level.sendParticles(ParticleTypes.END_ROD, c.pos.x, c.pos.y + 0.3, c.pos.z, 3, c.radius * 0.5, 0.1, c.radius * 0.5, 0.03);
            }
         }
         case SINGULARIDADE -> pull(c);
         case CORTE -> {
            if (c.age == 16) {
               cut(c, c.pos, (Vec3)c.data, c.radius, 14.0F);
            }
         }
         case TEMPO -> {
            for (LivingEntity e : c.living(c.pos.add(0.0, 1.0, 0.0), c.radius)) {
               TimeStop.freeze(e, c.duration - c.age + 1);
               c.hit(e, 0.0F);
            }

            for (Projectile p : level.getEntitiesOfClass(Projectile.class, AABB.ofSize(c.pos, c.radius * 2.0, c.radius * 2.0, c.radius * 2.0))) {
               if (p.getOwner() != c.caster && p.position().distanceTo(c.pos) < c.radius) {
                  TimeStop.freeze(p, c.duration - c.age + 1);
               }
            }

            if (c.age % 20 == 0) {
               SpellCaster.sound(level, c.pos, SoundEvents.LEVER_CLICK, 0.7F, c.age % 40 == 0 ? 0.6F : 0.8F);
            }
         }
         case ECO -> {
            if (!Echoes.has(c.caster)) {
               c.done = true;
            } else if (c.age % 5 == 0) {
               Vec3 back = c.caster.position().subtract(c.caster.getLookAngle().multiply(1.2, 0.0, 1.2));
               level.sendParticles(ParticleTypes.SQUID_INK, back.x, back.y + 1.0, back.z, 3, 0.15, 0.5, 0.15, 0.0);
            }
         }
         case POSSESSAO -> {
            if (!Possession.isHosted(c.caster)) {
               c.done = true;
            }
         }
         case PUNHO -> {
            if (c.age == 6) {
               punch(c);
            }
         }
         case DOMINIO -> domain(c);
         default -> {
         }
      }
   }

   static void end(MagicCast c) {
      ServerLevel level = c.level;
      switch (c.core()) {
         case GRAVIDADE -> {
            if (c.age == 0) {
               return;
            }

            List<Entity> up = around(c, c.pos.add(0.0, 2.0, 0.0), c.radius);
            for (Entity e : up) {
               slam(e);
            }

            MagicEngine.later(5, () -> {
               Fx.shock(level, c.pos, c.radius, c.color(), 14);
               SpellCaster.sound(level, c.pos, SoundEvents.ANVIL_LAND, 1.0F, 0.5F);
               for (Entity e : up) {
                  if (e instanceof LivingEntity l) {
                     c.hit(l, 10.0F);
                  }
               }
            });
         }
         case SINGULARIDADE -> {
            float swallowed = Math.min(12.0F, c.counter * 0.6F);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.pos.x, c.pos.y, c.pos.z, 1, 0.0, 0.0, 0.0, 0.0);
            Fx.shock(level, c.pos, c.radius, c.color(), 16);
            SpellCaster.sound(level, c.pos, SoundEvents.WARDEN_SONIC_BOOM, 2.0F, 0.7F);
            for (LivingEntity e : c.living(c.pos, 6.0)) {
               c.hit(e, 8.0F + swallowed);
               push(e, c.pos, 1.3);
            }
         }
         case POSSESSAO -> Possession.leave(c.caster);
         case ESPELHO -> SpellCaster.sound(level, c.caster.position(), SoundEvents.GLASS_BREAK, 0.8F, 0.8F);
         case TEMPO -> SpellCaster.sound(level, c.pos, SoundEvents.BELL_BLOCK, 1.5F, 1.2F);
         case DOMINIO -> {
            Fx.shock(level, c.pos, c.radius, c.color(), 14);
            SpellCaster.sound(level, c.pos, SoundEvents.GLASS_BREAK, 2.0F, 0.5F);
         }
         default -> {
         }
      }
   }

   // ---- Gravidade ----

   private static List<Entity> around(MagicCast c, Vec3 at, double r) {
      List<Entity> out = new ArrayList<>();
      for (Entity e : c.level.getEntities((Entity)null, AABB.ofSize(at, r * 2.0, r * 2.0, r * 2.0), e -> loose(c, e))) {
         if (e.position().distanceTo(at) <= r + 1.0) {
            out.add(e);
         }
      }

      return out;
   }

   private static boolean loose(MagicCast c, Entity e) {
      return e instanceof LivingEntity ? c.canAffect(e) : e instanceof ItemEntity || e instanceof Projectile p && p.getOwner() != c.caster;
   }

   static void lift(Entity e, double y) {
      Vec3 v = e.getDeltaMovement();
      double up = Math.max(-0.12, Math.min(0.32, (y - e.getY()) * 0.12));
      e.setDeltaMovement(v.x * 0.85, up + 0.04, v.z * 0.85);
      Mc.resetFallDistance(e);
      e.hurtMarked = true;
   }

   static void slam(Entity e) {
      e.setDeltaMovement(0.0, -2.4, 0.0);
      e.hurtMarked = true;
   }

   static void push(Entity e, Vec3 from, double strength) {
      Vec3 d = Aim.center(e).subtract(from);
      d = d.lengthSqr() < 1.0E-3 ? UP : d.normalize();
      e.setDeltaMovement(d.x * strength, 0.35 + d.y * strength * 0.5, d.z * strength);
      e.hurtMarked = true;
   }

   // ---- Singularidade ----

   private static void pull(MagicCast c) {
      ServerLevel level = c.level;
      for (Entity e : around(c, c.pos, c.radius)) {
         drag(e, c.pos, 0.42);
         double d = Aim.center(e).distanceTo(c.pos);
         if (e instanceof LivingEntity l) {
            if (d < 2.4 && c.age % 10 == 0) {
               c.hit(l, 4.0F);
               c.counter++;
            }
         } else if (d < 1.2 && e instanceof Projectile) {
            e.discard();
            c.counter++;
         }
      }

      if (c.age % 2 == 0 && c.counter < 200 && GlyphConfig.griefing()) {
         for (int i = 0; i < 4; i++) {
            Vec3 d = SpellCaster.randomInCone(level, UP.scale(-1.0), 95.0);
            BlockPos p = Mc.pos(c.pos.add(d.scale(1.5 + level.random.nextDouble() * (c.radius - 2.5))));
            BlockState s = level.getBlockState(p);
            float hard = s.getDestroySpeed(level, p);
            if (!s.isAir() && s.getFluidState().isEmpty() && hard >= 0.0F && hard <= 0.8F) {
               if (SpellBlocks.change(level, p, Blocks.AIR.defaultBlockState(), c.caster, false, 300, new int[]{1})) {
                  Debris.fly(level, p, s, c.pos);
                  c.counter++;
               }
            }
         }
      }

      if (c.age % 20 == 0) {
         SpellCaster.sound(level, c.pos, SoundEvents.WARDEN_HEARTBEAT, 2.0F, 0.6F);
      }
   }

   static void drag(Entity e, Vec3 to, double strength) {
      Vec3 d = to.subtract(Aim.center(e));
      double len = d.length();
      if (len > 0.4) {
         Vec3 v = d.scale(strength / len * Math.min(1.0, 0.35 + 2.5 / len));
         e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(v));
      } else {
         e.setDeltaMovement(Vec3.ZERO);
      }

      Mc.resetFallDistance(e);
      e.hurtMarked = true;
   }

   // ---- Corte ----

   static void cut(MagicCast c, Vec3 from, Vec3 dir, double length, float damage) {
      ServerLevel level = c.level;
      Fx.slash(level, from.add(0.0, 1.5, 0.0), dir, length, c.color(), 14);
      SpellCaster.sound(level, from, SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
      SpellCaster.sound(level, from, Sounds.TRIDENT_THUNDER, 0.8F, 1.7F);
      Vec3 mid = from.add(dir.scale(length / 2.0)).add(0.0, 1.5, 0.0);
      for (LivingEntity e : c.living(mid, length / 2.0 + 3.0)) {
         Vec3 rel = Aim.center(e).subtract(from);
         double along = rel.dot(dir);
         double side = Math.abs(rel.x * dir.z - rel.z * dir.x);
         if (along > -1.0 && along < length + 1.0 && side < 1.3 + e.getBbWidth() / 2.0 && Math.abs(rel.y - 1.5) < 6.0) {
            c.hit(e, damage);
            Vec3 p = Aim.center(e);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 3, 0.3, 0.3, 0.3, 0.0);
         }
      }

      if (GlyphConfig.griefing()) {
         int[] budget = new int[]{90};
         for (double d = 1.0; d <= length; d += 0.7) {
            for (int y = 0; y < 5; y++) {
               BlockPos p = Mc.pos(from.add(dir.scale(d)).add(0.0, y + 0.2, 0.0));
               BlockState s = level.getBlockState(p);
               float hard = s.getDestroySpeed(level, p);
               if (!s.isAir() && s.getFluidState().isEmpty() && hard >= 0.0F && hard <= 3.0F) {
                  SpellBlocks.change(level, p, Blocks.AIR.defaultBlockState(), c.caster, false, 240, budget);
               }
            }
         }
      }
   }

   // ---- Troca de Destino ----

   private static void swapFates(MagicCast c, LivingEntity t) {
      ServerPlayer p = c.caster;
      float mine = p.getHealth() / p.getMaxHealth();
      float theirs = t.getHealth() / t.getMaxHealth();
      float wanted = Math.max(1.0F, t.getMaxHealth() * mine);
      // Chefes perdem no maximo 40 de vida por troca.
      if (t.getMaxHealth() > 100.0F) {
         wanted = Math.max(wanted, t.getHealth() - 40.0F);
      }

      List<MobEffectInstance> a = copy(p);
      List<MobEffectInstance> b = copy(t);
      p.removeAllEffects();
      t.removeAllEffects();
      a.forEach(t::addEffect);
      b.forEach(p::addEffect);
      c.hit(t, 1.0F);
      if (t.isAlive()) {
         t.setHealth(Math.min(t.getMaxHealth(), wanted));
      }

      p.setHealth(Math.max(1.0F, p.getMaxHealth() * theirs));
      Fx.link(p, t, c.color(), 24);
      Fx.sphere(c.level, Aim.center(t), 1.6, c.color(), 14);
      Fx.sphere(c.level, Aim.center(p), 1.6, c.color(), 14);
      SpellCaster.sound(c.level, p.position(), SoundEvents.TOTEM_USE, 0.7F, 0.6F);
      SpellCaster.sound(c.level, t.position(), SoundEvents.WITHER_HURT, 0.8F, 0.7F);
   }

   private static List<MobEffectInstance> copy(LivingEntity e) {
      List<MobEffectInstance> l = new ArrayList<>();
      for (MobEffectInstance i : e.getActiveEffects()) {
         l.add(new MobEffectInstance(i));
      }

      return l;
   }

   // ---- Punho da Terra ----

   private static void punch(MagicCast c) {
      ServerLevel level = c.level;
      BlockPos below = Mc.pos(c.pos.add(0.0, -0.4, 0.0));
      for (int i = 0; i < 4 && level.getBlockState(below).isAir(); i++) {
         below = below.below();
      }

      BlockState s = level.getBlockState(below);
      if (s.isAir() || !s.getFluidState().isEmpty()) {
         s = Blocks.STONE.defaultBlockState();
      }

      Debris.fist(level, c.pos, s, c.caster.getYRot());
      SpellCaster.sound(level, c.pos, s.getSoundType().getBreakSound(), 2.0F, 0.5F);
      SpellCaster.sound(level, c.pos, SoundEvents.GENERIC_EXPLODE, 0.8F, 0.7F);
      Fx.shock(level, c.pos, 4.0, c.color(), 10);
      // A mao tem uns 4 blocos de altura e alcanca quem ainda esta caindo de um golpe anterior.
      for (LivingEntity e : c.living(c.pos.add(0.0, 3.0, 0.0), c.radius + 4.0)) {
         double up = e.getY() - c.pos.y;
         if (up > -2.0 && up < 6.5 && horizontal(e.position(), c.pos) <= c.radius + e.getBbWidth() / 2.0) {
            c.hit(e, 8.0F + hardness(s, level, below));
            e.setDeltaMovement(e.getDeltaMovement().x * 0.3, up > 3.0 ? 0.75 : 1.05, e.getDeltaMovement().z * 0.3);
            e.hurtMarked = true;
         }
      }
   }

   /** Areia soma pouco, pedra soma bem, obsidiana soma o maximo. */
   static float hardness(BlockState s, ServerLevel level, BlockPos p) {
      float h = s.getDestroySpeed(level, p);
      return h < 0.0F ? 14.0F : Math.min(14.0F, 4.0F * (float)Math.sqrt(h));
   }

   // ---- Dominio ----

   static boolean insideOwnDomain(ServerPlayer p) {
      for (MagicCast c : MagicEngine.activeCasts()) {
         if (c.core() == Spell.DOMINIO && c.caster == p && c.level == p.level() && p.position().distanceTo(c.pos) <= c.radius) {
            return true;
         }
      }

      return false;
   }

   private static void domain(MagicCast c) {
      if (c.age % 60 == 1) {
         c.touched.clear();
      }

      if (c.age < 60 || c.age % 20 == 0) {
         for (LivingEntity e : c.living(c.pos, c.radius - 0.5)) {
            Seals.keep(c, e);
            c.hit(e, 0.0F);
         }
      }

      if (c.age % 60 == 0) {
         SpellCaster.sound(c.level, c.pos, SoundEvents.BEACON_AMBIENT, 2.0F, 0.5F);
      }
   }

   // usado por Retrocesso e Portal
   static void blink(ServerPlayer p, Vec3 to) {
      p.stopRiding();
      McServer.teleport(p, to.x, to.y, to.z);
      Mc.resetFallDistance(p);
      p.serverLevel().sendParticles(Particles.SPARK, to.x, to.y + 1.0, to.z, 20, 0.3, 0.6, 0.3, 0.1);
   }
}
