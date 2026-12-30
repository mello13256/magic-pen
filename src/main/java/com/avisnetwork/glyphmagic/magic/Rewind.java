package com.avisnetwork.glyphmagic.magic;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.server.ServerLifecycleHooks;

/** Guarda os ultimos cinco segundos de quem tem magia e do que esta em volta. */
final class Rewind {
   record Shot(Vec3 pos, float yaw, float pitch, float health) {
   }

   private static final Map<LivingEntity, Deque<Shot>> PAST = new WeakHashMap<>();
   private static int clock;

   private Rewind() {
   }

   static void clear() {
      PAST.clear();
   }

   static void tick() {
      if (++clock % 5 != 0 || ServerLifecycleHooks.getCurrentServer() == null) {
         return;
      }

      for (ServerPlayer p : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) {
         note(p);
         if (clock % 10 == 0) {
            for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14.0), e -> !(e instanceof Player))) {
               note(e);
            }
         }
      }
   }

   static void note(LivingEntity e) {
      Deque<Shot> d = PAST.computeIfAbsent(e, k -> new ArrayDeque<>());
      d.addLast(new Shot(e.position(), e.getYRot(), e.getXRot(), e.getHealth()));
      while (d.size() > (e instanceof Player ? 20 : 10)) {
         d.removeFirst();
      }
   }

   static List<Shot> path(LivingEntity e) {
      Deque<Shot> d = PAST.get(e);
      return d == null ? List.of() : List.copyOf(d);
   }

   static void forget(LivingEntity e) {
      PAST.remove(e);
   }

   static Shot first(LivingEntity e) {
      Deque<Shot> d = PAST.get(e);
      if (d == null) {
         return null;
      }

      Iterator<Shot> i = d.iterator();
      return i.hasNext() ? i.next() : null;
   }
}
