package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Summons {
   private static final String UNTIL = "glyphcast_summon_until=";
   private static final String OWNER = "glyphcast_summon_owner=";
   private static final String ALLY = "glyphcast_summon_ally";
   private static final double SEARCH = 16.0;
   private static final Map<UUID, List<Entity>> ALIVE = new HashMap();

   private Summons() {
   }

   public static int alive(UUID owner) {
      List<Entity> list = (List<Entity>)ALIVE.get(owner);
      if (list == null) {
         return 0;
      }

      Iterator<Entity> it = list.iterator();

      while (it.hasNext()) {
         if (!((Entity)it.next()).m_6084_()) {
            it.remove();
         }
      }

      return list.size();
   }

   static void mark(Mob mob, ServerPlayer owner, boolean ally, long until) {
      mob.m_20049_("glyphcast_summon_until=" + until);
      mob.m_20049_("glyphcast_summon_owner=" + owner.m_20148_());
      if (ally) {
         mob.m_20049_("glyphcast_summon_ally");
         if (mob instanceof TamableAnimal) {
            ((TamableAnimal)mob).m_21828_(owner);
         }
      }

      ((List)ALIVE.computeIfAbsent(owner.m_20148_(), k -> new ArrayList())).add(mob);
   }

   private static String tag(Entity e, String prefix) {
      if (e == null) {
         return null;
      }

      for (String t : e.m_19880_()) {
         if (t.startsWith(prefix)) {
            return t.substring(prefix.length());
         }
      }

      return null;
   }

   public static boolean isSummon(Entity e) {
      return e instanceof Mob && !e.m_19880_().isEmpty() && tag(e, "glyphcast_summon_until=") != null;
   }

   private static boolean isAlly(Entity e) {
      return e instanceof Mob && e.m_19880_().contains("glyphcast_summon_ally");
   }

   public static boolean isAllyOf(Entity e, Player player) {
      if (!isAlly(e)) {
         return false;
      }

      String o = tag(e, "glyphcast_summon_owner=");
      return o != null && o.equals(player.m_20148_().toString());
   }

   private static Player owner(Mob mob, ServerLevel level) {
      String o = tag(mob, "glyphcast_summon_owner=");
      if (o == null) {
         return null;
      }

      try {
         return level.m_46003_(UUID.fromString(o));
      } catch (IllegalArgumentException e) {
         return null;
      }
   }

   public static void tickEntity(LivingEntity e) {
      if (e instanceof Mob && !e.m_19880_().isEmpty() && !Mc.isClientSide(Mc.level(e))) {
         String untilS = tag(e, "glyphcast_summon_until=");
         if (untilS != null) {
            Mob mob = (Mob)e;
            ServerLevel level = (ServerLevel)Mc.level(mob);

            long until;
            try {
               until = Long.parseLong(untilS);
            } catch (NumberFormatException ex) {
               until = 0L;
            }

            if (level.m_46467_() >= until) {
               vanish(level, mob);
            } else if (isAlly(mob)) {
               Player owner = owner(mob, level);
               LivingEntity target = mob.m_5448_();
               if (target != null && (owner == null ? target instanceof Player : !mayTarget(owner, target))) {
                  mob.m_6710_(null);
                  target = null;
               }

               boolean brain = brainTargets(mob);
               if (brain) {
                  LivingEntity bt = (LivingEntity)mob.m_6274_().m_21952_(MemoryModuleType.f_26372_).orElse(null);
                  if (bt != null && (owner == null ? bt instanceof Player : !mayTarget(owner, bt))) {
                     mob.m_6274_().m_21936_(MemoryModuleType.f_26372_);
                     bt = null;
                  }

                  if (target == null) {
                     target = bt;
                  }
               }

               if (owner != null && (target == null || !target.m_6084_()) && mob.f_19797_ % 10 == 0) {
                  LivingEntity pick = null;
                  LivingEntity attacker = owner.m_21188_();
                  if (attacker != null && attacker.m_6084_() && mayTarget(owner, attacker) && attacker.m_20280_(mob) < 1024.0) {
                     pick = attacker;
                  } else {
                     LivingEntity hit = owner.m_21214_();
                     if (hit != null && hit.m_6084_() && mayTarget(owner, hit) && hit.m_20280_(mob) < 1024.0) {
                        pick = hit;
                     }
                  }

                  if (pick == null) {
                     Vec3 c = owner.m_20182_();
                     double best = 256.0;

                     for (LivingEntity m : level.m_6443_(
                        LivingEntity.class, mob.m_20191_().m_82400_(16.0), mx -> mx instanceof Enemy && !(mx instanceof Creeper) && mx.m_6084_()
                     )) {
                        if (mayTarget(owner, m)) {
                           double d = m.m_20238_(c);
                           if (d < best) {
                              best = d;
                              pick = m;
                           }
                        }
                     }
                  }

                  if (pick != null) {
                     mob.m_6710_(pick);
                     if (brain) {
                        mob.m_6274_().m_21879_(MemoryModuleType.f_26372_, pick);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean brainTargets(Mob mob) {
      try {
         return mob.m_6274_().m_21876_(MemoryModuleType.f_26372_, MemoryStatus.REGISTERED);
      } catch (RuntimeException e) {
         return false;
      }
   }

   private static boolean mayTarget(Player owner, LivingEntity target) {
      if (target != owner && !isAllyOf(target, owner)) {
         if (target instanceof TamableAnimal && ((TamableAnimal)target).m_21830_(owner)) {
            return false;
         } else if (SpectralWolves.isSpectral(target)) {
            return false;
         } else {
            return !(target instanceof Player p) ? true : !p.m_7500_() && !p.m_5833_() && owner.m_7099_(p);
         }
      } else {
         return false;
      }
   }

   private static void vanish(ServerLevel level, Mob mob) {
      Vec3 p = mob.m_20182_();
      level.m_8767_(ParticleTypes.f_123759_, p.f_82479_, p.f_82480_ + mob.m_20206_() / 2.0F, p.f_82481_, 12, 0.3, 0.4, 0.3, 0.03);
      level.m_8767_(ParticleTypes.f_123771_, p.f_82479_, p.f_82480_ + mob.m_20206_() / 2.0F, p.f_82481_, 8, 0.3, 0.4, 0.3, 0.02);
      SpellCaster.sound(level, p, SoundEvents.f_12052_, 0.8F, 1.3F);
      mob.m_146870_();
   }

   public static boolean blocksDamage(LivingEntity target, DamageSource source) {
      Entity attacker = source.m_7639_();
      return target instanceof Player && attacker != null && isAllyOf(attacker, (Player)target);
   }

   public static void clear() {
      ALIVE.clear();
   }
}
