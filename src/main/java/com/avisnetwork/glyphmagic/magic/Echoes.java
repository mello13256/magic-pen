package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** A sombra que repete as proximas tres magias. Infusoes do Eco passam para cada repeticao. */
final class Echoes {
   private static final Map<UUID, Shadow> SHADOWS = new HashMap<>();

   private Echoes() {
   }

   static void give(MagicCast c) {
      SHADOWS.put(c.caster.getUUID(), new Shadow(c.formula.infusions(), c.power));
   }

   static boolean has(ServerPlayer p) {
      Shadow s = SHADOWS.get(p.getUUID());
      return s != null && s.left > 0;
   }

   static void onCast(ServerPlayer p, ServerLevel level, Formula f, Vec3 look, float power) {
      Shadow s = SHADOWS.get(p.getUUID());
      if (f.core() == Spell.ECO || s == null || s.left <= 0) {
         return;
      }

      s.left--;
      Formula again = f.with(s.infusions);
      Vec3 at = f.core().onCaster() ? p.position() : Aim.point(p, level, look, 40.0);
      Vec3 shade = p.position();
      MagicEngine.later(18, () -> {
         if (!p.hasDisconnected() && p.level() == level) {
            level.sendParticles(ParticleTypes.SQUID_INK, shade.x, shade.y + 1.0, shade.z, 25, 0.25, 0.6, 0.25, 0.02);
            SpellCaster.sound(level, shade, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F, 1.2F);
            MagicEngine.launchAt(p, level, again, again.core().onCaster() ? p.position() : at, look, power * 0.6F);
         }
      });
   }

   static void forget(UUID id) {
      SHADOWS.remove(id);
   }

   static void clear() {
      SHADOWS.clear();
   }

   private static final class Shadow {
      final List<Spell> infusions;
      int left = 3;

      Shadow(List<Spell> infusions, float power) {
         this.infusions = infusions;
      }
   }
}
