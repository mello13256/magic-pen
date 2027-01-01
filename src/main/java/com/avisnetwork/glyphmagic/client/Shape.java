package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Modelo feito na oficina (ferramentas/molde.py): caixas em arvore, com textura fina e um mapa do que brilha. */
final class Shape {
   private static final Map<String, Shape> ALL = new HashMap<>();
   private static final float RAD = (float)Math.PI / 180F;
   final Map<String, Part> parts = new LinkedHashMap<>();
   private final List<Part> roots = new ArrayList<>();
   final ResourceLocation skin, glow;
   final RenderType body, light;

   static final class Part {
      final String name;
      final Part parent;
      private final float ax, ay, az, arx, ary, arz;
      private final List<float[]> faces = new ArrayList<>();
      final List<Part> kids = new ArrayList<>();
      /** Posicao em dezesseis avos de bloco e giro em radianos, como no jogo. */
      float x, y, z, rx, ry, rz, size;
      boolean shown;

      Part(String name, Part parent, float[] at, float[] rot) {
         this.name = name;
         this.parent = parent;
         this.ax = at[0];
         this.ay = at[1];
         this.az = at[2];
         this.arx = rot[0] * RAD;
         this.ary = rot[1] * RAD;
         this.arz = rot[2] * RAD;
         this.rest();
      }

      void rest() {
         this.x = this.ax;
         this.y = this.ay;
         this.z = this.az;
         this.rx = this.arx;
         this.ry = this.ary;
         this.rz = this.arz;
         this.size = 1;
         this.shown = true;
      }

      /** Altura de descanso. */
      float home() {
         return this.ay;
      }

      boolean solid() {
         return !this.faces.isEmpty();
      }

      Part turn(double x, double y, double z) {
         this.rx += (float)x;
         this.ry += (float)y;
         this.rz += (float)z;
         return this;
      }

      Part shift(double x, double y, double z) {
         this.x += (float)x;
         this.y += (float)y;
         this.z += (float)z;
         return this;
      }

      /** Segue uma parte do corpo do jogo. */
      Part follow(ModelPart p) {
         this.x = p.x;
         this.y = p.y;
         this.z = p.z;
         this.rx = p.xRot;
         this.ry = p.yRot;
         this.rz = p.zRot;
         return this;
      }

      void enter(PoseStack pose) {
         pose.translate(this.x / 16F, this.y / 16F, this.z / 16F);
         if (this.rx != 0 || this.ry != 0 || this.rz != 0) {
            pose.mulPose(new Quaternionf().rotationZYX(this.rz, this.ry, this.rx));
         }

         if (this.size != 1) {
            pose.scale(this.size, this.size, this.size);
         }
      }

      void draw(PoseStack pose, VertexConsumer v, int light, int over, float r, float g, float b, float a) {
         if (!this.shown || this.size <= 0.001F) {
            return;
         }

         pose.pushPose();
         this.enter(pose);
         Matrix4f m = pose.last().pose();
         Matrix3f k = pose.last().normal();
         Vector4f p = new Vector4f();
         Vector3f n = new Vector3f();
         for (float[] f : this.faces) {
            n.set(f[0], f[1], f[2]).mul(k);
            for (int i = 3; i < 23; i += 5) {
               p.set(f[i], f[i + 1], f[i + 2], 1).mul(m);
               v.vertex(p.x, p.y, p.z, r, g, b, a, f[i + 3], f[i + 4], over, light, n.x, n.y, n.z);
            }
         }

         for (Part q : this.kids) {
            q.draw(pose, v, light, over, r, g, b, a);
         }

         pose.popPose();
      }
   }

   static Shape of(String name) {
      return ALL.computeIfAbsent(name, Shape::new);
   }

   private Shape(String name) {
      String pele = name;
      try (InputStreamReader in = new InputStreamReader(Shape.class.getResourceAsStream("/assets/glyphmagic/modelos/" + name + ".json"), StandardCharsets.UTF_8)) {
         JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
         pele = o.has("pele") ? o.get("pele").getAsString() : name;
         float w = o.get("w").getAsFloat(), h = o.get("h").getAsFloat();
         for (JsonElement e : o.getAsJsonArray("partes")) {
            JsonObject j = e.getAsJsonObject();
            Part dad = j.get("pai").isJsonNull() ? null : this.parts.get(j.get("pai").getAsString());
            Part p = new Part(j.get("n").getAsString(), dad, three(j, "at"), three(j, "rot"));
            (dad == null ? this.roots : dad.kids).add(p);
            this.parts.put(p.name, p);
            for (JsonElement c : j.getAsJsonArray("c")) {
               cube(p.faces, c.getAsJsonObject(), w, h);
            }
         }
      } catch (Exception e) {
         GlyphMagic.LOGGER.error("Modelo {} nao abriu", name, e);
      }

      this.skin = GlyphMagic.id("textures/entity/" + pele + ".png");
      this.glow = GlyphMagic.id("textures/entity/" + pele + "_brilho.png");
      this.body = RenderType.entityCutoutNoCull(this.skin);
      this.light = RenderType.eyes(this.glow);
   }

