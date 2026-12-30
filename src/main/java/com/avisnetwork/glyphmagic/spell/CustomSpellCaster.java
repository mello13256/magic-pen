package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.custom.CustomDelivery;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.custom.OptionKind;
import com.avisnetwork.glyphmagic.custom.PartType;
import com.avisnetwork.glyphmagic.custom.SpellPart;
import com.avisnetwork.glyphmagic.custom.CustomLimits.Applied;
import com.avisnetwork.glyphmagic.entity.LightOrb;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.registry.ModContent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class CustomSpellCaster {
   private static final int MAX_BOLTS = 6;
   private static final int MAX_LIGHTS = 4;
   private static final int MAX_RAIN = 30;
   private static final int REPEAT_GAP = 10;

   private CustomSpellCaster() {
   }

   static void cast(ServerPlayer player, ServerLevel level, int index, Vec3 look, Vec3 origin) {
      CustomSpell raw = CustomSpellServer.get(player, index);
      if (raw == null) {
         if (CustomSpellServer.limitsFor(player).allowCustom) {
            Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.unknown").m_130940_(ChatFormatting.GRAY));
         } else {
            Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.disabled").m_130940_(ChatFormatting.RED));
         }

         SpellCaster.fizzle(level, origin);
      } else {
         run(player, level, raw, look, origin);
      }
   }

   static void run(ServerPlayer player, ServerLevel level, CustomSpell raw, Vec3 look, Vec3 origin) {
      CustomLimits limits = CustomSpellServer.limitsFor(player);
      if (!limits.allowCustom) {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.disabled").m_130940_(ChatFormatting.RED));
         SpellCaster.fizzle(level, origin);
      } else {
         CustomSpell clean = raw.copyWithoutDrawings();
         clean.sanitize();
         Applied applied = limits.apply(clean);
         CustomSpellCaster.Cast c = new CustomSpellCaster.Cast(player, level, applied.spell, limits, look, origin);
         if (applied.limited) {
            c.limited();
         }

         SpellCaster.burst(level, origin, c.dust(1.2F), 16, 0.15, 0.02);
         SpellCaster.burst(level, origin, c.trail, 6, 0.1, 0.02);
         SoundEvent castSound = SpellRegistry.sound(c.s.castSound);
         if (!CustomSoundServer.play(level, player, c.s.castSound, origin, SoundEvents.f_12049_, 0.8F, 1.0F)) {
            SpellCaster.sound(level, origin, castSound != null ? castSound : SoundEvents.f_12049_, 0.8F, 1.3F);
         }

         if (c.s.parts.isEmpty()) {
            SpellCaster.fizzle(level, origin);
         } else {
            deliver(c);

            for (int i = 1; i <= c.s.repeat; i++) {
               ServerScheduler.schedule(level, i * 10, () -> {
                  if (c.player.m_6084_() && Mc.level(c.player) == c.level) {
                     c.look = c.player.m_20154_();
                     c.origin = c.player.m_146892_();
                     SpellCaster.burst(c.level, c.origin, c.dust(1.0F), 8, 0.1, 0.02);
                     deliver(c);
                  }
               });
            }
         }
      }
   }

   private static void deliver(CustomSpellCaster.Cast c) {
      SpellPart shoot = c.s.shootPart();
      switch (c.s.delivery) {
         case PROJECTILE:
            projectile(c, shoot);
            break;
         case BEAM:
            beam(c, shoot);
            break;
         case SELF:
            self(c, shoot);
            break;
         case AREA:
            area(c, shoot);
            break;
         case TARGET:
            target(c, shoot);
            break;
         case RAIN:
            rain(c, shoot);
            break;
         case CONE:
            cone(c, shoot);
            break;
         case RING:
            ring(c, shoot);
      }
   }

   private static void self(CustomSpellCaster.Cast c, SpellPart shoot) {
      ServerPlayer p = c.player;
      Vec3 feet = p.m_20182_();
      Vec3 mid = feet.m_82520_(0.0, p.m_20206_() / 2.0F, 0.0);
      c.level.m_8767_(c.dust(1.4F), mid.f_82479_, mid.f_82480_, mid.f_82481_, 30, 0.5, 0.8, 0.5, 0.0);
      c.level.m_8767_(c.trail, mid.f_82479_, mid.f_82480_, mid.f_82481_, 12, 0.4, 0.6, 0.4, 0.02);
      if (shoot != null) {
         fan(c, shoot, c.origin, c.look);
      }

      List<LivingEntity> me = new ArrayList();
      me.add(p);
      effects(c, new CustomSpellCaster.Hit(feet, feet, me, null, c.s.radius, null, true, true));
   }

   private static void area(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 feet = c.player.m_20182_();
      Vec3 mid = feet.m_82520_(0.0, c.player.m_20206_() / 2.0F, 0.0);
      int r = c.s.radius;
      circle(c, feet.m_82520_(0.0, 0.15, 0.0), r, c.trail);
      expandingRings(c, feet.m_82520_(0.0, 0.15, 0.0), r);
      if (shoot != null) {
         radial(c, shoot, c.origin);
      }

      effects(c, new CustomSpellCaster.Hit(feet, feet, others(c, around(c, mid, r)), null, r, null, false, true));
   }

   private static void target(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 point = SpellCaster.raycastOrGround(c.player, c.level, c.look, c.s.range);
      if (point == null) {
         SpellCaster.fizzle(c.level, c.origin);
      } else {
         line(c, c.origin, point);
         if (shoot != null) {
            aimAt(c, shoot, point);
         }

         impact(c, point, null, c.player.m_20182_(), c.s.radius);
      }
   }

   private static void beam(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 eye = c.player.m_146892_();
      Vec3 aim = SpellCaster.crosshairTarget(c.player, c.level, c.look, c.s.range).m_82546_(c.origin);
      Vec3 dir = aim.m_82556_() < 1.0E-4 ? c.look : aim.m_82541_();
      int n = c.s.multishot;
      Set<LivingEntity> already = new HashSet();

      for (int i = 0; i < n; i++) {
         Vec3 d = spreadDir(dir, i, n, c.s.spread);
         Vec3 far = eye.m_82549_(d.m_82490_(c.s.range));
         BlockHitResult block = c.level.m_45547_(new ClipContext(eye, far, Block.COLLIDER, Fluid.NONE, c.player));
         Vec3 end = block.m_6662_() == Type.MISS ? far : block.m_82450_();
         line(c, c.origin, end);
         List<LivingEntity> hits = new ArrayList();
         double pad = 0.3 + c.s.radius * 0.05;

         for (LivingEntity e : c.level
            .m_6443_(LivingEntity.class, new AABB(eye, end).m_82400_(1.0 + pad), ex -> ex != c.player && ex.m_6084_() && !ex.m_5833_())) {
            if (!already.contains(e) && e.m_20191_().m_82400_(pad).m_82371_(eye, end).isPresent()) {
               hits.add(e);
            }
         }

         Vec3 from = eye;
         hits.sort(Comparator.comparingDouble(ex -> ex.m_20238_(from)));
         already.addAll(hits);
         if (shoot != null) {
            launch(c, shoot, c.origin, d, false);
         }

         effects(
            c,
            new CustomSpellCaster.Hit(
               end.m_82546_(d.m_82490_(0.3)), eye, hits, hits.isEmpty() ? null : (Entity)hits.get(0), Math.max(1, c.s.radius / 2), null, false, true
            )
         );
      }
   }

   private static void projectile(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 aim = SpellCaster.crosshairTarget(c.player, c.level, c.look, c.s.range).m_82546_(c.origin);
      Vec3 dir = aim.m_82556_() < 1.0E-4 ? c.look : aim.m_82541_();
      int n = c.s.multishot;

      for (int i = 0; i < n; i++) {
         Vec3 d = spreadDir(dir, i, n, c.s.spread);
         if (shoot != null) {
            launch(c, shoot, c.origin, d, true);
         } else {
            step(c, c.origin, d, 0.0, c.s.range, boltSpeed(c), c.s.radius);
         }
      }
   }

   private static void rain(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 point = SpellCaster.raycastOrGround(c.player, c.level, c.look, c.s.range);
      if (point == null) {
         SpellCaster.fizzle(c.level, c.origin);
      } else {
         line(c, c.origin, point);
         int r = Math.max(2, c.s.radius);
         circle(c, point.m_82520_(0.0, 0.2, 0.0), r, c.trail);
         int drops = Math.min(30, c.s.multishot * 3);
         BlockHitResult up = c.level
            .m_45547_(new ClipContext(point.m_82520_(0.0, 0.5, 0.0), point.m_82520_(0.0, 14.0, 0.0), Block.COLLIDER, Fluid.NONE, c.player));
         double top = up.m_6662_() == Type.MISS ? point.f_82480_ + 14.0 : Math.max(point.f_82480_ + 1.5, up.m_82450_().f_82480_ - 1.0);

         for (int i = 0; i < drops; i++) {
            int delay = i * 40 / Math.max(1, drops) + c.level.m_213780_().m_188503_(3);
            ServerScheduler.schedule(c.level, delay, () -> {
               if (c.player.m_6084_() && Mc.level(c.player) == c.level) {
                  double a = c.level.m_213780_().m_188500_() * Math.PI * 2.0;
                  double d = Math.sqrt(c.level.m_213780_().m_188500_()) * r;
                  Vec3 start = new Vec3(point.f_82479_ + Math.cos(a) * d, top - c.level.m_213780_().m_188500_() * 2.0, point.f_82481_ + Math.sin(a) * d);
                  Vec3 down = new Vec3((c.level.m_213780_().m_188500_() - 0.5) * 0.15, -1.0, (c.level.m_213780_().m_188500_() - 0.5) * 0.15).m_82541_();
                  if (shoot != null) {
                     launch(c, shoot, start, down, true);
                  } else {
                     step(c, start, down, 0.0, top - point.f_82480_ + 6.0, boltSpeed(c), Math.max(1, c.s.radius / 3));
                  }
               }
            });
         }
      }
   }

   private static void cone(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 eye = c.player.m_146892_();
      double half = Math.toRadians(15 + c.s.spread);
      double cos = Math.cos(half);
      double range = c.s.range;

      for (int i = 0; i < 60; i++) {
         Vec3 d = SpellCaster.randomInCone(c.level, c.look, 15 + c.s.spread).m_82490_(0.6 + c.level.m_213780_().m_188500_() * 0.9);
         c.level
            .m_8767_(i % 2 == 0 ? c.trail : c.dust(1.1F), c.origin.f_82479_, c.origin.f_82480_, c.origin.f_82481_, 0, d.f_82479_, d.f_82480_, d.f_82481_, 1.0);
      }

      List<LivingEntity> hits = new ArrayList();

      for (LivingEntity e : c.level.m_6443_(LivingEntity.class, c.player.m_20191_().m_82400_(range), ex -> ex != c.player && ex.m_6084_() && !ex.m_5833_())) {
         Vec3 to = e.m_20191_().m_82399_().m_82546_(eye);
         double dist = to.m_82553_();
         if (!(dist > range) && (!(dist > 1.2) || !(to.m_82541_().m_82526_(c.look) < cos))) {
            BlockHitResult wall = c.level.m_45547_(new ClipContext(eye, e.m_20191_().m_82399_(), Block.COLLIDER, Fluid.NONE, c.player));
            if (wall.m_6662_() == Type.MISS) {
               hits.add(e);
            }
         }
      }

      double reach = Math.min(range, 10.0);
      List<BlockPos> region = new ArrayList();
      BlockPos base = Mc.pos(eye);
      int ri = (int)Math.ceil(reach);

      for (int dx = -ri; dx <= ri; dx++) {
         for (int dy = -ri; dy <= ri; dy++) {
            for (int dz = -ri; dz <= ri; dz++) {
               Vec3 to = new Vec3(dx + 0.5, dy + 0.5, dz + 0.5)
                  .m_82520_(base.m_123341_() - eye.f_82479_, base.m_123342_() - eye.f_82480_, base.m_123343_() - eye.f_82481_);
               double dist = to.m_82553_();
               if (!(dist < 1.0) && !(dist > reach) && !(to.m_82541_().m_82526_(c.look) < cos)) {
                  region.add(base.m_7918_(dx, dy, dz));
               }
            }
         }
      }

      if (shoot != null) {
         fan(c, shoot, c.origin, c.look);
      }

      Vec3 center = eye.m_82549_(c.look.m_82490_(Math.min(range, reach) / 2.0));
      effects(c, new CustomSpellCaster.Hit(center, eye, hits, hits.isEmpty() ? null : (Entity)hits.get(0), c.s.radius, region, false, true));
   }

   private static void ring(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 feet = c.player.m_20182_();
      double max = Math.max(3, c.s.radius);
      double speed = 0.3 + c.s.speed * 0.1;
      Set<LivingEntity> done = new HashSet();
      if (shoot != null) {
         radial(c, shoot, c.origin);
      }

      int steps = (int)Math.ceil(max / speed);

      for (int i = 1; i <= steps; i++) {
         double r0 = (i - 1) * speed;
         double r1 = Math.min(max, i * speed);
         boolean last = i == steps;
         ServerScheduler.schedule(
            c.level,
            i,
            () -> {
               if (c.player.m_6084_() && Mc.level(c.player) == c.level) {
                  circle(c, feet.m_82520_(0.0, 0.2, 0.0), r1, r1 * 10.0 % 3.0 < 1.0 ? c.trail : null);
                  List<LivingEntity> hits = new ArrayList();

                  for (LivingEntity e : c.level
                     .m_6443_(LivingEntity.class, new AABB(feet, feet).m_82377_(r1 + 1.0, 3.0, r1 + 1.0), ex -> ex != c.player && ex.m_6084_() && !ex.m_5833_())) {
                     if (!done.contains(e)) {
                        double d = Math.sqrt(Mc.horizontalDistanceSqr(e.m_20182_().m_82546_(feet)));
                        if (d <= r1 + e.m_20205_() / 2.0F && Math.abs(e.m_20186_() - feet.f_82480_) < 3.0) {
                           hits.add(e);
                           done.add(e);
                        }
                     }
                  }

                  List<BlockPos> band = new ArrayList();
                  BlockPos fb = Mc.pos(feet);
                  int ri = (int)Math.ceil(r1);

                  for (int dx = -ri; dx <= ri; dx++) {
                     for (int dz = -ri; dz <= ri; dz++) {
                        double d = Math.sqrt(dx * dx + dz * dz);
                        if (!(d < r0) && !(d > r1)) {
                           for (int dy = -2; dy <= 1; dy++) {
                              band.add(fb.m_7918_(dx, dy, dz));
                           }
                        }
                     }
                  }

                  effects(c, new CustomSpellCaster.Hit(feet, feet, hits, null, (int)Math.ceil(r1), band, false, last));
               }
            }
         );
      }
   }

   private static double boltSpeed(CustomSpellCaster.Cast c) {
      return 0.5 + c.s.speed * 0.2;
   }

   private static void step(CustomSpellCaster.Cast c, Vec3 pos, Vec3 dir, double travelled, double range, double speed, int radius) {
      if (c.player.m_6084_() && Mc.level(c.player) == c.level) {
         double len = Math.min(speed, range - travelled);
         Vec3 next = pos.m_82549_(dir.m_82490_(len));
         BlockHitResult block = c.level.m_45547_(new ClipContext(pos, next, Block.COLLIDER, Fluid.NONE, c.player));
         Vec3 end = block.m_6662_() == Type.MISS ? next : block.m_82450_();
         AABB box = new AABB(pos, end).m_82400_(1.0);
         EntityHitResult hitEntity = ProjectileUtil.m_37287_(
            c.player,
            pos,
            end,
            box,
            e -> e != c.player && !e.m_5833_() && e.m_6087_() && e.m_6084_() && (!c.harmful || !isFriendly(c, e)),
            pos.m_82557_(end) + 1.0
         );
         Vec3 drawTo = hitEntity != null ? hitEntity.m_82450_() : end;

         for (double d = 0.0; d <= pos.m_82554_(drawTo); d += 0.35) {
            Vec3 q = pos.m_82549_(dir.m_82490_(d));
            c.level.m_8767_(c.dust(1.3F), q.f_82479_, q.f_82480_, q.f_82481_, 1, 0.02, 0.02, 0.02, 0.0);
         }

         c.level.m_8767_(c.trail, drawTo.f_82479_, drawTo.f_82480_, drawTo.f_82481_, 2, 0.05, 0.05, 0.05, 0.01);
         if (hitEntity != null) {
            Entity e = hitEntity.m_82443_();
            impact(c, e.m_20191_().m_82399_(), e, pos, radius);
         } else if (block.m_6662_() != Type.MISS) {
            impact(c, block.m_82450_().m_82546_(dir.m_82490_(0.2)), null, pos, radius);
         } else {
            double done = travelled + len;
            if (done >= range - 0.001) {
               if (c.s.has(PartType.MOVEMENT)) {
                  impact(c, next, null, pos, radius);
               } else {
                  c.level.m_8767_(ParticleTypes.f_123759_, next.f_82479_, next.f_82480_, next.f_82481_, 6, 0.1, 0.1, 0.1, 0.02);
               }
            } else {
               ServerScheduler.schedule(c.level, 1, () -> step(c, next, dir, done, range, speed, radius));
            }
         }
      }
   }

   private static void impact(CustomSpellCaster.Cast c, Vec3 point, Entity direct, Vec3 from, int radius) {
      c.level.m_8767_(c.dust(1.6F), point.f_82479_, point.f_82480_, point.f_82481_, 24, 0.3, 0.3, 0.3, 0.0);
      if (radius > 1) {
         circle(c, point.m_82520_(0.0, 0.1, 0.0), radius, c.trail);
      }

      List<LivingEntity> near = others(c, around(c, point, radius));
      if (direct instanceof LivingEntity && direct != c.player && !near.contains(direct)) {
         near.add(0, (LivingEntity)direct);
      }

      effects(c, new CustomSpellCaster.Hit(point, from, near, direct, radius, null, false, true));
   }

   private static double projectileSpeed(CustomSpellCaster.Cast c) {
      return 0.6 + c.s.speed * 0.25;
   }

   private static void fan(CustomSpellCaster.Cast c, SpellPart shoot, Vec3 from, Vec3 dir) {
      int n = c.s.multishot;

      for (int i = 0; i < n; i++) {
         launch(c, shoot, from, spreadDir(dir, i, n, c.s.spread), false);
      }
   }

   private static void radial(CustomSpellCaster.Cast c, SpellPart shoot, Vec3 from) {
      int n = c.s.multishot;
      double base = Math.toRadians(c.player.m_146908_());

      for (int i = 0; i < n; i++) {
         double a = base + i * Math.PI * 2.0 / n;
         launch(c, shoot, from, new Vec3(-Math.sin(a), 0.08, Math.cos(a)).m_82541_(), false);
      }
   }

   private static void aimAt(CustomSpellCaster.Cast c, SpellPart shoot, Vec3 point) {
      Vec3 d = point.m_82546_(c.origin);
      fan(c, shoot, c.origin, d.m_82556_() < 1.0E-4 ? c.look : d.m_82541_());
   }

   private static boolean launch(CustomSpellCaster.Cast c, SpellPart shoot, Vec3 from, Vec3 dir, boolean carrier) {
      EntityType<?> type = SpellRegistry.entity(shoot.id);
      if (type == null) {
         return false;
      }

      if (c.projectilesLeft <= 0) {
         c.limited();
         return false;
      }

      Entity e;
      try {
         e = Mc.create((EntityType<Entity>)type, c.level);
      } catch (RuntimeException ex) {
         return false;
      }

      if (!(e instanceof Projectile p)) {
         return false;
      } else {
         float yaw = (float)Math.toDegrees(Math.atan2(-dir.f_82479_, dir.f_82481_));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dir.f_82480_))));
         Mc.moveTo(p, from.f_82479_, from.f_82480_ - p.m_20206_() / 2.0F, from.f_82481_, yaw, pitch);
         p.m_5602_(c.player);
         p.m_6686_(dir.f_82479_, dir.f_82480_, dir.f_82481_, (float)projectileSpeed(c), 0.0F);
         if (p instanceof AbstractHurtingProjectile h) {
            h.f_36813_ = dir.f_82479_ * 0.1;
            h.f_36814_ = dir.f_82480_ * 0.1;
            h.f_36815_ = dir.f_82481_ * 0.1;
         }

         if (p instanceof AbstractArrow) {
            ((AbstractArrow)p).f_36705_ = Pickup.DISALLOWED;
         }

         if (p instanceof WitherSkull && shoot.mode == 1) {
            ((WitherSkull)p).m_37629_(true);
         }

         if (!c.level.m_7967_(p)) {
            return false;
         }

         c.projectilesLeft--;
         if (carrier && c.s.parts.size() > 1) {
            track(c, p, 0, p.m_20182_(), 0);
         }

         return true;
      }
   }

   private static void track(CustomSpellCaster.Cast c, Entity proj, int age, Vec3 last, int still) {
      ServerScheduler.schedule(
         c.level,
         1,
         () -> {
            boolean gone = !proj.m_6084_();
            Vec3 pos = gone ? last : proj.m_20182_();
            int st = !gone && pos.m_82557_(last) < 9.0E-4 ? still + 1 : 0;
            if (!gone && st < 2 && age <= 200) {
               track(c, proj, age + 1, pos, st);
            } else {
               Entity hit = null;
               double best = 4.84F;

               for (LivingEntity e : c.level
                  .m_6443_(LivingEntity.class, new AABB(pos, pos).m_82400_(2.2), ex -> ex != c.player && ex.m_6084_() && !ex.m_5833_())) {
                  double d = e.m_20191_().m_82399_().m_82557_(pos);
                  if (d < best) {
                     best = d;
                     hit = e;
                  }
               }

               impact(c, pos, hit, c.origin, Math.max(1, c.s.delivery == CustomDelivery.RAIN ? c.s.radius / 3 : c.s.radius));
               if (!gone && (proj instanceof AbstractArrow || age > 200)) {
                  ServerScheduler.schedule(c.level, 30, () -> {
                     if (proj.m_6084_()) {
                        proj.m_146870_();
                     }
                  });
               }
            }
         }
      );
   }

   private static void effects(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      if (c.s.delay <= 0) {
         applyAll(c, h);
      } else {
         int ticks = c.s.delay * 20;

         for (int t = 0; t < ticks; t += 5) {
            boolean big = t % 20 == 0;
            ServerScheduler.schedule(
               c.level,
               t,
               () -> c.level
                  .m_8767_(c.dust(big ? 1.8F : 1.0F), h.center.f_82479_, h.center.f_82480_ + 0.3, h.center.f_82481_, big ? 10 : 3, 0.2, 0.2, 0.2, 0.0)
            );
         }

         ServerScheduler.schedule(c.level, ticks, () -> {
            if (Mc.level(c.player) == c.level) {
               applyAll(c, h);
            }
         });
      }
   }

   private static void applyAll(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      long now = c.level.m_46467_();
      if (c.lastImpactSound != now) {
         c.lastImpactSound = now;
         SoundEvent snd = c.impactSound;
         if (!CustomSoundServer.play(c.level, c.player, c.s.impactSound, h.center, Sounds.CHIME, 1.0F, 1.0F)) {
            if (snd != null) {
               SpellCaster.sound(c.level, h.center, snd, 1.0F, 1.0F);
            } else {
               defaultImpactSound(c, h.center);
            }
         }
      }

      c.level.m_8767_(c.trail, h.center.f_82479_, h.center.f_82480_ + 0.2, h.center.f_82481_, 10, 0.3, 0.3, 0.3, 0.03);

      for (SpellPart p : c.s.parts) {
         try {
            apply(c, h, p);
         } catch (RuntimeException e) {
            GlyphMagic.LOGGER.warn("Custom spell effect {} failed: {}", p, e.toString());
         }
      }
   }

   private static void apply(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      switch (p.type) {
         case STATUS:
            status(c, h, p);
            break;
         case SUMMON:
            if (h.once) {
               summon(c, h, p);
            }
            break;
         case PLACE:
            if (h.once) {
               place(c, h, p);
            }
            break;
         case TRANSFORM:
            transform(c, h, p);
            break;
         case DAMAGE:
            damage(c, h, p);
            break;
         case ELEMENTAL:
            elemental(c, h, p);
            break;
         case MOVEMENT:
            movement(c, h, p);
            break;
         case UTILITY:
            utility(c, h, p);
            break;
         case WORLD:
            if (h.once) {
               world(c, p);
            }
      }
   }

   private static void status(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      MobEffect effect = SpellRegistry.effect(p.id);
      if (effect != null) {
         int ticks = p.seconds * 20;
         int amp = Math.max(0, p.level - 1);
         boolean good = effect.m_19486_();
         if (p.mode == 1 || p.mode == 2 || h.self) {
            addEffect(c, c.player, effect, ticks, amp);
         }

         if (!h.self && p.mode != 1) {
            for (LivingEntity e : h.entities) {
               if (good ? !(e instanceof Enemy) : mayHarm(c, e)) {
                  addEffect(c, e, effect, ticks, amp);
               }
            }
         }
      }
   }

   private static void addEffect(CustomSpellCaster.Cast c, LivingEntity e, MobEffect effect, int ticks, int amp) {
      Mc.addEffect(e, SpellRegistry.effectInstance(effect, ticks, amp, false, true), c.player);
   }

   private static void damage(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      float amount = c.damage();

      for (LivingEntity e : targets(c, h)) {
         Mc.hurt(e, damageSource(c, e, p.mode), amount);
         Vec3 mid = e.m_20191_().m_82399_();
         c.level
            .m_8767_(
               (ParticleOptions)(p.mode == 1
                  ? ParticleTypes.f_123744_
                  : (p.mode == 2 ? Particles.SNOWFLAKE : (p.mode == 3 ? Particles.SPARK : ParticleTypes.f_123797_))),
               mid.f_82479_,
               mid.f_82480_,
               mid.f_82481_,
               12,
               e.m_20205_() / 2.0F,
               e.m_20206_() / 3.0F,
               e.m_20205_() / 2.0F,
               0.2
            );
      }
   }

   private static DamageSource damageSource(CustomSpellCaster.Cast c, LivingEntity target, int type) {
      switch (type) {
         case 1:
            return target.m_269291_().m_269549_();
         case 2:
            return target.m_269291_().m_269109_();
         case 3:
            return target.m_269291_().m_269548_();
         default:
            return Mc.indirectMagic(c.player, c.player);
      }
   }

   private static void elemental(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      switch (p.mode) {
         case 0:
            for (LivingEntity e : targets(c, h)) {
               Mc.setOnFire(e, Math.max(2, Math.min(15, c.s.duration)));
               Vec3 mid = e.m_20191_().m_82399_();
               c.level
                  .m_8767_(
                     ParticleTypes.f_123744_, mid.f_82479_, mid.f_82480_, mid.f_82481_, 12, e.m_20205_() / 2.0F, e.m_20206_() / 3.0F, e.m_20205_() / 2.0F, 0.02
                  );
            }

            if (c.destructive && !h.self && h.once) {
               igniteGround(c, h.center, Math.max(1, h.radius));
            }
            break;
         case 1:
            for (LivingEntity e : targets(c, h)) {
               freeze(c, e);
            }

            freezeGround(c, h);
            break;
         case 2:
            boolean any = false;

            for (LivingEntity e : targets(c, h)) {
               bolt(c, e.m_20182_());
               Mc.hurt(e, Mc.indirectMagic(c.player, c.player), c.damage());
               any = true;
            }

            if (!any && !h.self && h.once) {
               bolt(c, h.center);
            }
            break;
         case 3:
            if (h.once) {
               explode(c, h.center, p.level);
            }
      }
   }

   private static void freeze(CustomSpellCaster.Cast c, LivingEntity e) {
      int t = c.ticks();
      Mc.hurt(e, Mc.indirectMagic(c.player, c.player), c.damage() * 0.5F);
      Mc.addEffect(e, SpellRegistry.effectInstance(slowness(), t, Math.min(4, c.s.power / 3), false, true), c.player);
      e.m_146917_(Math.max(e.m_146888_(), e.m_146891_() + Math.min(t, 300)));
      e.m_20095_();
      Vec3 mid = e.m_20191_().m_82399_();
      c.level.m_8767_(Particles.SNOWFLAKE, mid.f_82479_, mid.f_82480_, mid.f_82481_, 16, e.m_20205_() / 2.0F, e.m_20206_() / 2.0F, e.m_20205_() / 2.0F, 0.02);
   }

   private static MobEffect slowness() {
      return MobEffects.f_19597_;
   }

   private static void movement(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      ServerPlayer me = c.player;
      if (h.self) {
         switch (p.mode) {
            case 0:
               launchEntity(me, c.look.m_82490_(-(0.6 + c.s.power * 0.15)).m_82520_(0.0, 0.3, 0.0));
               slowFall(c);
               break;
            case 1:
               Vec3 to = SpellCaster.crosshairTarget(me, c.level, c.look, c.s.range);
               Vec3 dir = to.m_82546_(me.m_146892_());
               if (dir.m_82556_() < 1.0E-4) {
                  dir = c.look;
               }

               launchEntity(me, dir.m_82541_().m_82490_(Math.min(2.6, 0.8 + c.s.power * 0.18)).m_82520_(0.0, 0.3, 0.0));
               slowFall(c);
               break;
            case 2:
               launchEntity(me, new Vec3(0.0, 0.6 + c.s.power * 0.12, 0.0));
               slowFall(c);
               break;
            case 3:
               if (!c.casterMoved) {
                  c.casterMoved = true;
                  teleportForward(c);
               }
               break;
            case 4:
               swap(c, crosshairEntity(c));
               break;
            case 5:
               dash(c);
         }
      } else {
         switch (p.mode) {
            case 0:
               for (LivingEntity e : targets(c, h)) {
                  Vec3 away = e.m_20191_().m_82399_().m_82546_(h.from);
                  push(e, away.m_82556_() < 1.0E-4 ? c.look : away, c.s.power);
               }
               break;
            case 1:
               for (LivingEntity e : targets(c, h)) {
                  Vec3 mid = e.m_20191_().m_82399_();
                  Vec3 to = me.m_20182_().m_82520_(0.0, me.m_20206_() / 2.0F, 0.0).m_82546_(mid);
                  double dist = to.m_82553_();
                  if (dist > 0.001) {
                     launchEntity(e, to.m_82490_(Math.min(0.35 + c.s.power * 0.18, dist * 0.3) / dist).m_82520_(0.0, 0.18, 0.0));
                  }

                  c.level.m_8767_(ParticleTypes.f_123789_, mid.f_82479_, mid.f_82480_, mid.f_82481_, 12, 0.3, 0.4, 0.3, 0.05);
               }
               break;
            case 2:
               for (LivingEntity e : targets(c, h)) {
                  launchEntity(e, new Vec3(e.m_20184_().f_82479_ * 0.3, 0.5 + c.s.power * 0.1, e.m_20184_().f_82481_ * 0.3));
                  Vec3 f = e.m_20182_();
                  c.level.m_8767_(ParticleTypes.f_123796_, f.f_82479_, f.f_82480_ + 0.1, f.f_82481_, 10, 0.3, 0.05, 0.3, 0.04);
               }
               break;
            case 3:
               if (c.s.delivery != CustomDelivery.AREA && c.s.delivery != CustomDelivery.RING && c.s.delivery != CustomDelivery.CONE) {
                  if (!c.casterMoved && h.once) {
                     c.casterMoved = true;
                     teleportTo(c, h.center);
                  }
               } else {
                  for (LivingEntity e : targets(c, h)) {
                     if (!(e instanceof Player)) {
                        scatter(c, e);
                     }
                  }
               }
               break;
            case 4:
               if (h.once) {
                  Entity other = h.direct instanceof LivingEntity && mayHarm(c, (LivingEntity)h.direct) ? h.direct : null;
                  if (other == null) {
                     Iterator e = targets(c, h).iterator();
                     if (e.hasNext()) {
                        LivingEntity ex = (LivingEntity)e.next();
                        other = ex;
                     }
                  }

                  swap(c, other);
               }
               break;
            case 5:
               dash(c);
         }
      }
   }

   private static void slowFall(CustomSpellCaster.Cast c) {
      Mc.addEffect(c.player, new MobEffectInstance(MobEffects.f_19591_, 60, 0, false, false, true), c.player);
   }

   private static void dash(CustomSpellCaster.Cast c) {
      if (!c.dashed) {
         c.dashed = true;
         Vec3 f = c.player.m_20182_();
         launchEntity(c.player, c.look.m_82490_(Math.min(2.6, 0.6 + c.s.power * 0.2)).m_82520_(0.0, 0.15, 0.0));
         slowFall(c);
         c.level.m_8767_(ParticleTypes.f_123796_, f.f_82479_, f.f_82480_ + 0.2, f.f_82481_, 25, 0.4, 0.1, 0.4, 0.05);
         SpellCaster.sound(c.level, f, SoundEvents.f_12232_, 1.0F, 1.2F);
      }
   }

   private static Entity crosshairEntity(CustomSpellCaster.Cast c) {
      Vec3 eye = c.player.m_146892_();
      Vec3 end = eye.m_82549_(c.look.m_82490_(c.s.range));
      EntityHitResult hit = ProjectileUtil.m_37287_(
         c.player,
         eye,
         end,
         c.player.m_20191_().m_82369_(c.look.m_82490_(c.s.range)).m_82400_(1.0),
         e -> e instanceof LivingEntity && !e.m_5833_() && e.m_6087_(),
         c.s.range * c.s.range
      );
      return hit == null ? null : hit.m_82443_();
   }

   private static void swap(CustomSpellCaster.Cast c, Entity other) {
      if (!c.swapped && other != null && other != c.player && other instanceof LivingEntity) {
         if (mayHarm(c, (LivingEntity)other)
            || other instanceof Player && c.player.m_7099_((Player)other)
            || !(other instanceof Player) && !isFriendly(c, other)) {
            c.swapped = true;
            Vec3 a = c.player.m_20182_();
            Vec3 b = other.m_20182_();
            c.level.m_8767_(ParticleTypes.f_123760_, a.f_82479_, a.f_82480_ + 1.0, a.f_82481_, 30, 0.3, 0.6, 0.3, 0.3);
            c.level.m_8767_(ParticleTypes.f_123760_, b.f_82479_, b.f_82480_ + 1.0, b.f_82481_, 30, 0.3, 0.6, 0.3, 0.3);
            c.player.m_8127_();
            other.m_8127_();
            McServer.teleport(c.player, b.f_82479_, b.f_82480_, b.f_82481_);
            other.m_6021_(a.f_82479_, a.f_82480_, a.f_82481_);
            Mc.resetFallDistance(c.player);
            Mc.resetFallDistance(other);
            SpellCaster.sound(c.level, a, SoundEvents.f_11852_, 1.0F, 1.0F);
            SpellCaster.sound(c.level, b, SoundEvents.f_11852_, 1.0F, 1.3F);
         }
      }
   }

   private static void utility(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      switch (p.mode) {
         case 0:
            for (LivingEntity e : helped(c, h)) {
               e.m_5634_(c.s.power * 2.0F);
               Vec3 mid = e.m_20191_().m_82399_();
               c.level.m_8767_(ParticleTypes.f_123750_, mid.f_82479_, mid.f_82480_ + e.m_20206_() / 2.0F, mid.f_82481_, 4, 0.4, 0.3, 0.4, 0.1);
               c.level.m_8767_(ParticleTypes.f_123748_, mid.f_82479_, mid.f_82480_, mid.f_82481_, 10, 0.4, 0.5, 0.4, 0.1);
            }
            break;
         case 1:
            for (LivingEntity e : helped(c, h)) {
               if (e instanceof Player) {
                  ((Player)e).m_36324_().m_38707_(Math.max(1, c.s.power), 0.6F);
               }

               Vec3 mid = e.m_20191_().m_82399_();
               c.level.m_8767_(ParticleTypes.f_123748_, mid.f_82479_, mid.f_82480_, mid.f_82481_, 8, 0.4, 0.5, 0.4, 0.1);
            }

            SpellCaster.sound(c.level, h.center, SoundEvents.f_12321_, 0.7F, 1.2F);
            break;
         case 2:
            mine(c, h);
            break;
         case 3:
            if (h.once) {
               grow(c, h);
            }
            break;
         case 4:
            if (!h.self && c.s.delivery != CustomDelivery.AREA && c.s.delivery != CustomDelivery.RING) {
               if (h.once) {
                  fixedLight(c, h.center);
               }
            } else if (h.once) {
               followingLight(c);
            }

            for (LivingEntity e : h.entities) {
               if (e != c.player) {
                  Mc.addEffect(e, SpellRegistry.effectInstance(glowing(), Math.max(c.ticks(), 100), 0, false, true), c.player);
               }
            }
            break;
         case 5:
            for (LivingEntity e : helped(c, h)) {
               e.m_20095_();
            }

            for (BlockPos pos : region(c, h, 10)) {
               if (c.level.m_8055_(pos).m_60734_() == Blocks.f_50083_) {
                  c.level.m_7471_(pos, false);
               }
            }

            c.level
               .m_8767_(ParticleTypes.f_123796_, h.center.f_82479_, h.center.f_82480_ + 0.5, h.center.f_82481_, 20, h.radius * 0.4, 0.3, h.radius * 0.4, 0.02);
            SpellCaster.sound(c.level, h.center, SoundEvents.f_11937_, 0.8F, 1.0F);
            break;
         case 6:
            drain(c, h);
            break;
         case 7:
         case 8:
            if (h.once) {
               placeFluid(c, h, p.mode == 8);
            }
            break;
         case 9:
            for (LivingEntity e : helped(c, h)) {
               if (e instanceof ServerPlayer) {
                  ShieldManager.activate((ServerPlayer)e, c.ticks());
               } else {
                  Mc.addEffect(e, SpellRegistry.effectInstance(resistance(), c.ticks(), 1, false, true), c.player);
                  Vec3 mid = e.m_20191_().m_82399_();
                  c.level.m_8767_(ParticleTypes.f_123810_, mid.f_82479_, mid.f_82480_, mid.f_82481_, 20, 0.5, 0.6, 0.5, 0.02);
               }
            }
      }
   }

   private static MobEffect resistance() {
      return MobEffects.f_19606_;
   }

   private static MobEffect glowing() {
      return MobEffects.f_19619_;
   }

   private static void world(CustomSpellCaster.Cast c, SpellPart p) {
      if (!c.worldDone && c.limits.worldSpells) {
         c.worldDone = true;
         String cmd;
         switch (p.mode) {
            case 0:
               cmd = "weather clear";
               break;
            case 1:
               cmd = "weather rain";
               break;
            case 2:
               cmd = "weather thunder";
               break;
            case 3:
               cmd = "time set day";
               break;
            case 4:
               cmd = "time set night";
               break;
            default:
               return;
         }

         McServer.runServerCommand(c.player, cmd);
         Vec3 o = c.player.m_20182_();
         c.level.m_8767_(ParticleTypes.f_123810_, o.f_82479_, o.f_82480_ + 2.0, o.f_82481_, 40, 1.5, 1.5, 1.5, 0.05);
         SpellCaster.sound(c.level, o, Sounds.TRIDENT_THUNDER, 0.6F, 1.4F);
      }
   }

   private static void summon(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      EntityType<?> type = SpellRegistry.entity(p.id);
      if (type != null) {
         boolean ally = p.mode == 0;
         long until = c.level.m_46467_() + p.seconds * 20L;
         int room = c.limits.maxSummons - Summons.alive(c.player.m_20148_());
         int n = Math.min(p.level, room);
         if (n < p.level) {
            c.limited();
         }

         Vec3 base = h.self ? c.player.m_20182_().m_82520_(c.look.f_82479_ * 2.0, 0.0, c.look.f_82481_ * 2.0) : h.center;
         int spawned = 0;

         for (int i = 0; i < n; i++) {
            Entity e;
            try {
               e = Mc.create((EntityType<Entity>)type, c.level);
            } catch (RuntimeException ex) {
               return;
            }

            if (!(e instanceof Mob mob)) {
               return;
            }

            double a = i * Math.PI * 2.0 / Math.max(1, n);
            double r = n == 1 ? 0.0 : 1.2;
            Vec3 at = base.m_82520_(Math.cos(a) * r, 0.0, Math.sin(a) * r);
            Mc.moveTo(mob, at.f_82479_, at.f_82480_, at.f_82481_, c.player.m_146908_(), 0.0F);

            for (int up = 0; up < 3 && !c.level.m_45786_(mob); up++) {
               Mc.moveTo(mob, at.f_82479_, at.f_82480_ + up + 1.0, at.f_82481_, c.player.m_146908_(), 0.0F);
            }

            if (!c.level.m_45786_(mob)) {
               Mc.moveTo(mob, base.f_82479_, base.f_82480_ + 0.5, base.f_82481_, c.player.m_146908_(), 0.0F);
            }

            Summons.mark(mob, c.player, ally, until);
            if (c.level.m_7967_(mob)) {
               spawned++;
               Vec3 m = mob.m_20182_();
               c.level.m_8767_(ParticleTypes.f_123771_, m.f_82479_, m.f_82480_ + mob.m_20206_() / 2.0F, m.f_82481_, 14, 0.3, 0.4, 0.3, 0.03);
               c.level.m_8767_(c.dust(1.4F), m.f_82479_, m.f_82480_ + 0.2, m.f_82481_, 12, 0.4, 0.1, 0.4, 0.0);
            }
         }

         if (spawned > 0) {
            SpellCaster.sound(c.level, base, SoundEvents.f_11868_, 1.0F, 1.1F);
         }
      }
   }

   private static boolean permanent(CustomSpellCaster.Cast c, SpellPart p) {
      return p.permanent && c.limits.permanentBlocks;
   }

   private static void place(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      net.minecraft.world.level.block.Block block = SpellRegistry.block(p.id);
      if (block != null && block != Blocks.f_50016_) {
         BlockState state = block.m_49966_();
         boolean perm = permanent(c, p);
         BlockPos center = Mc.pos(h.self ? c.player.m_20182_().m_82520_(c.look.f_82479_ * 2.5, 0.0, c.look.f_82481_ * 2.5) : h.center);
         if (!c.level.m_8055_(center).m_60795_() && !Mc.canBeReplaced(c.level.m_8055_(center))) {
            center = center.m_7494_();
         }

         int r = Math.max(1, Math.min(8, c.s.radius));
         List<BlockPos> shape = new ArrayList();
         switch (p.mode) {
            case 1:
               Direction side = Direction.m_122364_(c.player.m_146908_()).m_122427_();
               int height = Math.max(2, Math.min(6, r + 1));

               for (int w = -r; w <= r; w++) {
                  for (int y = 0; y < height; y++) {
                     shape.add(center.m_5484_(side, w).m_6630_(y));
                  }
               }
               break;
            case 2:
               for (int y = 0; y < Math.max(3, r * 2); y++) {
                  shape.add(center.m_6630_(y));
               }
               break;
            case 3:
               for (BlockPos q : disc(center, r)) {
                  if (q.m_123331_(center) > (r - 1) * (r - 1)) {
                     shape.add(q);
                  }
               }
               break;
            case 4:
               shape.addAll(shell(center, r, true));
               break;
            case 5:
               shape.addAll(shell(center.m_6630_(r / 2), r, false));
               break;
            case 6:
               shape.addAll(disc(center.m_7495_(), r));
               break;
            default:
               shape.add(center);
         }

         int placed = 0;

         for (BlockPos q : shape) {
            BlockState cur = c.level.m_8055_(q);
            boolean empty = cur.m_60795_() || Mc.canBeReplaced(cur) && (c.destructive || !cur.m_60819_().m_76178_());
            if (empty
               && state.m_60710_(c.level, q)
               && (
                  c.level
                        .m_45976_(
                           LivingEntity.class, new AABB(q.m_123341_(), q.m_123342_(), q.m_123343_(), q.m_123341_() + 1, q.m_123342_() + 1, q.m_123343_() + 1)
                        )
                        .isEmpty()
                     || p.mode == 0
                     || p.mode == 6
               )
               && SpellBlocks.change(c.level, q, state, c.player, perm, c.revertTicks(), c.blocksLeft)) {
               placed++;
            }
         }

         if (placed > 0) {
            Vec3 v = Vec3.m_82512_(center);
            c.level.m_8767_(c.dust(1.4F), v.f_82479_, v.f_82480_, v.f_82481_, 20, r * 0.4, r * 0.3, r * 0.4, 0.0);
            SpellCaster.sound(c.level, v, state.m_60827_().m_56777_(), 1.0F, 0.9F);
         }

         if (c.blocksLeft[0] <= 0 && placed < shape.size()) {
            c.limited();
         }
      }
   }

   private static List<BlockPos> disc(BlockPos center, int r) {
      List<BlockPos> out = new ArrayList();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) {
               out.add(center.m_7918_(dx, 0, dz));
            }
         }
      }

      return out;
   }

   private static List<BlockPos> shell(BlockPos center, int r, boolean upperHalf) {
      List<BlockPos> out = new ArrayList();
      double in = (r - 0.9) * (r - 0.9);
      double outR = (r + 0.4) * (r + 0.4);

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = upperHalf ? 0 : -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               double d = dx * dx + dy * dy + dz * dz;
               if (d >= in && d <= outR) {
                  out.add(center.m_7918_(dx, dy, dz));
               }
            }
         }
      }

      return out;
   }

   private static List<BlockPos> region(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, int cap) {
      if (h.region != null) {
         return h.region;
      }

      List<BlockPos> out = new ArrayList();
      int r = Math.max(1, Math.min(cap, h.radius));
      BlockPos mid = Mc.pos(h.center);

      for (int dx = -r; dx <= r; dx++) {
         for (int dy = -r; dy <= r; dy++) {
            for (int dz = -r; dz <= r; dz++) {
               if (dx * dx + dy * dy + dz * dz <= r * r) {
                  out.add(mid.m_7918_(dx, dy, dz));
               }
            }
         }
      }

      BlockPos m = mid;
      out.sort(Comparator.comparingDouble(q -> q.m_123331_(m)));
      return out;
   }

   private static void transform(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      if (c.destructive) {
         net.minecraft.world.level.block.Block to = SpellRegistry.block(p.id);
         if (to != null) {
            net.minecraft.world.level.block.Block from = p.from.isEmpty() ? null : SpellRegistry.block(p.from);
            if (p.from.isEmpty() || from != null) {
               BlockState toState = to.m_49966_();
               boolean perm = permanent(c, p);
               boolean onTop = !toState.m_60795_() && !toState.m_60838_(c.level, BlockPos.f_121853_) && toState.m_60819_().m_76178_();
               int changed = 0;

               for (BlockPos q : region(c, h, 12)) {
                  if (c.blocksLeft[0] <= 0) {
                     c.limited();
                     break;
                  }

                  BlockState cur = c.level.m_8055_(q);
                  if (!cur.m_60795_()
                     && cur.m_60734_() != to
                     && (from != null ? cur.m_60734_() == from && (cur.m_60819_().m_76178_() || cur.m_60819_().m_76170_()) : cur.m_60819_().m_76178_())
                     && !c.limits.blocked(OptionKind.BLOCK, SpellRegistry.id(cur.m_60734_()))) {
                     if (onTop) {
                        BlockPos above = q.m_7494_();
                        if (c.level.m_8055_(above).m_60795_()
                           && toState.m_60710_(c.level, above)
                           && (from != null || cur.m_60838_(c.level, q))
                           && SpellBlocks.change(c.level, above, toState, c.player, perm, c.revertTicks(), c.blocksLeft)) {
                           changed++;
                        }
                     } else if (toState.m_60710_(c.level, q) && SpellBlocks.change(c.level, q, toState, c.player, perm, c.revertTicks(), c.blocksLeft)) {
                        changed++;
                     }
                  }
               }

               if (changed > 0) {
                  c.level.m_8767_(c.trail, h.center.f_82479_, h.center.f_82480_ + 0.5, h.center.f_82481_, 30, h.radius * 0.4, 0.4, h.radius * 0.4, 0.02);
                  SpellCaster.sound(c.level, h.center, toState.m_60827_().m_56777_(), 1.0F, 0.8F);
               }
            }
         }
      }
   }

   private static void mine(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      if (c.destructive) {
         boolean keep = c.limits.permanentBlocks;
         float maxHardness = 1.5F + c.s.power * 1.5F;
         int mined = 0;

         for (BlockPos q : region(c, h, 6)) {
            if (c.blocksLeft[0] <= 0) {
               c.limited();
               break;
            }

            BlockState cur = c.level.m_8055_(q);
            if (!cur.m_60795_() && cur.m_60819_().m_76178_()) {
               float hard = cur.m_60800_(c.level, q);
               if (!(hard < 0.0F) && !(hard > maxHardness) && !c.limits.blocked(OptionKind.BLOCK, SpellRegistry.id(cur.m_60734_()))) {
                  if (keep) {
                     if (SpellBlocks.mayChange(c.level, q, c.player) && c.level.m_46953_(q, true, c.player)) {
                        c.blocksLeft[0]--;
                        mined++;
                     }
                  } else if (SpellBlocks.change(c.level, q, Blocks.f_50016_.m_49966_(), c.player, false, c.revertTicks(), c.blocksLeft)) {
                     c.level.m_46796_(2001, q, net.minecraft.world.level.block.Block.m_49956_(cur));
                     mined++;
                  }
               }
            }
         }

         if (mined > 0) {
            SpellCaster.sound(c.level, h.center, SoundEvents.f_12442_, 1.0F, 0.8F);
         }
      }
   }

   private static void drain(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      if (c.destructive) {
         int drained = 0;

         for (BlockPos q : region(c, h, 8)) {
            if (c.blocksLeft[0] <= 0) {
               c.limited();
               break;
            }

            BlockState cur = c.level.m_8055_(q);
            if (!cur.m_60819_().m_76178_()
               && cur.m_60734_() instanceof LiquidBlock
               && SpellBlocks.change(c.level, q, Blocks.f_50016_.m_49966_(), c.player, c.limits.permanentBlocks, c.revertTicks(), c.blocksLeft)) {
               drained++;
            }
         }

         if (drained > 0) {
            c.level.m_8767_(ParticleTypes.f_123796_, h.center.f_82479_, h.center.f_82480_, h.center.f_82481_, 30, h.radius * 0.4, 0.4, h.radius * 0.4, 0.02);
            SpellCaster.sound(c.level, h.center, SoundEvents.f_11781_, 1.0F, 0.9F);
         }
      }
   }

   private static void placeFluid(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, boolean lava) {
      if (!lava || c.destructive) {
         BlockPos q = Mc.pos(h.self ? c.player.m_20182_().m_82520_(c.look.f_82479_ * 2.0, 0.0, c.look.f_82481_ * 2.0) : h.center);
         if (!c.level.m_8055_(q).m_60795_() && !Mc.canBeReplaced(c.level.m_8055_(q))) {
            q = q.m_7494_();
         }

         BlockState state = (lava ? Blocks.f_49991_ : Blocks.f_49990_).m_49966_();
         boolean nether = !lava && c.level.m_46472_() == Level.f_46429_;
         if (nether) {
            c.level.m_8767_(ParticleTypes.f_123755_, q.m_123341_() + 0.5, q.m_123342_() + 0.5, q.m_123343_() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
            SpellCaster.sound(c.level, Vec3.m_82512_(q), SoundEvents.f_11937_, 0.6F, 1.6F);
         } else {
            if (SpellBlocks.change(c.level, q, state, c.player, c.limits.permanentBlocks, c.revertTicks(), c.blocksLeft)) {
               SpellCaster.sound(c.level, Vec3.m_82512_(q), lava ? SoundEvents.f_11780_ : SoundEvents.f_11778_, 1.0F, 1.0F);
            }
         }
      }
   }

   private static boolean harmful(CustomSpell s) {
      for (SpellPart p : s.parts) {
         switch (p.type) {
            case STATUS:
               MobEffect e = SpellRegistry.effect(p.id);
               if (e != null && !e.m_19486_() && p.mode != 1) {
                  return true;
               }
               break;
            case SUMMON:
               if (p.mode == 1) {
                  return true;
               }
            case PLACE:
            case TRANSFORM:
            case UTILITY:
            case WORLD:
            default:
               break;
            case DAMAGE:
            case ELEMENTAL:
            case SHOOT:
               return true;
            case MOVEMENT:
               if (p.mode != 3 && p.mode != 5) {
                  return true;
               }
         }
      }

      return false;
   }

   private static List<LivingEntity> targets(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      if (h.self) {
         return h.entities;
      }

      List<LivingEntity> out = new ArrayList();

      for (LivingEntity e : h.entities) {
         if (mayHarm(c, e)) {
            out.add(e);
         }
      }

      return out;
   }

   private static List<LivingEntity> helped(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      if (h.self) {
         return h.entities;
      }

      List<LivingEntity> out = new ArrayList();
      if ((c.s.delivery == CustomDelivery.AREA || c.s.delivery == CustomDelivery.RING) && h.once) {
         out.add(c.player);
      }

      for (LivingEntity e : h.entities) {
         if (!(e instanceof Enemy) && e != c.player) {
            out.add(e);
         }
      }

      return out;
   }

   private static List<LivingEntity> others(CustomSpellCaster.Cast c, List<LivingEntity> list) {
      List<LivingEntity> out = new ArrayList(list);
      out.remove(c.player);
      return out;
   }

   private static boolean isFriendly(CustomSpellCaster.Cast c, Entity e) {
      return UtilitySpells.isFriendly(c.player, e);
   }

   private static boolean mayHarm(CustomSpellCaster.Cast c, LivingEntity e) {
      if (e == c.player || isFriendly(c, e)) {
         return false;
      } else if (e instanceof Player other) {
         return !other.m_7500_() && !other.m_5833_() ? c.player.m_7099_(other) : false;
      } else {
         return true;
      }
   }

   private static List<LivingEntity> around(CustomSpellCaster.Cast c, Vec3 center, double radius) {
      List<LivingEntity> out = new ArrayList();

      for (LivingEntity e : c.level.m_6443_(LivingEntity.class, new AABB(center, center).m_82400_(radius + 2.0), ex -> ex.m_6084_() && !ex.m_5833_())) {
         if (e.m_20191_().m_82399_().m_82554_(center) <= radius + e.m_20205_() / 2.0F) {
            out.add(e);
         }
      }

      return out;
   }

   private static void push(LivingEntity e, Vec3 dir, int power) {
      Vec3 flat = new Vec3(dir.f_82479_, 0.0, dir.f_82481_);
      flat = flat.m_82556_() < 1.0E-4 ? Vec3.f_82478_ : flat.m_82541_();
      launchEntity(e, flat.m_82490_(0.4 + power * 0.22).m_82520_(0.0, 0.25 + power * 0.03, 0.0));
   }

   private static void launchEntity(Entity e, Vec3 velocity) {
      e.m_20256_(velocity);
      e.f_19864_ = true;
      e.f_19812_ = true;
      Mc.resetFallDistance(e);
   }

   private static Vec3 spreadDir(Vec3 dir, int i, int n, int spread) {
      if (n > 1 && spread != 0) {
         double ang = Math.toRadians((i - (n - 1) / 2.0) * spread);
         double cos = Math.cos(ang);
         double sin = Math.sin(ang);
         return new Vec3(dir.f_82479_ * cos - dir.f_82481_ * sin, dir.f_82480_, dir.f_82479_ * sin + dir.f_82481_ * cos).m_82541_();
      } else {
         return dir;
      }
   }

   private static void teleportForward(CustomSpellCaster.Cast c) {
      Vec3 eye = c.player.m_146892_();
      BlockHitResult hit = c.level.m_45547_(new ClipContext(eye, eye.m_82549_(c.look.m_82490_(c.s.range)), Block.COLLIDER, Fluid.NONE, c.player));
      double max = hit.m_6662_() == Type.MISS ? c.s.range : hit.m_82450_().m_82554_(eye) - 0.4;
      double eyeH = c.player.m_20192_();

      for (double d = max; d >= 1.5; d -= 0.5) {
         Vec3 feet = eye.m_82549_(c.look.m_82490_(d)).m_82492_(0.0, eyeH, 0.0);

         for (double dy : new double[]{0.0, 0.6, 1.2, -0.6, -1.2}) {
            if (SpellCaster.isSafe(c.player, c.level, feet.m_82520_(0.0, dy, 0.0))) {
               moveCaster(c, feet.m_82520_(0.0, dy, 0.0));
               return;
            }
         }
      }

      SpellCaster.fizzle(c.level, c.origin);
   }

   private static void teleportTo(CustomSpellCaster.Cast c, Vec3 point) {
      Vec3 back = c.player.m_20182_().m_82546_(point);
      Vec3 step = back.m_82556_() < 1.0E-4 ? Vec3.f_82478_ : back.m_82541_().m_82490_(0.5);

      for (int i = 0; i < 8; i++) {
         Vec3 base = point.m_82549_(step.m_82490_(i));

         for (double dy : new double[]{0.0, 1.0, -1.0, 2.0, -2.0}) {
            Vec3 feet = base.m_82520_(0.0, dy, 0.0);
            if (SpellCaster.isSafe(c.player, c.level, feet)) {
               moveCaster(c, feet);
               return;
            }
         }
      }

      SpellCaster.fizzle(c.level, point);
   }

   private static void moveCaster(CustomSpellCaster.Cast c, Vec3 dest) {
      for (int i = 0; i < 6; i++) {
         Vec3 lower = dest.m_82492_(0.0, 0.5, 0.0);
         if (!SpellCaster.isSafe(c.player, c.level, lower)) {
            break;
         }

         dest = lower;
      }

      Vec3 from = c.player.m_20182_();
      c.level.m_8767_(ParticleTypes.f_123760_, from.f_82479_, from.f_82480_ + 1.0, from.f_82481_, 50, 0.4, 0.8, 0.4, 0.4);
      c.level.m_8767_(c.dust(1.4F), from.f_82479_, from.f_82480_ + 1.0, from.f_82481_, 20, 0.4, 0.8, 0.4, 0.0);
      SpellCaster.sound(c.level, from, SoundEvents.f_11852_, 1.0F, 1.2F);
      c.player.m_8127_();
      McServer.teleport(c.player, dest.f_82479_, dest.f_82480_, dest.f_82481_);
      Mc.resetFallDistance(c.player);
      c.level.m_8767_(ParticleTypes.f_123789_, dest.f_82479_, dest.f_82480_ + 1.0, dest.f_82481_, 50, 0.4, 0.8, 0.4, 0.08);
      c.level.m_8767_(c.dust(1.4F), dest.f_82479_, dest.f_82480_ + 1.0, dest.f_82481_, 20, 0.4, 0.8, 0.4, 0.0);
      SpellCaster.sound(c.level, dest, SoundEvents.f_11852_, 1.0F, 1.5F);
   }

   private static void scatter(CustomSpellCaster.Cast c, LivingEntity e) {
      double dist = Math.max(3, c.s.radius * 2);

      for (int tries = 0; tries < 16; tries++) {
         double a = c.level.m_213780_().m_188500_() * Math.PI * 2.0;
         double r = dist * (0.5 + 0.5 * c.level.m_213780_().m_188500_());
         double dx = Math.cos(a) * r;
         double dz = Math.sin(a) * r;

         for (int dy = 2; dy >= -3; dy--) {
            AABB box = e.m_20191_().m_82386_(dx, dy, dz);
            if (c.level.m_45756_(e, box) && !c.level.m_45756_(e, box.m_82386_(0.0, -0.6, 0.0))) {
               Vec3 from = e.m_20182_();
               c.level.m_8767_(ParticleTypes.f_123760_, from.f_82479_, from.f_82480_ + e.m_20206_() / 2.0F, from.f_82481_, 20, 0.3, 0.5, 0.3, 0.3);
               e.m_6021_(from.f_82479_ + dx, from.f_82480_ + dy, from.f_82481_ + dz);
               c.level
                  .m_8767_(ParticleTypes.f_123789_, from.f_82479_ + dx, from.f_82480_ + dy + e.m_20206_() / 2.0F, from.f_82481_ + dz, 20, 0.3, 0.5, 0.3, 0.05);
               return;
            }
         }
      }
   }

   private static void igniteGround(CustomSpellCaster.Cast c, Vec3 center, int radius) {
      int fires = Math.min(30, 2 + radius * 2);
      BlockState fire = Blocks.f_50083_.m_49966_();

      for (int i = 0; i < fires * 3 && fires > 0; i++) {
         double a = c.level.m_213780_().m_188500_() * Math.PI * 2.0;
         double r = Math.sqrt(c.level.m_213780_().m_188500_()) * radius;
         BlockPos col = Mc.pos(center.f_82479_ + Math.cos(a) * r, center.f_82480_, center.f_82481_ + Math.sin(a) * r);

         for (int dy = 2; dy >= -3; dy--) {
            BlockPos pos = col.m_6630_(dy);
            if (c.level.m_8055_(pos).m_60795_() && fire.m_60710_(c.level, pos) && c.level.m_7966_(c.player, pos)) {
               c.level.m_46597_(pos, fire);
               fires--;
               break;
            }
         }
      }
   }

   private static void freezeGround(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      for (BlockPos pos : region(c, h, 8)) {
         BlockState state = c.level.m_8055_(pos);
         if (state.m_60734_() == Blocks.f_50083_) {
            c.level.m_7471_(pos, false);
         } else if (c.destructive
            && state.m_60734_() == Blocks.f_49990_
            && state.m_60819_().m_76170_()
            && c.level.m_8055_(pos.m_7494_()).m_60795_()
            && SpellBlocks.change(c.level, pos, Blocks.f_50126_.m_49966_(), c.player, false, c.revertTicks(), c.blocksLeft)) {
            c.level.m_8767_(Particles.SNOWFLAKE, pos.m_123341_() + 0.5, pos.m_123342_() + 1.0, pos.m_123343_() + 0.5, 2, 0.3, 0.05, 0.3, 0.01);
         }
      }
   }

   private static void bolt(CustomSpellCaster.Cast c, Vec3 at) {
      if (c.bolts++ < 6) {
         LightningBolt bolt = Mc.create(EntityType.f_20465_, c.level);
         if (bolt != null) {
            Mc.moveTo(bolt, at.f_82479_, at.f_82480_, at.f_82481_);
            bolt.m_20879_(c.player);
            bolt.m_20874_(true);
            c.level.m_7967_(bolt);
            c.level.m_8767_(Particles.SPARK, at.f_82479_, at.f_82480_ + 0.5, at.f_82481_, 30, 0.6, 0.8, 0.6, 0.3);
            if (c.destructive) {
               BlockPos pos = Mc.pos(at);
               BlockState fire = Blocks.f_50083_.m_49966_();
               if (c.level.m_8055_(pos).m_60795_() && fire.m_60710_(c.level, pos) && c.level.m_7966_(c.player, pos)) {
                  c.level.m_46597_(pos, fire);
               }
            }
         }
      }
   }

   private static void explode(CustomSpellCaster.Cast c, Vec3 at, int level) {
      float power = Math.max(1, Math.min(c.limits.maxExplosion, level));
      c.level.m_255391_(c.player, at.f_82479_, at.f_82480_, at.f_82481_, power, false, c.destructive ? ExplosionInteraction.TNT : ExplosionInteraction.NONE);
      c.level.m_8767_(c.dust(2.0F), at.f_82479_, at.f_82480_ + 0.5, at.f_82481_, 40, power * 0.4, power * 0.3, power * 0.4, 0.0);
   }

   private static void grow(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      BlockPos center = Mc.pos(h.center);
      int r = Math.max(1, Math.min(h.radius, 12));
      ItemStack meal = new ItemStack(Items.f_42499_, 64);
      int grown = 0;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) {
               for (int dy = -3; dy <= 3; dy++) {
                  pos.m_122178_(center.m_123341_() + dx, center.m_123342_() + dy, center.m_123343_() + dz);
                  net.minecraft.world.level.block.Block b = c.level.m_8055_(pos).m_60734_();
                  boolean plant = b instanceof CropBlock
                     || b instanceof StemBlock
                     || b instanceof SaplingBlock
                     || b instanceof SweetBerryBushBlock
                     || b instanceof CocoaBlock
                     || b instanceof BambooSaplingBlock;
                  boolean grass = b instanceof GrassBlock && c.level.m_213780_().m_188501_() < 0.18F && c.level.m_8055_(pos.m_7494_()).m_60795_();
                  if (plant || grass) {
                     BlockPos at = pos.m_7949_();
                     boolean any = false;

                     for (int i = 0; i < Math.max(1, c.s.power / 3); i++) {
                        meal.m_41764_(64);
                        if (Platform.get().applyBonemeal(meal, c.level, at, c.player)) {
                           any = true;
                        }
                     }

                     if (any) {
                        c.level.m_46796_(1505, at, 0);
                        grown++;
                     }
                  }
               }
            }
         }
      }

      Vec3 p = Vec3.m_82539_(center);
      c.level.m_8767_(ParticleTypes.f_123748_, p.f_82479_, p.f_82480_ + 1.0, p.f_82481_, 20, r * 0.4, 0.5, r * 0.4, 0.0);
      c.level.m_8767_(Particles.SPORE_BLOSSOM, p.f_82479_, p.f_82480_ + 1.5, p.f_82481_, 20, r * 0.4, 1.0, r * 0.4, 0.0);
      if (grown == 0 && !c.grewNothing && h.once) {
         c.grewNothing = true;
         Mc.actionBar(c.player, Mc.tr("message.glyphmagic.nothing_to_grow"));
      }
   }

   private static void followingLight(CustomSpellCaster.Cast c) {
      for (LightOrb old : c.level.m_143280_((EntityTypeTest)ModContent.LIGHT_ORB.get(), o -> o.isOwnedBy(c.player))) {
         old.expire();
      }

      LightOrb orb = Mc.create((EntityType<LightOrb>)ModContent.LIGHT_ORB.get(), c.level);
      if (orb != null) {
         orb.setOwner(c.player);
         orb.setLifetime(Math.max(c.ticks(), 200));
         Mc.moveTo(orb, c.origin.f_82479_, c.origin.f_82480_ - 0.2, c.origin.f_82481_);
         c.level.m_7967_(orb);
         c.level.m_8767_(ParticleTypes.f_123810_, c.origin.f_82479_, c.origin.f_82480_, c.origin.f_82481_, 24, 0.1, 0.1, 0.1, 0.12);
         SpellCaster.sound(c.level, c.origin, Sounds.AMETHYST_CLUSTER_PLACE, 1.0F, 1.4F);
      }
   }

   private static void fixedLight(CustomSpellCaster.Cast c, Vec3 at) {
      if (c.lights++ < 4) {
         LightOrb orb = Mc.create((EntityType<LightOrb>)ModContent.LIGHT_ORB.get(), c.level);
         if (orb != null) {
            orb.setFixed(true);
            orb.setLifetime(Math.max(c.ticks(), 200));
            Mc.moveTo(orb, at.f_82479_, at.f_82480_ + 0.3, at.f_82481_);
            c.level.m_7967_(orb);
            c.level.m_8767_(Particles.FLASH, at.f_82479_, at.f_82480_ + 0.5, at.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
         }
      }
   }

   private static void defaultImpactSound(CustomSpellCaster.Cast c, Vec3 at) {
      SpellPart first = null;

      for (SpellPart p : c.s.parts) {
         if (p.type != PartType.SHOOT) {
            first = p;
            break;
         }
      }

      if (first != null) {
         Object snd;
         float pitch;
         pitch = 1.0F;
         label26:
         switch (first.type) {
            case STATUS:
               snd = SoundEvents.f_12436_;
               pitch = 1.2F;
               break;
            case SUMMON:
               snd = SoundEvents.f_11862_;
               break;
            case PLACE:
            case TRANSFORM:
               snd = Sounds.AMETHYST_CLUSTER_PLACE;
               pitch = 0.8F;
               break;
            case DAMAGE:
               snd = SoundEvents.f_12316_;
               pitch = 0.8F;
               break;
            case ELEMENTAL:
               switch (first.mode) {
                  case 0:
                     snd = SoundEvents.f_11705_;
                     break label26;
                  case 1:
                     snd = Sounds.POWDER_SNOW_BREAK;
                     pitch = 0.8F;
                     break label26;
                  case 2:
                     snd = Sounds.TRIDENT_THUNDER;
                     pitch = 1.6F;
                     break label26;
                  default:
                     snd = SoundEvents.f_11874_;
                     pitch = 0.7F;
                     break label26;
               }
            case MOVEMENT:
               snd = SoundEvents.f_12232_;
               pitch = 0.9F;
               break;
            case UTILITY:
               snd = Sounds.CHIME;
               pitch = 1.2F;
               break;
            default:
               snd = Sounds.CHIME;
         }

         SpellCaster.sound(c.level, at, snd, 1.0F, pitch);
      }
   }

   private static void circle(CustomSpellCaster.Cast c, Vec3 center, double radius, ParticleOptions extra) {
      int n = (int)Math.min(96.0, 10.0 + radius * 8.0);

      for (int i = 0; i < n; i++) {
         double a = i * Math.PI * 2.0 / n;
         double x = center.f_82479_ + Math.cos(a) * radius;
         double z = center.f_82481_ + Math.sin(a) * radius;
         c.level.m_8767_(c.dust(1.2F), x, center.f_82480_, z, 1, 0.0, 0.05, 0.0, 0.0);
         if (extra != null && i % 3 == 0) {
            c.level.m_8767_(extra, x, center.f_82480_ + 0.1, z, 1, 0.0, 0.05, 0.0, 0.01);
         }
      }
   }

   private static void expandingRings(CustomSpellCaster.Cast c, Vec3 center, int radius) {
      for (int i = 1; i <= Math.min(radius, 8); i++) {
         double rr = (double)(radius * i) / Math.min(radius, 8);
         ServerScheduler.schedule(c.level, i, () -> circle(c, center, rr, null));
      }
   }

   private static void line(CustomSpellCaster.Cast c, Vec3 from, Vec3 to) {
      Vec3 d = to.m_82546_(from);
      double len = d.m_82553_();
      if (!(len < 0.001)) {
         Vec3 u = d.m_82490_(1.0 / len);
         int i = 0;

         for (double t = 0.0; t <= len; i++) {
            Vec3 q = from.m_82549_(u.m_82490_(t));
            c.level.m_8767_(c.dust(1.1F), q.f_82479_, q.f_82480_, q.f_82481_, 1, 0.02, 0.02, 0.02, 0.0);
            if (i % 4 == 0) {
               c.level.m_8767_(c.trail, q.f_82479_, q.f_82480_, q.f_82481_, 1, 0.03, 0.03, 0.03, 0.005);
            }

            t += 0.3;
         }
      }
   }

   static final class Cast {
      final ServerPlayer player;
      final ServerLevel level;
      final CustomSpell s;
      final CustomLimits limits;
      final boolean destructive;
      final ParticleOptions trail;
      final SoundEvent impactSound;
      final boolean harmful;
      Vec3 look;
      Vec3 origin;
      final int[] blocksLeft = new int[1];
      int projectilesLeft;
      int bolts;
      int lights;
      long lastImpactSound = -1L;
      boolean casterMoved;
      boolean swapped;
      boolean dashed;
      boolean worldDone;
      boolean grewNothing;
      boolean toldLimited;

      Cast(ServerPlayer player, ServerLevel level, CustomSpell s, CustomLimits limits, Vec3 look, Vec3 origin) {
         this.player = player;
         this.level = level;
         this.s = s;
         this.limits = limits;
         this.destructive = limits.allowDestructive;
         this.look = look;
         this.origin = origin;
         this.trail = SpellRegistry.particle(s.particle, s.color, 1.2F);
         this.impactSound = SpellRegistry.sound(s.impactSound);
         this.blocksLeft[0] = limits.maxBlocks;
         this.projectilesLeft = limits.maxProjectiles;
         this.harmful = CustomSpellCaster.harmful(s);
      }

      float damage() {
         return 1.5F * this.s.power;
      }

      int ticks() {
         return this.s.duration * 20;
      }

      ParticleOptions dust(float size) {
         return Mc.dust(this.s.color, size);
      }

      int revertTicks() {
         return this.limits.revertSeconds * 20;
      }

      void limited() {
         if (!this.toldLimited) {
            this.toldLimited = true;
            Mc.actionBar(this.player, Mc.tr("message.glyphmagic.custom.limited").m_130940_(ChatFormatting.GRAY));
         }
      }
   }

   private static final class Hit {
      final Vec3 center;
      final Vec3 from;
      final List<LivingEntity> entities;
      final Entity direct;
      final int radius;
      final List<BlockPos> region;
      final boolean self;
      final boolean once;

      Hit(Vec3 center, Vec3 from, List<LivingEntity> entities, Entity direct, int radius, List<BlockPos> region, boolean self, boolean once) {
         this.center = center;
         this.from = from;
         this.entities = entities;
         this.direct = direct;
         this.radius = radius;
         this.region = region;
         this.self = self;
         this.once = once;
      }
   }
}
