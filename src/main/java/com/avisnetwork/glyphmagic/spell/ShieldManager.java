package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.network.ShieldSyncMessage;
import com.avisnetwork.glyphmagic.platform.Platform;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

public final class ShieldManager {
   public static final int DURATION = 160;
   public static final double RADIUS = 1.7;
   private static final Map<UUID, Integer> ACTIVE = new HashMap();

   private ShieldManager() {
   }

   public static void activate(ServerPlayer player) {
      activate(player, 160);
   }

   public static void activate(ServerPlayer player, int ticks) {
      ACTIVE.put(player.m_20148_(), ticks);
      sync(player, ticks);
      ServerLevel level = Mc.serverLevel(player);
      Vec3 c = center(player);
      SpellCaster.sound(level, c, SoundEvents.f_11736_, 1.0F, 1.5F);
      SpellCaster.sound(level, c, Sounds.RESONATE, 1.0F, 0.8F);

      for (int i = 0; i < 80; i++) {
         Vec3 d = randomUnit(level);
         level.m_8767_(
            ParticleTypes.f_123810_, c.f_82479_ + d.f_82479_ * 1.7, c.f_82480_ + d.f_82480_ * 1.7, c.f_82481_ + d.f_82481_ * 1.7, 1, 0.0, 0.0, 0.0, 0.0
         );
      }
   }

   public static boolean isShielded(Player player) {
      return ACTIVE.containsKey(player.m_20148_());
   }

   public static int ticksLeft(Player player) {
      Integer left = (Integer)ACTIVE.get(player.m_20148_());
      return left == null ? 0 : left;
   }

   private static Vec3 center(Entity e) {
      return e.m_20182_().m_82520_(0.0, e.m_20206_() / 2.0F, 0.0);
   }

   private static void sync(ServerPlayer player, int ticks) {
      Platform.get().sendToTrackingAndSelf(player, new ShieldSyncMessage(player.m_19879_(), ticks));
   }

   public static void tickPlayer(ServerPlayer player) {
      Integer left = (Integer)ACTIVE.get(player.m_20148_());
      if (left != null) {
         if (left > 0 && player.m_6084_()) {
            ACTIVE.put(player.m_20148_(), left - 1);
            ServerLevel level = Mc.serverLevel(player);
            Vec3 c = center(player);
            if (player.f_19797_ % 3 == 0) {
               for (int i = 0; i < 4; i++) {
                  Vec3 d = randomUnit(level);
                  level.m_8767_(
                     Mc.dust(Spell.SHIELD.color(), 0.8F),
                     c.f_82479_ + d.f_82479_ * 1.7,
                     c.f_82480_ + d.f_82480_ * 1.7,
                     c.f_82481_ + d.f_82481_ * 1.7,
                     1,
                     0.0,
                     0.0,
                     0.0,
                     0.0
                  );
               }
            }

            for (Projectile p : level.m_45976_(Projectile.class, player.m_20191_().m_82400_(4.2))) {
               if (p.m_19749_() != player) {
                  Vec3 v = p.m_20184_();
                  if (!(v.m_82556_() < 0.01)) {
                     Vec3 rel = p.m_20182_().m_82520_(0.0, p.m_20206_() / 2.0F, 0.0).m_82546_(c);
                     double dist = rel.m_82553_();
                     if (!(dist > 2.9)) {
                        Vec3 n = dist < 0.001 ? new Vec3(0.0, 1.0, 0.0) : rel.m_82490_(1.0 / dist);
                        if (!(v.m_82526_(n) >= 0.0)) {
                           Vec3 reflected = v.m_82546_(n.m_82490_(2.0 * v.m_82526_(n))).m_82490_(0.6);
                           p.m_20256_(reflected);
                           if (p instanceof AbstractHurtingProjectile) {
                              ProjectileCompat.reflectPower((AbstractHurtingProjectile)p, n);
                           }

                           p.m_5602_(player);
                           p.f_19864_ = true;
                           p.f_19812_ = true;
                           Vec3 at = c.m_82549_(n.m_82490_(1.7));
                           level.m_8767_(Particles.SPARK, at.f_82479_, at.f_82480_, at.f_82481_, 10, 0.1, 0.1, 0.1, 0.2);
                           SpellCaster.sound(level, at, SoundEvents.f_12346_, 0.9F, 1.4F);
                        }
                     }
                  }
               }
            }

            if (player.f_19797_ % 4 == 0) {
               for (Mob mob : level.m_45976_(Mob.class, player.m_20191_().m_82400_(2.3))) {
                  if ((!(mob instanceof TamableAnimal) || !((TamableAnimal)mob).m_21830_(player)) && !mob.m_20365_(player)) {
                     Vec3 rel = mob.m_20182_().m_82546_(player.m_20182_());
                     if (!(Mc.horizontalDistanceSqr(rel) > 6.76F)) {
                        Mc.knockback(mob, 0.9, player.m_20185_() - mob.m_20185_(), player.m_20189_() - mob.m_20189_());
                        mob.f_19864_ = true;
                        Vec3 at = center(mob);
                        level.m_8767_(ParticleTypes.f_123810_, at.f_82479_, at.f_82480_, at.f_82481_, 6, 0.2, 0.2, 0.2, 0.08);
                        SpellCaster.sound(level, at, Sounds.AMETHYST_HIT, 0.8F, 1.6F);
                     }
                  }
               }
            }
         } else {
            end(player);
         }
      }
   }

   private static void end(ServerPlayer player) {
      ACTIVE.remove(player.m_20148_());
      sync(player, 0);
      SpellCaster.sound(Mc.serverLevel(player), center(player), SoundEvents.f_11738_, 0.8F, 1.5F);
   }

   public static boolean blocksDamage(Entity target, DamageSource source) {
      if (target instanceof ServerPlayer && isShielded((ServerPlayer)target) && Mc.isProjectile(source)) {
         ServerPlayer player = (ServerPlayer)target;
         Vec3 c = center(player);
         Mc.serverLevel(player).m_8767_(Particles.SPARK, c.f_82479_, c.f_82480_, c.f_82481_, 12, 0.6, 0.6, 0.6, 0.2);
         return true;
      } else {
         return false;
      }
   }

   public static void onStartTracking(Entity target, ServerPlayer watcher) {
      if (target instanceof ServerPlayer) {
         Integer left = (Integer)ACTIVE.get(target.m_20148_());
         if (left != null && left > 0) {
            Platform.get().sendToPlayer(watcher, new ShieldSyncMessage(target.m_19879_(), left));
         }
      }
   }

   public static void onDeathOrDimensionChange(Entity e) {
      if (e instanceof ServerPlayer && ACTIVE.containsKey(e.m_20148_())) {
         end((ServerPlayer)e);
      }
   }

   public static void forget(UUID id) {
      ACTIVE.remove(id);
   }

   public static void clear() {
      ACTIVE.clear();
   }

   private static Vec3 randomUnit(ServerLevel level) {
      double z = level.m_213780_().m_188500_() * 2.0 - 1.0;
      double a = level.m_213780_().m_188500_() * Math.PI * 2.0;
      double r = Math.sqrt(1.0 - z * z);
      return new Vec3(r * Math.cos(a), z, r * Math.sin(a));
   }
}
