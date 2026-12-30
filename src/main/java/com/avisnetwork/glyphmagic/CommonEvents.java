package com.avisnetwork.glyphmagic;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.effect.HoverEffect;
import com.avisnetwork.glyphmagic.item.TomeGift;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import com.avisnetwork.glyphmagic.spell.CustomSpellServer;
import com.avisnetwork.glyphmagic.spell.RecallManager;
import com.avisnetwork.glyphmagic.spell.ServerScheduler;
import com.avisnetwork.glyphmagic.spell.ShieldManager;
import com.avisnetwork.glyphmagic.spell.SpectralWolves;
import com.avisnetwork.glyphmagic.spell.SpellBlocks;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import com.avisnetwork.glyphmagic.spell.Summons;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class CommonEvents {
   private CommonEvents() {
   }

   public static void onLivingTick(LivingEntity e) {
      HoverEffect.tickEntity(e);
      SpectralWolves.tickEntity(e);
      Summons.tickEntity(e);
   }

   public static void onPlayerTickEnd(ServerPlayer player) {
      RecallManager.tickPlayer(player);
      ShieldManager.tickPlayer(player);
   }

   public static void onServerTickEnd() {
      ServerScheduler.tick();
      SpellBlocks.tick();
   }

   public static void onServerStopping() {
      SpellBlocks.revertAll();
   }

   public static void onServerStopped() {
      SpellBlocks.clear();
      Summons.clear();
      ServerScheduler.clear();
      RecallManager.clear();
      ShieldManager.clear();
      SpellCaster.clear();
      CustomSpellServer.clear();
   }

   public static void onLogin(ServerPlayer player) {
      TomeGift.onLogin(player);
      CustomSpellServer.onLogin(player);
   }

   public static void onLogout(ServerPlayer player) {
      RecallManager.forget(player.m_20148_());
      ShieldManager.forget(player.m_20148_());
      SpellCaster.forget(player.m_20148_());
      CustomSpellServer.forget(player.m_20148_());
   }

   public static boolean onLivingAttacked(LivingEntity target, DamageSource source) {
      return ShieldManager.blocksDamage(target, source) || Summons.blocksDamage(target, source);
   }

   public static void onLivingDeath(LivingEntity e) {
      ShieldManager.onDeathOrDimensionChange(e);
   }

   public static void onChangedDimension(ServerPlayer player) {
      ShieldManager.onDeathOrDimensionChange(player);
   }

   public static void onStartTracking(Entity target, ServerPlayer watcher) {
      ShieldManager.onStartTracking(target, watcher);
   }

   public static boolean cancelDrops(Entity e) {
      return SpectralWolves.blocksDrops(e) || Summons.isSummon(e);
   }

   public static boolean cancelXp(Entity e) {
      return SpectralWolves.blocksDrops(e) || Summons.isSummon(e);
   }

   public static boolean cancelBreed(Entity a, Entity b) {
      return SpectralWolves.blocksBreeding(a, b);
   }

   public static void onCast(ServerPlayer player, CastSpellMessage m) {
      if (player != null) {
         SpellCaster.handleCast(player, m.spell, m.look, m.hand);
      }
   }

   public static void onCustomSpellData(ServerPlayer player, ToServer m) {
      if (player != null) {
         CustomSpellServer.onData(player, m.data);
      }
   }

   static boolean isClient(Entity e) {
      return Mc.isClientSide(Mc.level(e));
   }
}
