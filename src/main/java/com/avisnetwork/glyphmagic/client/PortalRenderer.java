package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

final class PortalRenderer extends EntityRenderer<PortalEntity> {
   PortalRenderer(EntityRendererProvider.Context c) {
      super(c);
   }

   @Override
   public void render(PortalEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource src, int light) {
      if (!Shade.ready() || Minecraft.getInstance().player == null) {
         return;
      }

      if (src instanceof MultiBufferSource.BufferSource b) {
         b.endBatch();
      }

      Vec3 cam = this.entityRenderDispatcher.camera.getPosition();
      if (Passage.hides(e, cam)) {
         return;
      }

      Vec3 at = e.getPosition(pt);
      // A pilha vem deslocada ate a entidade; aqui interessa so a rotacao da camera.
      Matrix4f view = new Matrix4f(pose.last().pose()).translate((float)(cam.x - at.x), (float)(cam.y - at.y), (float)(cam.z - at.z));
      double far = e.side(cam);
      PortalView.Scene s = PortalView.scene(e, far >= 0);
      boolean see = PortalView.has(s);
      if (see) {
         PortalView.paint(s, view, cam, at, e.dest(), e.turn(), e, pt);
      }

      Shade.cam = cam;
      Shade.matrix(view);
      double t = Fxs.time(pt), open = Math.min(1, (e.tickCount + pt) / 12);
      open = 1 - Math.pow(1 - open, 3);
      Vec3 side = Shade.side(PortalEntity.facing(e.face()));
      Vec3 mid = at.add(0, 1.62, 0);
      // Com o olho quase encostado, o jogo cortaria o portal fora. Esticar a partir da camera da a mesma imagem, so que mais longe.
      double near = Math.abs(far), grow = near < 0.4 ? 0.4 / Math.max(near, 0.002) : 1;
      boolean close = grow > 1 && e.within(cam.add(0, -1.62, 0), 0.6);
      if (close) {
         mid = cam.add(mid.subtract(cam).scale(grow));
      } else {
         grow = 1;
      }

      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      Shade.on();
      if (close) {
         RenderSystem.depthFunc(519); // sempre por cima: nesta distancia nao ha nada entre o olho e o portal
      }

      double fade = see ? Math.min(1, (System.currentTimeMillis() - s.got) / 700.0 + (e.tickCount > 60 ? 1 : 0)) : 0;
      Shade.begin(Shade.PORTAL, t, e.spin, open, 1, 0xB03CF0, 0x7FF0D0, fade, 0, 0, 0);
      Shade.quad(mid, side.scale(1.62 * grow), new Vec3(0, 2.15 * grow, 0), -1, -1, 1, 1);
      Shade.end();
      RenderSystem.depthFunc(515);
      Shade.off();
      PortalView.halves(e, pose, cam, pt);
      super.render(e, yaw, pt, pose, src, light);
   }

   @Override
   public ResourceLocation getTextureLocation(PortalEntity e) {
      return new ResourceLocation("textures/misc/white.png");
   }
}
