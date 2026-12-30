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
            Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.unknown").withStyle(ChatFormatting.GRAY));
         } else {
            Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.disabled").withStyle(ChatFormatting.RED));
         }

         SpellCaster.fizzle(level, origin);
      } else {
         run(player, level, raw, look, origin);
      }
   }

   static void run(ServerPlayer player, ServerLevel level, CustomSpell raw, Vec3 look, Vec3 origin) {
      CustomLimits limits = CustomSpellServer.limitsFor(player);
      if (!limits.allowCustom) {
         Mc.actionBar(player, Mc.tr("message.glyphmagic.custom.disabled").withStyle(ChatFormatting.RED));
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
         if (!CustomSoundServer.play(level, player, c.s.castSound, origin, SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.0F)) {
            SpellCaster.sound(level, origin, castSound != null ? castSound : SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.3F);
         }

         if (c.s.parts.isEmpty()) {
            SpellCaster.fizzle(level, origin);
         } else {
            deliver(c);

            for (int i = 1; i <= c.s.repeat; i++) {
               ServerScheduler.schedule(level, i * 10, () -> {
                  if (c.player.isAlive() && Mc.level(c.player) == c.level) {
                     c.look = c.player.getLookAngle();
                     c.origin = c.player.getEyePosition();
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
      Vec3 feet = p.position();
      Vec3 mid = feet.add(0.0, p.getBbHeight() / 2.0F, 0.0);
      c.level.sendParticles(c.dust(1.4F), mid.x, mid.y, mid.z, 30, 0.5, 0.8, 0.5, 0.0);
      c.level.sendParticles(c.trail, mid.x, mid.y, mid.z, 12, 0.4, 0.6, 0.4, 0.02);
      if (shoot != null) {
         fan(c, shoot, c.origin, c.look);
      }

      List<LivingEntity> me = new ArrayList();
      me.add(p);
      effects(c, new CustomSpellCaster.Hit(feet, feet, me, null, c.s.radius, null, true, true));
   }

   private static void area(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 feet = c.player.position();
      Vec3 mid = feet.add(0.0, c.player.getBbHeight() / 2.0F, 0.0);
      int r = c.s.radius;
      circle(c, feet.add(0.0, 0.15, 0.0), r, c.trail);
      expandingRings(c, feet.add(0.0, 0.15, 0.0), r);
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

         impact(c, point, null, c.player.position(), c.s.radius);
      }
   }

   private static void beam(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 eye = c.player.getEyePosition();
      Vec3 aim = SpellCaster.crosshairTarget(c.player, c.level, c.look, c.s.range).subtract(c.origin);
      Vec3 dir = aim.lengthSqr() < 1.0E-4 ? c.look : aim.normalize();
      int n = c.s.multishot;
      Set<LivingEntity> already = new HashSet();

      for (int i = 0; i < n; i++) {
         Vec3 d = spreadDir(dir, i, n, c.s.spread);
         Vec3 far = eye.add(d.scale(c.s.range));
         BlockHitResult block = c.level.clip(new ClipContext(eye, far, Block.COLLIDER, Fluid.NONE, c.player));
         Vec3 end = block.getType() == Type.MISS ? far : block.getLocation();
         line(c, c.origin, end);
         List<LivingEntity> hits = new ArrayList();
         double pad = 0.3 + c.s.radius * 0.05;

         for (LivingEntity e : c.level
            .getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(1.0 + pad), ex -> ex != c.player && ex.isAlive() && !ex.isSpectator())) {
            if (!already.contains(e) && e.getBoundingBox().inflate(pad).clip(eye, end).isPresent()) {
               hits.add(e);
            }
         }

         Vec3 from = eye;
         hits.sort(Comparator.comparingDouble(ex -> ex.distanceToSqr(from)));
         already.addAll(hits);
         if (shoot != null) {
            launch(c, shoot, c.origin, d, false);
         }

         effects(
            c,
            new CustomSpellCaster.Hit(
               end.subtract(d.scale(0.3)), eye, hits, hits.isEmpty() ? null : (Entity)hits.get(0), Math.max(1, c.s.radius / 2), null, false, true
            )
         );
      }
   }

   private static void projectile(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 aim = SpellCaster.crosshairTarget(c.player, c.level, c.look, c.s.range).subtract(c.origin);
      Vec3 dir = aim.lengthSqr() < 1.0E-4 ? c.look : aim.normalize();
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
         circle(c, point.add(0.0, 0.2, 0.0), r, c.trail);
         int drops = Math.min(30, c.s.multishot * 3);
         BlockHitResult up = c.level
            .clip(new ClipContext(point.add(0.0, 0.5, 0.0), point.add(0.0, 14.0, 0.0), Block.COLLIDER, Fluid.NONE, c.player));
         double top = up.getType() == Type.MISS ? point.y + 14.0 : Math.max(point.y + 1.5, up.getLocation().y - 1.0);

         for (int i = 0; i < drops; i++) {
            int delay = i * 40 / Math.max(1, drops) + c.level.getRandom().nextInt(3);
            ServerScheduler.schedule(c.level, delay, () -> {
               if (c.player.isAlive() && Mc.level(c.player) == c.level) {
                  double a = c.level.getRandom().nextDouble() * Math.PI * 2.0;
                  double d = Math.sqrt(c.level.getRandom().nextDouble()) * r;
                  Vec3 start = new Vec3(point.x + Math.cos(a) * d, top - c.level.getRandom().nextDouble() * 2.0, point.z + Math.sin(a) * d);
                  Vec3 down = new Vec3((c.level.getRandom().nextDouble() - 0.5) * 0.15, -1.0, (c.level.getRandom().nextDouble() - 0.5) * 0.15).normalize();
                  if (shoot != null) {
                     launch(c, shoot, start, down, true);
                  } else {
                     step(c, start, down, 0.0, top - point.y + 6.0, boltSpeed(c), Math.max(1, c.s.radius / 3));
                  }
               }
            });
         }
      }
   }

   private static void cone(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 eye = c.player.getEyePosition();
      double half = Math.toRadians(15 + c.s.spread);
      double cos = Math.cos(half);
      double range = c.s.range;

      for (int i = 0; i < 60; i++) {
         Vec3 d = SpellCaster.randomInCone(c.level, c.look, 15 + c.s.spread).scale(0.6 + c.level.getRandom().nextDouble() * 0.9);
         c.level
            .sendParticles(i % 2 == 0 ? c.trail : c.dust(1.1F), c.origin.x, c.origin.y, c.origin.z, 0, d.x, d.y, d.z, 1.0);
      }

      List<LivingEntity> hits = new ArrayList();

      for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, c.player.getBoundingBox().inflate(range), ex -> ex != c.player && ex.isAlive() && !ex.isSpectator())) {
         Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
         double dist = to.length();
         if (!(dist > range) && (!(dist > 1.2) || !(to.normalize().dot(c.look) < cos))) {
            BlockHitResult wall = c.level.clip(new ClipContext(eye, e.getBoundingBox().getCenter(), Block.COLLIDER, Fluid.NONE, c.player));
            if (wall.getType() == Type.MISS) {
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
                  .add(base.getX() - eye.x, base.getY() - eye.y, base.getZ() - eye.z);
               double dist = to.length();
               if (!(dist < 1.0) && !(dist > reach) && !(to.normalize().dot(c.look) < cos)) {
                  region.add(base.offset(dx, dy, dz));
               }
            }
         }
      }

      if (shoot != null) {
         fan(c, shoot, c.origin, c.look);
      }

      Vec3 center = eye.add(c.look.scale(Math.min(range, reach) / 2.0));
      effects(c, new CustomSpellCaster.Hit(center, eye, hits, hits.isEmpty() ? null : (Entity)hits.get(0), c.s.radius, region, false, true));
   }

   private static void ring(CustomSpellCaster.Cast c, SpellPart shoot) {
      Vec3 feet = c.player.position();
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
               if (c.player.isAlive() && Mc.level(c.player) == c.level) {
                  circle(c, feet.add(0.0, 0.2, 0.0), r1, r1 * 10.0 % 3.0 < 1.0 ? c.trail : null);
                  List<LivingEntity> hits = new ArrayList();

                  for (LivingEntity e : c.level
                     .getEntitiesOfClass(LivingEntity.class, new AABB(feet, feet).inflate(r1 + 1.0, 3.0, r1 + 1.0), ex -> ex != c.player && ex.isAlive() && !ex.isSpectator())) {
                     if (!done.contains(e)) {
                        double d = Math.sqrt(Mc.horizontalDistanceSqr(e.position().subtract(feet)));
                        if (d <= r1 + e.getBbWidth() / 2.0F && Math.abs(e.getY() - feet.y) < 3.0) {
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
                              band.add(fb.offset(dx, dy, dz));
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
      if (c.player.isAlive() && Mc.level(c.player) == c.level) {
         double len = Math.min(speed, range - travelled);
         Vec3 next = pos.add(dir.scale(len));
         BlockHitResult block = c.level.clip(new ClipContext(pos, next, Block.COLLIDER, Fluid.NONE, c.player));
         Vec3 end = block.getType() == Type.MISS ? next : block.getLocation();
         AABB box = new AABB(pos, end).inflate(1.0);
         EntityHitResult hitEntity = ProjectileUtil.getEntityHitResult(
            c.player,
            pos,
            end,
            box,
            e -> e != c.player && !e.isSpectator() && e.isPickable() && e.isAlive() && (!c.harmful || !isFriendly(c, e)),
            pos.distanceToSqr(end) + 1.0
         );
         Vec3 drawTo = hitEntity != null ? hitEntity.getLocation() : end;

         for (double d = 0.0; d <= pos.distanceTo(drawTo); d += 0.35) {
            Vec3 q = pos.add(dir.scale(d));
            c.level.sendParticles(c.dust(1.3F), q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0.0);
         }

         c.level.sendParticles(c.trail, drawTo.x, drawTo.y, drawTo.z, 2, 0.05, 0.05, 0.05, 0.01);
         if (hitEntity != null) {
            Entity e = hitEntity.getEntity();
            impact(c, e.getBoundingBox().getCenter(), e, pos, radius);
         } else if (block.getType() != Type.MISS) {
            impact(c, block.getLocation().subtract(dir.scale(0.2)), null, pos, radius);
         } else {
            double done = travelled + len;
            if (done >= range - 0.001) {
               if (c.s.has(PartType.MOVEMENT)) {
                  impact(c, next, null, pos, radius);
               } else {
                  c.level.sendParticles(ParticleTypes.POOF, next.x, next.y, next.z, 6, 0.1, 0.1, 0.1, 0.02);
               }
            } else {
               ServerScheduler.schedule(c.level, 1, () -> step(c, next, dir, done, range, speed, radius));
            }
         }
      }
   }

   private static void impact(CustomSpellCaster.Cast c, Vec3 point, Entity direct, Vec3 from, int radius) {
      c.level.sendParticles(c.dust(1.6F), point.x, point.y, point.z, 24, 0.3, 0.3, 0.3, 0.0);
      if (radius > 1) {
         circle(c, point.add(0.0, 0.1, 0.0), radius, c.trail);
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
      double base = Math.toRadians(c.player.getYRot());

      for (int i = 0; i < n; i++) {
         double a = base + i * Math.PI * 2.0 / n;
         launch(c, shoot, from, new Vec3(-Math.sin(a), 0.08, Math.cos(a)).normalize(), false);
      }
   }

   private static void aimAt(CustomSpellCaster.Cast c, SpellPart shoot, Vec3 point) {
      Vec3 d = point.subtract(c.origin);
      fan(c, shoot, c.origin, d.lengthSqr() < 1.0E-4 ? c.look : d.normalize());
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
         float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
         float pitch = (float)Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
         Mc.moveTo(p, from.x, from.y - p.getBbHeight() / 2.0F, from.z, yaw, pitch);
         p.setOwner(c.player);
         p.shoot(dir.x, dir.y, dir.z, (float)projectileSpeed(c), 0.0F);
         if (p instanceof AbstractHurtingProjectile h) {
            h.xPower = dir.x * 0.1;
            h.yPower = dir.y * 0.1;
            h.zPower = dir.z * 0.1;
         }

         if (p instanceof AbstractArrow) {
            ((AbstractArrow)p).pickup = Pickup.DISALLOWED;
         }

         if (p instanceof WitherSkull && shoot.mode == 1) {
            ((WitherSkull)p).setDangerous(true);
         }

         if (!c.level.addFreshEntity(p)) {
            return false;
         }

         c.projectilesLeft--;
         if (carrier && c.s.parts.size() > 1) {
            track(c, p, 0, p.position(), 0);
         }

         return true;
      }
   }

   private static void track(CustomSpellCaster.Cast c, Entity proj, int age, Vec3 last, int still) {
      ServerScheduler.schedule(
         c.level,
         1,
         () -> {
            boolean gone = !proj.isAlive();
            Vec3 pos = gone ? last : proj.position();
            int st = !gone && pos.distanceToSqr(last) < 9.0E-4 ? still + 1 : 0;
            if (!gone && st < 2 && age <= 200) {
               track(c, proj, age + 1, pos, st);
            } else {
               Entity hit = null;
               double best = 4.84F;

               for (LivingEntity e : c.level
                  .getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(2.2), ex -> ex != c.player && ex.isAlive() && !ex.isSpectator())) {
                  double d = e.getBoundingBox().getCenter().distanceToSqr(pos);
                  if (d < best) {
                     best = d;
                     hit = e;
                  }
               }

               impact(c, pos, hit, c.origin, Math.max(1, c.s.delivery == CustomDelivery.RAIN ? c.s.radius / 3 : c.s.radius));
               if (!gone && (proj instanceof AbstractArrow || age > 200)) {
                  ServerScheduler.schedule(c.level, 30, () -> {
                     if (proj.isAlive()) {
                        proj.discard();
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
                  .sendParticles(c.dust(big ? 1.8F : 1.0F), h.center.x, h.center.y + 0.3, h.center.z, big ? 10 : 3, 0.2, 0.2, 0.2, 0.0)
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
      long now = c.level.getGameTime();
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

      c.level.sendParticles(c.trail, h.center.x, h.center.y + 0.2, h.center.z, 10, 0.3, 0.3, 0.3, 0.03);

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
         boolean good = effect.isBeneficial();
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
         Vec3 mid = e.getBoundingBox().getCenter();
         c.level
            .sendParticles(
               (ParticleOptions)(p.mode == 1
                  ? ParticleTypes.FLAME
                  : (p.mode == 2 ? Particles.SNOWFLAKE : (p.mode == 3 ? Particles.SPARK : ParticleTypes.CRIT))),
               mid.x,
               mid.y,
               mid.z,
               12,
               e.getBbWidth() / 2.0F,
               e.getBbHeight() / 3.0F,
               e.getBbWidth() / 2.0F,
               0.2
            );
      }
   }

   private static DamageSource damageSource(CustomSpellCaster.Cast c, LivingEntity target, int type) {
      switch (type) {
         case 1:
            return target.damageSources().onFire();
         case 2:
            return target.damageSources().freeze();
         case 3:
            return target.damageSources().lightningBolt();
         default:
            return Mc.indirectMagic(c.player, c.player);
      }
   }

   private static void elemental(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      switch (p.mode) {
         case 0:
            for (LivingEntity e : targets(c, h)) {
               Mc.setOnFire(e, Math.max(2, Math.min(15, c.s.duration)));
               Vec3 mid = e.getBoundingBox().getCenter();
               c.level
                  .sendParticles(
                     ParticleTypes.FLAME, mid.x, mid.y, mid.z, 12, e.getBbWidth() / 2.0F, e.getBbHeight() / 3.0F, e.getBbWidth() / 2.0F, 0.02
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
               bolt(c, e.position());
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
      e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + Math.min(t, 300)));
      e.clearFire();
      Vec3 mid = e.getBoundingBox().getCenter();
      c.level.sendParticles(Particles.SNOWFLAKE, mid.x, mid.y, mid.z, 16, e.getBbWidth() / 2.0F, e.getBbHeight() / 2.0F, e.getBbWidth() / 2.0F, 0.02);
   }

   private static MobEffect slowness() {
      return MobEffects.MOVEMENT_SLOWDOWN;
   }

   private static void movement(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      ServerPlayer me = c.player;
      if (h.self) {
         switch (p.mode) {
            case 0:
               launchEntity(me, c.look.scale(-(0.6 + c.s.power * 0.15)).add(0.0, 0.3, 0.0));
               slowFall(c);
               break;
            case 1:
               Vec3 to = SpellCaster.crosshairTarget(me, c.level, c.look, c.s.range);
               Vec3 dir = to.subtract(me.getEyePosition());
               if (dir.lengthSqr() < 1.0E-4) {
                  dir = c.look;
               }

               launchEntity(me, dir.normalize().scale(Math.min(2.6, 0.8 + c.s.power * 0.18)).add(0.0, 0.3, 0.0));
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
                  Vec3 away = e.getBoundingBox().getCenter().subtract(h.from);
                  push(e, away.lengthSqr() < 1.0E-4 ? c.look : away, c.s.power);
               }
               break;
            case 1:
               for (LivingEntity e : targets(c, h)) {
                  Vec3 mid = e.getBoundingBox().getCenter();
                  Vec3 to = me.position().add(0.0, me.getBbHeight() / 2.0F, 0.0).subtract(mid);
                  double dist = to.length();
                  if (dist > 0.001) {
                     launchEntity(e, to.scale(Math.min(0.35 + c.s.power * 0.18, dist * 0.3) / dist).add(0.0, 0.18, 0.0));
                  }

                  c.level.sendParticles(ParticleTypes.REVERSE_PORTAL, mid.x, mid.y, mid.z, 12, 0.3, 0.4, 0.3, 0.05);
               }
               break;
            case 2:
               for (LivingEntity e : targets(c, h)) {
                  launchEntity(e, new Vec3(e.getDeltaMovement().x * 0.3, 0.5 + c.s.power * 0.1, e.getDeltaMovement().z * 0.3));
                  Vec3 f = e.position();
                  c.level.sendParticles(ParticleTypes.CLOUD, f.x, f.y + 0.1, f.z, 10, 0.3, 0.05, 0.3, 0.04);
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
      Mc.addEffect(c.player, new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, true), c.player);
   }

   private static void dash(CustomSpellCaster.Cast c) {
      if (!c.dashed) {
         c.dashed = true;
         Vec3 f = c.player.position();
         launchEntity(c.player, c.look.scale(Math.min(2.6, 0.6 + c.s.power * 0.2)).add(0.0, 0.15, 0.0));
         slowFall(c);
         c.level.sendParticles(ParticleTypes.CLOUD, f.x, f.y + 0.2, f.z, 25, 0.4, 0.1, 0.4, 0.05);
         SpellCaster.sound(c.level, f, SoundEvents.PHANTOM_SWOOP, 1.0F, 1.2F);
      }
   }

   private static Entity crosshairEntity(CustomSpellCaster.Cast c) {
      Vec3 eye = c.player.getEyePosition();
      Vec3 end = eye.add(c.look.scale(c.s.range));
      EntityHitResult hit = ProjectileUtil.getEntityHitResult(
         c.player,
         eye,
         end,
         c.player.getBoundingBox().expandTowards(c.look.scale(c.s.range)).inflate(1.0),
         e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(),
         c.s.range * c.s.range
      );
      return hit == null ? null : hit.getEntity();
   }

   private static void swap(CustomSpellCaster.Cast c, Entity other) {
      if (!c.swapped && other != null && other != c.player && other instanceof LivingEntity) {
         if (mayHarm(c, (LivingEntity)other)
            || other instanceof Player && c.player.canHarmPlayer((Player)other)
            || !(other instanceof Player) && !isFriendly(c, other)) {
            c.swapped = true;
            Vec3 a = c.player.position();
            Vec3 b = other.position();
            c.level.sendParticles(ParticleTypes.PORTAL, a.x, a.y + 1.0, a.z, 30, 0.3, 0.6, 0.3, 0.3);
            c.level.sendParticles(ParticleTypes.PORTAL, b.x, b.y + 1.0, b.z, 30, 0.3, 0.6, 0.3, 0.3);
            c.player.stopRiding();
            other.stopRiding();
            McServer.teleport(c.player, b.x, b.y, b.z);
            other.teleportTo(a.x, a.y, a.z);
            Mc.resetFallDistance(c.player);
            Mc.resetFallDistance(other);
            SpellCaster.sound(c.level, a, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.0F);
            SpellCaster.sound(c.level, b, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.3F);
         }
      }
   }

   private static void utility(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      switch (p.mode) {
         case 0:
            for (LivingEntity e : helped(c, h)) {
               e.heal(c.s.power * 2.0F);
               Vec3 mid = e.getBoundingBox().getCenter();
               c.level.sendParticles(ParticleTypes.HEART, mid.x, mid.y + e.getBbHeight() / 2.0F, mid.z, 4, 0.4, 0.3, 0.4, 0.1);
               c.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mid.x, mid.y, mid.z, 10, 0.4, 0.5, 0.4, 0.1);
            }
            break;
         case 1:
            for (LivingEntity e : helped(c, h)) {
               if (e instanceof Player) {
                  ((Player)e).getFoodData().eat(Math.max(1, c.s.power), 0.6F);
               }

               Vec3 mid = e.getBoundingBox().getCenter();
               c.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mid.x, mid.y, mid.z, 8, 0.4, 0.5, 0.4, 0.1);
            }

            SpellCaster.sound(c.level, h.center, SoundEvents.PLAYER_BURP, 0.7F, 1.2F);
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
               e.clearFire();
            }

            for (BlockPos pos : region(c, h, 10)) {
               if (c.level.getBlockState(pos).getBlock() == Blocks.FIRE) {
                  c.level.removeBlock(pos, false);
               }
            }

            c.level
               .sendParticles(ParticleTypes.CLOUD, h.center.x, h.center.y + 0.5, h.center.z, 20, h.radius * 0.4, 0.3, h.radius * 0.4, 0.02);
            SpellCaster.sound(c.level, h.center, SoundEvents.FIRE_EXTINGUISH, 0.8F, 1.0F);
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
                  Vec3 mid = e.getBoundingBox().getCenter();
                  c.level.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 20, 0.5, 0.6, 0.5, 0.02);
               }
            }
      }
   }

   private static MobEffect resistance() {
      return MobEffects.DAMAGE_RESISTANCE;
   }

   private static MobEffect glowing() {
      return MobEffects.GLOWING;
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
         Vec3 o = c.player.position();
         c.level.sendParticles(ParticleTypes.END_ROD, o.x, o.y + 2.0, o.z, 40, 1.5, 1.5, 1.5, 0.05);
         SpellCaster.sound(c.level, o, Sounds.TRIDENT_THUNDER, 0.6F, 1.4F);
      }
   }

   private static void summon(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      EntityType<?> type = SpellRegistry.entity(p.id);
      if (type != null) {
         boolean ally = p.mode == 0;
         long until = c.level.getGameTime() + p.seconds * 20L;
         int room = c.limits.maxSummons - Summons.alive(c.player.getUUID());
         int n = Math.min(p.level, room);
         if (n < p.level) {
            c.limited();
         }

         Vec3 base = h.self ? c.player.position().add(c.look.x * 2.0, 0.0, c.look.z * 2.0) : h.center;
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
            Vec3 at = base.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
            Mc.moveTo(mob, at.x, at.y, at.z, c.player.getYRot(), 0.0F);

            for (int up = 0; up < 3 && !c.level.noCollision(mob); up++) {
               Mc.moveTo(mob, at.x, at.y + up + 1.0, at.z, c.player.getYRot(), 0.0F);
            }

            if (!c.level.noCollision(mob)) {
               Mc.moveTo(mob, base.x, base.y + 0.5, base.z, c.player.getYRot(), 0.0F);
            }

            Summons.mark(mob, c.player, ally, until);
            if (c.level.addFreshEntity(mob)) {
               spawned++;
               Vec3 m = mob.position();
               c.level.sendParticles(ParticleTypes.WITCH, m.x, m.y + mob.getBbHeight() / 2.0F, m.z, 14, 0.3, 0.4, 0.3, 0.03);
               c.level.sendParticles(c.dust(1.4F), m.x, m.y + 0.2, m.z, 12, 0.4, 0.1, 0.4, 0.0);
            }
         }

         if (spawned > 0) {
            SpellCaster.sound(c.level, base, SoundEvents.EVOKER_PREPARE_SUMMON, 1.0F, 1.1F);
         }
      }
   }

   private static boolean permanent(CustomSpellCaster.Cast c, SpellPart p) {
      return p.permanent && c.limits.permanentBlocks;
   }

   private static void place(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      net.minecraft.world.level.block.Block block = SpellRegistry.block(p.id);
      if (block != null && block != Blocks.AIR) {
         BlockState state = block.defaultBlockState();
         boolean perm = permanent(c, p);
         BlockPos center = Mc.pos(h.self ? c.player.position().add(c.look.x * 2.5, 0.0, c.look.z * 2.5) : h.center);
         if (!c.level.getBlockState(center).isAir() && !Mc.canBeReplaced(c.level.getBlockState(center))) {
            center = center.above();
         }

         int r = Math.max(1, Math.min(8, c.s.radius));
         List<BlockPos> shape = new ArrayList();
         switch (p.mode) {
            case 1:
               Direction side = Direction.fromYRot(c.player.getYRot()).getClockWise();
               int height = Math.max(2, Math.min(6, r + 1));

               for (int w = -r; w <= r; w++) {
                  for (int y = 0; y < height; y++) {
                     shape.add(center.relative(side, w).above(y));
                  }
               }
               break;
            case 2:
               for (int y = 0; y < Math.max(3, r * 2); y++) {
                  shape.add(center.above(y));
               }
               break;
            case 3:
               for (BlockPos q : disc(center, r)) {
                  if (q.distSqr(center) > (r - 1) * (r - 1)) {
                     shape.add(q);
                  }
               }
               break;
            case 4:
               shape.addAll(shell(center, r, true));
               break;
            case 5:
               shape.addAll(shell(center.above(r / 2), r, false));
               break;
            case 6:
               shape.addAll(disc(center.below(), r));
               break;
            default:
               shape.add(center);
         }

         int placed = 0;

         for (BlockPos q : shape) {
            BlockState cur = c.level.getBlockState(q);
            boolean empty = cur.isAir() || Mc.canBeReplaced(cur) && (c.destructive || !cur.getFluidState().isEmpty());
            if (empty
               && state.canSurvive(c.level, q)
               && (
                  c.level
                        .getEntitiesOfClass(
                           LivingEntity.class, new AABB(q.getX(), q.getY(), q.getZ(), q.getX() + 1, q.getY() + 1, q.getZ() + 1)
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
            Vec3 v = Vec3.atCenterOf(center);
            c.level.sendParticles(c.dust(1.4F), v.x, v.y, v.z, 20, r * 0.4, r * 0.3, r * 0.4, 0.0);
            SpellCaster.sound(c.level, v, state.getSoundType().getPlaceSound(), 1.0F, 0.9F);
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
               out.add(center.offset(dx, 0, dz));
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
                  out.add(center.offset(dx, dy, dz));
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
                  out.add(mid.offset(dx, dy, dz));
               }
            }
         }
      }

      BlockPos m = mid;
      out.sort(Comparator.comparingDouble(q -> q.distSqr(m)));
      return out;
   }

   private static void transform(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, SpellPart p) {
      if (c.destructive) {
         net.minecraft.world.level.block.Block to = SpellRegistry.block(p.id);
         if (to != null) {
            net.minecraft.world.level.block.Block from = p.from.isEmpty() ? null : SpellRegistry.block(p.from);
            if (p.from.isEmpty() || from != null) {
               BlockState toState = to.defaultBlockState();
               boolean perm = permanent(c, p);
               boolean onTop = !toState.isAir() && !toState.isCollisionShapeFullBlock(c.level, BlockPos.ZERO) && toState.getFluidState().isEmpty();
               int changed = 0;

               for (BlockPos q : region(c, h, 12)) {
                  if (c.blocksLeft[0] <= 0) {
                     c.limited();
                     break;
                  }

                  BlockState cur = c.level.getBlockState(q);
                  if (!cur.isAir()
                     && cur.getBlock() != to
                     && (from != null ? cur.getBlock() == from && (cur.getFluidState().isEmpty() || cur.getFluidState().isSource()) : cur.getFluidState().isEmpty())
                     && !c.limits.blocked(OptionKind.BLOCK, SpellRegistry.id(cur.getBlock()))) {
                     if (onTop) {
                        BlockPos above = q.above();
                        if (c.level.getBlockState(above).isAir()
                           && toState.canSurvive(c.level, above)
                           && (from != null || cur.isCollisionShapeFullBlock(c.level, q))
                           && SpellBlocks.change(c.level, above, toState, c.player, perm, c.revertTicks(), c.blocksLeft)) {
                           changed++;
                        }
                     } else if (toState.canSurvive(c.level, q) && SpellBlocks.change(c.level, q, toState, c.player, perm, c.revertTicks(), c.blocksLeft)) {
                        changed++;
                     }
                  }
               }

               if (changed > 0) {
                  c.level.sendParticles(c.trail, h.center.x, h.center.y + 0.5, h.center.z, 30, h.radius * 0.4, 0.4, h.radius * 0.4, 0.02);
                  SpellCaster.sound(c.level, h.center, toState.getSoundType().getPlaceSound(), 1.0F, 0.8F);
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

            BlockState cur = c.level.getBlockState(q);
            if (!cur.isAir() && cur.getFluidState().isEmpty()) {
               float hard = cur.getDestroySpeed(c.level, q);
               if (!(hard < 0.0F) && !(hard > maxHardness) && !c.limits.blocked(OptionKind.BLOCK, SpellRegistry.id(cur.getBlock()))) {
                  if (keep) {
                     if (SpellBlocks.mayChange(c.level, q, c.player) && c.level.destroyBlock(q, true, c.player)) {
                        c.blocksLeft[0]--;
                        mined++;
                     }
                  } else if (SpellBlocks.change(c.level, q, Blocks.AIR.defaultBlockState(), c.player, false, c.revertTicks(), c.blocksLeft)) {
                     c.level.levelEvent(2001, q, net.minecraft.world.level.block.Block.getId(cur));
                     mined++;
                  }
               }
            }
         }

         if (mined > 0) {
            SpellCaster.sound(c.level, h.center, SoundEvents.STONE_BREAK, 1.0F, 0.8F);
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

            BlockState cur = c.level.getBlockState(q);
            if (!cur.getFluidState().isEmpty()
               && cur.getBlock() instanceof LiquidBlock
               && SpellBlocks.change(c.level, q, Blocks.AIR.defaultBlockState(), c.player, c.limits.permanentBlocks, c.revertTicks(), c.blocksLeft)) {
               drained++;
            }
         }

         if (drained > 0) {
            c.level.sendParticles(ParticleTypes.CLOUD, h.center.x, h.center.y, h.center.z, 30, h.radius * 0.4, 0.4, h.radius * 0.4, 0.02);
            SpellCaster.sound(c.level, h.center, SoundEvents.BUCKET_FILL, 1.0F, 0.9F);
         }
      }
   }

   private static void placeFluid(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h, boolean lava) {
      if (!lava || c.destructive) {
         BlockPos q = Mc.pos(h.self ? c.player.position().add(c.look.x * 2.0, 0.0, c.look.z * 2.0) : h.center);
         if (!c.level.getBlockState(q).isAir() && !Mc.canBeReplaced(c.level.getBlockState(q))) {
            q = q.above();
         }

         BlockState state = (lava ? Blocks.LAVA : Blocks.WATER).defaultBlockState();
         boolean nether = !lava && c.level.dimension() == Level.NETHER;
         if (nether) {
            c.level.sendParticles(ParticleTypes.LARGE_SMOKE, q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
            SpellCaster.sound(c.level, Vec3.atCenterOf(q), SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.6F);
         } else {
            if (SpellBlocks.change(c.level, q, state, c.player, c.limits.permanentBlocks, c.revertTicks(), c.blocksLeft)) {
               SpellCaster.sound(c.level, Vec3.atCenterOf(q), lava ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY, 1.0F, 1.0F);
            }
         }
      }
   }

   private static boolean harmful(CustomSpell s) {
      for (SpellPart p : s.parts) {
         switch (p.type) {
            case STATUS:
               MobEffect e = SpellRegistry.effect(p.id);
               if (e != null && !e.isBeneficial() && p.mode != 1) {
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
         return !other.isCreative() && !other.isSpectator() ? c.player.canHarmPlayer(other) : false;
      } else {
         return true;
      }
   }

   private static List<LivingEntity> around(CustomSpellCaster.Cast c, Vec3 center, double radius) {
      List<LivingEntity> out = new ArrayList();

      for (LivingEntity e : c.level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius + 2.0), ex -> ex.isAlive() && !ex.isSpectator())) {
         if (e.getBoundingBox().getCenter().distanceTo(center) <= radius + e.getBbWidth() / 2.0F) {
            out.add(e);
         }
      }

      return out;
   }

   private static void push(LivingEntity e, Vec3 dir, int power) {
      Vec3 flat = new Vec3(dir.x, 0.0, dir.z);
      flat = flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize();
      launchEntity(e, flat.scale(0.4 + power * 0.22).add(0.0, 0.25 + power * 0.03, 0.0));
   }

   private static void launchEntity(Entity e, Vec3 velocity) {
      e.setDeltaMovement(velocity);
      e.hurtMarked = true;
      e.hasImpulse = true;
      Mc.resetFallDistance(e);
   }

   private static Vec3 spreadDir(Vec3 dir, int i, int n, int spread) {
      if (n > 1 && spread != 0) {
         double ang = Math.toRadians((i - (n - 1) / 2.0) * spread);
         double cos = Math.cos(ang);
         double sin = Math.sin(ang);
         return new Vec3(dir.x * cos - dir.z * sin, dir.y, dir.x * sin + dir.z * cos).normalize();
      } else {
         return dir;
      }
   }

   private static void teleportForward(CustomSpellCaster.Cast c) {
      Vec3 eye = c.player.getEyePosition();
      BlockHitResult hit = c.level.clip(new ClipContext(eye, eye.add(c.look.scale(c.s.range)), Block.COLLIDER, Fluid.NONE, c.player));
      double max = hit.getType() == Type.MISS ? c.s.range : hit.getLocation().distanceTo(eye) - 0.4;
      double eyeH = c.player.getEyeHeight();

      for (double d = max; d >= 1.5; d -= 0.5) {
         Vec3 feet = eye.add(c.look.scale(d)).subtract(0.0, eyeH, 0.0);

         for (double dy : new double[]{0.0, 0.6, 1.2, -0.6, -1.2}) {
            if (SpellCaster.isSafe(c.player, c.level, feet.add(0.0, dy, 0.0))) {
               moveCaster(c, feet.add(0.0, dy, 0.0));
               return;
            }
         }
      }

      SpellCaster.fizzle(c.level, c.origin);
   }

   private static void teleportTo(CustomSpellCaster.Cast c, Vec3 point) {
      Vec3 back = c.player.position().subtract(point);
      Vec3 step = back.lengthSqr() < 1.0E-4 ? Vec3.ZERO : back.normalize().scale(0.5);

      for (int i = 0; i < 8; i++) {
         Vec3 base = point.add(step.scale(i));

         for (double dy : new double[]{0.0, 1.0, -1.0, 2.0, -2.0}) {
            Vec3 feet = base.add(0.0, dy, 0.0);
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
         Vec3 lower = dest.subtract(0.0, 0.5, 0.0);
         if (!SpellCaster.isSafe(c.player, c.level, lower)) {
            break;
         }

         dest = lower;
      }

      Vec3 from = c.player.position();
      c.level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + 1.0, from.z, 50, 0.4, 0.8, 0.4, 0.4);
      c.level.sendParticles(c.dust(1.4F), from.x, from.y + 1.0, from.z, 20, 0.4, 0.8, 0.4, 0.0);
      SpellCaster.sound(c.level, from, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.2F);
      c.player.stopRiding();
      McServer.teleport(c.player, dest.x, dest.y, dest.z);
      Mc.resetFallDistance(c.player);
      c.level.sendParticles(ParticleTypes.REVERSE_PORTAL, dest.x, dest.y + 1.0, dest.z, 50, 0.4, 0.8, 0.4, 0.08);
      c.level.sendParticles(c.dust(1.4F), dest.x, dest.y + 1.0, dest.z, 20, 0.4, 0.8, 0.4, 0.0);
      SpellCaster.sound(c.level, dest, SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.5F);
   }

   private static void scatter(CustomSpellCaster.Cast c, LivingEntity e) {
      double dist = Math.max(3, c.s.radius * 2);

      for (int tries = 0; tries < 16; tries++) {
         double a = c.level.getRandom().nextDouble() * Math.PI * 2.0;
         double r = dist * (0.5 + 0.5 * c.level.getRandom().nextDouble());
         double dx = Math.cos(a) * r;
         double dz = Math.sin(a) * r;

         for (int dy = 2; dy >= -3; dy--) {
            AABB box = e.getBoundingBox().move(dx, dy, dz);
            if (c.level.noCollision(e, box) && !c.level.noCollision(e, box.move(0.0, -0.6, 0.0))) {
               Vec3 from = e.position();
               c.level.sendParticles(ParticleTypes.PORTAL, from.x, from.y + e.getBbHeight() / 2.0F, from.z, 20, 0.3, 0.5, 0.3, 0.3);
               e.teleportTo(from.x + dx, from.y + dy, from.z + dz);
               c.level
                  .sendParticles(ParticleTypes.REVERSE_PORTAL, from.x + dx, from.y + dy + e.getBbHeight() / 2.0F, from.z + dz, 20, 0.3, 0.5, 0.3, 0.05);
               return;
            }
         }
      }
   }

   private static void igniteGround(CustomSpellCaster.Cast c, Vec3 center, int radius) {
      int fires = Math.min(30, 2 + radius * 2);
      BlockState fire = Blocks.FIRE.defaultBlockState();

      for (int i = 0; i < fires * 3 && fires > 0; i++) {
         double a = c.level.getRandom().nextDouble() * Math.PI * 2.0;
         double r = Math.sqrt(c.level.getRandom().nextDouble()) * radius;
         BlockPos col = Mc.pos(center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r);

         for (int dy = 2; dy >= -3; dy--) {
            BlockPos pos = col.above(dy);
            if (c.level.getBlockState(pos).isAir() && fire.canSurvive(c.level, pos) && c.level.mayInteract(c.player, pos)) {
               c.level.setBlockAndUpdate(pos, fire);
               fires--;
               break;
            }
         }
      }
   }

   private static void freezeGround(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      for (BlockPos pos : region(c, h, 8)) {
         BlockState state = c.level.getBlockState(pos);
         if (state.getBlock() == Blocks.FIRE) {
            c.level.removeBlock(pos, false);
         } else if (c.destructive
            && state.getBlock() == Blocks.WATER
            && state.getFluidState().isSource()
            && c.level.getBlockState(pos.above()).isAir()
            && SpellBlocks.change(c.level, pos, Blocks.ICE.defaultBlockState(), c.player, false, c.revertTicks(), c.blocksLeft)) {
            c.level.sendParticles(Particles.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 2, 0.3, 0.05, 0.3, 0.01);
         }
      }
   }

   private static void bolt(CustomSpellCaster.Cast c, Vec3 at) {
      if (c.bolts++ < 6) {
         LightningBolt bolt = Mc.create(EntityType.LIGHTNING_BOLT, c.level);
         if (bolt != null) {
            Mc.moveTo(bolt, at.x, at.y, at.z);
            bolt.setCause(c.player);
            bolt.setVisualOnly(true);
            c.level.addFreshEntity(bolt);
            c.level.sendParticles(Particles.SPARK, at.x, at.y + 0.5, at.z, 30, 0.6, 0.8, 0.6, 0.3);
            if (c.destructive) {
               BlockPos pos = Mc.pos(at);
               BlockState fire = Blocks.FIRE.defaultBlockState();
               if (c.level.getBlockState(pos).isAir() && fire.canSurvive(c.level, pos) && c.level.mayInteract(c.player, pos)) {
                  c.level.setBlockAndUpdate(pos, fire);
               }
            }
         }
      }
   }

   private static void explode(CustomSpellCaster.Cast c, Vec3 at, int level) {
      float power = Math.max(1, Math.min(c.limits.maxExplosion, level));
      c.level.explode(c.player, at.x, at.y, at.z, power, false, c.destructive ? ExplosionInteraction.TNT : ExplosionInteraction.NONE);
      c.level.sendParticles(c.dust(2.0F), at.x, at.y + 0.5, at.z, 40, power * 0.4, power * 0.3, power * 0.4, 0.0);
   }

   private static void grow(CustomSpellCaster.Cast c, CustomSpellCaster.Hit h) {
      BlockPos center = Mc.pos(h.center);
      int r = Math.max(1, Math.min(h.radius, 12));
      ItemStack meal = new ItemStack(Items.BONE_MEAL, 64);
      int grown = 0;
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -r; dx <= r; dx++) {
         for (int dz = -r; dz <= r; dz++) {
            if (dx * dx + dz * dz <= r * r) {
               for (int dy = -3; dy <= 3; dy++) {
                  pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                  net.minecraft.world.level.block.Block b = c.level.getBlockState(pos).getBlock();
                  boolean plant = b instanceof CropBlock
                     || b instanceof StemBlock
                     || b instanceof SaplingBlock
                     || b instanceof SweetBerryBushBlock
                     || b instanceof CocoaBlock
                     || b instanceof BambooSaplingBlock;
                  boolean grass = b instanceof GrassBlock && c.level.getRandom().nextFloat() < 0.18F && c.level.getBlockState(pos.above()).isAir();
                  if (plant || grass) {
                     BlockPos at = pos.immutable();
                     boolean any = false;

                     for (int i = 0; i < Math.max(1, c.s.power / 3); i++) {
                        meal.setCount(64);
                        if (Platform.get().applyBonemeal(meal, c.level, at, c.player)) {
                           any = true;
                        }
                     }

                     if (any) {
                        c.level.levelEvent(1505, at, 0);
                        grown++;
                     }
                  }
               }
            }
         }
      }

      Vec3 p = Vec3.atBottomCenterOf(center);
      c.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.x, p.y + 1.0, p.z, 20, r * 0.4, 0.5, r * 0.4, 0.0);
      c.level.sendParticles(Particles.SPORE_BLOSSOM, p.x, p.y + 1.5, p.z, 20, r * 0.4, 1.0, r * 0.4, 0.0);
      if (grown == 0 && !c.grewNothing && h.once) {
         c.grewNothing = true;
         Mc.actionBar(c.player, Mc.tr("message.glyphmagic.nothing_to_grow"));
      }
   }

   private static void followingLight(CustomSpellCaster.Cast c) {
      for (LightOrb old : c.level.getEntities((EntityTypeTest)ModContent.LIGHT_ORB.get(), o -> o.isOwnedBy(c.player))) {
         old.expire();
      }

      LightOrb orb = Mc.create((EntityType<LightOrb>)ModContent.LIGHT_ORB.get(), c.level);
      if (orb != null) {
         orb.setOwner(c.player);
         orb.setLifetime(Math.max(c.ticks(), 200));
         Mc.moveTo(orb, c.origin.x, c.origin.y - 0.2, c.origin.z);
         c.level.addFreshEntity(orb);
         c.level.sendParticles(ParticleTypes.END_ROD, c.origin.x, c.origin.y, c.origin.z, 24, 0.1, 0.1, 0.1, 0.12);
         SpellCaster.sound(c.level, c.origin, Sounds.AMETHYST_CLUSTER_PLACE, 1.0F, 1.4F);
      }
   }

   private static void fixedLight(CustomSpellCaster.Cast c, Vec3 at) {
      if (c.lights++ < 4) {
         LightOrb orb = Mc.create((EntityType<LightOrb>)ModContent.LIGHT_ORB.get(), c.level);
         if (orb != null) {
            orb.setFixed(true);
            orb.setLifetime(Math.max(c.ticks(), 200));
            Mc.moveTo(orb, at.x, at.y + 0.3, at.z);
            c.level.addFreshEntity(orb);
            c.level.sendParticles(Particles.FLASH, at.x, at.y + 0.5, at.z, 1, 0.0, 0.0, 0.0, 0.0);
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
               snd = SoundEvents.SPLASH_POTION_BREAK;
               pitch = 1.2F;
               break;
            case SUMMON:
               snd = SoundEvents.EVOKER_CAST_SPELL;
               break;
            case PLACE:
            case TRANSFORM:
               snd = Sounds.AMETHYST_CLUSTER_PLACE;
               pitch = 0.8F;
               break;
            case DAMAGE:
               snd = SoundEvents.PLAYER_ATTACK_STRONG;
               pitch = 0.8F;
               break;
            case ELEMENTAL:
               switch (first.mode) {
                  case 0:
                     snd = SoundEvents.BLAZE_SHOOT;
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
                     snd = SoundEvents.FIRECHARGE_USE;
                     pitch = 0.7F;
                     break label26;
               }
            case MOVEMENT:
               snd = SoundEvents.PHANTOM_SWOOP;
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
         double x = center.x + Math.cos(a) * radius;
         double z = center.z + Math.sin(a) * radius;
         c.level.sendParticles(c.dust(1.2F), x, center.y, z, 1, 0.0, 0.05, 0.0, 0.0);
         if (extra != null && i % 3 == 0) {
            c.level.sendParticles(extra, x, center.y + 0.1, z, 1, 0.0, 0.05, 0.0, 0.01);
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
      Vec3 d = to.subtract(from);
      double len = d.length();
      if (!(len < 0.001)) {
         Vec3 u = d.scale(1.0 / len);
         int i = 0;

         for (double t = 0.0; t <= len; i++) {
            Vec3 q = from.add(u.scale(t));
            c.level.sendParticles(c.dust(1.1F), q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0.0);
            if (i % 4 == 0) {
               c.level.sendParticles(c.trail, q.x, q.y, q.z, 1, 0.03, 0.03, 0.03, 0.005);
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
            Mc.actionBar(this.player, Mc.tr("message.glyphmagic.custom.limited").withStyle(ChatFormatting.GRAY));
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
