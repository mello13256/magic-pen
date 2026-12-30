package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;

public final class FloatingHandRenderer {
   private static final float DEPTH = 0.9F;
   private static final float ARM_SCALE = 0.42F;
   private static final float ARM_LENGTH = 0.75F;
   static float tipU;
   static float tipV;
   static float wristU;
   static float wristV;
   static boolean tipValid;

   private FloatingHandRenderer() {
   }

   public static boolean hidesVanillaHands() {
      return DrawingController.handDetached();
   }

   public static void render(PoseStack pose, Object buffers, int packedLight) {
      if (DrawingController.handDetached()) {
         Minecraft mc = Minecraft.getInstance();
         AbstractClientPlayer player = mc.player;
         if (player != null && !player.isInvisible()) {
            float[] proj = HandCompat.handProjection(mc);
            float m00 = proj[0];
            float m11 = proj[1];
            double aspect = DrawingController.aspect();
            float ndcX = (float)(DrawingController.handX / aspect * 2.0 - 1.0);
            float ndcY = (float)(1.0 - DrawingController.handY * 2.0);
            float tipX = ndcX * 0.9F / m00;
            float tipY = ndcY * 0.9F / m11;
            float tipZ = -0.9F;
            float time = (float)(System.nanoTime() / 1.0E9 % 1000.0);
            float swayX = clamp((float)DrawingController.velX * 0.25F, -0.7F, 0.7F) + 0.04F * (float)Math.sin(time * 1.7);
            float swayY = clamp((float)(-DrawingController.velY) * 0.25F, -0.7F, 0.7F) + 0.03F * (float)Math.sin(time * 1.3 + 1.0);
            boolean rightArm = player.getMainArm() == HumanoidArm.RIGHT;
            float dx = (rightArm ? -0.55F : 0.55F) + swayX;
            float dy = 0.8F + swayY;
            float dz = -0.5F;
            float dl = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= dl;
            dy /= dl;
            dz /= dl;
            float roll = clamp((float)DrawingController.velX * -0.25F, -0.5F, 0.5F);
            boolean slim = HandCompat.isSlim(player);
            float handCenterX = (slim ? 5.5F : 6.0F) * (rightArm ? -1 : 1);
            pose.pushPose();
            HandCompat.identity(pose);
            pose.translate(tipX, tipY, tipZ);
            MathCompat.rotateTo(pose, dx, dy, dz);
            pose.mulPose(Axis.ZP.rotation(roll));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.scale(0.42F, 0.42F, 0.42F);
            pose.translate(-handCenterX / 16.0F, -0.75F, 0.0F);
            HandCompat.renderArm(mc, player, rightArm, pose, buffers, packedLight);
            pose.popPose();
            float back = -0.29925F;
            float wristX = dx * back + tipX;
            float wristY = dy * back + tipY;
            float wristZ = dz * back + tipZ;
            tipU = (float)(DrawingController.handX / aspect);
            tipV = (float)DrawingController.handY;
            wristU = project(wristX * m00, -wristZ, true);
            wristV = project(wristY * m11, -wristZ, false);
            tipValid = true;
         }
      }
   }

   private static float project(float clip, float w, boolean horizontal) {
      float ndc = w <= 1.0E-4F ? 0.0F : clip / w;
      return horizontal ? (ndc + 1.0F) / 2.0F : (1.0F - ndc) / 2.0F;
   }

   private static float clamp(float v, float lo, float hi) {
      return Math.max(lo, Math.min(hi, v));
   }
}
