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
      if (!CHANNELING.containsKey(player.getUUID())) {
         CHANNELING.put(player.getUUID(), 60);
         SpellCaster.sound(Mc.serverLevel(player), player.position(), Sounds.PORTAL_TRIGGER, 0.45F, 1.6F);
         Mc.actionBar(player, Mc.tr("message.glyphmagic.recall_channel"));
      }
   }

   public static void tickPlayer(ServerPlayer player) {
      Integer left = (Integer)CHANNELING.get(player.getUUID());
      if (left != null) {
         if (!player.isAlive()) {
            CHANNELING.remove(player.getUUID());
         } else {
            ServerLevel level = Mc.serverLevel(player);
            int t = 60 - left;
            double radius = 1.1 - 0.6 * t / 60.0;

            for (int h = 0; h < 2; h++) {
               double a = t * 0.45 + h * Math.PI;
               double y = player.getY() + t % 20 / 20.0 * 2.2;
               level.sendParticles(
                  ParticleTypes.REVERSE_PORTAL, player.getX() + Math.cos(a) * radius, y, player.getZ() + Math.sin(a) * radius, 1, 0.0, 0.0, 0.0, 0.0
               );
               level.sendParticles(
                  Mc.dust(Spell.RECALL.color(), 1.1F),
                  player.getX() + Math.cos(a) * radius,
                  y,
                  player.getZ() + Math.sin(a) * radius,
                  1,
                  0.0,
                  0.0,
                  0.0,
                  0.0
               );
            }

            if (t % 6 == 0) {
               level.sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY() + 1.0, player.getZ(), 10, 0.6, 0.8, 0.6, 0.6);
            }

            if (left > 1) {
               CHANNELING.put(player.getUUID(), left - 1);
            } else {
               CHANNELING.remove(player.getUUID());
               teleportHome(player);
            }
         }
      }
   }

   private static void teleportHome(ServerPlayer player) {
      ServerLevel from = Mc.serverLevel(player);
      Vec3 fromPos = player.position();
      Destination dest = McServer.respawnDestination(player);
      if (dest == null) {
         dest = McServer.worldSpawn(player);
         Mc.actionBar(player, Mc.tr("message.glyphmagic.recall_no_bed"));
      }

      ServerLevel destLevel = dest.level;
      Vec3 to = dest.pos;
      from.sendParticles(ParticleTypes.REVERSE_PORTAL, fromPos.x, fromPos.y + 1.0, fromPos.z, 60, 0.4, 0.9, 0.4, 0.1);
      from.sendParticles(Particles.FLASH, fromPos.x, fromPos.y + 1.0, fromPos.z, 1, 0.0, 0.0, 0.0, 0.0);
      SpellCaster.sound(from, fromPos, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.0F, 0.8F);
      player.stopRiding();
      McServer.teleport(player, destLevel, to.x, to.y, to.z, player.getYRot(), player.getXRot());
      Mc.resetFallDistance(player);
      destLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1.0, to.z, 60, 0.4, 0.9, 0.4, 0.1);
      destLevel.sendParticles(Mc.dust(Spell.RECALL.color(), 1.5F), to.x, to.y + 1.0, to.z, 30, 0.4, 0.8, 0.4, 0.0);
      SpellCaster.sound(destLevel, to, SoundEvents.CHORUS_FRUIT_TELEPORT, 1.0F, 1.2F);
      SpellCaster.sound(destLevel, to, Sounds.CHIME, 1.0F, 0.7F);
   }

   public static void forget(UUID id) {
      CHANNELING.remove(id);
   }

   public static void clear() {
      CHANNELING.clear();
   }
}
