package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MathCompat {
   private MathCompat() {
   }

   public static float m00(Matrix4f m) {
      return m.m00();
   }

   public static float m11(Matrix4f m) {
      return m.m11();
   }

   public static void rotateTo(PoseStack pose, float dx, float dy, float dz) {
      pose.m_252781_(new Quaternionf().rotationTo(new Vector3f(0.0F, 0.0F, -1.0F), new Vector3f(dx, dy, dz)));
   }
}
