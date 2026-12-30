package com.avisnetwork.glyphmagic.recognizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class PointCloudRecognizer {
   public static final int N = 32;
   private static final double SCORE_SPAN = 0.44;
   private static final double HIST_WEIGHT = 0.15;
   private static final double WEIGHT_SUM = 16.5;
   private static final double HIST_DEADZONE = 0.4;
   private static final int HIST_BINS = 12;
   private static final int HIST_SAMPLES = 64;
   private final List<PointCloudRecognizer.Template> templates = new ArrayList();
   private static final int HIST_SHIFT = 1;

   public void addTemplate(String name, double[]... strokes) {
      List<PointCloudRecognizer.Point> raw = new ArrayList();

      for (int s = 0; s < strokes.length; s++) {
         double[] st = strokes[s];

         for (int i = 0; i + 1 < st.length; i += 2) {
            raw.add(new PointCloudRecognizer.Point(st[i], st[i + 1], s));
         }
      }

      this.templates.add(new PointCloudRecognizer.Template(name, normalize(raw), directionHistogram(raw)));
   }

   public List<PointCloudRecognizer.Template> templates() {
      return this.templates;
   }

   public PointCloudRecognizer.Result recognize(List<PointCloudRecognizer.Point> drawing) {
      if (drawing.size() >= 2 && !(pathLength(drawing) <= 1.0E-6)) {
         PointCloudRecognizer.Point[] candidate = normalize(drawing);
         double[] hist = directionHistogram(drawing);
         Map<String, Double> perName = new HashMap();

         for (PointCloudRecognizer.Template t : this.templates) {
            double cloud = cloudDistance(candidate, t.points(), Double.MAX_VALUE) / 16.5;
            double d = cloud + 0.15 * Math.max(0.0, histDistance(hist, t.hist()) - 0.4);
            perName.merge(t.name(), d, Math::min);
         }

         String best = null;
         String second = null;
         double bestD = Double.MAX_VALUE;
         double secondD = Double.MAX_VALUE;

         for (Entry<String, Double> e : perName.entrySet()) {
            double d = (Double)e.getValue();
            if (d < bestD) {
               second = best;
               secondD = bestD;
               best = (String)e.getKey();
               bestD = d;
            } else if (d < secondD) {
               second = (String)e.getKey();
               secondD = d;
            }
         }

         return new PointCloudRecognizer.Result(best, toScore(bestD), second, second == null ? 0.0 : toScore(secondD));
      } else {
         return new PointCloudRecognizer.Result(null, 0.0, null, 0.0);
      }
   }

   private static double toScore(double distance) {
      return Math.max(0.0, Math.min(1.0, 1.0 - distance / 0.44));
   }

   static double[] directionHistogram(List<PointCloudRecognizer.Point> raw) {
      PointCloudRecognizer.Point[] pts = resample(raw, 64);
      double[] h = new double[12];

      for (int i = 1; i < pts.length; i++) {
         if (pts[i].stroke() == pts[i - 1].stroke()) {
            double dx = pts[i].x() - pts[i - 1].x();
            double dy = pts[i].y() - pts[i - 1].y();
            double len = Math.hypot(dx, dy);
            if (!(len < 1.0E-12)) {
               double ang = Math.atan2(dy, dx);
               if (ang < 0.0) {
                  ang += Math.PI;
               }

               double f = ang / Math.PI * 12.0;
               int b0 = (int)Math.floor(f - 0.5);
               double w1 = f - 0.5 - b0;
               h[Math.floorMod(b0, 12)] += len * (1.0 - w1);
               h[Math.floorMod(b0 + 1, 12)] += len * w1;
            }
         }
      }

      double[] sm = new double[12];
      double sum = 0.0;

      for (int i = 0; i < 12; i++) {
         sm[i] = 0.25 * h[Math.floorMod(i - 1, 12)] + 0.5 * h[i] + 0.25 * h[(i + 1) % 12];
         sum += sm[i];
      }

      if (sum > 0.0) {
         for (int i = 0; i < 12; i++) {
            sm[i] /= sum;
         }
      }

      return sm;
   }

   private static double histDistance(double[] a, double[] b) {
      double best = Double.MAX_VALUE;
      int n = a.length;

      for (int shift = -1; shift <= 1; shift++) {
         double d = 0.0;

         for (int i = 0; i < n; i++) {
            d += Math.abs(a[Math.floorMod(i + shift, n)] - b[i]);
         }

         best = Math.min(best, d);
      }

      return best;
   }

   public static PointCloudRecognizer.Point[] normalize(List<PointCloudRecognizer.Point> raw) {
      PointCloudRecognizer.Point[] pts = resample(raw, 32);
      pts = scale(pts);
      return translateToOrigin(pts);
   }

   private static double cloudDistance(PointCloudRecognizer.Point[] a, PointCloudRecognizer.Point[] b, double minSoFar) {
      int n = a.length;
      int step = (int)Math.floor(Math.pow(n, 0.5));
      double min = minSoFar;

      for (int i = 0; i < n; i += step) {
         double d1 = greedyMatch(a, b, i, min);
         if (d1 < min) {
            min = d1;
         }

         double d2 = greedyMatch(b, a, i, min);
         if (d2 < min) {
            min = d2;
         }
      }

      return min;
   }

   private static double greedyMatch(PointCloudRecognizer.Point[] pts, PointCloudRecognizer.Point[] tmpl, int start, double minSoFar) {
      int n = pts.length;
      boolean[] matched = new boolean[n];
      double sum = 0.0;
      int i = start;

      do {
         int index = -1;
         double min = Double.MAX_VALUE;

         for (int j = 0; j < n; j++) {
            if (!matched[j]) {
               double d = distance(pts[i], tmpl[j]);
               if (d < min) {
                  min = d;
                  index = j;
               }
            }
         }

         matched[index] = true;
         double weight = 1.0 - (double)((i - start + n) % n) / n;
         sum += weight * min;
         if (sum >= minSoFar) {
            return sum;
         }

         i = (i + 1) % n;
      } while (i != start);

      return sum;
   }

   private static PointCloudRecognizer.Point[] resample(List<PointCloudRecognizer.Point> raw, int n) {
      double interval = pathLength(raw) / (n - 1);
      List<PointCloudRecognizer.Point> src = new ArrayList(raw);
      List<PointCloudRecognizer.Point> out = new ArrayList(n);
      out.add((PointCloudRecognizer.Point)src.get(0));
      double acc = 0.0;

      for (int i = 1; i < src.size(); i++) {
         PointCloudRecognizer.Point prev = (PointCloudRecognizer.Point)src.get(i - 1);
         PointCloudRecognizer.Point cur = (PointCloudRecognizer.Point)src.get(i);
         if (cur.stroke() == prev.stroke()) {
            double d = distance(prev, cur);
            if (acc + d >= interval && d > 0.0) {
               double t = (interval - acc) / d;
               PointCloudRecognizer.Point q = new PointCloudRecognizer.Point(
                  prev.x() + t * (cur.x() - prev.x()), prev.y() + t * (cur.y() - prev.y()), cur.stroke()
               );
               out.add(q);
               src.add(i, q);
               acc = 0.0;
            } else {
               acc += d;
            }
         }
      }

      while (out.size() < n) {
         out.add((PointCloudRecognizer.Point)src.get(src.size() - 1));
      }

      while (out.size() > n) {
         out.remove(out.size() - 1);
      }

      return (PointCloudRecognizer.Point[])out.toArray(new PointCloudRecognizer.Point[0]);
   }

   private static PointCloudRecognizer.Point[] scale(PointCloudRecognizer.Point[] pts) {
      double minX = Double.MAX_VALUE;
      double minY = Double.MAX_VALUE;
      double maxX = -Double.MAX_VALUE;
      double maxY = -Double.MAX_VALUE;

      for (PointCloudRecognizer.Point p : pts) {
         minX = Math.min(minX, p.x());
         minY = Math.min(minY, p.y());
         maxX = Math.max(maxX, p.x());
         maxY = Math.max(maxY, p.y());
      }

      double size = Math.max(maxX - minX, maxY - minY);
      if (size < 1.0E-9) {
         size = 1.0E-9;
      }

      PointCloudRecognizer.Point[] out = new PointCloudRecognizer.Point[pts.length];

      for (int i = 0; i < pts.length; i++) {
         out[i] = new PointCloudRecognizer.Point((pts[i].x() - minX) / size, (pts[i].y() - minY) / size, pts[i].stroke());
      }

      return out;
   }

   private static PointCloudRecognizer.Point[] translateToOrigin(PointCloudRecognizer.Point[] pts) {
      double cx = 0.0;
      double cy = 0.0;

      for (PointCloudRecognizer.Point p : pts) {
         cx += p.x();
         cy += p.y();
      }

      cx /= pts.length;
      cy /= pts.length;
      PointCloudRecognizer.Point[] out = new PointCloudRecognizer.Point[pts.length];

      for (int i = 0; i < pts.length; i++) {
         out[i] = new PointCloudRecognizer.Point(pts[i].x() - cx, pts[i].y() - cy, pts[i].stroke());
      }

      return out;
   }

   private static double pathLength(List<PointCloudRecognizer.Point> pts) {
      double d = 0.0;

      for (int i = 1; i < pts.size(); i++) {
         if (((PointCloudRecognizer.Point)pts.get(i)).stroke() == ((PointCloudRecognizer.Point)pts.get(i - 1)).stroke()) {
            d += distance((PointCloudRecognizer.Point)pts.get(i - 1), (PointCloudRecognizer.Point)pts.get(i));
         }
      }

      return d;
   }

   private static double distance(PointCloudRecognizer.Point a, PointCloudRecognizer.Point b) {
      double dx = a.x() - b.x();
      double dy = a.y() - b.y();
      return Math.sqrt(dx * dx + dy * dy);
   }

   public static final class Point {
      private final double x;
      private final double y;
      private final int stroke;

      public Point(double x, double y, int stroke) {
         this.x = x;
         this.y = y;
         this.stroke = stroke;
      }

      public double x() {
         return this.x;
      }

      public double y() {
         return this.y;
      }

      public int stroke() {
         return this.stroke;
      }
   }

   public static final class Result {
      private final String name;
      private final double score;
      private final String secondName;
      private final double secondScore;

      public Result(String name, double score, String secondName, double secondScore) {
         this.name = name;
         this.score = score;
         this.secondName = secondName;
         this.secondScore = secondScore;
      }

      public String name() {
         return this.name;
      }

      public double score() {
         return this.score;
      }

      public String secondName() {
         return this.secondName;
      }

      public double secondScore() {
         return this.secondScore;
      }
   }

   public static final class Template {
      private final String name;
      private final PointCloudRecognizer.Point[] points;
      private final double[] hist;

      public Template(String name, PointCloudRecognizer.Point[] points, double[] hist) {
         this.name = name;
         this.points = points;
         this.hist = hist;
      }

      public String name() {
         return this.name;
      }

      public PointCloudRecognizer.Point[] points() {
         return this.points;
      }

      public double[] hist() {
         return this.hist;
      }
   }
}
