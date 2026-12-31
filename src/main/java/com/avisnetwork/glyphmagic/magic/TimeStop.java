package com.avisnetwork.glyphmagic.magic;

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

/** Congela criaturas e projeteis. No tempo parado, o dano fica guardado e cai todo de uma vez. */
public final class TimeStop {
   private static final Map<Entity, Frozen> FROZEN = new HashMap<>();
   private static boolean releasing;

   private TimeStop() {
   }

   private static final class Frozen {
      Vec3 velocity;
      boolean noGravity;
      long until;
      boolean store;
      float stored;
      DamageSource source;
   }

   static boolean frozen(Entity e) {
      return FROZEN.containsKey(e);
   }

   static void freeze(Entity e, int ticks, boolean store) {
      if (!e.isAlive()) {
         return;
      }

      if (e instanceof com.avisnetwork.glyphmagic.story.Guardian || e instanceof com.avisnetwork.glyphmagic.story.Titan) {
         ticks = Math.min(ticks, 24);
      }

      long until = e.level().getGameTime() + ticks;
      Frozen f = FROZEN.get(e);
      if (f != null) {
         f.until = Math.max(f.until, until);
         f.store |= store;
         return;
      }

      f = new Frozen();
      f.velocity = e.getDeltaMovement();
      f.noGravity = e.isNoGravity();
      f.until = until;
      f.store = store;
      FROZEN.put(e, f);
      if (e instanceof Player p) {
         p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false));
      } else if (!(e instanceof LivingEntity)) {
         e.setNoGravity(true);
      }

      e.setDeltaMovement(Vec3.ZERO);
      e.hurtMarked = true;
   }

   public static boolean skipsTick(LivingEntity e) {
      return !(e instanceof Player) && FROZEN.containsKey(e);
   }

   /** Verdadeiro quando o golpe ficou guardado para depois. */
   public static boolean stores(LivingEntity e, DamageSource source, float amount) {
      Frozen f = releasing ? null : FROZEN.get(e);
      if (f == null || !f.store || e instanceof Player) {
         return false;
      }

      f.stored += amount;
      f.source = source;
      Fx.particles((ServerLevel)e.level(), ParticleTypes.CRIT, Cast.center(e), 8, 0.35, 0.05);
      Fx.sound((ServerLevel)e.level(), e.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8, Math.min(2.0F, 0.6F + f.stored * 0.03F));
      return true;
   }

   static void tick() {
      for (Entity e : new ArrayList<>(FROZEN.keySet())) {
         Frozen f = FROZEN.get(e);
         if (e.isRemoved()) {
            FROZEN.remove(e);
         } else if (e.level().getGameTime() >= f.until) {
            release(e);
         } else if (!(e instanceof Player)) {
            e.setDeltaMovement(Vec3.ZERO);
            if (e instanceof LivingEntity l && l.deathTime == 0 && l.isDeadOrDying()) {
               FROZEN.remove(e);
            }
         }
      }
   }

   static void release(Entity e) {
      Frozen f = FROZEN.remove(e);
      if (f == null || e.isRemoved()) {
         return;
      }

      if (!(e instanceof LivingEntity l)) {
         e.setNoGravity(f.noGravity);
         e.setDeltaMovement(f.velocity);
         e.hurtMarked = true;
      } else if (f.stored > 0.0F) {
         Fx.particles((ServerLevel)e.level(), ParticleTypes.EXPLOSION, Cast.center(e), 2, 0.2, 0.0);
         Fx.sound((ServerLevel)e.level(), e.position(), SoundEvents.GLASS_BREAK, 1.2, 0.7);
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
}
