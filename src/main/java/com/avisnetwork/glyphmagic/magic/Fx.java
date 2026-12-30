package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.network.FxMessage;
import com.avisnetwork.glyphmagic.platform.Platform;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Atalhos para mandar efeitos visuais a quem esta por perto. */
final class Fx {
   private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

   private Fx() {
   }

   private static void send(ServerLevel level, Vec3 pos, FxMessage m) {
      Platform.get().sendNear(level, pos, m);
   }

   static void sphere(ServerLevel level, Vec3 pos, double r, int color, int ticks) {
      send(level, pos, new FxMessage(FxMessage.SPHERE, -1, -1, pos, UP, (float)r, color, ticks));
   }

   static void hole(ServerLevel level, Vec3 pos, double r, int color, int ticks) {
      send(level, pos, new FxMessage(FxMessage.HOLE, -1, -1, pos, UP, (float)r, color, ticks));
   }

   static void disc(ServerLevel level, Vec3 pos, Vec3 dir, double r, int color, int ticks) {
      send(level, pos, new FxMessage(FxMessage.DISC, -1, -1, pos, dir, (float)r, color, ticks));
   }

   static void slash(ServerLevel level, Vec3 pos, Vec3 dir, double length, int color, int ticks) {
      send(level, pos, new FxMessage(FxMessage.SLASH, -1, -1, pos, dir, (float)length, color, ticks));
   }

   static void rune(ServerLevel level, Vec3 pos, double r, int color, int ticks) {
      send(level, pos, new FxMessage(FxMessage.RUNE, -1, -1, pos.add(0.0, 0.06, 0.0), UP, (float)r, color, ticks));
   }

   static void runeOn(Entity e, double r, int color, int ticks) {
      send((ServerLevel)e.level(), e.position(), new FxMessage(FxMessage.RUNE, e.getId(), -1, e.position(), UP, (float)r, color, ticks));
   }

   static void shock(ServerLevel level, Vec3 pos, double r, int color, int ticks) {
      send(level, pos, new FxMessage(FxMessage.SHOCK, -1, -1, pos.add(0.0, 0.1, 0.0), UP, (float)r, color, ticks));
   }

   static void link(Entity a, Entity b, int color, int ticks) {
      send((ServerLevel)a.level(), a.position(), new FxMessage(FxMessage.LINK, a.getId(), b.getId(), a.position(), UP, 1.0F, color, ticks));
   }
}
