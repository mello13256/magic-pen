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
      return "slim".equals(player.m_108564_());
   }

   static void identity(PoseStack pose) {
      pose.m_85850_().m_252922_().identity();
      pose.m_85850_().m_252943_().identity();
   }

   static float[] handProjection(Minecraft mc) {
      Matrix4f proj = RenderSystem.getProjectionMatrix();
      return new float[]{MathCompat.m00(proj), MathCompat.m11(proj)};
   }

   static void renderArm(Minecraft mc, AbstractClientPlayer player, boolean rightArm, PoseStack pose, Object buffers, int light) {
      PlayerRenderer renderer = (PlayerRenderer)mc.m_91290_().m_114382_(player);
      MultiBufferSource source = (MultiBufferSource)buffers;
      if (rightArm) {
         renderer.m_117770_(pose, source, light, player);
      } else {
         renderer.m_117813_(pose, source, light, player);
      }
   }
}
