package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.client.GlowRender.Batch;
import com.avisnetwork.glyphmagic.recognizer.GlyphTemplates;
import com.avisnetwork.glyphmagic.spell.Spell;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;

public final class GlyphDiagram {
   private static final float PEN_LIFT_SECONDS = 0.3F;
   private static final float END_PAUSE_SECONDS = 0.9F;

   private GlyphDiagram() {
   }

   private static List<float[][]> layout(double[][] strokes, float x, float y, float size) {
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;

      for (double[] s : strokes) {
         for (int i = 0; i + 1 < s.length; i += 2) {
            minX = Math.min(minX, s[i]);
            maxX = Math.max(maxX, s[i]);
            minY = Math.min(minY, s[i + 1]);
            maxY = Math.max(maxY, s[i + 1]);
         }
      }

      float pad = size * 0.17F;
      double span = Math.max(maxX - minX, maxY - minY);
      float scale = (float)((size - 2.0F * pad) / span);
      float ox = x + pad + (float)((span - (maxX - minX)) / 2.0 * scale);
      float oy = y + pad + (float)((span - (maxY - minY)) / 2.0 * scale);
      List<float[][]> out = new ArrayList();

      for (double[] s : strokes) {
         int n = s.length / 2;
         float[] xs = new float[n];
         float[] ys = new float[n];

         for (int i = 0; i < n; i++) {
            xs[i] = ox + (float)((s[i * 2] - minX) * scale);
            ys[i] = oy + (float)((s[i * 2 + 1] - minY) * scale);
         }

         out.add(new float[][]{xs, ys});
      }

      return out;
   }

