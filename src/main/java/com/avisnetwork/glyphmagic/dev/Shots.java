package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.client.BlocksScreen;
import com.avisnetwork.glyphmagic.client.TomeScreen;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/** Roteiro das fotos. */
final class Shots {
   interface Scene {
      void at(String id, int... ticks);
   }

   private Shots() {
   }

   static boolean high(String form) {
      return java.util.List.of("FFF", "RRR", "LLL", "AAA", "FA", "LA", "RR").contains(form);
   }

   /** Instante mais bonito de cada comportamento. */
   static int moment(String form) {
      return switch (form) {
         case "FF" -> 8;
         case "GG" -> 20;
         case "RR" -> 15;
         case "VV" -> 6;
         case "TT" -> 14;
         case "LL" -> 24;
         case "AA" -> 40;
         case "SS" -> 8;
         case "FT" -> 26;
         case "FL", "FR", "GA", "RT" -> 21;
         case "FA", "LA" -> 40;
         case "FS", "GR", "RS", "RV" -> 26;
         case "GT" -> 12;
         case "GV", "TS", "TA", "GS", "FV" -> 36;
         case "SA" -> 42;
         case "TL" -> 30;
         case "VT" -> 30;
         default -> 24;
      };
   }

   static void magic(Scene s) {
      s.at("F", 5);
      s.at("G", 9);
      s.at("R", 3);
      s.at("V", 5);
      s.at("T", 7);
      s.at("S", 16);
      s.at("FF", 7, 18);
      s.at("GG", 9, 19);
      s.at("RR", 14);
      s.at("VV", 5);
      s.at("TT", 14);
      s.at("LL", 22);
      s.at("AA", 50);
      s.at("FFF", 60, 93);
      s.at("GGG", 20);
      s.at("RRR", 50);
      s.at("VVV", 30);
      s.at("TTT", 14);
      s.at("LLL", 24, 41);
      s.at("SSS", 40);
      s.at("AAA", 66);
      s.at("FG", 5, 11);
      s.at("FR", 24);
      s.at("FV", 40);
      s.at("FT", 27);
      s.at("FL", 20);
      s.at("FS", 24);
      s.at("FA", 34);
      s.at("GR", 26);
      s.at("GV", 60);
      s.at("GT", 13);
      s.at("GS", 40);
      s.at("GA", 24);
      s.at("RT", 16);
      s.at("RS", 20);
      s.at("VS", 20);
      s.at("TL", 30);
      s.at("TS", 30);
      s.at("TA", 50);
      s.at("LA", 44);
      s.at("SA", 40, 90);
      s.at("FSA", 60);
      s.at("GLA", 40);
      s.at("FTS", 27);
   }

   static void screens(BiConsumer<Integer, Runnable> step, Consumer<String> shot) {
      int[][] p = {{0, 0}, {0, 2}, {1, 0}, {2, 0}, {3, 0}, {5, 0}, {6, 0}};
      TomeScreen.mixSample();
      for (int[] a : p) {
         step.accept(26, () -> {
            TomeScreen.show(a[0], a[1]);
            Minecraft.getInstance().setScreen(new TomeScreen());
         });
         shot.accept("t_tomo_" + a[0] + a[1]);
      }

      step.accept(10, () -> Minecraft.getInstance().setScreen(new BlocksScreen(null)));
      shot.accept("t_oficina");
   }
}
