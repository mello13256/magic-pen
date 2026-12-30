package com.avisnetwork.glyphmagic;

import com.avisnetwork.glyphmagic.core.ConfigDefaults;
import com.avisnetwork.glyphmagic.core.GlyphSettings;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.spell.Spell;

public final class GlyphConfig {
   private static GlyphSettings settings = ConfigDefaults.DEFAULTS;

   private GlyphConfig() {
   }

   public static void install(GlyphSettings s) {
      settings = s;
   }

   public static boolean griefing() {
      return settings.griefing();
   }

   public static int castCooldownTicks() {
      return settings.castCooldownTicks();
   }

   public static boolean isEnabled(Spell spell) {
      return settings.spellEnabled(spell.id());
   }

   public static CustomLimits customLimits(boolean dedicated, boolean opOrHost) {
      boolean permanent = dedicated ? settings.customPermanentServers() : settings.customPermanentSingleplayer();
      boolean world = !settings.customWorldOpOnly() || opOrHost;
      return new CustomLimits(
         settings.customSpellsAllowed(),
         settings.customSharingAllowed(),
         settings.customMaxPower(),
         settings.customMaxRadius(),
         settings.customMaxDuration(),
         settings.customMaxRange(),
         settings.customDestructive() && settings.griefing(),
         settings.customMaxSummons(),
         settings.customMaxBlocks(),
         settings.customMaxExplosion(),
         settings.customMaxProjectiles(),
         permanent,
         settings.customRevertSeconds(),
         world,
         CustomLimits.parseList(settings.customBlacklist("blacklistMobs")),
         CustomLimits.parseList(settings.customBlacklist("blacklistBlocks")),
         CustomLimits.parseList(settings.customBlacklist("blacklistEffects")),
         CustomLimits.parseList(settings.customBlacklist("blacklistProjectiles")),
         settings.customSoundsAllowed(),
         settings.customSoundMaxKB() * 1024
      );
   }

   public static double recognitionThreshold() {
      return settings.recognitionThreshold();
   }

   public static double trailFadeSeconds() {
      return settings.trailFadeSeconds();
   }

   public static double handSensitivity() {
      return settings.handSensitivity();
   }

   public static boolean debugRecognition() {
      return settings.debugRecognition();
   }
}
