package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.compat.McServer;
import com.avisnetwork.glyphmagic.compat.McServer.Destination;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

public final class RecallManager {
   private static final int CHANNEL_TICKS = 60;
   private static final Map<UUID, Integer> CHANNELING = new HashMap();

   private RecallManager() {
   }

   static void start(ServerPlayer player) {
      if (!CHANNELING.containsKey(player.m_20148_())) {
         CHANNELING.put(player.m_20148_(), 60);
         SpellCaster.sound(Mc.serverLevel(player), player.m_20182_(), Sounds.PORTAL_TRIGGER, 0.45F, 1.6F);
         Mc.actionBar(player, Mc.tr("message.glyphmagic.recall_channel"));
      }
   }

   public static void tickPlayer(ServerPlayer player) {
      Integer left = (Integer)CHANNELING.get(player.m_20148_());
      if (left != null) {
         if (!player.m_6084_()) {
            CHANNELING.remove(player.m_20148_());
         } else {
            ServerLevel level = Mc.serverLevel(player);
            int t = 60 - left;
            double radius = 1.1 - 0.6 * t / 60.0;

            for (int h = 0; h < 2; h++) {
               double a = t * 0.45 + h * Math.PI;
               double y = player.m_20186_() + t % 20 / 20.0 * 2.2;
               level.m_8767_(
                  ParticleTypes.f_123789_, player.m_20185_() + Math.cos(a) * radius, y, player.m_20189_() + Math.sin(a) * radius, 1, 0.0, 0.0, 0.0, 0.0
               );
               level.m_8767_(
                  Mc.dust(Spell.RECALL.color(), 1.1F),
                  player.m_20185_() + Math.cos(a) * radius,
                  y,
                  player.m_20189_() + Math.sin(a) * radius,
                  1,
                  0.0,
                  0.0,
                  0.0,
                  0.0
               );
            }

            if (t % 6 == 0) {
               level.m_8767_(ParticleTypes.f_123809_, player.m_20185_(), player.m_20186_() + 1.0, player.m_20189_(), 10, 0.6, 0.8, 0.6, 0.6);
            }

            if (left > 1) {
               CHANNELING.put(player.m_20148_(), left - 1);
            } else {
               CHANNELING.remove(player.m_20148_());
               teleportHome(player);
            }
         }
      }
   }

   private static void teleportHome(ServerPlayer player) {
      ServerLevel from = Mc.serverLevel(player);
      Vec3 fromPos = player.m_20182_();
      Destination dest = McServer.respawnDestination(player);
      if (dest == null) {
         dest = McServer.worldSpawn(player);
         Mc.actionBar(player, Mc.tr("message.glyphmagic.recall_no_bed"));
      }

      ServerLevel destLevel = dest.level;
      Vec3 to = dest.pos;
      from.m_8767_(ParticleTypes.f_123789_, fromPos.f_82479_, fromPos.f_82480_ + 1.0, fromPos.f_82481_, 60, 0.4, 0.9, 0.4, 0.1);
      from.m_8767_(Particles.FLASH, fromPos.f_82479_, fromPos.f_82480_ + 1.0, fromPos.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
      SpellCaster.sound(from, fromPos, SoundEvents.f_11757_, 1.0F, 0.8F);
      player.m_8127_();
      McServer.teleport(player, destLevel, to.f_82479_, to.f_82480_, to.f_82481_, player.m_146908_(), player.m_146909_());
      Mc.resetFallDistance(player);
      destLevel.m_8767_(ParticleTypes.f_123789_, to.f_82479_, to.f_82480_ + 1.0, to.f_82481_, 60, 0.4, 0.9, 0.4, 0.1);
      destLevel.m_8767_(Mc.dust(Spell.RECALL.color(), 1.5F), to.f_82479_, to.f_82480_ + 1.0, to.f_82481_, 30, 0.4, 0.8, 0.4, 0.0);
      SpellCaster.sound(destLevel, to, SoundEvents.f_11757_, 1.0F, 1.2F);
      SpellCaster.sound(destLevel, to, Sounds.CHIME, 1.0F, 0.7F);
   }

   public static void forget(UUID id) {
      CHANNELING.remove(id);
   }

   public static void clear() {
      CHANNELING.clear();
   }
}
