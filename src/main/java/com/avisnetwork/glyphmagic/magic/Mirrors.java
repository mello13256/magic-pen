package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Devolve o dano a quem atacou. Como base, o Espelho tambem impede o golpe. */
final class Mirrors {
   private static final Map<UUID, Mirror> ACTIVE = new HashMap<>();
   private static boolean reflecting;

   private Mirrors() {
   }

   static void give(MagicCast c, int ticks, float share, boolean blocks) {
      Mirror old = ACTIVE.get(c.caster.getUUID());
      if (old == null || blocks || !old.blocks || old.until < now(c.caster)) {
         ACTIVE.put(c.caster.getUUID(), new Mirror(c, now(c.caster) + ticks, share, blocks));
      }
   }

   private static long now(ServerPlayer p) {
      return p.serverLevel().getServer().getTickCount();
   }

   /** Verdadeiro quando o golpe deve ser anulado. */
   static boolean onAttacked(LivingEntity target, DamageSource source, float amount) {
      if (reflecting || !(target instanceof ServerPlayer p)) {
         return false;
      }

      Mirror m = ACTIVE.get(p.getUUID());
      if (m == null || m.until < now(p) || !(source.getEntity() instanceof LivingEntity attacker) || attacker == p) {
         return false;
      }

      reflecting = true;
      try {
         m.cast.touched.remove(attacker);
         m.cast.hit(attacker, Math.max(1.0F, amount * m.share));
         Fx.link(p, attacker, m.cast.color(), 10);
         SpellCaster.sound(p.serverLevel(), p.position(), SoundEvents.SHIELD_BLOCK, 1.0F, 1.6F);
      } finally {
         reflecting = false;
      }

      return m.blocks;
   }

   static void forget(UUID id) {
      ACTIVE.remove(id);
   }

   static void clear() {
      ACTIVE.clear();
   }

   private record Mirror(MagicCast cast, long until, float share, boolean blocks) {
   }
}
