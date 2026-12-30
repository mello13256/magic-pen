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
         if (!((Entity)it.next()).isAlive()) {
            it.remove();
         }
      }

      return list.size();
   }

   static void mark(Mob mob, ServerPlayer owner, boolean ally, long until) {
      mob.addTag("glyphcast_summon_until=" + until);
      mob.addTag("glyphcast_summon_owner=" + owner.getUUID());
      if (ally) {
         mob.addTag("glyphcast_summon_ally");
         if (mob instanceof TamableAnimal) {
            ((TamableAnimal)mob).tame(owner);
         }
      }

      ((List)ALIVE.computeIfAbsent(owner.getUUID(), k -> new ArrayList())).add(mob);
   }

   private static String tag(Entity e, String prefix) {
      if (e == null) {
         return null;
      }

      for (String t : e.getTags()) {
         if (t.startsWith(prefix)) {
            return t.substring(prefix.length());
         }
      }

      return null;
   }

   public static boolean isSummon(Entity e) {
      return e instanceof Mob && !e.getTags().isEmpty() && tag(e, "glyphcast_summon_until=") != null;
   }

   private static boolean isAlly(Entity e) {
      return e instanceof Mob && e.getTags().contains("glyphcast_summon_ally");
   }

   public static boolean isAllyOf(Entity e, Player player) {
      if (!isAlly(e)) {
         return false;
      }

      String o = tag(e, "glyphcast_summon_owner=");
      return o != null && o.equals(player.getUUID().toString());
   }

   private static Player owner(Mob mob, ServerLevel level) {
      String o = tag(mob, "glyphcast_summon_owner=");
      if (o == null) {
         return null;
      }

      try {
         return level.getPlayerByUUID(UUID.fromString(o));
      } catch (IllegalArgumentException e) {
         return null;
      }
   }

   public static void tickEntity(LivingEntity e) {
      if (e instanceof Mob && !e.getTags().isEmpty() && !Mc.isClientSide(Mc.level(e))) {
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

            if (level.getGameTime() >= until) {
               vanish(level, mob);
            } else if (isAlly(mob)) {
               Player owner = owner(mob, level);
               LivingEntity target = mob.getTarget();
               if (target != null && (owner == null ? target instanceof Player : !mayTarget(owner, target))) {
                  mob.setTarget(null);
                  target = null;
               }

               boolean brain = brainTargets(mob);
               if (brain) {
                  LivingEntity bt = (LivingEntity)mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
                  if (bt != null && (owner == null ? bt instanceof Player : !mayTarget(owner, bt))) {
                     mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                     bt = null;
                  }

                  if (target == null) {
                     target = bt;
                  }
               }

               if (owner != null && (target == null || !target.isAlive()) && mob.tickCount % 10 == 0) {
                  LivingEntity pick = null;
                  LivingEntity attacker = owner.getLastHurtByMob();
                  if (attacker != null && attacker.isAlive() && mayTarget(owner, attacker) && attacker.distanceToSqr(mob) < 1024.0) {
                     pick = attacker;
                  } else {
                     LivingEntity hit = owner.getLastHurtMob();
                     if (hit != null && hit.isAlive() && mayTarget(owner, hit) && hit.distanceToSqr(mob) < 1024.0) {
                        pick = hit;
                     }
                  }

                  if (pick == null) {
                     Vec3 c = owner.position();
                     double best = 256.0;

                     for (LivingEntity m : level.getEntitiesOfClass(
                        LivingEntity.class, mob.getBoundingBox().inflate(16.0), mx -> mx instanceof Enemy && !(mx instanceof Creeper) && mx.isAlive()
                     )) {
                        if (mayTarget(owner, m)) {
                           double d = m.distanceToSqr(c);
                           if (d < best) {
                              best = d;
                              pick = m;
                           }
                        }
                     }
                  }

                  if (pick != null) {
                     mob.setTarget(pick);
                     if (brain) {
                        mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, pick);
                     }
                  }
               }
            }
         }
      }
   }

   private static boolean brainTargets(Mob mob) {
      try {
         return mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED);
      } catch (RuntimeException e) {
         return false;
      }
   }

   private static boolean mayTarget(Player owner, LivingEntity target) {
      if (target != owner && !isAllyOf(target, owner)) {
         if (target instanceof TamableAnimal && ((TamableAnimal)target).isOwnedBy(owner)) {
            return false;
         } else if (SpectralWolves.isSpectral(target)) {
            return false;
         } else {
            return !(target instanceof Player p) ? true : !p.isCreative() && !p.isSpectator() && owner.canHarmPlayer(p);
         }
      } else {
         return false;
      }
   }

   private static void vanish(ServerLevel level, Mob mob) {
      Vec3 p = mob.position();
      level.sendParticles(ParticleTypes.POOF, p.x, p.y + mob.getBbHeight() / 2.0F, p.z, 12, 0.3, 0.4, 0.3, 0.03);
      level.sendParticles(ParticleTypes.WITCH, p.x, p.y + mob.getBbHeight() / 2.0F, p.z, 8, 0.3, 0.4, 0.3, 0.02);
      SpellCaster.sound(level, p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F, 1.3F);
      mob.discard();
   }

   public static boolean blocksDamage(LivingEntity target, DamageSource source) {
      Entity attacker = source.getEntity();
      return target instanceof Player && attacker != null && isAllyOf(attacker, (Player)target);
   }

   public static void clear() {
      ALIVE.clear();
   }
}