   public static void panel(GuiCtx g, int x, int y, int w, int h) {
      g.fill(x + 1, y, x + w - 1, y + h, -15460824);
      g.fill(x, y + 1, x + w, y + h - 1, -15460824);
      g.fill(x + 2, y + 2, x + w - 2, y + h - 2, -15000010);
      int border = -11912605;
      g.fill(x + 1, y, x + w - 1, y + 1, border);
      g.fill(x + 1, y + h - 1, x + w - 1, y + h, border);
      g.fill(x, y + 1, x + 1, y + h - 1, border);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, border);
   }

   public static void draw(GuiCtx g, Font font, Spell spell, float x, float y, float size, float time, boolean animate) {
      draw(g, font, (double[][])((List)GlyphTemplates.GLYPHS.get(spell.glyph())).get(0), spell.color(), x, y, size, time, animate);
   }

   public static void draw(GuiCtx g, Font font, double[][] glyph, int rgb, float x, float y, float size, float time, boolean animate) {
      List<float[][]> strokes = layout(glyph, x, y, size);
      float r = GlowRender.red(rgb);
      float gr = GlowRender.green(rgb);
      float bl = GlowRender.blue(rgb);
      float w = size / 40.0F;
      float speed = size * 1.1F;
      float[] lens = new float[strokes.size()];
      float cycle = 0.9F;

      for (int k = 0; k < strokes.size(); k++) {
         lens[k] = length(((float[][])strokes.get(k))[0], ((float[][])strokes.get(k))[1]);
         cycle += lens[k] / speed + (k > 0 ? 0.3F : 0.0F);
      }

      float t = animate ? time % cycle : cycle;
      int activeStroke = strokes.size();
      float activeDist = 0.0F;
      float acc = 0.0F;

      for (int k = 0; k < strokes.size(); k++) {
         if (k > 0) {
            if (t < acc + 0.3F) {
               activeStroke = k;
               activeDist = 0.0F;
               break;
            }

            acc += 0.3F;
         }

         float dur = lens[k] / speed;
         if (t < acc + dur) {
            activeStroke = k;
            activeDist = (t - acc) * speed;
            break;
         }

         acc += dur;
      }

      Batch b = GlowRender.quads();
      float guide = animate ? 0.35F : 1.0F;

      for (float[][] s : strokes) {
         GlowRender.polyline(b, s[0], s[1], s[0].length, w * 3.2F, r, gr, bl, 0.12F * guide);
         GlowRender.polyline(b, s[0], s[1], s[0].length, w * 1.3F, r, gr, bl, 0.35F * guide);
         GlowRender.polyline(b, s[0], s[1], s[0].length, w * 0.55F, 0.8F + r * 0.2F, 0.8F + gr * 0.2F, 0.8F + bl * 0.2F, 0.9F * guide);
      }

      float[] pen = null;
      if (animate) {
         for (int k = 0; k < strokes.size() && k <= activeStroke; k++) {
            float[][] s = (float[][])strokes.get(k);
            float[][] part = k < activeStroke ? s : prefix(s[0], s[1], activeDist);
            if (part[0].length >= 2) {
               GlowRender.polyline(b, part[0], part[1], part[0].length, w * 4.2F, r, gr, bl, 0.22F);
               GlowRender.polyline(b, part[0], part[1], part[0].length, w * 1.8F, r, gr, bl, 0.6F);
               GlowRender.polyline(b, part[0], part[1], part[0].length, w * 0.7F, 1.0F, 1.0F, 1.0F, 1.0F);
            }

            if (k == activeStroke && part[0].length > 0) {
               pen = new float[]{part[0][part[0].length - 1], part[1][part[1].length - 1]};
            }
         }
      }

      for (float[][] s : strokes) {
         for (float frac : new float[]{0.3F, 0.72F}) {
            float[] at = pointAlong(s[0], s[1], frac);
            float ax = at[0];
            float ay = at[1];
            float ux = at[2];
            float uy = at[3];
            float len = w * 4.2F;
            float half = w * 3.0F;
            GlowRender.triangle(
               b,
               ax + ux * len,
               ay + uy * len,
               ax - ux * len * 0.5F - uy * half,
               ay - uy * len * 0.5F + ux * half,
               ax - ux * len * 0.5F + uy * half,
               ay - uy * len * 0.5F - ux * half,
               1.0F,
               1.0F,
               0.85F,
               0.85F
            );
         }
      }

      GlowRender.draw(g, b);
      b = GlowRender.sprites();

      for (float[][] s : strokes) {
         GlowRender.sprite(b, s[0][0], s[1][0], w * 9.0F, 0.3F, 1.0F, 0.4F, 0.6F);
         GlowRender.sprite(b, s[0][0], s[1][0], w * 3.5F, 0.7F, 1.0F, 0.7F, 1.0F);
      }

      if (pen != null) {
         GlowRender.sprite(b, pen[0], pen[1], w * 14.0F, r, gr, bl, 0.7F);
         GlowRender.sprite(b, pen[0], pen[1], w * 4.5F, 1.0F, 1.0F, 1.0F, 1.0F);
      }

      GlowRender.draw(g, b);
      if (strokes.size() > 1) {
         for (int k = 0; k < strokes.size(); k++) {
            float sx = ((float[][])strokes.get(k))[0][0];
            float sy = ((float[][])strokes.get(k))[1][0];
            g.text(font, Integer.toString(k + 1), (int)(sx + w * 4.0F), (int)(sy - w * 4.0F - 6.0F), 8257418, true);
         }
      }
   }

   private static float length(float[] xs, float[] ys) {
      float total = 0.0F;

      for (int i = 1; i < xs.length; i++) {
         total += (float)Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
      }

      return total;
   }

   private static float[][] prefix(float[] xs, float[] ys, float dist) {
      List<float[]> pts = new ArrayList();
      pts.add(new float[]{xs[0], ys[0]});
      float acc = 0.0F;

      for (int i = 1; i < xs.length; i++) {
         float seg = (float)Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
         if (acc + seg >= dist) {
            float t = seg <= 0.0F ? 0.0F : (dist - acc) / seg;
            pts.add(new float[]{xs[i - 1] + (xs[i] - xs[i - 1]) * t, ys[i - 1] + (ys[i] - ys[i - 1]) * t});
            break;
         }

         pts.add(new float[]{xs[i], ys[i]});
         acc += seg;
      }

      float[] ox = new float[pts.size()];
      float[] oy = new float[pts.size()];

      for (int i = 0; i < pts.size(); i++) {
         ox[i] = ((float[])pts.get(i))[0];
         oy[i] = ((float[])pts.get(i))[1];
      }

      return new float[][]{ox, oy};
   }

   private static float[] pointAlong(float[] xs, float[] ys, float frac) {
      float target = length(xs, ys) * frac;
      float acc = 0.0F;

      for (int i = 1; i < xs.length; i++) {
         float seg = (float)Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
         if (acc + seg >= target && seg > 0.0F) {
            float t = (target - acc) / seg;
            return new float[]{xs[i - 1] + (xs[i] - xs[i - 1]) * t, ys[i - 1] + (ys[i] - ys[i - 1]) * t, (xs[i] - xs[i - 1]) / seg, (ys[i] - ys[i - 1]) / seg};
         }

         acc += seg;
      }

      int n = xs.length;
      return new float[]{xs[n - 1], ys[n - 1], 1.0F, 0.0F};
   }
}
