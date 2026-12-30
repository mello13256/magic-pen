package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.spell.Sounds;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Runas no chao que guardam um feitico ate alguem pisar. */
final class Traps {
   private static final int LIFE = 2400;
   private static final int MAX = 6;
   private static final List<Trap> TRAPS = new ArrayList<>();

   private Traps() {
   }

   /** Formula nula = armadilha vazia, que engole a proxima magia do dono. */
   static void place(ServerPlayer owner, ServerLevel level, Vec3 at, Formula formula, float power) {
      TRAPS.removeIf(t -> t.owner == owner && t.formula == null);
      List<Trap> mine = TRAPS.stream().filter(t -> t.owner == owner).toList();
      if (mine.size() >= MAX) {
         TRAPS.remove(mine.get(0));
      }

      Trap t = new Trap(owner, level, Aim.ground(level, at.add(0.0, 0.3, 0.0)), formula, power);
      TRAPS.add(t);
      SpellCaster.sound(level, t.pos, Sounds.AMETHYST_CLUSTER_PLACE, 1.4F, 0.6F);
      Mc.actionBar(
         owner,
         (formula == null ? Mc.tr("message.glyphmagic.trap_empty") : Mc.tr("message.glyphmagic.trap_set", formula.displayName())).withStyle(ChatFormatting.GOLD)
      );
   }

   static boolean absorb(ServerPlayer p, Formula f, float power) {
      if (f.core() == Spell.ARMADILHA) {
         return false;
      }

      for (Trap t : TRAPS) {
         if (t.owner == p && t.formula == null && t.level == p.level()) {
            t.formula = f.without(Spell.ARMADILHA);
            t.power = power;
            t.age = 0;
            Fx.shock(t.level, t.pos, 2.0, t.formula.color(), 12);
            SpellCaster.sound(t.level, t.pos, Sounds.CHIME, 1.4F, 0.7F);
            Mc.actionBar(p, Mc.tr("message.glyphmagic.trap_set", t.formula.displayName()).withStyle(ChatFormatting.GOLD));
            return true;
         }
      }

      return false;
   }

   static void tick() {
      for (Trap t : new ArrayList<>(TRAPS)) {
         if (t.owner.hasDisconnected() || t.age++ > (t.formula == null ? 600 : LIFE)) {
            TRAPS.remove(t);
            continue;
         }

         if (t.age % 20 == 1) {
            Fx.rune(t.level, t.pos, 1.3, t.formula == null ? Spell.ARMADILHA.color() : t.formula.color(), 26);
         }

         if (t.formula != null && t.age > 15 && t.age % 2 == 0) {
            MagicCast probe = new MagicCast(t.owner, t.level, t.formula, t.pos, new Vec3(0.0, 0.0, 1.0), t.power);
            LivingEntity victim = Aim.nearest(probe, t.pos.add(0.0, 0.5, 0.0), 1.5);
            if (victim != null) {
               TRAPS.remove(t);
               spring(t, victim);
            }
         }
      }
   }

   private static void spring(Trap t, LivingEntity victim) {
      SpellCaster.sound(t.level, t.pos, SoundEvents.TRIPWIRE_CLICK_ON, 1.5F, 0.8F);
      Fx.shock(t.level, t.pos, 3.0, t.formula.color(), 12);
      Vec3 look = victim.position().subtract(t.owner.position());
      look = look.lengthSqr() < 1.0E-3 ? t.owner.getLookAngle() : look.normalize();
      if (t.formula.core() == Spell.ARMADILHA) {
         // Armadilha como base: ela mesma explode, com as infusoes.
         MagicCast c = new MagicCast(t.owner, t.level, t.formula, t.pos, look, t.power);
         c.radius = 4.0;
         c.duration = 40;
         for (LivingEntity e : c.living(t.pos.add(0.0, 0.5, 0.0), c.radius)) {
            c.hit(e, 8.0F);
         }

         MagicEngine.run(40, age -> {
            c.age = age;
            if (age % 10 == 0) {
               Infusions.pulse(c);
            }
         }, () -> Infusions.end(c));
      } else {
         MagicEngine.launchAt(t.owner, t.level, t.formula, t.formula.core().onCaster() && t.formula.core() != Spell.TEMPO ? t.owner.position() : t.pos, look, t.power);
      }
   }

   static void forget(UUID id) {
      TRAPS.removeIf(t -> t.owner.getUUID().equals(id));
   }

   static void clear() {
      TRAPS.clear();
   }

   private static final class Trap {
      final ServerPlayer owner;
      final ServerLevel level;
      final Vec3 pos;
      Formula formula;
      float power;
      int age;

      Trap(ServerPlayer owner, ServerLevel level, Vec3 pos, Formula formula, float power) {
         this.owner = owner;
         this.level = level;
         this.pos = pos;
         this.formula = formula;
         this.power = power;
      }
   }
}
