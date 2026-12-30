package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.joml.Matrix4f;

final class HandCompat {
   private HandCompat() {
   }

   static boolean isSlim(AbstractClientPlayer player) {
      return "slim".equals(player.getModelName());
   }

   static void identity(PoseStack pose) {
      pose.last().pose().identity();
      pose.last().normal().identity();
   }

   static float[] handProjection(Minecraft mc) {
      Matrix4f proj = RenderSystem.getProjectionMatrix();
      return new float[]{MathCompat.m00(proj), MathCompat.m11(proj)};
   }

   static void renderArm(Minecraft mc, AbstractClientPlayer player, boolean rightArm, PoseStack pose, Object buffers, int light) {
      PlayerRenderer renderer = (PlayerRenderer)mc.getEntityRenderDispatcher().getRenderer(player);
      MultiBufferSource source = (MultiBufferSource)buffers;
      if (rightArm) {
         renderer.renderRightHand(pose, source, light, player);
      } else {
         renderer.renderLeftHand(pose, source, light, player);
      }
   }
}
