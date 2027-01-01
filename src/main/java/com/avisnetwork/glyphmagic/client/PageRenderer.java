package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.world.Pages;
import com.avisnetwork.glyphmagic.world.Things;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A pagina solta: gira devagar, sobe e desce. */
final class PageRenderer implements BlockEntityRenderer<Pages.Spot> {
   private static ItemStack page;

   @Override
   public void render(Pages.Spot s, float pt, PoseStack pose, MultiBufferSource src, int light, int over) {
      if (page == null) {
         page = new ItemStack(Things.PAGE.get());
      }

      double t = Fxs.time(pt) + s.getBlockPos().hashCode() % 97;
      pose.pushPose();
      pose.translate(0.5, 0.52 + 0.09 * Math.sin(t * 1.6), 0.5);
      pose.mulPose(Axis.YP.rotationDegrees((float)(t * 42 % 360)));
      pose.mulPose(Axis.ZP.rotationDegrees((float)(9 * Math.sin(t * 1.1))));
      pose.scale(1.15F, 1.15F, 1.15F);
      Minecraft.getInstance().getItemRenderer().renderStatic(page, ItemDisplayContext.FIXED, 0xF000F0, OverlayTexture.NO_OVERLAY, pose, src, s.getLevel(), 0);
      pose.popPose();
   }

   @Override
   public int getViewDistance() {
      return 96;
   }
}
