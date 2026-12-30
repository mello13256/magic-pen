package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Criaturas que lutam por quem conjurou, e somem sozinhas. */
public final class Summons {
   public static final String TAG = "glyphmagic_invocado";

   private static final class Ally {
      Mob mob;
      Cast cast;
      int left;
   }

   private static final List<Ally> ALL = new ArrayList<>();

   private Summons() {
   }

   public static boolean isSummon(Entity e) {
      return e.getTags().contains(TAG);
   }

   static LivingEntity ownerOf(Entity e) {
      if (isSummon(e)) {
         for (Ally a : ALL) {
            if (a.mob == e) {
               return a.cast.caster;
            }
         }
      }

      return null;
   }

   static void add(Cast c, Mob m, Vec3 at, int ticks, double health, double damage, Rune aura) {
      m.moveTo(at.x, at.y, at.z, c.rnd.nextFloat() * 360.0F, 0.0F);
      m.addTag(TAG);
      m.setPersistenceRequired();
      m.targetSelector.removeAllGoals(g -> true);
      if (m.getAttribute(Attributes.MAX_HEALTH) != null) {
         m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
         m.setHealth((float)health);
      }

      if (m.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
         m.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage * c.power);
      }

      m.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, ticks + 20, 0, false, false));
      m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, 0, false, false));
      for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values()) {
         m.setDropChance(s, 0.0F);
      }

      c.level.addFreshEntity(m);
      Ally a = new Ally();
      a.mob = m;
      a.cast = c;
      a.left = ticks;
      ALL.add(a);
      new Fx(FxMsg.AURA, m).p(aura.style).size(1.0).color(aura.c1, c.inf != null ? c.inf.c1 : aura.c2).life(ticks).send(c.level);
   }

   static void tick() {
      for (Ally a : new ArrayList<>(ALL)) {
         if (!a.mob.isAlive() || a.cast.caster.isRemoved() || --a.left <= 0) {
            ALL.remove(a);
            vanish(a);
         } else if (a.left % 10 == 0) {
            LivingEntity t = a.mob.getTarget();
            if (t == null || !t.isAlive() || a.cast.ally(t)) {
               LivingEntity foe = a.cast.caster.getLastHurtMob();
               if (foe == null || !foe.isAlive() || a.cast.ally(foe) || foe.distanceTo(a.mob) > 24.0F) {
                  foe = null;
                  for (LivingEntity e : a.cast.nearest(a.mob.position(), 18.0)) {
                     if (e instanceof net.minecraft.world.entity.monster.Enemy || e instanceof net.minecraft.world.entity.player.Player || e == a.cast.caster.getLastHurtByMob()) {
                        foe = e;
                        break;
                     }
                  }
               }

               a.mob.setTarget(foe);
               if (foe == null && a.mob.distanceTo(a.cast.caster) > 6.0F) {
                  a.mob.getNavigation().moveTo(a.cast.caster, 1.2);
               }
            }
         }
      }
   }

   /** Golpe de um invocado: leva a carga da magia junto. */
   public static void struck(Entity by, LivingEntity e) {
      for (Ally a : ALL) {
         if (a.mob == by) {
            a.cast.impact(Cast.center(e));
            return;
         }
      }
   }

   private static void vanish(Ally a) {
      if (!a.mob.isRemoved()) {
         a.cast.burst(Cast.center(a.mob), 1.2);
         a.cast.sound(a.mob.position(), SoundEvents.SOUL_ESCAPE, 2.0, 1.2);
         a.mob.discard();
      }
   }

   static int dismiss(LivingEntity who) {
      int n = 0;
      for (Ally a : new ArrayList<>(ALL)) {
         if (a.cast.caster == who) {
            ALL.remove(a);
            vanish(a);
            n++;
         }
      }

      return n;
   }

   static void clear() {
      for (Ally a : ALL) {
         a.mob.discard();
      }

      ALL.clear();
   }
}