   private static float[] three(JsonObject o, String k) {
      JsonArray a = o.getAsJsonArray(k);
      return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
   }

   /** O mesmo desdobramento de caixa do jogo, mas com medida quebrada valendo. */
   private static void cube(List<float[]> out, JsonObject c, float tw, float th) {
      float[] o = three(c, "o"), s = three(c, "s");
      float i = c.get("i").getAsFloat(), u = c.getAsJsonArray("uv").get(0).getAsFloat(), v = c.getAsJsonArray("uv").get(1).getAsFloat();
      float w = s[0], h = s[1], d = s[2];
      float x = (o[0] - i) / 16, y = (o[1] - i) / 16, z = (o[2] - i) / 16, X = (o[0] + w + i) / 16, Y = (o[1] + h + i) / 16, Z = (o[2] + d + i) / 16;
      boolean m = c.has("m");
      if (m) {
         float t = x;
         x = X;
         X = t;
      }

      face(out, m ? 1 : -1, 0, 0, u, v + d, d, h, tw, th, x, y, Z, x, y, z, x, Y, z, x, Y, Z);
      face(out, 0, 0, -1, u + d, v + d, w, h, tw, th, x, y, z, X, y, z, X, Y, z, x, Y, z);
      face(out, m ? -1 : 1, 0, 0, u + d + w, v + d, d, h, tw, th, X, y, z, X, y, Z, X, Y, Z, X, Y, z);
      face(out, 0, 0, 1, u + 2 * d + w, v + d, w, h, tw, th, X, y, Z, x, y, Z, x, Y, Z, X, Y, Z);
      face(out, 0, -1, 0, u + d, v, w, d, tw, th, x, y, Z, X, y, Z, X, y, z, x, y, z);
      face(out, 0, 1, 0, u + d + w, v, w, d, tw, th, x, Y, z, X, Y, z, X, Y, Z, x, Y, Z);
   }

   private static void face(List<float[]> out, float nx, float ny, float nz, float u, float v, float w, float h, float tw, float th, float... p) {
      float e = 0.02F; // um fio para dentro, senao a cor do vizinho vaza na quina
      float u0 = (u + e) / tw, v0 = (v + e) / th, u1 = (u + w - e) / tw, v1 = (v + h - e) / th;
      out.add(new float[]{nx, ny, nz, p[0], p[1], p[2], u0, v0, p[3], p[4], p[5], u1, v0, p[6], p[7], p[8], u1, v1, p[9], p[10], p[11], u0, v1});
   }

   Part get(String name) {
      return this.parts.get(name);
   }

   Collection<Part> all() {
      return this.parts.values();
   }

   List<Part> roots() {
      return this.roots;
   }

   Shape rest() {
      this.parts.values().forEach(Part::rest);
      return this;
   }

   void draw(PoseStack pose, MultiBufferSource src, int light, int over, float glow) {
      this.draw(pose, src, light, over, glow, this.roots);
   }

   void draw(PoseStack pose, MultiBufferSource src, int light, int over, float glow, List<Part> which) {
      VertexConsumer v = src.getBuffer(this.body);
      for (Part p : which) {
         p.draw(pose, v, light, over, 1, 1, 1, 1);
      }

      if (glow > 0.01F) {
         v = src.getBuffer(this.light);
         float g = Math.min(1, glow);
         for (Part p : which) {
            p.draw(pose, v, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, g, g, g, 1);
         }
      }
   }

   /** So o brilho, na cor pedida: rastro, aura e silhueta. */
   void shine(PoseStack pose, MultiBufferSource src, float r, float g, float b, List<Part> which) {
      VertexConsumer v = src.getBuffer(this.light);
      for (Part p : which) {
         p.draw(pose, v, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, 1);
      }
   }
}
