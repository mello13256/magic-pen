package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.recognizer.GlyphTemplates;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;

/** O caderno do jogador: desenhos trocados, magias criadas com blocos e o que o servidor contou sobre ele. */
public final class Mine {
   /** Chave: "F" para runa, "SA" ou qualquer formula de 2 ou 3, "p:<id>" para magia criada. */
   private static final Map<String, List<double[]>> DRAWINGS = new HashMap<>();
   public static final List<CompoundTag> PROGRAMS = new ArrayList<>();
   private static final Map<Rune, List<double[]>> DEFAULTS = new HashMap<>();
   private static PointCloudRecognizer rec;
   private static boolean loaded;
   // vindo do servidor
   public static float mana = 100, maxMana = 120, style;
   public static boolean free = true, story, lasso;
   public static int runes = 0xFF, chapter;
   public static final TreeSet<String> found = new TreeSet<>();
   public static final List<CompoundTag> places = new ArrayList<>();

   private Mine() {
   }

   private static File file() {
      File d = new File(Minecraft.getInstance().gameDirectory, "config/glyphmagic");
      d.mkdirs();
      return new File(d, "grimorio.dat");
   }

   static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      for (Rune r : Rune.ALL) {
         double[] s = GlyphTemplates.GLYPHS.get(r.glyph).get(0)[0];
         List<double[]> l = new ArrayList<>();
         for (int i = 0; i + 1 < s.length; i += 2) {
            l.add(new double[]{s[i], s[i + 1]});
         }

         DEFAULTS.put(r, r == Rune.VENTO ? List.of(new double[]{0.05, 0.85}, new double[]{0.95, 0.15}) : l);
      }

