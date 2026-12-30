package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/** Mobs hipnotizados atacam os outros mobs em vez do jogador. */
final class Charm {
   private static final Map<Mob, Spellbound> BOUND = new HashMap<>();

   private Charm() {
   }

   static void charm(Mob m, ServerPlayer owner, int ticks) {
      BOUND.put(m, new Spellbound(owner, m.level().getGameTime() + ticks));
      m.setTarget(null);
      Fx.runeOn(m, 0.9, Spell.POSSESSAO.color(), ticks);
   }

   static void tick() {
      BOUND.entrySet().removeIf(e -> {
         Mob m = e.getKey();
         if (!m.isAlive()) {
            return true;
         }

         if (m.level().getGameTime() > e.getValue().until) {
            m.setTarget(null);
            return true;
         }

         LivingEntity t = m.getTarget();
         if (m.tickCount % 10 == 0 && (t == null || !t.isAlive() || t == e.getValue().owner || BOUND.containsKey(t))) {
            m.setTarget(prey(m, e.getValue().owner));
         }

         return false;
      });
   }

   private static LivingEntity prey(Mob m, ServerPlayer owner) {
      LivingEntity best = null;
      for (LivingEntity e : m.level().getEntitiesOfClass(LivingEntity.class, m.getBoundingBox().inflate(16.0), e -> e instanceof Enemy)) {
         if (e != m && e.isAlive() && !BOUND.containsKey(e) && !SpellCaster.isFriendly(owner, e) && (best == null || e.distanceToSqr(m) < best.distanceToSqr(m))) {
            best = e;
         }
      }

      return best;
   }

   static void clear() {
      BOUND.clear();
   }

   private record Spellbound(ServerPlayer owner, long until) {
   }
}
