package com.avisnetwork.glyphmagic.forge;

import com.avisnetwork.glyphmagic.core.ConfigDefaults;
import com.avisnetwork.glyphmagic.core.GlyphSettings;
import java.util.HashMap;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;
import net.minecraftforge.common.ForgeConfigSpec.IntValue;

final class ForgeConfig implements GlyphSettings {
   static ForgeConfigSpec COMMON_SPEC;
   static BooleanValue GRIEFING;
   static IntValue CAST_COOLDOWN_TICKS;
   static final Map<String, BooleanValue> SPELL_ENABLED = new HashMap();
   static BooleanValue CUSTOM_ALLOW;
   static BooleanValue CUSTOM_SHARING;
   static IntValue CUSTOM_POWER;
   static IntValue CUSTOM_RADIUS;
   static IntValue CUSTOM_DURATION;
   static IntValue CUSTOM_RANGE;
   static BooleanValue CUSTOM_DESTRUCTIVE;
   static IntValue CUSTOM_SUMMONS;
   static IntValue CUSTOM_BLOCKS;
   static IntValue CUSTOM_EXPLOSION;
   static IntValue CUSTOM_PROJECTILES;
   static BooleanValue CUSTOM_PERM_SP;
   static BooleanValue CUSTOM_PERM_MP;
   static IntValue CUSTOM_REVERT;
   static BooleanValue CUSTOM_WORLD_OP;
   static BooleanValue CUSTOM_SOUNDS;
   static IntValue CUSTOM_SOUND_KB;
   static final Map<String, ConfigValue<String>> CUSTOM_BLACKLISTS = new HashMap();
   static ForgeConfigSpec CLIENT_SPEC;
   static DoubleValue RECOGNITION_THRESHOLD;
   static DoubleValue TRAIL_FADE_SECONDS;
   static DoubleValue HAND_SENSITIVITY;
   static BooleanValue DEBUG_RECOGNITION;

   static void register() {
      Builder b = new Builder();
      b.comment("Glyph Magic server-side settings. In singleplayer these apply to your world too.").push("general");
      GRIEFING = b.comment(ConfigDefaults.GRIEFING_COMMENT).define("allowGriefing", true);
      CAST_COOLDOWN_TICKS = b.comment(ConfigDefaults.COOLDOWN_COMMENT).defineInRange("castCooldownTicks", 10, 0, 1200);
      b.pop();
      b.comment("Turn individual spells on or off.").push("spells");

      for (String id : ConfigDefaults.SPELL_IDS) {
         SPELL_ENABLED.put(id, b.define(ConfigDefaults.spellKey(id), true));
      }

      b.pop();
      b.comment(
            "Player-made spells (Spell Tome > Create Spell). Players keep them on their own computer and bring them to every world and server; these limits are always enforced by the server."
         )
         .push("customSpells");
      CUSTOM_ALLOW = b.comment(ConfigDefaults.CUSTOM_ALLOW_COMMENT).define("allowCustomSpells", true);
      CUSTOM_SHARING = b.comment(ConfigDefaults.CUSTOM_SHARING_COMMENT).define("allowSharing", true);
      CUSTOM_POWER = b.comment(ConfigDefaults.CUSTOM_POWER_COMMENT).defineInRange("maxPower", 10, 1, 10);
      CUSTOM_RADIUS = b.comment(ConfigDefaults.CUSTOM_RADIUS_COMMENT).defineInRange("maxRadius", 10, 1, 16);
      CUSTOM_DURATION = b.comment(ConfigDefaults.CUSTOM_DURATION_COMMENT).defineInRange("maxDurationSeconds", 30, 1, 60);
      CUSTOM_RANGE = b.comment(ConfigDefaults.CUSTOM_RANGE_COMMENT).defineInRange("maxRange", 48, 4, 64);
      CUSTOM_DESTRUCTIVE = b.comment(ConfigDefaults.CUSTOM_DESTRUCTIVE_COMMENT).define("allowDestructive", true);
      CUSTOM_SUMMONS = b.comment(ConfigDefaults.CUSTOM_SUMMONS_COMMENT).defineInRange("maxSummonsPerPlayer", 8, 0, 64);
      CUSTOM_BLOCKS = b.comment(ConfigDefaults.CUSTOM_BLOCKS_COMMENT).defineInRange("maxBlocksPerCast", 256, 0, 4096);
      CUSTOM_EXPLOSION = b.comment(ConfigDefaults.CUSTOM_EXPLOSION_COMMENT).defineInRange("maxExplosionPower", 4, 1, 8);
      CUSTOM_PROJECTILES = b.comment(ConfigDefaults.CUSTOM_PROJECTILES_COMMENT).defineInRange("maxProjectilesPerCast", 30, 1, 100);
      CUSTOM_PERM_SP = b.comment(ConfigDefaults.CUSTOM_PERM_SP_COMMENT).define("permanentBlocksInSingleplayer", true);
      CUSTOM_PERM_MP = b.comment(ConfigDefaults.CUSTOM_PERM_MP_COMMENT).define("permanentBlocksOnServers", false);
      CUSTOM_REVERT = b.comment(ConfigDefaults.CUSTOM_REVERT_COMMENT).defineInRange("blockRevertSeconds", 30, 1, 3600);
      CUSTOM_WORLD_OP = b.comment(ConfigDefaults.CUSTOM_WORLD_OP_COMMENT).define("weatherAndTimeOpOnly", true);
      CUSTOM_SOUNDS = b.comment(ConfigDefaults.CUSTOM_SOUNDS_COMMENT).define("allowCustomSounds", true);
      CUSTOM_SOUND_KB = b.comment(ConfigDefaults.CUSTOM_SOUND_KB_COMMENT).defineInRange("maxCustomSoundKB", 1024, 16, 1024);

      for (String key : ConfigDefaults.CUSTOM_BLACKLISTS) {
         CUSTOM_BLACKLISTS.put(key, b.comment(ConfigDefaults.blacklistComment(key)).define(key, ConfigDefaults.blacklistDefault(key)));
      }

      b.pop();
      COMMON_SPEC = b.build();
      Builder c = new Builder();
      c.comment("Glyph Magic client-side settings.").push("client");
      RECOGNITION_THRESHOLD = c.comment(ConfigDefaults.THRESHOLD_COMMENT).defineInRange("recognitionThreshold", 0.8, 0.0, 1.0);
      TRAIL_FADE_SECONDS = c.comment(ConfigDefaults.FADE_COMMENT).defineInRange("trailFadeSeconds", 1.0, 0.1, 10.0);
      HAND_SENSITIVITY = c.comment(ConfigDefaults.SENSITIVITY_COMMENT).defineInRange("handSensitivity", 1.0, 0.1, 5.0);
      DEBUG_RECOGNITION = c.comment(ConfigDefaults.DEBUG_COMMENT).define("debugRecognition", false);
      c.pop();
      CLIENT_SPEC = c.build();
   }