      try {
         if (file().exists()) {
            CompoundTag t = NbtIo.readCompressed(file());
            CompoundTag d = t.getCompound("desenhos");
            for (String k : d.getAllKeys()) {
               DRAWINGS.put(k, points(d.getList(k, Tag.TAG_DOUBLE)));
            }

            t.getList("criadas", Tag.TAG_COMPOUND).forEach(x -> PROGRAMS.add((CompoundTag)x));
         }
      } catch (Exception e) {
         GlyphMagic.LOGGER.warn("Nao deu para ler o grimorio", e);
      }
   }

   public static void save() {
      rec = null;
      CompoundTag t = new CompoundTag(), d = new CompoundTag();
      DRAWINGS.forEach((k, v) -> {
         ListTag l = new ListTag();
         v.forEach(p -> {
            l.add(DoubleTag.valueOf(p[0]));
            l.add(DoubleTag.valueOf(p[1]));
         });
         d.put(k, l);
      });
      t.put("desenhos", d);
      ListTag l = new ListTag();
      l.addAll(PROGRAMS);
      t.put("criadas", l);
      try {
         NbtIo.writeCompressed(t, file());
      } catch (Exception e) {
         GlyphMagic.LOGGER.warn("Nao deu para guardar o grimorio", e);
      }
   }

   private static List<double[]> points(ListTag l) {
      List<double[]> r = new ArrayList<>();
      for (int i = 0; i + 1 < l.size(); i += 2) {
         r.add(new double[]{l.getDouble(i), l.getDouble(i + 1)});
      }

      return r;
   }

   public static boolean changed(String key) {
      load();
      return DRAWINGS.containsKey(key);
   }

   /** O desenho de uma runa (o trocado ou o de fabrica) ou o atalho de uma magia; null se nao tiver. */
   public static List<double[]> drawing(String key) {
      load();
      List<double[]> l = DRAWINGS.get(key);
      return l == null && key.length() == 1 ? DEFAULTS.get(Rune.of(key.charAt(0))) : l;
   }

   public static void draw(String key, List<double[]> pts) {
      load();
      if (pts == null) {
         DRAWINGS.remove(key);
      } else {
         DRAWINGS.put(key, fit(pts));
      }

      save();
   }

   /** Encaixa o desenho num quadrado de 0 a 1, centrado. */
   static List<double[]> fit(List<double[]> pts) {
      double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9;
      for (double[] p : pts) {
         x0 = Math.min(x0, p[0]);
         x1 = Math.max(x1, p[0]);
         y0 = Math.min(y0, p[1]);
         y1 = Math.max(y1, p[1]);
      }

      double s = Math.max(1.0E-6, Math.max(x1 - x0, y1 - y0));
      List<double[]> r = new ArrayList<>();
      double[] last = null;
      for (double[] p : pts) {
         double[] q = {(p[0] - (x0 + x1) / 2) / s + 0.5, (p[1] - (y0 + y1) / 2) / s + 0.5};
         if (last == null || Math.hypot(q[0] - last[0], q[1] - last[1]) > 0.02) {
            r.add(last = q);
         }
      }

      return r;
   }

   private static double[] flat(List<double[]> l, int how) {
      double[] f = new double[l.size() * 2];
      for (int i = 0; i < l.size(); i++) {
         double x = l.get(i)[0], y = l.get(i)[1];
         f[i * 2] = how == 1 ? 1 - x : how == 2 ? y : x;
         f[i * 2 + 1] = how == 2 ? x : how == 3 ? 1 - y : y;
      }

      return f;
   }

   private static void template(PointCloudRecognizer r, String key, String glyph, int... ways) {
      for (double[][] v : GlyphTemplates.GLYPHS.get(glyph)) {
         if (v.length == 1) {
            List<double[]> l = new ArrayList<>();
            for (int i = 0; i + 1 < v[0].length; i += 2) {
               l.add(new double[]{v[0][i], v[0][i + 1]});
            }

            for (int w : ways) {
               r.addTemplate(key, flat(l, w));
            }
         }
      }
   }

   private static PointCloudRecognizer recognizer() {
      if (rec == null) {
         load();
         PointCloudRecognizer r = new PointCloudRecognizer();
         for (Rune u : Rune.ALL) {
            String k = String.valueOf(u.letter);
            if (DRAWINGS.containsKey(k)) {
               r.addTemplate(k, flat(DRAWINGS.get(k), 0));
               continue;
            }

            switch (u) {
               case FOGO -> template(r, k, "triangle", 0, 1);
               case GELO -> template(r, k, "caret", 0, 3);
               case RAIO -> {
                  template(r, k, "zigzag", 0, 1);
                  template(r, k, "w", 0, 3);
                  template(r, k, "wave", 0);
                  template(r, k, "s", 0, 1);
                  r.addTemplate(k, new double[]{0, 0, 1, 0, 0, 1, 1, 1});
                  r.addTemplate(k, new double[]{0, 1, 0, 0, 1, 1, 1, 0});
               }
               case VENTO -> {
                  for (int i = 0; i < 12; i++) {
                     double a = Math.PI * i / 12;
                     r.addTemplate(k, new double[]{0.5 - Math.cos(a) / 2, 0.5 - Math.sin(a) / 2, 0.5 + Math.cos(a) / 2, 0.5 + Math.sin(a) / 2});
                  }
               }
               case TERRA -> {
                  template(r, k, "square", 0, 1);
                  template(r, k, "diamond", 0);
               }
               case LUZ -> template(r, k, "circle", 0);
               case SOMBRA -> {
                  template(r, k, "spiral", 0, 1);
                  for (int s = -1; s <= 1; s += 2) { // caracois de uma volta e meia a tres
                     for (double turns = 1.6; turns < 3.3; turns += 0.5) {
                        for (int start = 0; start < 4; start++) {
                           double[] f = new double[96];
                           for (int i = 0; i < 48; i++) {
                              double q = i / 47.0, a = start * Math.PI / 2 + s * q * turns * Math.PI * 2, d = 0.05 + 0.45 * q;
                              f[i * 2] = 0.5 + Math.cos(a) * d;
                              f[i * 2 + 1] = 0.5 + Math.sin(a) * d;
                           }

                           r.addTemplate(k, f);
                        }
                     }
                  }
               }
               case ARCANO -> template(r, k, "infinity", 0, 2);
            }
         }

         DRAWINGS.forEach((k, v) -> {
            if (k.length() > 1) {
               r.addTemplate(k, flat(v, 0));
            }
         });
         rec = r;
      }

      return rec;
   }

   /** O que este risco quer dizer? Devolve a chave do desenho ou null. */
   public static String recognize(List<double[]> pts) {
      if (pts.size() < 2) {
         return null;
      }

      double len = 0;
      for (int i = 1; i < pts.size(); i++) {
         len += Math.hypot(pts.get(i)[0] - pts.get(i - 1)[0], pts.get(i)[1] - pts.get(i - 1)[1]);
      }

      double[] a = pts.get(0), b = pts.get(pts.size() - 1);
      if (!changed("V") && Math.hypot(a[0] - b[0], a[1] - b[1]) > len * 0.93) {
         return "V";
      }

      List<PointCloudRecognizer.Point> l = new ArrayList<>();
      pts.forEach(p -> l.add(new PointCloudRecognizer.Point(p[0], p[1], 0)));
      PointCloudRecognizer.Result r = recognizer().recognize(l);
      return r.score() > 0.52 ? r.name() : null;
   }

   /** Parecido demais com outro desenho? Devolve o nome do outro. */
   public static String clash(String key, List<double[]> pts) {
      String k = recognize(pts);
      return k == null || k.equals(key) ? null : title(k);
   }

   public static String title(String key) {
      if (key.length() == 1) {
         return "a runa de " + Rune.of(key.charAt(0)).title;
      }

      if (key.startsWith("p:")) {
         CompoundTag t = program(key.substring(2));
         return t == null ? "uma magia sua" : t.getString("nome");
      }

      Formula f = Formula.of(key);
      return f == null ? key : f.name;
   }

   public static CompoundTag program(String id) {
      for (CompoundTag t : PROGRAMS) {
         if (t.getString("id").equals(id)) {
            return t;
         }
      }

      return null;
   }

   static void server(CompoundTag t) {
      story = t.getBoolean("historia");
      runes = t.getInt("runas");
      chapter = t.getInt("capitulo");
      found.clear();
      t.getList("achadas", Tag.TAG_STRING).forEach(s -> found.add(s.getAsString()));
      places.clear();
      t.getList("lugares", Tag.TAG_COMPOUND).forEach(s -> places.add((CompoundTag)s));
   }

   public static boolean knows(Rune r) {
      return !story || (runes >> r.ordinal() & 1) == 1;
   }
}
