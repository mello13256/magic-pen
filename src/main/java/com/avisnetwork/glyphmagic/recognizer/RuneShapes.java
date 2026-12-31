package com.avisnetwork.glyphmagic.recognizer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Modelos generosos das dez runas: varias formas, inclinacoes e proporcoes do mesmo desenho. */
public final class RuneShapes {
   private static final String KEYS = "FGRVTLSAMH";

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

   private static void add(PointCloudRecognizer r, String k, double[] p, double... turns) {
      for (double t : turns) {
         for (double[] s : new double[][]{{1, 1}, {1, 0.62}, {0.62, 1}}) {
            r.addTemplate(k, turn(p, t, s[0], s[1]));
         }
      }
   }

   private static void known(PointCloudRecognizer r, String k, String glyph) {
      for (double[][] v : GlyphTemplates.GLYPHS.get(glyph)) {
         if (v.length == 1) {
            r.addTemplate(k, v[0]);
         }
      }
   }

   /** As duas runas do Selo: so existem para quem esta vestindo. O laco desata tudo; a coroa mexe no elmo. */
   public static final double[] LACO = {0, 1, 0.2, 0.75, 0.5, 0.45, 0.68, 0.2, 0.62, 0.03, 0.5, 0, 0.38, 0.03, 0.32, 0.2, 0.5, 0.45, 0.8, 0.75, 1, 1},
      COROA = {0, 1, 0, 0, 0.27, 0.55, 0.5, 0, 0.73, 0.55, 1, 0, 1, 1, 0, 1};

   public static PointCloudRecognizer sealed(Map<String, List<double[]>> custom) {
      PointCloudRecognizer r = build(custom);
      for (int k = 0; k < 2; k++) {
         for (double t : new double[]{-16, -8, 0, 8, 16}) {
            for (double[] s : new double[][]{{1, 1}, {1, 0.65}, {0.65, 1}}) {
               r.addTemplate(k == 0 ? "!laco" : "!coroa", turn(k == 0 ? LACO : COROA, t, s[0], s[1]));
            }
         }
      }

      return r;
   }

   public static List<double[]> points(double[] p) {
      List<double[]> l = new ArrayList<>();
      for (int i = 0; i + 1 < p.length; i += 2) {
         l.add(new double[]{p[i], p[i + 1]});
      }

      return l;
   }

