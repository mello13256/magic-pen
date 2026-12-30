package com.avisnetwork.glyphmagic.core;

public interface GlyphSettings {
   boolean griefing();

   int castCooldownTicks();

   boolean spellEnabled(String var1);

   boolean customSpellsAllowed();

   boolean customSharingAllowed();

   int customMaxPower();

   int customMaxRadius();

   int customMaxDuration();

   int customMaxRange();

   boolean customDestructive();

   int customMaxSummons();

   int customMaxBlocks();

   int customMaxExplosion();

   int customMaxProjectiles();

   boolean customPermanentSingleplayer();

   boolean customPermanentServers();

   int customRevertSeconds();

   boolean customWorldOpOnly();

   boolean customSoundsAllowed();

   int customSoundMaxKB();

   String customBlacklist(String var1);

   double recognitionThreshold();

   double trailFadeSeconds();

   double handSensitivity();

   boolean debugRecognition();
}
