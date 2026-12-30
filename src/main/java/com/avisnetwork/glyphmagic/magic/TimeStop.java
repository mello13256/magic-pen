package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Congela de verdade: o mob nem recebe tick. O dano que ele levar fica guardado e cai todo de uma vez no fim. */
public final class TimeStop {
   private static final Map<Entity, Frozen> FROZEN = new HashMap<>();
   private static boolean releasing;

   private TimeStop() {
   }

   static void freeze(Entity e, int ticks) {
      if (!e.isAlive()) {
         return;
      }

      long until = e.level().getGameTime() + ticks;
      Frozen f = FROZEN.get(e);
      if (f != null) {
         f.until = Math.max(f.until, until);
         return;
      }

      f = new Frozen(e.position(), e.getDeltaMovement(), e.isNoGravity(), until);
      FROZEN.put(e, f);
      if (e instanceof Player p) {
         p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
      } else if (!(e instanceof LivingEntity)) {
         e.setNoGravity(true);
      }

      e.setDeltaMovement(Vec3.ZERO);
      e.hurtMarked = true;
      if (e instanceof LivingEntity) {
         Fx.sphere((ServerLevel)e.level(), Aim.center(e), Math.max(0.8, e.getBbHeight() * 0.6), Spell.TEMPO.color(), ticks);
      }
   }

   /** Mobs congelados pulam o proprio tick. */
   public static boolean skipsTick(LivingEntity e) {
      return !(e instanceof Player) && FROZEN.containsKey(e);
   }

   /** Verdadeiro quando o golpe foi guardado para depois. */
   static boolean onAttacked(LivingEntity e, DamageSource source, float amount) {
      Frozen f = releasing ? null : FROZEN.get(e);
      if (f == null || e instanceof Player) {
         return false;
      }

      f.stored += amount;
      f.source = source;
      Vec3 p = Aim.center(e);
      ((ServerLevel)e.level()).sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 8, 0.3, 0.4, 0.3, 0.05);
      SpellCaster.sound((ServerLevel)e.level(), p, SoundEvents.NOTE_BLOCK_CHIME, 0.8F, Math.min(2.0F, 0.6F + f.stored * 0.04F));
      return true;
   }

   static void tick() {
      for (Entity e : new ArrayList<>(FROZEN.keySet())) {
         Frozen f = FROZEN.get(e);
         if (e.isRemoved()) {
            FROZEN.remove(e);
         } else if (e.level().getGameTime() >= f.until) {
            release(e);
         } else {
            e.setDeltaMovement(Vec3.ZERO);
            if (!(e instanceof Player) && e.position().distanceToSqr(f.pos) > 0.01) {
               // Algo empurrou ou teleportou: vale o lugar novo.
               f.pos = e.position();
            }
         }
      }
   }

   static void release(Entity e) {
      Frozen f = FROZEN.remove(e);
      if (f == null || e.isRemoved()) {
         return;
      }

      if (!(e instanceof LivingEntity)) {
         e.setNoGravity(f.noGravity);
         e.setDeltaMovement(f.velocity);
         e.hurtMarked = true;
      } else if (f.stored > 0.0F) {
         LivingEntity l = (LivingEntity)e;
         ServerLevel level = (ServerLevel)e.level();
         Vec3 p = Aim.center(e);
         level.sendParticles(ParticleTypes.EXPLOSION, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.0);
         SpellCaster.sound(level, p, SoundEvents.GLASS_BREAK, 1.2F, 0.7F);
         Mc.resetFallDistance(l);
         releasing = true;
         try {
            l.invulnerableTime = 0;
            l.hurt(f.source, f.stored);
         } finally {
            releasing = false;
         }
      }
   }

   static void releaseAll() {
      new ArrayList<>(FROZEN.keySet()).forEach(TimeStop::release);
   }

   static void clear() {
      FROZEN.clear();
   }

   private static final class Frozen {
      Vec3 pos;
      final Vec3 velocity;
      final boolean noGravity;
      long until;
      float stored;
      DamageSource source;

      Frozen(Vec3 pos, Vec3 velocity, boolean noGravity, long until) {
         this.pos = pos;
         this.velocity = velocity;
         this.noGravity = noGravity;
         this.until = until;
      }
   }
}
