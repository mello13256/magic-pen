package com.avisnetwork.glyphmagic.custom;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;

public final class CustomLimits {
   public static final int SUMMONS_MAX = 64;
   public static final int BLOCKS_MAX = 4096;
   public static final int EXPLOSION_MAX = 8;
   public static final int PROJECTILES_MAX = 100;
   public static final int SOUND_BYTES_MAX = 1048576;
   public static final int SOUND_SECONDS_MAX = 10;
   public static final int SOUNDS_MAX = 50;
   public final boolean allowCustom;
   public final boolean allowSharing;
   public final int maxPower;
   public final int maxRadius;
   public final int maxDuration;
   public final int maxRange;
   public final boolean allowDestructive;
   public final int maxSummons;
   public final int maxBlocks;
   public final int maxExplosion;
   public final int maxProjectiles;
   public final boolean permanentBlocks;
   public final int revertSeconds;
   public final boolean worldSpells;
   public final Set<String> blockedMobs;
   public final Set<String> blockedBlocks;
   public final Set<String> blockedEffects;
   public final Set<String> blockedProjectiles;
   public final boolean allowCustomSounds;
   public final int maxSoundBytes;

   public CustomLimits(
      boolean allowCustom,
      boolean allowSharing,
      int maxPower,
      int maxRadius,
      int maxDuration,
      int maxRange,
      boolean allowDestructive,
      int maxSummons,
      int maxBlocks,
      int maxExplosion,
      int maxProjectiles,
      boolean permanentBlocks,
      int revertSeconds,
      boolean worldSpells,
      Set<String> blockedMobs,
      Set<String> blockedBlocks,
      Set<String> blockedEffects,
      Set<String> blockedProjectiles,
      boolean allowCustomSounds,
      int maxSoundBytes
   ) {
      this.allowCustom = allowCustom;
      this.allowSharing = allowSharing;
      this.maxPower = CustomSpell.clamp(maxPower, 1, 10);
      this.maxRadius = CustomSpell.clamp(maxRadius, 1, 16);
      this.maxDuration = CustomSpell.clamp(maxDuration, 1, 60);
      this.maxRange = CustomSpell.clamp(maxRange, 4, 64);
      this.allowDestructive = allowDestructive;
      this.maxSummons = CustomSpell.clamp(maxSummons, 0, 64);
      this.maxBlocks = CustomSpell.clamp(maxBlocks, 0, 4096);
      this.maxExplosion = CustomSpell.clamp(maxExplosion, 1, 8);
      this.maxProjectiles = CustomSpell.clamp(maxProjectiles, 1, 100);
      this.permanentBlocks = permanentBlocks;
      this.revertSeconds = CustomSpell.clamp(revertSeconds, 1, 3600);
      this.worldSpells = worldSpells;
      this.blockedMobs = clean(blockedMobs);
      this.blockedBlocks = clean(blockedBlocks);
      this.blockedEffects = clean(blockedEffects);
      this.blockedProjectiles = clean(blockedProjectiles);
      this.allowCustomSounds = allowCustomSounds;
      this.maxSoundBytes = CustomSpell.clamp(maxSoundBytes, 16384, 1048576);
   }

   private static Set<String> clean(Set<String> in) {
      Set<String> out = new LinkedHashSet();
      if (in != null) {
         for (String s : in) {
            String id = SpellPart.cleanId(s);
            if (!id.isEmpty()) {
               out.add(id);
            }
         }
      }

      return Collections.unmodifiableSet(out);
   }

   public static Set<String> parseList(String s) {
      Set<String> out = new LinkedHashSet();
      if (s == null) {
         return out;
      }

      for (String part : s.split("[,;\\s]+")) {
         String id = SpellPart.cleanId(part);
         if (!id.isEmpty()) {
            out.add(id);
         }
      }

      return out;
   }

   public static String joinList(Set<String> ids) {
      StringBuilder b = new StringBuilder();

      for (String id : ids) {
         if (b.length() > 0) {
            b.append(", ");
         }

         b.append(id);
      }

      return b.toString();
   }

   public boolean blocked(OptionKind kind, String id) {
      if (kind != null && id != null && !id.isEmpty()) {
         switch (kind) {
            case MOB:
               return this.blockedMobs.contains(id);
            case BLOCK:
               return this.blockedBlocks.contains(id);
            case EFFECT:
               return this.blockedEffects.contains(id);
            case PROJECTILE:
               return this.blockedProjectiles.contains(id);
            default:
               return false;
         }
      } else {
         return false;
      }
   }

   public String partBlockedReason(SpellPart p) {
      if (p.type.registry != null && this.blocked(p.type.registry, p.id)) {
         return "blacklist";
      } else if (p.type.usesFrom() && this.blocked(OptionKind.BLOCK, p.from)) {
         return "blacklist";
      } else if (p.type == PartType.WORLD && !this.worldSpells) {
         return "world";
      } else {
         return PartType.destructive(p) && !this.allowDestructive ? "destructive" : null;
      }
   }

   public boolean exceeds(CustomSpell s) {
      return this.apply(s).limited;
   }

   public CustomLimits.Applied apply(CustomSpell s) {
      CustomSpell c = s.copyWithoutDrawings();
      boolean limited = false;
      if (c.power > this.maxPower) {
         c.power = this.maxPower;
         limited = true;
      }

      if (c.radius > this.maxRadius) {
         c.radius = this.maxRadius;
         limited = true;
      }

      if (c.duration > this.maxDuration) {
         c.duration = this.maxDuration;
         limited = true;
      }

      if (c.range > this.maxRange) {
         c.range = this.maxRange;
         limited = true;
      }

      if (c.multishot > this.maxProjectiles) {
         c.multishot = this.maxProjectiles;
         limited = true;
      }

      Iterator<SpellPart> it = c.parts.iterator();

      while (it.hasNext()) {
         SpellPart p = (SpellPart)it.next();
         if (this.partBlockedReason(p) != null) {
            it.remove();
            limited = true;
         } else {
            if (p.type.usesSeconds && p.seconds > this.maxDuration) {
               p.seconds = this.maxDuration;
               limited = true;
            }

            if (p.type == PartType.SUMMON && p.level > Math.max(1, this.maxSummons)) {
               p.level = Math.max(1, this.maxSummons);
               limited = true;
            }

            if (p.type == PartType.SUMMON && this.maxSummons == 0) {
               it.remove();
               limited = true;
            } else {
               if (p.type == PartType.ELEMENTAL && p.mode == 3 && p.level > this.maxExplosion) {
                  p.level = this.maxExplosion;
                  limited = true;
               }

               if (p.permanent && !this.permanentBlocks) {
                  p.permanent = false;
                  limited = true;
               }
            }
         }
      }

      return new CustomLimits.Applied(c, limited);
   }

   public static final class Applied {
      public final CustomSpell spell;
      public final boolean limited;

      Applied(CustomSpell spell, boolean limited) {
         this.spell = spell;
         this.limited = limited;
      }
   }
}
