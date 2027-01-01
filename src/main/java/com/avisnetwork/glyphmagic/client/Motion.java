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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Animacao por quadros-chave, feita em ferramentas/animacoes.py: mistura golpes, planta os pes no chao e prende a mao esquerda na arma. */
final class Motion {
   private static final Map<String, Motion> ALL = new HashMap<>();
   private static final RenderType TRAIL = RenderType.eyes(new ResourceLocation("textures/misc/white.png"));
   private static final float RAD = (float)Math.PI / 180F;
   private static final float[] ZERO = new float[7];
   private final Map<String, float[]> idle = new LinkedHashMap<>();
   private final Map<String, Act> acts = new HashMap<>();
   private final List<Foot> feet = new ArrayList<>();
   private final List<Edge> edges = new ArrayList<>();
   private final Map<Entity, Memory> seen = new WeakHashMap<>();
   private String root, weapon;
   private float reach;

   private record Foot(String part, float y, float z) {
   }

   private record Edge(String part, Vector3f from, Vector3f to) {
   }

   private static final class Act {
      float last;
      final Map<String, float[][]> tracks = new LinkedHashMap<>();
   }

   /** O que cada bicho estava fazendo, para emendar um golpe no outro sem pulo. */
   private static final class Memory {
      int key = Integer.MIN_VALUE;
      float since = -1000;
      Map<String, float[]> from = Map.of(), now = Map.of();
   }

   static Motion of(String name) {
      return ALL.computeIfAbsent(name, Motion::new);
   }

