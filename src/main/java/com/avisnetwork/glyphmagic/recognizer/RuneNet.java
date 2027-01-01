package com.avisnetwork.glyphmagic.recognizer;

import java.io.DataInputStream;
import java.io.BufferedInputStream;
import java.util.List;

/**
 * Le o desenho com uma rede pequena, treinada com gestos de gente de verdade e com milhares de desenhos tortos.
 * O treino esta em ferramentas/reconhecedor; aqui so se mede o risco e se faz a conta. As medidas tem de ser identicas as de la.
 */
public final class RuneNet {
   public static final String[] KEYS = {"F", "G", "R", "V", "T", "L", "S", "A", "M", "H", "^", "!laco", "!coroa", "?"};
   private static final int G = 6, N = 205, H = 72;
   private static final float[] MU = new float[N], SD = new float[N], B0 = new float[H], B1 = new float[H], B2 = new float[KEYS.length];
   private static final float[][] W0 = new float[N][H], W1 = new float[H][H], W2 = new float[H][KEYS.length];

   private RuneNet() {
   }

   static {
      try (DataInputStream in = new DataInputStream(new BufferedInputStream(RuneNet.class.getResourceAsStream("/glyphmagic/runas.bin")))) {
         read(in, MU);
         read(in, SD);
         read(in, W0);
         read(in, B0);
         read(in, W1);
         read(in, B1);
         read(in, W2);
         read(in, B2);
      } catch (Exception e) {
         throw new IllegalStateException("runas.bin", e);
      }
   }

   private static void read(DataInputStream in, float[]... rows) throws java.io.IOException {
      for (float[] r : rows) {
         for (int i = 0; i < r.length; i++) {
            r[i] = in.readFloat();
         }
      }
   }

   /** Chance de cada chave, na ordem de KEYS. */
   public static double[] read(List<double[]> pts) {
      double[] f = measure(pts);
      float[] x = new float[N];
      for (int i = 0; i < N; i++) {
         x[i] = (float)((f[i] - MU[i]) / SD[i]);
      }

      float[] z = layer(layer(layer(x, W0, B0, true), W1, B1, true), W2, B2, false);
      double top = Double.NEGATIVE_INFINITY, sum = 0;
      for (float v : z) {
         top = Math.max(top, v);
      }

      double[] p = new double[z.length];
      for (int i = 0; i < z.length; i++) {
         sum += p[i] = Math.exp(z[i] - top);
      }

      for (int i = 0; i < p.length; i++) {
         p[i] /= sum;
      }

      return p;
   }

   private static float[] layer(float[] x, float[][] w, float[] b, boolean bend) {
      float[] y = b.clone();
      for (int i = 0; i < x.length; i++) {
         if (x[i] != 0) {
            for (int j = 0; j < y.length; j++) {
               y[j] += x[i] * w[i][j];
            }
         }
      }

      for (int j = 0; bend && j < y.length; j++) {
         y[j] = Math.max(0, y[j]);
      }

      return y;
   }

   private static double[][] even(double[][] p, int n) {
      double[] s = new double[p.length];
      for (int i = 1; i < p.length; i++) {
         s[i] = s[i - 1] + Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
      }

      double len = s[p.length - 1];
      double[][] q = new double[n][2];
      int k = 0;
      for (int i = 0; i < n; i++) {
         double t = len * i / (n - 1);
         while (k < p.length - 2 && s[k + 1] < t) {
            k++;
         }

         double d = s[k + 1] - s[k], u = d < 1.0E-12 ? 0 : Math.max(0, Math.min(1, (t - s[k]) / d));
         q[i][0] = p[k][0] + (p[k + 1][0] - p[k][0]) * u;
         q[i][1] = p[k][1] + (p[k + 1][1] - p[k][1]) * u;
      }

      return q;
   }

   private static double wrap(double a) {
      double m = (a + Math.PI) % (2 * Math.PI);
      return (m < 0 ? m + 2 * Math.PI : m) - Math.PI;
   }

   private static double[] turns(double[][] q, int k) {
      int n = q.length - k;
      double[] b = new double[n], r = new double[n - k];
      for (int i = 0; i < n; i++) {
         b[i] = Math.atan2(q[i + k][1] - q[i][1], q[i + k][0] - q[i][0]);
      }

      for (int i = 0; i < n - k; i++) {
         r[i] = wrap(b[i + k] - b[i]);
      }

      return r;
   }

