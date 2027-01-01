package com.avisnetwork.glyphmagic.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.lwjgl.opengl.GL11;

/** Cronometro dos testes: quanto cada desenho custa. Desligado no jogo normal. */
public final class Meter {
   private static final String[] NAMES = {"FOGO", "GELO", "RAIO", "SOMBRA", "ARCANO", "LUZ", "SOL", "BURACO", "CIRCULO", "ONDA", "DOMO", "FEIXE", "RISCO", "CORTE", "CORDA", "FUMACA", "TORNADO", "PILAR", "PORTAL", "PONTO", "CACO", "CRISTAL", "TENTACULO", "FANTASMA", "PENA", "METAL", "SANGUE", "CAMADA", "RASTRO", "OLHO", "AURORA"};
   static boolean on;
   private static final long[] COST = new long[NAMES.length], CALLS = new long[NAMES.length];
   private static final List<Long> FRAMES = new ArrayList<>();
   private static long begun, mark, gpu, tick;
   private static int dust, live;

   private Meter() {
   }

   public static void start() {
      on = true;
      java.util.Arrays.fill(COST, 0);
      java.util.Arrays.fill(CALLS, 0);
      FRAMES.clear();
      gpu = tick = 0;
      dust = live = 0;
   }

   static void frame() {
      if (on) {
         GL11.glFinish();
         begun = System.nanoTime();
      }
   }

   static void done(int particles, int effects) {
      if (on) {
         GL11.glFinish();
         FRAMES.add(System.nanoTime() - begun);
         dust = Math.max(dust, particles);
         live = Math.max(live, effects);
      }
   }

   static void draw() {
      if (on) {
         GL11.glFinish();
         mark = System.nanoTime();
      }
   }

   static void drawn(int mode) {
      if (on) {
         GL11.glFinish();
         long n = System.nanoTime() - mark;
         COST[mode] += n;
         CALLS[mode]++;
         gpu += n;
      }
   }

   static void ticked(long n) {
      if (on) {
         tick = Math.max(tick, n);
      }
   }

   private static String ms(double n) {
      return String.format(Locale.ROOT, "%.1f", n / 1.0E6);
   }

   /** Para de medir e resume: media e pior quadro so dos efeitos, parte da CPU, e os desenhos mais caros. */
   public static String stop() {
      on = false;
      int n = Math.max(1, FRAMES.size());
      long sum = 0, top = 0;
      for (long f : FRAMES) {
         sum += f;
         top = Math.max(top, f);
      }

      StringBuilder s = new StringBuilder("quadros=" + FRAMES.size() + " media=" + ms((double)sum / n) + " pior=" + ms(top) + " cpu=" + ms((double)(sum - gpu) / n) + " tique=" + ms(tick) + " poeira=" + dust + " efeitos=" + live + " |");
      for (int k = 0; k < 5; k++) {
         int best = 0;
         for (int i = 1; i < COST.length; i++) {
            best = COST[i] > COST[best] ? i : best;
         }

         if (COST[best] > 0) {
            s.append(' ').append(NAMES[best]).append('=').append(ms((double)COST[best] / n)).append('x').append(CALLS[best] / n);
            COST[best] = 0;
         }
      }

      return s.toString();
   }
}
