package com.avisnetwork.glyphmagic;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.item.TomeGift;
import com.avisnetwork.glyphmagic.magic.MagicEngine;
import com.avisnetwork.glyphmagic.magic.MagicEvents;
import com.avisnetwork.glyphmagic.magic.Possession;
import com.avisnetwork.glyphmagic.magic.Rewind;
import com.avisnetwork.glyphmagic.magic.TimeStop;
import com.avisnetwork.glyphmagic.network.CastSpellMessage;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import com.avisnetwork.glyphmagic.spell.CustomSpellServer;
import com.avisnetwork.glyphmagic.spell.ServerScheduler;
import com.avisnetwork.glyphmagic.spell.ShieldManager;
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

   /** Verdadeiro quando o mob esta congelado no tempo e deve pular o tick. */
   public static boolean onLivingTick(LivingEntity e) {
      if (isClient(e)) {
         return false;
      }

      if (TimeStop.skipsTick(e)) {
         return true;
      }

      Possession.drive(e);
      Summons.tickEntity(e);
      return false;
   }

   public static void onPlayerTickEnd(ServerPlayer player) {
      ShieldManager.tickPlayer(player);
      Rewind.record(player);
   }

   public static void onServerTickEnd() {
      ServerScheduler.tick();
      SpellBlocks.tick();
      MagicEngine.tick();
   }

   public static void onServerStopping() {
      MagicEngine.stopping();
      SpellBlocks.revertAll();
   }

   public static void onServerStopped() {
      SpellBlocks.clear();
      MagicEngine.clear();
      Summons.clear();
      ServerScheduler.clear();
      ShieldManager.clear();
      SpellCaster.clear();
      CustomSpellServer.clear();
   }

   public static void onLogin(ServerPlayer player) {
      TomeGift.onLogin(player);
      CustomSpellServer.onLogin(player);
   }

   public static void onLogout(ServerPlayer player) {
      MagicEngine.forget(player);
      ShieldManager.forget(player.getUUID());
      SpellCaster.forget(player.getUUID());
      CustomSpellServer.forget(player.getUUID());
   }

   public static boolean onLivingAttacked(LivingEntity target, DamageSource source, float amount) {
      return !isClient(target)
         && (Summons.blocksDamage(target, source) || MagicEvents.blocksDamage(target, source, amount) || ShieldManager.blocksDamage(target, source));
   }

   public static void onLivingDamaged(LivingEntity target, DamageSource source, float amount) {
      if (!isClient(target)) {
         MagicEvents.damaged(target, source, amount);
      }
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
      return Summons.isSummon(e);
   }

   public static boolean cancelXp(Entity e) {
      return Summons.isSummon(e);
   }

   public static boolean cancelBreed(Entity a, Entity b) {
      return Summons.isSummon(a) || Summons.isSummon(b);
   }

   public static void onCast(ServerPlayer player, CastSpellMessage m) {
      if (player != null) {
         SpellCaster.handleCast(player, m);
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
