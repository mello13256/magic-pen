package com.avisnetwork.glyphmagic.core;

public final class ConfigDefaults {
   public static final String COMMON_FILE = "glyphmagic-common.toml";
   public static final String CLIENT_FILE = "glyphmagic-client.toml";
   public static final String GENERAL = "general";
   public static final String GENERAL_COMMENT = "Glyph Magic server-side settings. In singleplayer these apply to your world too.";
   public static final String GRIEFING = "allowGriefing";
   public static final String[] GRIEFING_COMMENT = new String[]{
      "Allow spells to change the world: Fireball/Starfall explosions break blocks and start fires,",
      "Lightning starts fires, Freeze turns water into ice, Tunnel digs, Wall may replace grass/flowers.",
      "When false, spells still hurt mobs but leave blocks alone (Tunnel is disabled; Wall only fills empty air)."
   };
   public static final boolean GRIEFING_DEFAULT = true;
   public static final String COOLDOWN = "castCooldownTicks";
   public static final String[] COOLDOWN_COMMENT = new String[]{"Minimum ticks between two casts by the same player (20 ticks = 1 second). Stops packet spam."};
   public static final int COOLDOWN_DEFAULT = 10;
   public static final int COOLDOWN_MIN = 0;
   public static final int COOLDOWN_MAX = 1200;
   public static final String SPELLS = "spells";
   public static final String SPELLS_COMMENT = "Turn individual spells on or off.";
   public static final String[] SPELL_IDS = new String[]{
      "fireball",
      "lightning",
      "shield",
      "levitate",
      "blink",
      "freeze",
      "heal",
      "starfall",
      "gust",
      "wall",
      "shockwave",
      "tunnel",
      "grow",
      "light",
      "recall",
      "summon"
   };
   public static final String CUSTOM = "customSpells";
   public static final String CUSTOM_COMMENT = "Player-made spells (Spell Tome > Create Spell). Players keep them on their own computer and bring them to every world and server; these limits are always enforced by the server.";
   public static final String CUSTOM_ALLOW = "allowCustomSpells";
   public static final String[] CUSTOM_ALLOW_COMMENT = new String[]{"Allow players to cast their own custom spells here."};
   public static final boolean CUSTOM_ALLOW_DEFAULT = true;
   public static final String CUSTOM_SHARING = "allowSharing";
   public static final String[] CUSTOM_SHARING_COMMENT = new String[]{
      "Allow players to share custom spells with other players (each one is asked to accept or decline)."
   };
   public static final boolean CUSTOM_SHARING_DEFAULT = true;
   public static final String CUSTOM_POWER = "maxPower";
   public static final String[] CUSTOM_POWER_COMMENT = new String[]{"Highest Power a custom spell may use. Stronger spells still cast, reduced to this."};
   public static final int CUSTOM_POWER_DEFAULT = 10;
   public static final int CUSTOM_POWER_MIN = 1;
   public static final int CUSTOM_POWER_MAX = 10;
   public static final String CUSTOM_RADIUS = "maxRadius";
   public static final String[] CUSTOM_RADIUS_COMMENT = new String[]{"Largest Size/Radius (in blocks) a custom spell may use."};
   public static final int CUSTOM_RADIUS_DEFAULT = 10;
   public static final int CUSTOM_RADIUS_MIN = 1;
   public static final int CUSTOM_RADIUS_MAX = 16;
   public static final String CUSTOM_DURATION = "maxDurationSeconds";
   public static final String[] CUSTOM_DURATION_COMMENT = new String[]{"Longest Duration (in seconds) a custom spell may use."};
   public static final int CUSTOM_DURATION_DEFAULT = 30;
   public static final int CUSTOM_DURATION_MIN = 1;
   public static final int CUSTOM_DURATION_MAX = 60;
   public static final String CUSTOM_RANGE = "maxRange";
   public static final String[] CUSTOM_RANGE_COMMENT = new String[]{"Longest Range (in blocks) a custom spell may reach."};
   public static final int CUSTOM_RANGE_DEFAULT = 48;
   public static final int CUSTOM_RANGE_MIN = 4;
   public static final int CUSTOM_RANGE_MAX = 64;
   public static final String CUSTOM_DESTRUCTIVE = "allowDestructive";
   public static final String[] CUSTOM_DESTRUCTIVE_COMMENT = new String[]{
      "Allow custom spells to change the world: explosions break blocks, fire spreads, and the Transform, Mine,",
      "Drain and Place Lava effects work. Also needs general.allowGriefing. When off, explosions and fire still",
      "hurt mobs but leave blocks alone, and the block-changing effects are skipped."
   };
   public static final boolean CUSTOM_DESTRUCTIVE_DEFAULT = true;
   public static final String CUSTOM_SUMMONS = "maxSummonsPerPlayer";
   public static final String[] CUSTOM_SUMMONS_COMMENT = new String[]{"Most summoned mobs one player may have at once (0 turns summoning off)."};
   public static final int CUSTOM_SUMMONS_DEFAULT = 8;
   public static final int CUSTOM_SUMMONS_MIN = 0;
   public static final int CUSTOM_SUMMONS_MAX = 64;
   public static final String CUSTOM_BLOCKS = "maxBlocksPerCast";
   public static final String[] CUSTOM_BLOCKS_COMMENT = new String[]{"Most blocks one cast may place, transform, mine or drain."};
   public static final int CUSTOM_BLOCKS_DEFAULT = 256;
   public static final int CUSTOM_BLOCKS_MIN = 0;
   public static final int CUSTOM_BLOCKS_MAX = 4096;
   public static final String CUSTOM_EXPLOSION = "maxExplosionPower";
   public static final String[] CUSTOM_EXPLOSION_COMMENT = new String[]{"Strongest explosion a custom spell may make (TNT is 4)."};
   public static final int CUSTOM_EXPLOSION_DEFAULT = 4;
   public static final int CUSTOM_EXPLOSION_MIN = 1;
   public static final int CUSTOM_EXPLOSION_MAX = 8;
   public static final String CUSTOM_PROJECTILES = "maxProjectilesPerCast";
   public static final String[] CUSTOM_PROJECTILES_COMMENT = new String[]{"Most projectiles one cast may fire (Multishot, Rain drops and Repeat all count)."};
   public static final int CUSTOM_PROJECTILES_DEFAULT = 30;
   public static final int CUSTOM_PROJECTILES_MIN = 1;
   public static final int CUSTOM_PROJECTILES_MAX = 100;
   public static final String CUSTOM_PERM_SP = "permanentBlocksInSingleplayer";
   public static final String[] CUSTOM_PERM_SP_COMMENT = new String[]{
      "Allow 'permanent' block changes (placed / transformed blocks that stay) in singleplayer and LAN worlds."
   };
   public static final boolean CUSTOM_PERM_SP_DEFAULT = true;
   public static final String CUSTOM_PERM_MP = "permanentBlocksOnServers";
   public static final String[] CUSTOM_PERM_MP_COMMENT = new String[]{
      "Allow 'permanent' block changes on dedicated servers. When off, every block a custom spell changes", "goes back to how it was after blockRevertSeconds."
   };
   public static final boolean CUSTOM_PERM_MP_DEFAULT = false;
   public static final String CUSTOM_REVERT = "blockRevertSeconds";
   public static final String[] CUSTOM_REVERT_COMMENT = new String[]{"How long temporary block changes last before they turn back, in seconds."};
   public static final int CUSTOM_REVERT_DEFAULT = 30;
   public static final int CUSTOM_REVERT_MIN = 1;
   public static final int CUSTOM_REVERT_MAX = 3600;
   public static final String CUSTOM_WORLD_OP = "weatherAndTimeOpOnly";
   public static final String[] CUSTOM_WORLD_OP_COMMENT = new String[]{
      "Only operators (and the host of a singleplayer / LAN world) may cast spells that change the weather or time."
   };
   public static final boolean CUSTOM_WORLD_OP_DEFAULT = true;
   public static final String CUSTOM_SOUNDS = "allowCustomSounds";
   public static final String[] CUSTOM_SOUNDS_COMMENT = new String[]{
      "Let players' own uploaded sounds (cast / impact) be heard by other players. The file is sent to the server",
      "once and then to nearby players. When off, other players hear a default spell sound instead."
   };
   public static final boolean CUSTOM_SOUNDS_DEFAULT = true;
   public static final String CUSTOM_SOUND_KB = "maxCustomSoundKB";
   public static final String[] CUSTOM_SOUND_KB_COMMENT = new String[]{"Largest custom sound file the server accepts and passes on, in kilobytes."};
   public static final int CUSTOM_SOUND_KB_DEFAULT = 1024;
   public static final int CUSTOM_SOUND_KB_MIN = 16;
   public static final int CUSTOM_SOUND_KB_MAX = 1024;
   public static final String CUSTOM_BL_MOBS = "blacklistMobs";
   public static final String[] CUSTOM_BL_MOBS_COMMENT = new String[]{
      "Mobs custom spells may not summon (registry ids, separated by commas). Modded ids work too, e.g. cataclysm:ignis."
   };
   public static final String CUSTOM_BL_MOBS_DEFAULT = "minecraft:wither, minecraft:ender_dragon, minecraft:warden";
   public static final String CUSTOM_BL_BLOCKS = "blacklistBlocks";
   public static final String[] CUSTOM_BL_BLOCKS_COMMENT = new String[]{"Blocks custom spells may not place or transform into (or out of)."};
   public static final String CUSTOM_BL_BLOCKS_DEFAULT = "minecraft:bedrock, minecraft:command_block, minecraft:chain_command_block, minecraft:repeating_command_block, minecraft:barrier, minecraft:structure_block, minecraft:end_portal_frame";
   public static final String CUSTOM_BL_EFFECTS = "blacklistEffects";
   public static final String[] CUSTOM_BL_EFFECTS_COMMENT = new String[]{"Status effects custom spells may not apply."};
   public static final String CUSTOM_BL_EFFECTS_DEFAULT = "";
   public static final String CUSTOM_BL_PROJECTILES = "blacklistProjectiles";
   public static final String[] CUSTOM_BL_PROJECTILES_COMMENT = new String[]{"Projectiles custom spells may not shoot."};
   public static final String CUSTOM_BL_PROJECTILES_DEFAULT = "";
   public static final String[] CUSTOM_BLACKLISTS = new String[]{"blacklistMobs", "blacklistBlocks", "blacklistEffects", "blacklistProjectiles"};
   public static final String CLIENT = "client";
   public static final String CLIENT_COMMENT = "Glyph Magic client-side settings.";
   public static final String THRESHOLD = "recognitionThreshold";
   public static final String[] THRESHOLD_COMMENT = new String[]{
      "How closely a drawing must match a glyph to cast (0.0 - 1.0).", "Lower = more forgiving, higher = stricter. Below the threshold the spell fizzles."
   };
   public static final double THRESHOLD_DEFAULT = 0.8;
   public static final double THRESHOLD_MIN = 0.0;
   public static final double THRESHOLD_MAX = 1.0;
   public static final String FADE = "trailFadeSeconds";
   public static final String[] FADE_COMMENT = new String[]{"How long the glowing trail takes to flare and fade after casting, in seconds."};
   public static final double FADE_DEFAULT = 1.0;
   public static final double FADE_MIN = 0.1;
   public static final double FADE_MAX = 10.0;
   public static final String SENSITIVITY = "handSensitivity";
   public static final String[] SENSITIVITY_COMMENT = new String[]{
      "Multiplier for how far the floating hand moves per mouse movement.", "This is on top of your normal Minecraft mouse sensitivity."
   };
   public static final double SENSITIVITY_DEFAULT = 1.0;
   public static final double SENSITIVITY_MIN = 0.1;
   public static final double SENSITIVITY_MAX = 5.0;
   public static final String DEBUG = "debugRecognition";
   public static final String[] DEBUG_COMMENT = new String[]{"Print the recognized glyph and its match score to chat on every cast (for testing)."};
   public static final boolean DEBUG_DEFAULT = false;
   public static final GlyphSettings DEFAULTS = new GlyphSettings() {
      @Override
      public boolean griefing() {
         return true;
      }

      @Override
      public int castCooldownTicks() {
         return 10;
      }

      @Override
      public boolean spellEnabled(String spellId) {
         return true;
      }

      @Override
      public double recognitionThreshold() {
         return 0.8;
      }

      @Override
      public double trailFadeSeconds() {
         return 1.0;
      }

      @Override
      public double handSensitivity() {
         return 1.0;
      }

      @Override
      public boolean debugRecognition() {
         return false;
      }

      @Override
      public boolean customSpellsAllowed() {
         return true;
      }

      @Override
      public boolean customSharingAllowed() {
         return true;
      }

      @Override
      public int customMaxPower() {
         return 10;
      }

      @Override
      public int customMaxRadius() {
         return 10;
      }

      @Override
      public int customMaxDuration() {
         return 30;
      }

      @Override
      public int customMaxRange() {
         return 48;
      }

      @Override
      public boolean customDestructive() {
         return true;
      }

      @Override
      public int customMaxSummons() {
         return 8;
      }

      @Override
      public int customMaxBlocks() {
         return 256;
      }

      @Override
      public int customMaxExplosion() {
         return 4;
      }

      @Override
      public int customMaxProjectiles() {
         return 30;
      }

      @Override
      public boolean customPermanentSingleplayer() {
         return true;
      }

      @Override
      public boolean customPermanentServers() {
         return false;
      }

      @Override
      public int customRevertSeconds() {
         return 30;
      }

      @Override
      public boolean customWorldOpOnly() {
         return true;
      }

      @Override
      public boolean customSoundsAllowed() {
         return true;
      }

      @Override
      public int customSoundMaxKB() {
         return 1024;
      }

      @Override
      public String customBlacklist(String key) {
         return ConfigDefaults.blacklistDefault(key);
      }
   };

   private ConfigDefaults() {
   }

   public static String spellKey(String spellId) {
      return spellId + "Enabled";
   }

   public static String blacklistDefault(String key) {
      if ("blacklistMobs".equals(key)) {
         return "minecraft:wither, minecraft:ender_dragon, minecraft:warden";
      } else if ("blacklistBlocks".equals(key)) {
         return "minecraft:bedrock, minecraft:command_block, minecraft:chain_command_block, minecraft:repeating_command_block, minecraft:barrier, minecraft:structure_block, minecraft:end_portal_frame";
      } else {
         return "blacklistEffects".equals(key) ? "" : "";
      }
   }

   public static String[] blacklistComment(String key) {
      if ("blacklistMobs".equals(key)) {
         return CUSTOM_BL_MOBS_COMMENT;
      } else if ("blacklistBlocks".equals(key)) {
         return CUSTOM_BL_BLOCKS_COMMENT;
      } else {
         return "blacklistEffects".equals(key) ? CUSTOM_BL_EFFECTS_COMMENT : CUSTOM_BL_PROJECTILES_COMMENT;
      }
   }
}
