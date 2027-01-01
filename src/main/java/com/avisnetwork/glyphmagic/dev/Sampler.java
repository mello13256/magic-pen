package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Amostrador dos testes: olha as duas linhas principais do jogo o tempo todo e conta onde elas estavam. */
final class Sampler {
   private static volatile boolean on;
   private static Thread worker;
   private static final Map<String, Map<String, Integer>> SEEN = new HashMap<>();
   private static final Map<String, Integer> TOTAL = new HashMap<>();

   private Sampler() {
   }

   static void start() {
      SEEN.clear();
      TOTAL.clear();
      Thread[] all = new Thread[Thread.activeCount() * 2 + 64];
      ThreadGroup g = Thread.currentThread().getThreadGroup();
      while (g.getParent() != null) {
         g = g.getParent();
      }

      int n = g.enumerate(all, true);
      on = true;
      worker = new Thread(() -> {
         while (on) {
            for (int i = 0; i < n; i++) {
               String name = all[i].getName();
               if (name.equals("Render thread") || name.equals("Server thread")) {
                  look(name, all[i].getStackTrace());
               }
            }

            try {
               Thread.sleep(3);
            } catch (InterruptedException e) {
               return;
            }
         }
      }, "Amostrador");
      worker.setDaemon(true);
      worker.start();
   }

   private static void add(String where, String what) {
      SEEN.computeIfAbsent(where, k -> new HashMap<>()).merge(what, 1, Integer::sum);
   }

   private static void look(String who, StackTraceElement[] s) {
      TOTAL.merge(who, 1, Integer::sum);
      Set<String> once = new HashSet<>();
      boolean idle = false, inner = false;
      for (int i = 0; i < s.length; i++) {
         String c = s[i].getClassName(), m = c.substring(c.lastIndexOf('.') + 1) + "." + s[i].getMethodName();
         if (i < 12 && (m.contains("waitUntilNextTick") || m.contains("managedBlock") || m.contains("limitDisplayFPS"))) {
            idle = true;
         }

         if (c.startsWith("com.avisnetwork") && !c.contains(".dev.")) {
            if (!inner) {
               inner = true;
               add(who + " MOD", "de dentro " + m);
            }

            if (once.add("m" + m)) {
               add(who + " MOD", "passa por " + m);
            }
         } else if (once.add(m)) {
            add(who + " JOGO", m);
         }
      }

      if (inner) {
         add(who + " JOGO", "*** qualquer coisa do mod");
      }

      if (idle) {
         add(who + " JOGO", "*** parado");
      }
   }

   static void stop(String label) {
      on = false;
      try {
         worker.join(200);
      } catch (InterruptedException ignored) {
      }

      SEEN.forEach((where, m) -> {
         int all = TOTAL.get(where.substring(0, where.lastIndexOf(' ')));
         m.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(where.endsWith("MOD") ? 26 : 48).forEach(e -> GlyphMagic.LOGGER.info("AUTOTESTE PERFIL {} | {} | {}% {}", label, where, String.format(java.util.Locale.ROOT, "%.1f", 100.0 * e.getValue() / all), e.getKey()));
      });
   }
}
