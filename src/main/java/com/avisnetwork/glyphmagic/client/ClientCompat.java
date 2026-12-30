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
      return mc.f_91080_;
   }

   public static void setScreen(Minecraft mc, Screen screen) {
      mc.m_91152_(screen);
   }

   public static Camera camera(Minecraft mc) {
      return mc.f_91063_.m_109153_();
   }

   public static boolean hideGui(Minecraft mc) {
      return mc.f_91066_.f_92062_;
   }

   public static void chat(LocalPlayer player, Component message) {
      player.m_5661_(message, false);
   }

   public static void itemUsed(Minecraft mc, InteractionHand hand) {
      mc.f_91063_.f_109055_.m_109320_(hand);
   }

   public static double mouseSensitivity(Minecraft mc) {
      return (Double)mc.f_91066_.m_231964_().m_231551_();
   }

   public static Vec3 lookVector(Camera cam) {
      return vec(cam.m_253058_());
   }

   public static Vec3 upVector(Camera cam) {
      return vec(cam.m_253028_());
   }

   public static Vec3 leftVector(Camera cam) {
      return vec(cam.m_252775_());
   }

   private static Vec3 vec(Vector3fc v) {
      return new Vec3(v.x(), v.y(), v.z());
   }
}
