package com.avisnetwork.glyphmagic.magic;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Alvos ligados: o dano que um leva, os outros sentem. */
final class SoulLinks {
   private static final Map<LivingEntity, Link> LINKS = new HashMap<>();
   private static boolean sharing;

   private SoulLinks() {
   }

   static void link(List<LivingEntity> group, int ticks, int color, float share) {
      List<LivingEntity> alive = new ArrayList<>(group.stream().filter(LivingEntity::isAlive).toList());
      if (alive.isEmpty()) {
         return;
      }

      Link l = new Link(alive, alive.get(0).level().getGameTime() + ticks, color, share);
      alive.forEach(e -> LINKS.put(e, l));
      draw(l);
   }

   private static void draw(Link l) {
      for (int i = 1; i < l.group.size(); i++) {
         LivingEntity a = l.group.get(i - 1);
         LivingEntity b = l.group.get(i);
         if (a.isAlive() && b.isAlive() && a.level() == b.level()) {
            Fx.link(a, b, l.color, 14);
         }
      }
   }

   static void tick() {
      List<Link> seen = new ArrayList<>();
      LINKS.entrySet().removeIf(e -> {
         Link l = e.getValue();
         boolean over = !e.getKey().isAlive() || e.getKey().level().getGameTime() > l.until;
         if (!over && !seen.contains(l)) {
            seen.add(l);
         }

         return over;
      });
      for (Link l : seen) {
         if (l.age++ % 10 == 9) {
            draw(l);
         }
      }
   }

   static void onDamaged(LivingEntity e, DamageSource source, float amount) {
      Link l = LINKS.get(e);
      if (l == null || sharing || amount <= 0.0F) {
         return;
      }

      sharing = true;
      try {
         for (LivingEntity o : new ArrayList<>(l.group)) {
            if (o != e && o.isAlive() && o.level() == e.level()) {
               o.invulnerableTime = 0;
               o.hurt(o.damageSources().indirectMagic(source.getEntity() == null ? e : source.getEntity(), source.getEntity()), amount * l.share);
            }
         }
      } finally {
         sharing = false;
      }
   }

   static void clear() {
      LINKS.clear();
   }

   private static final class Link {
      final List<LivingEntity> group;
      final long until;
      final int color;
      final float share;
      int age;

      Link(List<LivingEntity> group, long until, int color, float share) {
         this.group = group;
         this.until = until;
         this.color = color;
         this.share = share;
      }
   }
}
