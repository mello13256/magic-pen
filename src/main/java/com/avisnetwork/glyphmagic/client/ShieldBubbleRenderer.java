package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.spell.Spell;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class ShieldBubbleRenderer {
   private static final Map<Integer, ShieldBubbleRenderer.Bubble> BUBBLES = new HashMap();
   private static final int LAT = 14;
   private static final int LON = 24;

   private ShieldBubbleRenderer() {
   }

   public static void onSync(int entityId, int ticks) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         if (ticks <= 0) {
            BUBBLES.remove(entityId);
         } else {
            long now = level.getGameTime();
            ShieldBubbleRenderer.Bubble old = (ShieldBubbleRenderer.Bubble)BUBBLES.get(entityId);
            BUBBLES.put(entityId, new ShieldBubbleRenderer.Bubble(old != null ? old.startTick : now, now + ticks));
         }
      }
   }

   public static void clear() {
      BUBBLES.clear();
   }

   public static boolean isEmpty() {
      return BUBBLES.isEmpty();
   }

   public static void render(PoseStack pose, Vec3 cam, float pt) {
      render(pose, cam, pt, null);
   }

   public static void render(PoseStack pose, Vec3 cam, float pt, Object collector) {
      if (!BUBBLES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            double now = (float)level.getGameTime() + pt;
            List<ShieldBubbleRenderer.Draw> draws = new ArrayList();
            Iterator<Entry<Integer, ShieldBubbleRenderer.Bubble>> it = BUBBLES.entrySet().iterator();

            while (it.hasNext()) {
               Entry<Integer, ShieldBubbleRenderer.Bubble> e = (Entry<Integer, ShieldBubbleRenderer.Bubble>)it.next();
               ShieldBubbleRenderer.Bubble bubble = (ShieldBubbleRenderer.Bubble)e.getValue();
               if (now > bubble.endTick + 1L) {
                  it.remove();
               } else {
                  Entity entity = level.getEntity((Integer)e.getKey());
                  if (entity != null) {
                     double age = now - bubble.startTick;
                     double left = bubble.endTick - now;
                     float grow = (float)Math.min(1.0, age / 5.0);
                     float fade = (float)Math.min(1.0, Math.max(0.0, left / 20.0));
                     float radius = 1.7F * (0.3F + 0.7F * easeOut(grow));
                     float intensity = Math.min(grow * 2.0F, 1.0F) * fade;
                     if (left < 40.0) {
                        intensity *= 0.75F + 0.25F * (float)Math.sin(now * 1.2);
                     }

                     draws.add(new ShieldBubbleRenderer.Draw(entity.getPosition(pt).add(0.0, entity.getBbHeight() / 2.0F, 0.0), radius, intensity));
                  }
               }
            }

            if (!draws.isEmpty()) {
               RenderSystem.enableBlend();
               RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
               RenderSystem.depthMask(false);
               RenderSystem.disableCull();
               RenderSystem.enableDepthTest();
               RenderSystem.setShader(GameRenderer::getPositionColorShader);
               BufferBuilder b = Tesselator.getInstance().getBuilder();
               b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

               for (ShieldBubbleRenderer.Draw d : draws) {
                  Vec3 pos = d.pos;
                  pose.pushPose();
                  pose.translate(pos.x - cam.x, pos.y - cam.y, pos.z - cam.z);
                  sphere(
                     b,
                     pose.last().pose(),
                     d.radius,
                     (float)now,
                     d.intensity,
                     (float)(cam.x - pos.x),
                     (float)(cam.y - pos.y),
                     (float)(cam.z - pos.z),
                     false
                  );
                  pose.popPose();
               }

               BufferUploader.drawWithShader(b.end());
               RenderSystem.enableCull();
               RenderSystem.depthMask(true);
               RenderSystem.defaultBlendFunc();
               RenderSystem.disableBlend();
            }
         }
      }
   }

   private static void sphere(VertexConsumer b, Matrix4f m, float r, float time, float intensity, float camX, float camY, float camZ, boolean bothSides) {
      int rgb = Spell.ESPELHO.color();
      float cr = (rgb >> 16 & 0xFF) / 255.0F;
      float cg = (rgb >> 8 & 0xFF) / 255.0F;
      float cb = (rgb & 0xFF) / 255.0F;
      float[][] px = new float[15][25];
      float[][] py = new float[15][25];
      float[][] pz = new float[15][25];
      float[][] pa = new float[15][25];

      for (int i = 0; i <= 14; i++) {
         double theta = Math.PI * i / 14.0;

         for (int j = 0; j <= 24; j++) {
            double phi = (Math.PI * 2) * j / 24.0 + time * 0.02;
            float nx = (float)(Math.sin(theta) * Math.cos(phi));
            float ny = (float)Math.cos(theta);
            float nz = (float)(Math.sin(theta) * Math.sin(phi));
            float x = nx * r;
            float y = ny * r;
            float z = nz * r;
            float vx = x - camX;
            float vy = y - camY;
            float vz = z - camZ;
            float vl = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
            float facing = vl < 1.0E-4F ? 1.0F : Math.abs((nx * vx + ny * vy + nz * vz) / vl);
            float rim = 1.0F - facing;
            float band = (float)Math.max(0.0, Math.sin(theta * 5.0 - time * 0.25)) * 0.1F;
            float hex = (float)Math.max(0.0, Math.sin(phi * 8.0) * Math.sin(theta * 8.0)) * 0.05F;
            px[i][j] = x;
            py[i][j] = y;
            pz[i][j] = z;
            pa[i][j] = (0.035F + 0.45F * rim * rim * rim + band + hex) * intensity;
         }
      }

      for (int i = 0; i < 14; i++) {
         for (int j = 0; j < 24; j++) {
            v(b, m, px[i][j], py[i][j], pz[i][j], cr, cg, cb, pa[i][j]);
            v(b, m, px[i + 1][j], py[i + 1][j], pz[i + 1][j], cr, cg, cb, pa[i + 1][j]);
            v(b, m, px[i + 1][j + 1], py[i + 1][j + 1], pz[i + 1][j + 1], cr, cg, cb, pa[i + 1][j + 1]);
            v(b, m, px[i][j + 1], py[i][j + 1], pz[i][j + 1], cr, cg, cb, pa[i][j + 1]);
            if (bothSides) {
               v(b, m, px[i][j + 1], py[i][j + 1], pz[i][j + 1], cr, cg, cb, pa[i][j + 1]);
               v(b, m, px[i + 1][j + 1], py[i + 1][j + 1], pz[i + 1][j + 1], cr, cg, cb, pa[i + 1][j + 1]);
               v(b, m, px[i + 1][j], py[i + 1][j], pz[i + 1][j], cr, cg, cb, pa[i + 1][j]);
               v(b, m, px[i][j], py[i][j], pz[i][j], cr, cg, cb, pa[i][j]);
            }
         }
      }
   }

   private static void v(VertexConsumer b, Matrix4f m, float x, float y, float z, float r, float g, float bl, float a) {
      b.vertex(m, x, y, z).color(r, g, bl, Math.min(1.0F, a)).endVertex();
   }

   private static float easeOut(float t) {
      return 1.0F - (1.0F - t) * (1.0F - t);
   }

   private static final class Bubble {
      final long startTick;
      final long endTick;

      Bubble(long startTick, long endTick) {
         this.startTick = startTick;
         this.endTick = endTick;
      }
   }

   private static final class Draw {
      final Vec3 pos;
      final float radius;
      final float intensity;

      Draw(Vec3 pos, float radius, float intensity) {
         this.pos = pos;
         this.radius = radius;
         this.intensity = intensity;
      }
   }
}