   /** custom: desenhos do jogador; uma runa com desenho proprio perde os modelos de fabrica. */
   public static PointCloudRecognizer build(Map<String, List<double[]>> custom) {
      PointCloudRecognizer r = new PointCloudRecognizer();
      for (char c : KEYS.toCharArray()) {
         String k = String.valueOf(c);
         if (custom.containsKey(k)) {
            continue;
         }

         switch (c) {
            case 'F' -> {
               known(r, k, "triangle");
               add(r, k, new double[]{0.5, 0, 1, 1, 0, 1, 0.5, 0}, -20, 0, 20, 180);
            }
            case 'G' -> add(r, k, new double[]{0, 1, 0.5, 0, 1, 1}, -28, -14, 0, 14, 28, 180, 166, 194);
            case 'R' -> {
               double[] z = {0.65, 0, 0.2, 0.55, 0.8, 0.45, 0.35, 1}, m = {0.35, 0, 0.8, 0.55, 0.2, 0.45, 0.65, 1};
               add(r, k, z, -24, -12, 0, 12, 24, 90);
               add(r, k, m, -24, -12, 0, 12, 24, 90);
               add(r, k, new double[]{0, 0, 1, 0, 0, 1, 1, 1}, -15, 0, 15);
               add(r, k, new double[]{1, 0, 0, 0, 1, 1, 0, 1}, -15, 0, 15);
               add(r, k, new double[]{0, 0, 0.33, 1, 0.66, 0, 1, 1}, -12, 0, 12);
               add(r, k, new double[]{0, 0, 0.25, 1, 0.5, 0, 0.75, 1, 1, 0}, 0, 180);
            }
            case 'V' -> {
               for (int i = 0; i < 12; i++) {
                  double a = Math.PI * i / 12;
                  r.addTemplate(k, new double[]{-Math.cos(a), -Math.sin(a), Math.cos(a), Math.sin(a)});
               }
            }
            case 'T' -> {
               known(r, k, "square");
               add(r, k, new double[]{0, 0, 1, 0, 1, 1, 0, 1, 0, 0}, -14, 0, 14, 45);
            }
            case 'L' -> known(r, k, "circle");
            case 'S' -> {
               for (int s = -1; s <= 1; s += 2) {
                  for (double turns = 1.4; turns < 3.4; turns += 0.4) {
                     for (int start = 0; start < 6; start++) {
                        List<double[]> l = new ArrayList<>();
                        for (int i = 0; i < 48; i++) {
                           double q = i / 47.0, a = start * Math.PI / 3 + s * q * turns * Math.PI * 2, d = 0.04 + 0.46 * q;
                           l.add(new double[]{Math.cos(a) * d, Math.sin(a) * d});
                        }

                        r.addTemplate(k, flat(l));
                     }
                  }
               }
            }
            case 'M' -> { // ima: U redondo, U quadrado, de pe ou de cabeca para baixo
               List<double[]> l = new ArrayList<>(List.of(new double[]{0, 0}));
               for (int i = 0; i <= 16; i++) {
                  double a = Math.PI - i / 16.0 * Math.PI;
                  l.add(new double[]{0.5 + 0.5 * Math.cos(a), 0.55 + 0.45 * Math.sin(a)});
               }

               l.add(new double[]{1, 0});
               add(r, k, flat(l), -20, 0, 20, 180, 160, 200, 90, -90);
               add(r, k, new double[]{0, 0, 0, 1, 1, 1, 1, 0}, -15, 0, 15, 180, 165, 195, 90, -90);
            }
            case 'H' -> { // estrela de cinco pontas num traco so
               double[] p = new double[12];
               for (int i = 0; i <= 5; i++) {
                  double a = -Math.PI / 2 + i * Math.PI * 4 / 5;
                  p[i * 2] = 0.5 + 0.5 * Math.cos(a);
                  p[i * 2 + 1] = 0.5 + 0.5 * Math.sin(a);
               }

               add(r, k, p, -24, -12, 0, 12, 24, 36);
            }
            default -> {
               List<double[]> l = new ArrayList<>();
               for (int i = 0; i <= 32; i++) {
                  double a = i / 32.0 * Math.PI * 2;
                  l.add(new double[]{0.5 + 0.5 * Math.sin(a), 0.5 + 0.5 * Math.sin(2 * a)});
               }

               add(r, k, flat(l), -20, 0, 20, 90);
               known(r, k, "infinity");
            }
         }
      }

      custom.forEach((k, v) -> {
         double[] p = flat(v);
         for (double t : new double[]{-12, 0, 12}) {
            r.addTemplate(k, turn(p, t, 1, 1));
         }
      });
      return r;
   }

   /** Chave do desenho mais parecido, ou null. */
   public static String recognize(PointCloudRecognizer r, List<double[]> pts, boolean lines) {
      if (pts.size() < 2) {
         return null;
      }

      double len = 0;
      for (int i = 1; i < pts.size(); i++) {
         len += Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[1] - pts.get(i - 1)[1]);
      }

      double[] a = pts.get(0), b = pts.get(pts.size() - 1);
      if (lines && Math.hypot(a[0] - b[0], a[1] - b[1]) > len * 0.92) {
         return "V";
      }

      List<PointCloudRecognizer.Point> l = new ArrayList<>();
      pts.forEach(p -> l.add(new PointCloudRecognizer.Point(p[0], p[1], 0)));
      PointCloudRecognizer.Result q = r.recognize(l);
      if (q.score() <= 0.5) {
         return null;
      }

      if (!lines || q.name().length() != 1) {
         return q.name();
      }

      double wide = 0;
      for (double[] p : pts) {
         wide = Math.max(wide, Math.max(Math.abs(p[0] - a[0]), Math.abs(p[1] - a[1])));
      }

