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

   /** Risca no ar uma runa do Selo, como se fosse a mira. */
   public static void stroke(double[] p) {
      Draw.Mark m = new Draw.Mark();
      Minecraft mc = Minecraft.getInstance();
      net.minecraft.world.phys.Vec3 eye = mc.player.getEyePosition();
      for (int i = 0; i + 3 < p.length; i += 2) {
         for (int k = 0; k < 10; k++) {
            double x = p[i] + (p[i + 2] - p[i]) * k / 10.0, y = p[i + 1] + (p[i + 3] - p[i + 1]) * k / 10.0;
            m.flat.add(new double[]{x * 24, y * 24});
            m.world.add(eye.add(net.minecraft.world.phys.Vec3.directionFromRotation((float)(y * 24 - 12), (float)(mc.player.getYRot() + x * 24 - 12)).scale(2.4)));
         }
      }

      m.done = true;
      Draw.MARKS.add(m);
      Draw.read(m);
   }

   public static void lore(int story) {
      LorePages.show(story, 0);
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

   public static void spell(String id) {
      TomeScreen.pick(id);
   }
}
