package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Quem pega fogo por magia do Selo queima verde: a chama do jogo sai de cena e entra a nossa. */
final class Ember {
   private static final Map<Integer, Long> LIT = new HashMap<>();
   private static final List<Entity> HIDDEN = new ArrayList<>();

   private Ember() {
   }

   static void lit(CompoundTag t) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         long now = mc.level.getGameTime();
         LIT.values().removeIf(x -> x < now || x > now + 2000);
         LIT.merge(t.getInt("e"), now + t.getInt("t") + 10, Math::max);
      }
   }

   static void draw(LivingEntity e, PoseStack pose, MultiBufferSource src) {
      Long until = LIT.get(e.getId());
      if (until == null || !e.displayFireAnimation()) {
         return;
      }

      if (e.level().getGameTime() > until) {
         LIT.remove(e.getId());
         return;
      }

      e.setSharedFlagOnFire(false); // so ate o fim dos bichos deste quadro: o jogo pergunta logo depois se desenha a dele
      HIDDEN.add(e);
      var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
      TextureAtlasSprite a = atlas.apply(new ResourceLocation("block/soul_fire_0")), b = atlas.apply(new ResourceLocation("block/soul_fire_1"));
      VertexConsumer v = src.getBuffer(Sheets.cutoutBlockSheet());
      pose.pushPose();
      float k = e.getBbWidth() * 1.4F, h = e.getBbHeight() / k, w = 0.5F, y = 0, z = 0;
      pose.scale(k, k, k);
      pose.mulPose(Axis.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getMainCamera().getYRot()));
      pose.translate(0, 0, -0.3F + (int)h * 0.02F);
      PoseStack.Pose p = pose.last();
      for (int i = 0; h > 0; i++) {
         TextureAtlasSprite s = i % 2 == 0 ? a : b;
         float u0 = s.getU0(), u1 = s.getU1(), v0 = s.getV0(), v1 = s.getV1();
         if (i / 2 % 2 == 0) {
            float q = u1;
            u1 = u0;
            u0 = q;
         }

         point(p, v, w, -y, z, u1, v1);
         point(p, v, -w, -y, z, u0, v1);
         point(p, v, -w, 1.4F - y, z, u0, v0);
         point(p, v, w, 1.4F - y, z, u1, v0);
         h -= 0.45F;
         y -= 0.45F;
         w *= 0.9F;
         z += 0.03F;
      }

      pose.popPose();
   }

   private static void point(PoseStack.Pose p, VertexConsumer v, float x, float y, float z, float u, float w) {
      v.vertex(p.pose(), x, y, z).color(150, 255, 120, 255).uv(u, w).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(240).normal(p.normal(), 0, 1, 0).endVertex();
   }

   static void restore() {
      HIDDEN.forEach(e -> e.setSharedFlagOnFire(true));
      HIDDEN.clear();
   }
}