      double gap = Math.hypot(a[0] - b[0], a[1] - b[1]) / Math.max(1.0E-6, wide);
      return switch (q.name()) {
         case "F", "T", "L", "S" -> loop(pts, len, q.name());
         case "M" -> gap < 0.3 ? loop(pts, len, "T") : bend(pts, "M"); // ima nao fecha
         case "G" -> bend(pts, "G");
         case "H" -> gap > 0.45 ? loop(pts, len, "S") : "H"; // estrela fecha, caracol nao
         default -> q.name();
      };
   }

   /** Ponta (Gelo) ou ima (Metal)? Perto do bico a ponta e estreita e o ima continua largo. */
   private static String bend(List<double[]> pts, String guess) {
      double[] a = pts.get(0), b = pts.get(pts.size() - 1);
      double mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2, ux = b[0] - a[0], uy = b[1] - a[1], w = Math.hypot(ux, uy);
      if (w < 1.0E-6) {
         return guess;
      }

      ux /= w;
      uy /= w;
      double deep = 0;
      for (double[] p : pts) {
         double d = -(p[0] - mx) * uy + (p[1] - my) * ux;
         deep = Math.abs(d) > Math.abs(deep) ? d : deep;
      }

      double lo = 1e9, hi = -1e9;
      for (int i = 1; i < pts.size(); i++) {
         for (int k = 0; k <= 8; k++) { // anda pelo segmento: poucos pontos nao podem enganar
            double x = pts.get(i - 1)[0] + (pts.get(i)[0] - pts.get(i - 1)[0]) * k / 8 - mx, y = pts.get(i - 1)[1] + (pts.get(i)[1] - pts.get(i - 1)[1]) * k / 8 - my;
            if ((-x * uy + y * ux) / deep > 0.72) {
               lo = Math.min(lo, x * ux + y * uy);
               hi = Math.max(hi, x * ux + y * uy);
            }
         }
      }

      return (hi - lo) / w > 0.52 ? "M" : "G";
   }

   /** Circulo, quadrado, triangulo e caracol se confundem quando a mao treme: aqui desempata a geometria. */
   private static String loop(List<double[]> pts, double len, String guess) {
      int n = 64;
      double[][] p = new double[n][2];
      double step = len / (n - 1), acc = 0;
      int k = 0;
      for (int i = 1; i < pts.size() && k < n; i++) {
         double[] a = pts.get(i - 1), b = pts.get(i);
         double d = Math.hypot(a[0] - b[0], a[1] - b[1]);
         while (k < n && k * step <= acc + d + 1.0E-9) {
            double q = d < 1.0E-9 ? 0 : (k * step - acc) / d;
            p[k][0] = a[0] + (b[0] - a[0]) * q;
            p[k++][1] = a[1] + (b[1] - a[1]) * q;
         }

         acc += d;
      }

      while (k < n) {
         p[k++] = pts.get(pts.size() - 1).clone();
      }

      double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9;
      for (double[] q : p) {
         x0 = Math.min(x0, q[0]);
         x1 = Math.max(x1, q[0]);
         y0 = Math.min(y0, q[1]);
         y1 = Math.max(y1, q[1]);
      }

      double w = Math.max(1.0E-6, x1 - x0), h = Math.max(1.0E-6, y1 - y0), cx = 0, cy = 0;
      for (double[] q : p) {
         q[0] /= w;
         q[1] /= h;
         cx += q[0] / n;
         cy += q[1] / n;
      }

      double turn = 0, near = 1e9, far = 0;
      for (int i = 0; i < n; i++) {
         double r = Math.hypot(p[i][0] - cx, p[i][1] - cy);
         near = Math.min(near, r);
         far = Math.max(far, r);
         if (i > 0) {
            double d = Math.atan2(p[i][1] - cy, p[i][0] - cx) - Math.atan2(p[i - 1][1] - cy, p[i - 1][0] - cx);
            turn += Math.IEEEremainder(d, Math.PI * 2);
         }
      }

      if (Math.abs(turn) > Math.PI * 2 * 1.22 && near < far * 0.45) {
         return "S";
      }

      if (Math.hypot(p[0][0] - p[n - 1][0], p[0][1] - p[n - 1][1]) > 0.45) {
         return near < far * 0.3 ? "S" : guess;
      }

      // Quanto a area ocupa do perimetro: circulo perto de 1, quadrado 0,8, triangulo 0,6.
      double area = 0, round = 0;
      double[][] s = new double[n][2];
      for (int i = 0; i < n; i++) {
         for (int j = -2; j <= 2; j++) {
            s[i][0] += p[Math.floorMod(i + j, n)][0] / 5;
            s[i][1] += p[Math.floorMod(i + j, n)][1] / 5;
         }
      }

      for (int i = 0; i < n; i++) {
         double[] a = s[i], b = s[(i + 1) % n];
         area += (a[0] * b[1] - b[0] * a[1]) / 2;
         round += Math.hypot(a[0] - b[0], a[1] - b[1]);
      }

      double q = Math.PI * 4 * Math.abs(area) / (round * round);
      return q > 0.895 ? "L" : guess.equals("F") ? "F" : "T";
   }
}
