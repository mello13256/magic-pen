package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphMagic;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;

public final class ServerScheduler {
   private static final List<ServerScheduler.Task> TASKS = new ArrayList();

   private ServerScheduler() {
   }

   public static void schedule(ServerLevel level, int delayTicks, Runnable action) {
      TASKS.add(new ServerScheduler.Task(level, level.getGameTime() + delayTicks, action));
   }

   public static void tick() {
      if (!TASKS.isEmpty()) {
         List<ServerScheduler.Task> due = new ArrayList();
         Iterator<ServerScheduler.Task> it = TASKS.iterator();

         while (it.hasNext()) {
            ServerScheduler.Task t = (ServerScheduler.Task)it.next();
            if (t.level.getGameTime() >= t.runAt) {
               due.add(t);
               it.remove();
            }
         }

         for (ServerScheduler.Task t : due) {
            try {
               t.action.run();
            } catch (Exception e) {
               GlyphMagic.LOGGER.error("Glyph Magic scheduled task failed", e);
            }
         }
      }
   }

   public static void clear() {
      TASKS.clear();
   }

   private static final class Task {
      final ServerLevel level;
      final long runAt;
      final Runnable action;

      Task(ServerLevel level, long runAt, Runnable action) {
         this.level = level;
         this.runAt = runAt;
         this.action = action;
      }
   }
}
