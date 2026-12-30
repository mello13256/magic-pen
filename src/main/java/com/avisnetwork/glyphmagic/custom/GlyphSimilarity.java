package com.avisnetwork.glyphmagic.custom;

import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer.Point;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer.Result;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class GlyphSimilarity {
   public static final double TOO_CLOSE = 0.84;
   public static final double INCONSISTENT = 0.58;

   private GlyphSimilarity() {
   }

   public static GlyphSimilarity.Verdict check(List<double[][]> drawings, Map<String, List<double[][]>> existing) {
      String closest = null;
      double best = 0.0;
      if (!drawings.isEmpty() && !existing.isEmpty()) {
         PointCloudRecognizer old = new PointCloudRecognizer();

         for (Entry<String, List<double[][]>> e : existing.entrySet()) {
            for (double[][] v : (List)e.getValue()) {
               old.addTemplate((String)e.getKey(), v);
            }
         }

         for (double[][] d : drawings) {
            Result r = old.recognize(points(d));
            if (r.name() != null && r.score() > best) {
               best = r.score();
               closest = r.name();
            }
         }

         PointCloudRecognizer neu = new PointCloudRecognizer();

         for (double[][] d : drawings) {
            neu.addTemplate("new", d);
         }

         for (Entry<String, List<double[][]>> e : existing.entrySet()) {
            for (double[][] v : (List)e.getValue()) {
               double s = neu.recognize(points(v)).score();
               if (s > best) {
                  best = s;
                  closest = (String)e.getKey();
               }
            }
         }
      }

      return new GlyphSimilarity.Verdict(closest, best, consistency(drawings));
   }

   public static double consistency(List<double[][]> drawings) {
      if (drawings.size() < 2) {
         return 1.0;
      }

      double min = 1.0;

      for (int i = 0; i < drawings.size(); i++) {
         PointCloudRecognizer others = new PointCloudRecognizer();

         for (int j = 0; j < drawings.size(); j++) {
            if (j != i) {
               others.addTemplate("x", (double[][])drawings.get(j));
            }
         }

         min = Math.min(min, others.recognize(points((double[][])drawings.get(i))).score());
      }

      return min;
   }

   public static List<Point> points(double[][] strokes) {
      List<Point> pts = new ArrayList();

      for (int s = 0; s < strokes.length; s++) {
         double[] st = strokes[s];

         for (int i = 0; i + 1 < st.length; i += 2) {
            pts.add(new Point(st[i], st[i + 1], s));
         }
      }

      return pts;
   }

   public static final class Verdict {
      public final String closest;
      public final double score;
      public final double consistency;

      Verdict(String closest, double score, double consistency) {
         this.closest = closest;
         this.score = score;
         this.consistency = consistency;
      }

      public boolean tooClose() {
         return this.closest != null && this.score >= 0.84;
      }

      public boolean inconsistent() {
         return this.consistency < 0.58;
      }
   }
}
