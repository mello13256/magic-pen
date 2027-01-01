package com.avisnetwork.glyphmagic.recognizer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Diz qual runa foi riscada. As de fabrica sao lidas pela rede (RuneNet); os desenhos do proprio jogador, por comparacao. */
public final class RuneShapes {
   private RuneShapes() {
   }

   private static double[] flat(List<double[]> l) {
      double[] f = new double[l.size() * 2];
      for (int i = 0; i < l.size(); i++) {
         f[i * 2] = l.get(i)[0];
         f[i * 2 + 1] = l.get(i)[1];
      }

      return f;
   }

   private static double[] turn(double[] p, double deg, double sx, double sy) {
      double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
      double[] r = new double[p.length];
      for (int i = 0; i < p.length; i += 2) {
         double x = (p[i] - 0.5) * sx, y = (p[i + 1] - 0.5) * sy;
         r[i] = x * c - y * s;
         r[i + 1] = x * s + y * c;
      }

      return r;
   }

   /** As duas runas do Selo: so existem para quem esta vestindo. O laco desata tudo; a coroa mexe no elmo. */
   public static final double[] LACO = {0, 1, 0.2, 0.75, 0.5, 0.45, 0.68, 0.2, 0.62, 0.03, 0.5, 0, 0.38, 0.03, 0.32, 0.2, 0.5, 0.45, 0.8, 0.75, 1, 1},
      COROA = {0, 1, 0, 0, 0.27, 0.55, 0.5, 0, 0.73, 0.55, 1, 0, 1, 1, 0, 1};

   public static List<double[]> points(double[] p) {
      List<double[]> l = new ArrayList<>();
      for (int i = 0; i + 1 < p.length; i += 2) {
         l.add(new double[]{p[i], p[i + 1]});
      }

      return l;
   }

   /** A seta: a unica runa que nao e elemento. Diz "deixa aqui" e transforma o resto em armadilha. */
   public static final double[] SETA = {0.5, 0, 0.5, 1, 0.14, 0.62, 0.5, 1, 0.86, 0.62};

   /** So os desenhos proprios do jogador viram modelo. */
   public static PointCloudRecognizer build(Map<String, List<double[]>> custom) {
      PointCloudRecognizer r = new PointCloudRecognizer();
      custom.forEach((k, v) -> {
         double[] p = flat(v);
         for (double t : new double[]{-14, -7, 0, 7, 14}) {
            for (double[] q : new double[][]{{1, 1}, {1, 0.8}, {0.8, 1}}) {
               r.addTemplate(k, turn(p, t, q[0], q[1]));
            }
         }
      });
      return r;
   }

   /** Chave do desenho mais parecido, ou null. mine: chaves que o jogador trocou por um desenho dele; sealed: as runas do Selo valem. */
   public static String recognize(PointCloudRecognizer r, List<double[]> pts, java.util.Set<String> mine, boolean sealed) {
      if (pts.size() < 2) {
         return null;
      }

      double[] p = RuneNet.read(pts);
      int best = -1;
      double sum = 0;
      for (int i = 0; i < p.length - 1; i++) {
         String k = RuneNet.KEYS[i];
         if (!mine.contains(k) && (sealed || !k.startsWith("!"))) {
            sum += p[i];
            best = best < 0 || p[i] > p[best] ? i : best;
         }
      }

      double sure = best < 0 ? 0 : p[best] / Math.max(1.0E-9, sum + p[p.length - 1]);
      if (!mine.isEmpty()) {
         List<PointCloudRecognizer.Point> l = new ArrayList<>();
         pts.forEach(q -> l.add(new PointCloudRecognizer.Point(q[0], q[1], 0)));
         PointCloudRecognizer.Result q = r.recognize(l);
         if (q.name() != null && q.score() > (sure > 0.85 ? 0.86 : 0.74)) {
            return q.name();
         }
      }

      return best < 0 || p[best] < 0.30 ? null : RuneNet.KEYS[best];
   }
}
