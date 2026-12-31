package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.story.Guardian;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** O guardiao e feito de magia: silhueta de fumaca, nucleo do elemento, circulos girando e cristais em orbita. */
final class GuardianRenderer extends EntityRenderer<Guardian> {
   GuardianRenderer(EntityRendererProvider.Context c) {
      super(c);
   }

   @Override
   public void render(Guardian e, float yaw, float pt, PoseStack pose, MultiBufferSource src, int light) {
      if (!Shade.ready()) {
         return;
      }

      if (src instanceof MultiBufferSource.BufferSource b) {
         b.endBatch();
      }

      var cam = this.entityRenderDispatcher.camera;
      Vec3 c = cam.getPosition(), at = e.getPosition(pt);
      Matrix4f view = new Matrix4f(pose.last().pose()).translate((float)(c.x - at.x), (float)(c.y - at.y), (float)(c.z - at.z));
      Vector3f l = cam.getLeftVector(), u = cam.getUpVector();
      Shade.cam = c;
      Shade.right = new Vec3(-l.x, -l.y, -l.z);
      Shade.up = new Vec3(u.x, u.y, u.z);
      Shade.matrix(view);
      int r = e.rune(), c1 = e.c1(), c2 = e.c2();
      boolean nulo = Guardian.runeOf(r) == null, editor = r == Guardian.EDITOR;
      double t = Fxs.time(pt), k = editor ? 1.75 : r == Guardian.SCRIBE ? 1.3 : nulo ? 1.45 : 1, fade = e.deathTime > 0 ? Math.max(0, 1 - (e.deathTime + pt) / 12) : 1;
      double hit = e.hurtTime > 0 ? 0.6 : 0;
      int h1 = Dust.mix(c1, 0xFFFFFF, hit), h2 = Dust.mix(c2, 0xFFFFFF, hit);
      Vec3 f = Vec3.directionFromRotation(0, Mth.rotLerp(pt, e.yRotO, e.getYRot())), s = Shade.side(f);
      Vec3 chest = at.add(0, 1.75 * k, 0);
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);
      Shade.on();
      // cristais em volta do corpo
      Shade.begin(Shade.CRYSTAL, t, r, 1, fade, h1, h2, 0.85, 0, 0, 0);
      int n = nulo ? 8 : 6;
      for (int i = 0; i < n; i++) {
         double a = t * 0.9 + i * Math.PI * 2 / n, rr = 1.35 * k + Math.sin(t * 1.4 + i) * 0.12;
         Vec3 p = chest.add(Math.cos(a) * rr, Math.sin(t * 1.7 + i * 1.3) * 0.35, Math.sin(a) * rr), d = new Vec3(Math.cos(a) * 0.35, 1, Math.sin(a) * 0.35).normalize(), x = Shade.side(d), y = x.cross(d).normalize();
         Fxs.gem(p, d, x.scale(0.13 * k), y.scale(0.13 * k), 0.75 * k, 0.6, 5);
         Fxs.gem(p, d.scale(-1), x.scale(0.13 * k), y.scale(0.13 * k), 0.45 * k, 0.2, 5);
      }

      for (int w = -1; w <= 1; w += 2) { // ombreiras e coroa
         Vec3 p = at.add(0, 2.35 * k, 0).add(s.scale(0.62 * k * w)), d = s.scale(w * 0.9).add(0, 0.8, 0).normalize(), x = f, y = x.cross(d).normalize();
         Fxs.gem(p, d, x.scale(0.24 * k), y.scale(0.2 * k), 0.85 * k, 0.5, 6);
         for (int i = 0; i < 2; i++) {
            Vec3 q = at.add(0, 3.05 * k, 0).add(s.scale((0.10 + 0.14 * i) * k * w)), z = s.scale(w * (0.15 + 0.35 * i)).add(0, 1, 0).normalize();
            Fxs.gem(q, z, f.scale(0.06 * k), s.scale(0.06 * k), (0.6 - 0.18 * i) * k, 0.4, 4);
         }
      }

      if (editor) { // canetas vermelhas em orbita
         Shade.end();
         Shade.begin(Shade.CRYSTAL, t, r, 1, fade, 0xE01A34, 0xFFD8D0, 1, 0, 0, 0);
         for (int i = 0; i < 5; i++) {
            double a = -t * 0.7 + i * Math.PI * 2 / 5;
            Vec3 p = chest.add(Math.cos(a) * 2.5 * k * 0.8, 0.5 + Math.sin(t + i) * 0.4, Math.sin(a) * 2.5 * k * 0.8), dd = new Vec3(Math.cos(a) * 0.25, -1, Math.sin(a) * 0.25).normalize(), x = Shade.side(dd), y = x.cross(dd).normalize();
            Fxs.gem(p, dd, x.scale(0.10), y.scale(0.10), 1.5, 0.78, 6);
            Fxs.gem(p, dd.scale(-1), x.scale(0.10), y.scale(0.10), 0.7, 0.95, 6);
         }
      }

      Shade.end();
      RenderSystem.depthMask(false);
      Shade.begin(Shade.CIRCLE, t, r, 1, 0.85 * fade, h1, h2, nulo ? 8 : 3 + r % 4, 0, 0, 0);
      Shade.plane(chest.subtract(f.scale(0.55 * k)).add(0, 0.35, 0), f, 1.75 * k);
      Shade.end();
      Shade.begin(Shade.CIRCLE, t * 0.7, r + 3, 1, 0.6 * fade, h2, h1, 6, 0, 0, 0);
      Shade.plane(at.add(0, 0.15, 0), new Vec3(0, 1, 0), 1.5 * k);
      Shade.end();
      Vec3 d = c.subtract(at).multiply(1, 0, 1), x = d.lengthSqr() < 0.01 ? s : new Vec3(-d.z, 0, d.x).normalize();
      Shade.begin(Shade.GHOST, t, r, 1, fade, h1, h2);
      Shade.quad(at.add(0, 1.75 * k, 0), x.scale(-1.7 * k), new Vec3(0, 1.7 * k, 0), -1, -1, 1, 1);
      Shade.end();
      int mode = nulo ? Shade.SHADOW : Shade.orb(Guardian.runeOf(r).style);
      Shade.begin(mode, t, r, 1, fade, h1, h2);
      Shade.board(chest.add(d.normalize().scale(0.35)), (nulo ? 1.0 : 0.62) * k);
      Shade.end();
      if (r == Guardian.SCRIBE || editor) { // oculos: quem le demais precisa
         Vec3 eye = at.add(0, 2.72 * k, 0).add(d.normalize().scale(0.5 * k));
         Vec3 sx = new Vec3(-d.z, 0, d.x).normalize();
         for (int w = -1; w <= 1; w += 2) {
            Shade.begin(Shade.CIRCLE, 0, r, 1, fade, editor ? 0xE01A34 : 0xE8C27A, 0xFFFFFF, 3, 0, 0, 0);
            Shade.plane(eye.add(sx.scale(0.24 * k * w)), d.normalize(), 0.24 * k);
            Shade.end();
         }
      }

      if (e.ward() > 0) { // a cor da redoma e a runa que quebra
         Fxs.ward(chest, 2.3 * k, e.key().c1, e.key().c2, t, 0.45 + 0.55 * Math.min(1, e.ward() / 100.0));
      }

      RenderSystem.depthMask(true);
      Shade.off();
      super.render(e, yaw, pt, pose, src, light);
   }

   @Override
   protected boolean shouldShowName(Guardian e) {
      return false;
   }

   @Override
   public ResourceLocation getTextureLocation(Guardian e) {
      return new ResourceLocation("textures/misc/white.png");
   }
}