   private static void drop(double[] f, int at, double x, double y, double w) {
      x = Math.max(0, Math.min(G - 1 - 1.0E-6, x * (G - 1)));
      y = Math.max(0, Math.min(G - 1 - 1.0E-6, y * (G - 1)));
      int i = (int)x, j = (int)y;
      double u = x - i, v = y - j;
      f[at + j * G + i] += w * (1 - u) * (1 - v);
      f[at + j * G + i + 1] += w * u * (1 - v);
      f[at + (j + 1) * G + i] += w * (1 - u) * v;
      f[at + (j + 1) * G + i + 1] += w * u * v;
   }

   static double[] measure(List<double[]> pts) {
      double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
      for (double[] p : pts) {
         x0 = Math.min(x0, p[0]);
         x1 = Math.max(x1, p[0]);
         y0 = Math.min(y0, p[1]);
         y1 = Math.max(y1, p[1]);
      }

      double s = Math.max(1.0E-6, Math.max(x1 - x0, y1 - y0));
      double[][] p = new double[pts.size()][];
      for (int i = 0; i < p.length; i++) {
         p[i] = new double[]{(pts.get(i)[0] - (x0 + x1) / 2) / s + 0.5, (pts.get(i)[1] - (y0 + y1) / 2) / s + 0.5};
      }

      double len = 0;
      for (int i = 1; i < p.length; i++) {
         len += Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]);
      }

      double[][] q = even(p, 65);
      double[] f = new double[N];
      for (int i = 0; i < 64; i++) {
         double dx = q[i + 1][0] - q[i][0], dy = q[i + 1][1] - q[i][1], a = Math.atan2(dy, dx) % Math.PI;
         double o = (a < 0 ? a + Math.PI : a) / (Math.PI / 4);
         int b = (int)Math.floor(o);
         drop(f, b % 4 * G * G, (q[i][0] + q[i + 1][0]) / 2, (q[i][1] + q[i + 1][1]) / 2, 1 - (o - b));
         drop(f, (b + 1) % 4 * G * G, (q[i][0] + q[i + 1][0]) / 2, (q[i][1] + q[i + 1][1]) / 2, o - b);
      }

      int n = 4 * G * G;
      for (int i = 0; i < n; i++) {
         f[i] = Math.sqrt(f[i] / 64 * G);
      }

      drop(f, n, q[0][0], q[0][1], 1);
      drop(f, n, q[64][0], q[64][1], 1);
      n += G * G;
      double[] fine = turns(q, 1), wide = turns(q, 4);
      double abs = 0, net = 0, cx = 0, cy = 0;
      for (double v : fine) {
         abs += Math.abs(v);
         net += v;
      }

      for (double[] v : q) {
         cx += v[0] / 65;
         cy += v[1] / 65;
      }

      double near = 1e9, far = 0, mean = 0, sq = 0, around = 0, area = 0;
      for (int i = 0; i < 65; i++) {
         double r = Math.hypot(q[i][0] - cx, q[i][1] - cy);
         near = Math.min(near, r);
         far = Math.max(far, r);
         mean += r / 65;
         sq += r * r / 65;
         double[] e = q[(i + 1) % 65];
         area += q[i][0] * e[1] - e[0] * q[i][1];
         if (i > 0) {
            around += wrap(Math.atan2(q[i][1] - cy, q[i][0] - cx) - Math.atan2(q[i - 1][1] - cy, q[i - 1][0] - cx));
         }
      }

      double gap = Math.hypot(q[0][0] - q[64][0], q[0][1] - q[64][1]);
      area = Math.abs(area) / 2;
      double[] g = {Math.min(x1 - x0, y1 - y0) / s, gap, Math.min(len, 12) / 6, abs / (2 * Math.PI) / 3, Math.abs(net) / (2 * Math.PI), Math.abs(around) / (2 * Math.PI) / 2, near / Math.max(far, 1.0E-6),
         Math.sqrt(Math.max(0, sq - mean * mean)) * 3, area, 4 * Math.PI * area / Math.max((len + gap) * (len + gap), 1.0E-6)};
      for (double v : g) {
         f[n++] = v;
      }

      double[] z = new double[wide.length];
      for (int i = 0; i < z.length; i++) {
         z[i] = Math.abs(wide[i]);
         f[n + 7 + Math.min(7, (int)(z[i] / Math.PI / 1.0001 * 8))] += 1.0 / z.length;
      }

      for (int k = 0; k < 7; k++) {
         int best = 0;
         for (int i = 1; i < z.length; i++) {
            best = z[i] > z[best] ? i : best;
         }

         f[n++] = z[best] / Math.PI;
         for (int i = Math.max(0, best - 5); i < Math.min(z.length, best + 6); i++) {
            z[i] = 0;
         }
      }

      return f;
   }
}
