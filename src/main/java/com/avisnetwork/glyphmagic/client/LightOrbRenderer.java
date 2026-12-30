package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.entity.LightOrb;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class LightOrbRenderer extends EntityRenderer<LightOrb> {
   private static final ResourceLocation TEXTURE = GlyphMagic.id("textures/entity/light_orb.png");

   public LightOrbRenderer(Context ctx) {
      super(ctx);
   }

   public void render(LightOrb orb, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
      float t = (orb.tickCount + partialTick) * 0.15F;
      float pulse = 0.9F + 0.1F * (float)Math.sin(t);
      pose.pushPose();
      pose.translate(0.0, 0.2, 0.0);
      pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
      pose.mulPose(Axis.YP.rotationDegrees(180.0F));
      VertexConsumer vc = buffers.getBuffer(RenderType.eyes(TEXTURE));
      int rgb = Spell.LIGHT.color();
      float r = GlowRender.red(rgb);
      float g = GlowRender.green(rgb);
      float b = GlowRender.blue(rgb);
      quad(vc, pose, 0.75F * pulse, r * 0.8F, g * 0.7F, b * 0.4F);
      quad(vc, pose, 0.32F * pulse, r, g, b);
      quad(vc, pose, 0.14F, 1.0F, 1.0F, 1.0F);
      pose.popPose();
      super.render(orb, yaw, partialTick, pose, buffers, light);
   }

   private static void quad(VertexConsumer vc, PoseStack pose, float s, float r, float g, float b) {
      Pose p = pose.last();
      v(vc, p, -s, -s, 0.0F, 1.0F, r, g, b);
      v(vc, p, s, -s, 1.0F, 1.0F, r, g, b);
      v(vc, p, s, s, 1.0F, 0.0F, r, g, b);
      v(vc, p, -s, s, 0.0F, 0.0F, r, g, b);
   }

   public ResourceLocation getTextureLocation(LightOrb orb) {
      return TEXTURE;
   }

   private static void v(VertexConsumer vc, Pose p, float x, float y, float u, float v, float r, float g, float b) {
      vc.vertex(p.pose(), x, y, 0.0F)
         .color(r, g, b, 1.0F)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(p.normal(), 0.0F, 1.0F, 0.0F)
         .endVertex();
   }
}
