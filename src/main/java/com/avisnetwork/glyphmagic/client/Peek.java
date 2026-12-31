package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.story.Tale;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** Porta dos fundos para as fotos dos testes. */
public final class Peek {
   private Peek() {
   }

   public static void choice(boolean last) {
      ChoiceScreen s = new ChoiceScreen();
      Minecraft.getInstance().setScreen(s);
      for (int i = 0; last && i < 2 * Tale.MEET.length; i++) {
         s.mouseClicked(0, 0, 0);
      }
   }

   public static void hud(String type, CompoundTag t) {
      Hud.message(type, t);
   }

   /** Aperta a tecla certa (ou a errada) no minigame. */
   public static void engrave(boolean right) {
      if (Minecraft.getInstance().screen instanceof EngraveScreen s) {
         s.demo(right);
      }
   }

   public static void walk(boolean on) {
      Minecraft.getInstance().options.keyUp.setDown(on);
   }

   public static String why() {
      return Passage.why;
   }

   /** Travessias feitas e quadros sem mundo. */
   public static int[] passages() {
      return new int[]{Passage.count, Passage.blank, Passage.active() ? 1 : 0};
   }

   public static void third(boolean on) {
      Minecraft.getInstance().options.setCameraType(on ? net.minecraft.client.CameraType.THIRD_PERSON_BACK : net.minecraft.client.CameraType.FIRST_PERSON);
   }
}
