package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Lembra os ultimos 5 segundos de cada jogador. */
public final class Rewind {
   private static final int STEP = 5;
   private static final int KEEP = 20;
   private static final Map<UUID, Deque<Moment>> PAST = new HashMap<>();

   private Rewind() {
   }

   public static void record(ServerPlayer p) {
      if (p.tickCount % STEP == 0) {
         Deque<Moment> d = PAST.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>());
         if (!d.isEmpty() && d.peekLast().level != p.level()) {
            d.clear();
         }

         d.addLast(new Moment(p.serverLevel(), p.position(), p.getHealth()));
         while (d.size() > KEEP) {
            d.removeFirst();
         }
      }
   }

   static void go(MagicCast c) {
      ServerPlayer p = c.caster;
      Deque<Moment> d = PAST.getOrDefault(p.getUUID(), new ArrayDeque<>());
      Vec3 from = p.position();
      List<Moment> path = new ArrayList<>(d);
      Vec3 to = path.isEmpty() || path.get(0).level != p.level() ? from : path.get(0).pos;
      float health = p.getHealth();
      for (Moment m : path) {
         Fx.sphere(c.level, m.pos.add(0.0, 1.0, 0.0), 0.7, c.color(), 14);
         health = Math.max(health, m.health);
      }

      Fx.shock(c.level, from, c.radius, c.color(), 12);
      SpellCaster.sound(c.level, from, SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.8F);
      for (LivingEntity e : c.living(from.add(0.0, 1.0, 0.0), c.radius)) {
         c.hit(e, 5.0F);
      }

      Cores.blink(p, to);
      p.clearFire();
      p.setHealth(Math.min(p.getMaxHealth(), health));
      c.pos = to;
      Fx.shock(c.level, to, c.radius, c.color(), 12);
      SpellCaster.sound(c.level, to, SoundEvents.BEACON_POWER_SELECT, 1.2F, 0.8F);
      for (LivingEntity e : c.living(to.add(0.0, 1.0, 0.0), c.radius)) {
         c.hit(e, 5.0F);
      }

      d.clear();
   }

   static void forget(UUID id) {
      PAST.remove(id);
   }

   static void clear() {
      PAST.clear();
   }

   private record Moment(ServerLevel level, Vec3 pos, float health) {
   }
}
