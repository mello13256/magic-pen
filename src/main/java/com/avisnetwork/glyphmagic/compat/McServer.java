package com.avisnetwork.glyphmagic.compat;

import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;

public final class McServer {
   private McServer() {
   }

   public static McServer.Destination respawnDestination(ServerPlayer player) {
      BlockPos bed = player.m_8961_();
      if (bed == null) {
         return null;
      }

      ServerLevel bedLevel = Mc.server(player).m_129880_(player.m_8963_());
      if (bedLevel == null) {
         return null;
      }

      Optional<Vec3> spot = Player.m_36130_(bedLevel, bed, player.m_8962_(), player.m_8964_(), true);
      return spot.isPresent() ? new McServer.Destination(bedLevel, (Vec3)spot.get()) : null;
   }

   public static McServer.Destination worldSpawn(ServerPlayer player) {
      ServerLevel level = Mc.server(player).m_129783_();
      BlockPos spawn = level.m_220360_();
      int y = level.m_6924_(Types.MOTION_BLOCKING_NO_LEAVES, spawn.m_123341_(), spawn.m_123343_());
      return new McServer.Destination(level, new Vec3(spawn.m_123341_() + 0.5, Math.max(y, spawn.m_123342_()), spawn.m_123343_() + 0.5));
   }

   public static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yRot, float xRot) {
      player.m_8999_(level, x, y, z, yRot, xRot);
   }

   public static boolean isOpOrHost(ServerPlayer player) {
      MinecraftServer server = Mc.server(player);
      return server.m_7779_(player.m_36316_()) ? true : player.m_20310_(2);
   }

   public static void runServerCommand(ServerPlayer player, String command) {
      MinecraftServer server = Mc.server(player);
      CommandSourceStack source = server.m_129893_().m_81324_();
      server.m_129892_().m_230957_(source, command);
   }

   public static void teleport(ServerPlayer player, double x, double y, double z) {
      player.m_6021_(x, y, z);
   }

   public static final class Destination {
      public final ServerLevel level;
      public final Vec3 pos;

      public Destination(ServerLevel level, Vec3 pos) {
         this.level = level;
         this.pos = pos;
      }
   }
}