   private Motion(String name) {
      try (InputStreamReader in = new InputStreamReader(Motion.class.getResourceAsStream("/assets/glyphmagic/animacoes/" + name + ".json"), StandardCharsets.UTF_8)) {
         JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
         o.getAsJsonObject("parado").entrySet().forEach(e -> this.idle.put(e.getKey(), row(e.getValue().getAsJsonArray())));
         this.root = o.has("raiz") ? o.get("raiz").getAsString() : null;
         this.weapon = o.has("arma") ? o.get("arma").getAsString() : null;
         this.reach = o.has("mao") ? o.get("mao").getAsFloat() : 0;
         if (o.has("pes")) {
            for (JsonElement e : o.getAsJsonArray("pes")) {
               JsonArray a = e.getAsJsonArray();
               this.feet.add(new Foot(a.get(0).getAsString(), a.get(1).getAsFloat(), a.get(2).getAsFloat()));
            }
         }

         for (JsonElement e : o.getAsJsonArray("rastro")) {
            JsonArray a = e.getAsJsonArray();
            this.edges.add(new Edge(a.get(0).getAsString(), new Vector3f(a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()), new Vector3f(a.get(4).getAsFloat(), a.get(5).getAsFloat(), a.get(6).getAsFloat())));
         }

         for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("atos").entrySet()) {
            Act act = new Act();
            act.last = e.getValue().getAsJsonObject().get("d").getAsFloat();
            for (Map.Entry<String, JsonElement> t : e.getValue().getAsJsonObject().getAsJsonObject("p").entrySet()) {
               JsonArray a = t.getValue().getAsJsonArray();
               float[][] k = new float[a.size()][];
               for (int i = 0; i < k.length; i++) {
                  k[i] = row(a.get(i).getAsJsonArray());
               }

               act.tracks.put(t.getKey(), k);
            }

            this.acts.put(e.getKey(), act);
         }
      } catch (Exception e) {
         GlyphMagic.LOGGER.error("Animacao {} nao abriu", name, e);
      }
   }

   private static float[] row(JsonArray a) {
      float[] r = new float[a.size()];
      for (int i = 0; i < r.length; i++) {
         r[i] = a.get(i).getAsFloat();
      }

      return r;
   }

   private static double ease(int c, double x) {
      x = Math.max(0, Math.min(1, x));
      return switch (c) {
         case 0 -> x * x * (3 - 2 * x);
         case 1 -> x * x * x;
         case 2 -> 1 - (1 - x) * (1 - x) * (1 - x);
         case 3 -> 1 + 2.70158 * Math.pow(x - 1, 3) + 1.70158 * (x - 1) * (x - 1);
         case 5 -> 1 - Math.cos(x * 4.5 * Math.PI) * (1 - x) * (1 - x);
         default -> x;
      };
   }

   boolean has(String act) {
      return this.acts.containsKey(act);
   }

   /** A pose pura de um golpe num instante. */
   private Map<String, float[]> at(String name, float t) {
      Map<String, float[]> out = new HashMap<>(this.idle);
      Act act = this.acts.get(name);
      if (act != null) {
         for (Map.Entry<String, float[][]> e : act.tracks.entrySet()) {
            float[][] k = e.getValue();
            int i = 0;
            while (i < k.length - 2 && k[i + 1][0] <= t) {
               i++;
            }

            float[] a = k[i], b = k[Math.min(i + 1, k.length - 1)], r = new float[7];
            float q = (float)ease((int)b[1], (t - a[0]) / Math.max(1.0E-6, b[0] - a[0]));
            for (int j = 0; j < 7; j++) {
               r[j] = a[2 + j] + (b[2 + j] - a[2 + j]) * q;
            }

            out.put(e.getKey(), r);
         }
      }

      return out;
   }

   private static void put(Shape s, Map<String, float[]> pose) {
      for (Map.Entry<String, float[]> e : pose.entrySet()) {
         Shape.Part p = s.get(e.getKey());
         if (p != null) {
            float[] v = e.getValue();
            p.turn(v[0] * RAD, v[1] * RAD, v[2] * RAD).shift(v[3], v[4], v[5]).size += v[6];
         }
      }
   }

   /** Poe a pose no modelo, emendando com o que ele fazia antes. Devolve (peso, altura) da mao esquerda na arma. */
   float[] pose(Entity e, Shape s, String act, int key, float t, float age, float blend) {
      Memory m = this.seen.computeIfAbsent(e, x -> new Memory());
      Map<String, float[]> want = this.at(act, t);
      if (m.key != key) {
         m.from = m.now;
         m.since = m.key == Integer.MIN_VALUE ? -1000 : age;
         m.key = key;
      }

      float k = (float)ease(0, (age - m.since) / blend);
      if (k < 1 && !m.from.isEmpty()) {
         Map<String, float[]> mix = new HashMap<>();
         for (Map<String, float[]> side : List.of(want, m.from)) {
            for (String n : side.keySet()) {
               float[] a = m.from.getOrDefault(n, ZERO), b = want.getOrDefault(n, ZERO), r = new float[7];
               for (int i = 0; i < 7; i++) {
                  float d = i < 3 && n.charAt(0) != '_' ? Mth.wrapDegrees(b[i] - a[i]) : b[i] - a[i];
                  r[i] = b[i] - d * (1 - k);
               }

               mix.put(n, r);
            }
         }

         want = mix;
      }

      m.now = want;
      put(s, want);
      return want.getOrDefault("_maoE", ZERO);
   }

   // ---- pes e mao ----

   static Matrix4f matrix(Shape.Part p) {
      Matrix4f m = p.parent == null ? new Matrix4f() : matrix(p.parent);
      return m.translate(p.x, p.y, p.z).rotate(new Quaternionf().rotationZYX(p.rz, p.ry, p.rx)).scale(p.size);
   }

   /** Ajusta a altura para o pe mais baixo tocar o chao e estica o braco esquerdo ate o cabo. */
   void settle(Shape s, float[] hand) {
      if (this.root != null && !this.feet.isEmpty()) {
         Shape.Part r = s.get(this.root);
         float up = r.y - r.home();
         r.y = r.home();
         float low = -1000;
         for (Foot f : this.feet) {
            low = Math.max(low, matrix(s.get(f.part)).transformPosition(new Vector3f(0, f.y, f.z)).y);
         }

         r.y += 24 - low + up;
      }

      if (this.weapon != null && hand[0] > 0.01F) {
         Shape.Part b = s.get("bracoE"), f = s.get("antebE");
         Vector3f to = new Matrix4f(matrix(b.parent)).invert().mul(matrix(s.get(this.weapon))).transformPosition(new Vector3f(0, hand[1], 0)).sub(b.x, b.y, b.z);
         float cx = f.x, a = f.y, c = this.reach, d = Mth.clamp(to.length(), Math.abs(a - c) + 0.3F, a + c - 0.05F);
         float bend = -(float)(Math.PI - Math.acos(Mth.clamp((a * a + c * c - d * d) / (2 * a * c), -1, 1)));
         Vector3f now = new Vector3f(cx, a + c * Mth.cos(bend), c * Mth.sin(bend)).normalize();
         if (to.lengthSquared() > 1.0E-4F) {
            Matrix4f q = new Matrix4f().rotation(new Quaternionf().rotationTo(now, to.normalize()));
            b.rx = near(b.rx, (float)Math.atan2(q.m12(), q.m22()), hand[0]);
            b.ry = near(b.ry, (float)Math.asin(Mth.clamp(-q.m02(), -1, 1)), hand[0]);
            b.rz = near(b.rz, (float)Math.atan2(q.m01(), q.m00()), hand[0]);
            f.rx = near(f.rx, bend, hand[0]);
            f.ry = near(f.ry, 0, hand[0]);
            f.rz = near(f.rz, 0, hand[0]);
         }
      }
   }

   private static float near(float a, float b, float k) {
      return a + Mth.wrapDegrees((b - a) / RAD) * RAD * Math.min(1, k);
   }

   // ---- rastro de luz da arma ----

   private static float[] mix(float[] p, float k, float light) {
      return new float[]{Mth.lerp(k, p[0], p[3]), Mth.lerp(k, p[1], p[4]), Mth.lerp(k, p[2], p[5]), light};
   }

   /** Recalcula os ultimos instantes do golpe e liga as pontas: o rastro sai liso em qualquer taxa de quadros. A pilha esta no espaco do modelo. */
   void trail(Shape s, String act, float t, PoseStack pose, MultiBufferSource src, float r, float g, float b, float power) {
      Act a = this.acts.get(act);
      if (a == null || power <= 0) {
         return;
      }

      int n = 34;
      float dt = 0.1F;
      float[][][] at = new float[this.edges.size()][n + 1][];
      for (int i = 0; i <= n; i++) {
         float q = t - i * dt;
         if (q < 0) {
            break;
         }

         Map<String, float[]> p = this.at(act, q);
         s.rest();
         put(s, p);
         this.settle(s, p.getOrDefault("_maoE", ZERO));
         for (int j = 0; j < at.length; j++) {
            Edge e = this.edges.get(j);
            Matrix4f m = matrix(s.get(e.part));
            Vector3f x = m.transformPosition(new Vector3f(e.from)).div(16), y = m.transformPosition(new Vector3f(e.to)).div(16);
            at[j][i] = new float[]{x.x, x.y, x.z, y.x, y.y, y.z};
         }
      }

      s.rest();
      VertexConsumer v = src.getBuffer(TRAIL);
      Matrix4f m = pose.last().pose();
      org.joml.Matrix3f k = pose.last().normal();
      for (float[][] line : at) {
         for (int i = 0; i < n && line[i + 1] != null; i++) {
            float[] x = line[i], y = line[i + 1];
            float fast = Mth.sqrt(Mth.square(x[3] - y[3]) + Mth.square(x[4] - y[4]) + Mth.square(x[5] - y[5])) / dt;
            float f = Mth.clamp((fast - 0.5F) / 0.9F, 0, 1) * power;
            if (f <= 0) {
               continue;
            }

            float u = f * (float)Math.pow(1 - i / (float)n, 2.4), w = f * (float)Math.pow(1 - (i + 1) / (float)n, 2.4);
            for (int band = 0; band < 2; band++) { // quase nada perto da mao, um fio aceso na ponta
               float lo = band == 0 ? 0.15F : 0.80F, hi = band == 0 ? 0.80F : 1, dim = band == 0 ? 0 : 0.26F, lit = band == 0 ? 0.26F : 0.95F;
               float[][] q = {mix(x, lo, u * dim), mix(x, hi, u * lit), mix(y, hi, w * lit), mix(y, lo, w * dim)};
            for (int side = 0; side < 2; side++) {
               for (int c = 0; c < 4; c++) {
                  float[] z = q[side == 0 ? c : 3 - c];
                  float h = z[3], hot = h * h * 0.6F;
                  v.vertex(m, z[0], z[1], z[2]).color(Math.min(1, r * h + hot), Math.min(1, g * h + hot), Math.min(1, b * h + hot), 1).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(k, 0, 1, 0).endVertex();
               }
            }
            }
         }
      }
   }
}
