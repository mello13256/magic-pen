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
      BlockPos bed = player.getRespawnPosition();
      if (bed == null) {
         return null;
      }

      ServerLevel bedLevel = Mc.server(player).getLevel(player.getRespawnDimension());
      if (bedLevel == null) {
         return null;
      }

      Optional<Vec3> spot = Player.findRespawnPositionAndUseSpawnBlock(bedLevel, bed, player.getRespawnAngle(), player.isRespawnForced(), true);
      return spot.isPresent() ? new McServer.Destination(bedLevel, (Vec3)spot.get()) : null;
   }

   public static McServer.Destination worldSpawn(ServerPlayer player) {
      ServerLevel level = Mc.server(player).overworld();
      BlockPos spawn = level.getSharedSpawnPos();
      int y = level.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
      return new McServer.Destination(level, new Vec3(spawn.getX() + 0.5, Math.max(y, spawn.getY()), spawn.getZ() + 0.5));
   }

   public static void teleport(ServerPlayer player, ServerLevel level, double x, double y, double z, float yRot, float xRot) {
      player.teleportTo(level, x, y, z, yRot, xRot);
   }

   public static boolean isOpOrHost(ServerPlayer player) {
      MinecraftServer server = Mc.server(player);
      return server.isSingleplayerOwner(player.getGameProfile()) ? true : player.hasPermissions(2);
   }

   public static void runServerCommand(ServerPlayer player, String command) {
      MinecraftServer server = Mc.server(player);
      CommandSourceStack source = server.createCommandSourceStack().withSuppressedOutput();
      server.getCommands().performPrefixedCommand(source, command);
   }

   public static void teleport(ServerPlayer player, double x, double y, double z) {
      player.teleportTo(x, y, z);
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