   @Override
   public boolean griefing() {
      try {
         return (Boolean)GRIEFING.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public int castCooldownTicks() {
      try {
         return (Integer)CAST_COOLDOWN_TICKS.get();
      } catch (RuntimeException e) {
         return 10;
      }
   }

   @Override
   public boolean spellEnabled(String spellId) {
      BooleanValue v = (BooleanValue)SPELL_ENABLED.get(spellId);

      try {
         return v == null || (Boolean)v.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public boolean customSpellsAllowed() {
      try {
         return (Boolean)CUSTOM_ALLOW.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public boolean customSharingAllowed() {
      try {
         return (Boolean)CUSTOM_SHARING.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public int customMaxPower() {
      try {
         return (Integer)CUSTOM_POWER.get();
      } catch (RuntimeException e) {
         return 10;
      }
   }

   @Override
   public int customMaxRadius() {
      try {
         return (Integer)CUSTOM_RADIUS.get();
      } catch (RuntimeException e) {
         return 10;
      }
   }

   @Override
   public int customMaxDuration() {
      try {
         return (Integer)CUSTOM_DURATION.get();
      } catch (RuntimeException e) {
         return 30;
      }
   }

   @Override
   public int customMaxRange() {
      try {
         return (Integer)CUSTOM_RANGE.get();
      } catch (RuntimeException e) {
         return 48;
      }
   }

   @Override
   public boolean customDestructive() {
      try {
         return (Boolean)CUSTOM_DESTRUCTIVE.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public int customMaxSummons() {
      try {
         return (Integer)CUSTOM_SUMMONS.get();
      } catch (RuntimeException e) {
         return 8;
      }
   }

   @Override
   public int customMaxBlocks() {
      try {
         return (Integer)CUSTOM_BLOCKS.get();
      } catch (RuntimeException e) {
         return 256;
      }
   }

   @Override
   public int customMaxExplosion() {
      try {
         return (Integer)CUSTOM_EXPLOSION.get();
      } catch (RuntimeException e) {
         return 4;
      }
   }

   @Override
   public int customMaxProjectiles() {
      try {
         return (Integer)CUSTOM_PROJECTILES.get();
      } catch (RuntimeException e) {
         return 30;
      }
   }

   @Override
   public boolean customPermanentSingleplayer() {
      try {
         return (Boolean)CUSTOM_PERM_SP.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public boolean customPermanentServers() {
      try {
         return (Boolean)CUSTOM_PERM_MP.get();
      } catch (RuntimeException e) {
         return false;
      }
   }

   @Override
   public int customRevertSeconds() {
      try {
         return (Integer)CUSTOM_REVERT.get();
      } catch (RuntimeException e) {
         return 30;
      }
   }

   @Override
   public boolean customWorldOpOnly() {
      try {
         return (Boolean)CUSTOM_WORLD_OP.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public boolean customSoundsAllowed() {
      try {
         return (Boolean)CUSTOM_SOUNDS.get();
      } catch (RuntimeException e) {
         return true;
      }
   }

   @Override
   public int customSoundMaxKB() {
      try {
         return (Integer)CUSTOM_SOUND_KB.get();
      } catch (RuntimeException e) {
         return 1024;
      }
   }

   @Override
   public String customBlacklist(String key) {
      try {
         return (String)((ConfigValue)CUSTOM_BLACKLISTS.get(key)).get();
      } catch (RuntimeException e) {
         return ConfigDefaults.blacklistDefault(key);
      }
   }

   @Override
   public double recognitionThreshold() {
      try {
         return (Double)RECOGNITION_THRESHOLD.get();
      } catch (RuntimeException e) {
         return 0.8;
      }
   }

   @Override
   public double trailFadeSeconds() {
      try {
         return (Double)TRAIL_FADE_SECONDS.get();
      } catch (RuntimeException e) {
         return 1.0;
      }
   }

   @Override
   public double handSensitivity() {
      try {
         return (Double)HAND_SENSITIVITY.get();
      } catch (RuntimeException e) {
         return 1.0;
      }
   }

   @Override
   public boolean debugRecognition() {
      try {
         return (Boolean)DEBUG_RECOGNITION.get();
      } catch (RuntimeException e) {
         return false;
      }
   }
}
