package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer;
import com.avisnetwork.glyphmagic.recognizer.RuneShapes;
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
   public static int chapter, banned;
   public static CompoundTag tale = new CompoundTag();
   /** Cola das runas ao desenhar: 0 discreta, 1 forte, 2 escondida. */
   public static int sheet;
   public static CompoundTag goal;
   /** Textos de ajuda: ao desenhar, e ao usar magias como o laco. */
   public static boolean tipsDraw = true, tipsSpell = true;
   public static final TreeSet<String> found = new TreeSet<>();
   public static final List<CompoundTag> places = new ArrayList<>();

   private Mine() {
   }

   /** Esta magia ja esta no livro? As de uma runa so sempre estao; as carregadas seguem a magia de base. */
   public static boolean has(Formula f) {
      return f.level() == 1 || found.contains(f.form);
   }

   /** Combinacoes liberadas: cada magia descoberta traz junto as versoes com mais uma runa. */
   public static int mixes() {
      return (int)Formula.all().stream().filter(Mine::has).count();
   }

   public static int known() {
      return (int)Formula.book().stream().filter(Mine::has).count();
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
         DEFAULTS.put(r, shape(r));
      }

      try {
         if (file().exists()) {
            CompoundTag t = NbtIo.readCompressed(file());
            tipsDraw = !t.contains("dicasDesenho") || t.getBoolean("dicasDesenho");
            tipsSpell = !t.contains("dicasMagia") || t.getBoolean("dicasMagia");
            sheet = Math.max(0, Math.min(2, t.getInt("cola")));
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

   /** O desenho limpo de fabrica, na ordem em que a mao faz. */
   private static List<double[]> shape(Rune r) {
      List<double[]> l = new ArrayList<>();
      double[] p = switch (r) {
         case FOGO -> new double[]{0.5, 0.07, 1, 0.93, 0, 0.93, 0.5, 0.07};
         case GELO -> new double[]{0.05, 0.85, 0.5, 0.1, 0.95, 0.85};
         case RAIO -> new double[]{0.68, 0, 0.2, 0.55, 0.8, 0.45, 0.32, 1};
         case VENTO -> new double[]{0.05, 0.85, 0.95, 0.15};
         case TERRA -> new double[]{0.08, 0.08, 0.92, 0.08, 0.92, 0.92, 0.08, 0.92, 0.08, 0.08};
         case SANGUE -> new double[]{0.5, 0.0, 0.81, 0.95, 0.0, 0.36, 1.0, 0.36, 0.19, 0.95, 0.5, 0.0};
         default -> new double[0];
      };
      for (int i = 0; i + 1 < p.length; i += 2) {
         l.add(new double[]{p[i], p[i + 1]});
      }

      for (int i = 0; l.size() < 41 && p.length == 0; i++) {
         double q = i / 40.0, a = q * Math.PI * 2;
         l.add(switch (r) {
            case METAL -> q < 0.2 ? new double[]{0.12, q * 2.6} : q > 0.8 ? new double[]{0.88, (1 - q) * 2.6} : new double[]{0.5 - 0.38 * Math.cos((q - 0.2) / 0.6 * Math.PI), 0.52 + 0.42 * Math.sin((q - 0.2) / 0.6 * Math.PI)};
            case LUZ -> new double[]{0.5 + 0.48 * Math.sin(a), 0.5 - 0.48 * Math.cos(a)};
            case SOMBRA -> new double[]{0.5 + (0.03 + 0.46 * q) * Math.cos(a * 2.3), 0.5 + (0.03 + 0.46 * q) * Math.sin(a * 2.3)};
            default -> new double[]{0.5 + 0.5 * Math.sin(a), 0.5 + 0.27 * Math.sin(a * 2)};
         });
      }

      return l;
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
      t.putBoolean("dicasDesenho", tipsDraw);
      t.putBoolean("dicasMagia", tipsSpell);
      t.putInt("cola", sheet);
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

   /** O que este risco quer dizer? Devolve a chave do desenho ou null. */
   public static String recognize(List<double[]> pts) {
      load();
      if (rec == null) {
         rec = RuneShapes.build(DRAWINGS);
      }

      return RuneShapes.recognize(rec, pts, DRAWINGS.keySet(), false);
   }

   /** O mesmo, mas com as duas runas do Selo valendo. */
   static String recognizeSealed(List<double[]> pts) {
      load();
      if (rec == null) {
         rec = RuneShapes.build(DRAWINGS);
      }

      return RuneShapes.recognize(rec, pts, DRAWINGS.keySet(), true);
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
      tale = t.getCompound("conto");
      chapter = tale.getInt("capitulo");
      goal = t.contains("alvo") ? t.getCompound("alvo") : null;
      found.clear();
      t.getList("achadas", Tag.TAG_STRING).forEach(s -> found.add(s.getAsString()));
      places.clear();
      t.getList("lugares", Tag.TAG_COMPOUND).forEach(s -> places.add((CompoundTag)s));
   }

   public static boolean knows(Rune r) {
      return (banned >> r.ordinal() & 1) == 0;
   }
}
