package com.avisnetwork.glyphmagic.custom;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CustomSpell {
   public static final int MAX_SPELLS = 32;
   public static final int MAX_NAME = 24;
   public static final int DRAWINGS = 3;
   public static final int MAX_PARTS = 5;
   public static final int POWER_MIN = 1;
   public static final int POWER_MAX = 10;
   public static final int POWER_DEFAULT = 5;
   public static final int RADIUS_MIN = 1;
   public static final int RADIUS_MAX = 16;
   public static final int RADIUS_DEFAULT = 4;
   public static final int DURATION_MIN = 1;
   public static final int DURATION_MAX = 60;
   public static final int DURATION_DEFAULT = 10;
   public static final int RANGE_MIN = 4;
   public static final int RANGE_MAX = 64;
   public static final int RANGE_DEFAULT = 24;
   public static final int SPEED_MIN = 1;
   public static final int SPEED_MAX = 10;
   public static final int SPEED_DEFAULT = 5;
   public static final int MULTISHOT_MIN = 1;
   public static final int MULTISHOT_MAX = 10;
   public static final int MULTISHOT_DEFAULT = 1;
   public static final int SPREAD_MIN = 0;
   public static final int SPREAD_MAX = 45;
   public static final int SPREAD_DEFAULT = 10;
   public static final int REPEAT_MIN = 0;
   public static final int REPEAT_MAX = 5;
   public static final int REPEAT_DEFAULT = 0;
   public static final int DELAY_MIN = 0;
   public static final int DELAY_MAX = 5;
   public static final int DELAY_DEFAULT = 0;
   public static final int MAX_STROKES = 8;
   public static final int MAX_POINTS_PER_STROKE = 64;
   public static final int MAX_POINTS = 128;
   public String id = UUID.randomUUID().toString();
   public String name = "";
   public String author = "";
   public CustomDelivery delivery = CustomDelivery.PROJECTILE;
   public List<SpellPart> parts = new ArrayList();
   public int power = 5;
   public int radius = 4;
   public int duration = 10;
   public int range = 24;
   public int speed = 5;
   public int multishot = 1;
   public int spread = 10;
   public int repeat = 0;
   public int delay = 0;
   public int color = 12739839;
   public String particle = "";
   public String castSound = "";
   public String impactSound = "";
   public List<double[][]> drawings = new ArrayList();
   public static final String GLYPH_PREFIX = "custom:";

   public CustomSpell copy() {
      CustomSpell c = this.copyWithoutDrawings();

      for (double[][] d : this.drawings) {
         double[][] dd = new double[d.length][];

         for (int i = 0; i < d.length; i++) {
            dd[i] = (double[])d[i].clone();
         }

         c.drawings.add(dd);
      }

      return c;
   }

   public CustomSpell copyWithoutDrawings() {
      CustomSpell c = new CustomSpell();
      c.id = this.id;
      c.name = this.name;
      c.author = this.author;
      c.delivery = this.delivery;
      c.parts = new ArrayList();

      for (SpellPart p : this.parts) {
         c.parts.add(p.copy());
      }

      c.power = this.power;
      c.radius = this.radius;
      c.duration = this.duration;
      c.range = this.range;
      c.speed = this.speed;
      c.multishot = this.multishot;
      c.spread = this.spread;
      c.repeat = this.repeat;
      c.delay = this.delay;
      c.color = this.color;
      c.particle = this.particle;
      c.castSound = this.castSound;
      c.impactSound = this.impactSound;
      return c;
   }

   public SpellPart shootPart() {
      for (SpellPart p : this.parts) {
         if (p.type == PartType.SHOOT && !p.id.isEmpty()) {
            return p;
         }
      }

      return null;
   }

   public boolean has(PartType type) {
      for (SpellPart p : this.parts) {
         if (p.type == type) {
            return true;
         }
      }

      return false;
   }

   public String glyphKey() {
      return "custom:" + this.id;
   }

   public static boolean isCustomGlyph(String glyph) {
      return glyph != null && glyph.startsWith("custom:");
   }

   public void sanitize() {
      if (this.id == null || this.id.isEmpty() || this.id.length() > 64) {
         this.id = UUID.randomUUID().toString();
      }

      this.name = cleanName(this.name);
      if (this.name.isEmpty()) {
         this.name = "Unnamed Spell";
      }

      this.author = this.author == null ? "" : cleanName(this.author);
      if (this.delivery == null) {
         this.delivery = CustomDelivery.PROJECTILE;
      }

      List<SpellPart> okParts = new ArrayList();
      if (this.parts != null) {
         for (SpellPart p : this.parts) {
            if (p != null && okParts.size() < 5) {
               p.sanitize();
               okParts.add(p);
            }
         }
      }

      this.parts = okParts;
      this.power = clamp(this.power, 1, 10);
      this.radius = clamp(this.radius, 1, 16);
      this.duration = clamp(this.duration, 1, 60);
      this.range = clamp(this.range, 4, 64);
      this.speed = clamp(this.speed, 1, 10);
      this.multishot = clamp(this.multishot, 1, 10);
      this.spread = clamp(this.spread, 0, 45);
      this.repeat = clamp(this.repeat, 0, 5);
      this.delay = clamp(this.delay, 0, 5);
      this.color &= 16777215;
      this.particle = this.particle == null ? "" : SpellPart.cleanId(this.particle);
      this.castSound = this.castSound == null ? "" : SpellPart.cleanId(this.castSound);
      this.impactSound = this.impactSound == null ? "" : SpellPart.cleanId(this.impactSound);
      List<double[][]> ok = new ArrayList();
      if (this.drawings != null) {
         for (double[][] d : this.drawings) {
            double[][] c = cleanDrawing(d);
            if (c != null && ok.size() < 3) {
               ok.add(c);
            }
         }
      }

      this.drawings = ok;
   }

   public static String cleanName(String s) {
      if (s == null) {
         return "";
      }

      StringBuilder b = new StringBuilder();

      for (int i = 0; i < s.length() && b.length() < 24; i++) {
         char c = s.charAt(i);
         if (c == 167) {
            i++;
         } else if (c >= ' ' && c != 127) {
            b.append(c);
         }
      }

      return b.toString().trim();
   }

   private static double[][] cleanDrawing(double[][] d) {
      if (d == null) {
         return null;
      }

      List<double[]> strokes = new ArrayList();
      int total = 0;

      for (double[] s : d) {
         if (s != null && s.length >= 4 && strokes.size() < 8) {
            int n = Math.min(s.length / 2, Math.min(64, 128 - total));
            if (n >= 2) {
               double[] c = new double[n * 2];

               for (int i = 0; i < n * 2; i++) {
                  double v = s[i];
                  if (!(v >= -0.01) || !(v <= 1.01)) {
                     return null;
                  }

                  c[i] = Math.max(0.0, Math.min(1.0, v));
               }

               strokes.add(c);
               total += n;
            }
         }
      }

      return strokes.isEmpty() ? null : (double[][])strokes.toArray(new double[0][]);
   }

   public static int clamp(int v, int min, int max) {
      return Math.max(min, Math.min(max, v));
   }

   public static double[][] normalizeDrawing(List<List<double[]>> raw) {
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;
      double totalLen = 0.0;

      for (List<double[]> s : raw) {
         for (int i = 0; i < s.size(); i++) {
            double[] p = (double[])s.get(i);
            minX = Math.min(minX, p[0]);
            maxX = Math.max(maxX, p[0]);
            minY = Math.min(minY, p[1]);
            maxY = Math.max(maxY, p[1]);
            if (i > 0) {
               totalLen += Math.hypot(p[0] - ((double[])s.get(i - 1))[0], p[1] - ((double[])s.get(i - 1))[1]);
            }
         }
      }

      double span = Math.max(maxX - minX, maxY - minY);
      if (span > 1.0E-9 && !(totalLen <= 0.0)) {
         double offX = (span - (maxX - minX)) / 2.0;
         double offY = (span - (maxY - minY)) / 2.0;
         List<double[]> out = new ArrayList();
         int budget = 128;

         for (List<double[]> s : raw) {
            if (s.size() >= 2 && out.size() < 8) {
               double len = 0.0;

               for (int i = 1; i < s.size(); i++) {
                  len += Math.hypot(((double[])s.get(i))[0] - ((double[])s.get(i - 1))[0], ((double[])s.get(i))[1] - ((double[])s.get(i - 1))[1]);
               }

               if (!(len <= span * 0.01)) {
                  int n = (int)Math.round(Math.max(2.0, Math.min(64.0, len / totalLen * 128.0)));
                  n = Math.min(n, budget);
                  if (n < 2) {
                     break;
                  }

                  budget -= n;
                  List<double[]> rs = resample(s, n);
                  double[] flat = new double[rs.size() * 2];

                  for (int i = 0; i < rs.size(); i++) {
                     flat[i * 2] = round3((((double[])rs.get(i))[0] - minX + offX) / span);
                     flat[i * 2 + 1] = round3((((double[])rs.get(i))[1] - minY + offY) / span);
                  }

                  out.add(flat);
               }
            }
         }

         return out.isEmpty() ? null : (double[][])out.toArray(new double[0][]);
      } else {
         return null;
      }
   }

   private static double round3(double v) {
      return Math.max(0.0, Math.min(1.0, Math.round(v * 1000.0) / 1000.0));
   }

   private static List<double[]> resample(List<double[]> pts, int n) {
      double len = 0.0;

      for (int i = 1; i < pts.size(); i++) {
         len += Math.hypot(((double[])pts.get(i))[0] - ((double[])pts.get(i - 1))[0], ((double[])pts.get(i))[1] - ((double[])pts.get(i - 1))[1]);
      }

      double step = len / (n - 1);
      List<double[]> out = new ArrayList();
      out.add((double[])pts.get(0));
      double acc = 0.0;
      double[] prev = (double[])pts.get(0);
      int i = 1;

      while (i < pts.size() && out.size() < n - 1) {
         double[] cur = (double[])pts.get(i);
         double d = Math.hypot(cur[0] - prev[0], cur[1] - prev[1]);
         if (d > 0.0 && acc + d >= step) {
            double t = (step - acc) / d;
            double[] q = new double[]{prev[0] + t * (cur[0] - prev[0]), prev[1] + t * (cur[1] - prev[1])};
            out.add(q);
            prev = q;
            acc = 0.0;
         } else {
            acc += d;
            prev = cur;
            i++;
         }
      }

      out.add((double[])pts.get(pts.size() - 1));
      return out;
   }
}
