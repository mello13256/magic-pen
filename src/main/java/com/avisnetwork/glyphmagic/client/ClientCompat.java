package com.avisnetwork.glyphmagic.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

public final class ClientCompat {
   private ClientCompat() {
   }

   public static Screen screen(Minecraft mc) {
      return mc.screen;
   }

   public static void setScreen(Minecraft mc, Screen screen) {
      mc.setScreen(screen);
   }

   public static Camera camera(Minecraft mc) {
      return mc.gameRenderer.getMainCamera();
   }

   public static boolean hideGui(Minecraft mc) {
      return mc.options.hideGui;
   }

   public static void chat(LocalPlayer player, Component message) {
      player.displayClientMessage(message, false);
   }

   public static void itemUsed(Minecraft mc, InteractionHand hand) {
      mc.gameRenderer.itemInHandRenderer.itemUsed(hand);
   }

   public static double mouseSensitivity(Minecraft mc) {
      return (Double)mc.options.sensitivity().get();
   }

   public static Vec3 lookVector(Camera cam) {
      return vec(cam.getLookVector());
   }

   public static Vec3 upVector(Camera cam) {
      return vec(cam.getUpVector());
   }

   public static Vec3 leftVector(Camera cam) {
      return vec(cam.getLeftVector());
   }

   private static Vec3 vec(Vector3fc v) {
      return new Vec3(v.x(), v.y(), v.z());
   }
}
