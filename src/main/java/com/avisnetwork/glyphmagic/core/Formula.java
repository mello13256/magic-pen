package com.avisnetwork.glyphmagic.core;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Uma magia pronta: de uma a tres runas, em qualquer ordem. Sao 285 ao todo. */
public final class Formula {
   private static final Map<String, Formula> ALL = new LinkedHashMap<>();
   public final String id;
   public final List<Rune> runes;
   /** Qual comportamento esta magia usa (F, FF, FFF, FG...). */
   public final String form;
   /** Elemento extra que a magia carrega, ou null. */
   public final Rune infusion;
   public final String name;
   private final String text;

   private Formula(String id, String form, Rune infusion, String name, String text) {
      this.id = id;
      this.form = form;
      this.infusion = infusion;
      this.name = name;
      this.text = text;
      List<Rune> l = new ArrayList<>();
      for (char c : id.toCharArray()) {
         l.add(Rune.of(c));
      }

      this.runes = List.copyOf(l);
   }

   public static Formula of(String id) {
      return id == null ? null : ALL.get(id);
   }

   public static Formula of(List<Rune> runes) {
      if (runes.isEmpty() || runes.size() > 3) {
         return null;
      }

      StringBuilder b = new StringBuilder();
      runes.stream().sorted().forEach(r -> b.append(r.letter));
      return ALL.get(b.toString());
   }

   public static List<Formula> all() {
      return new ArrayList<>(ALL.values());
   }

   public int level() {
      return runes.size();
   }

   /** Magias de Sangue puro cobram vida, nao mana. */
   public int blood() {
      return form.equals("H") ? 2 : form.equals("HH") ? 8 : 0;
   }

   public int cost() {
      if (this.blood() > 0 && infusion == null) {
         return 0;
      }

      if (this.work()) {
         return 65;
      }

      int base = level() == 1 ? 10 : level() == 2 ? 24 : 42;
      return form.equals("A") || form.equals("AV") || form.equals("VA") ? base / 2 : base;
   }

   public Rune main() {
      return Rune.of(form.charAt(0));
   }

   public Rune second() {
      return Rune.of(form.charAt(form.length() - 1));
   }

   public int c1() {
      return main().c1;
   }

   public int c2() {
      if (infusion != null) {
         return infusion.c1;
      }

      return second() == main() ? main().c2 : second().c1;
   }

   /** Obra: tres runas diferentes que viram uma magia so delas. */
   public boolean work() {
      return level() == 3 && infusion == null && runes.get(0) != runes.get(2);
   }

   /** As que entram na conta do livro: as versoes carregadas sao a mesma magia com outro tempero. */
   public static List<Formula> book() {
      return ALL.values().stream().filter(f -> f.infusion == null).toList();
   }

   public String kind() {
      if (this.work()) {
         return "Obra";
      }

      if (level() == 1) {
         return "Magia simples";
      }

      if (runes.get(0) == runes.get(runes.size() - 1)) {
         return level() == 2 ? "Evolução II" : "Evolução III";
      }

      return level() == 2 ? "Fusão" : infusion != null && form.charAt(0) == form.charAt(1) ? "Evolução com " + infusion.title : "Fusão tripla";
   }

   public String text() {
      if (infusion == null) {
         return text;
      }

      Formula base = ALL.get(form);
      String how = form.equals("RH") ? "Enquanto durar, as cinco magias dobradas saem com " + infusion.title + ". " : form.equals("FH") ? "Quando você renasce, o elemento estoura em volta. " : "";
      return base.name + " + " + infusion.title + ". " + how + charge(infusion);
   }

   private static String charge(Rune r) {
      return switch (r) {
         case FOGO -> "Com Fogo, cada impacto explode e queima.";
         case GELO -> "Com Gelo, quem é atingido vira estátua.";
         case RAIO -> "Com Raio, um relâmpago cai em cada impacto e pula para quem estiver perto.";
         case VENTO -> "Com Vento, cada impacto joga todo mundo para o alto.";
         case TERRA -> "Com Terra, estacas de pedra brotam em cada impacto.";
         case LUZ -> "Com Luz, cada impacto cura você e seus aliados.";
         case SOMBRA -> "Com Sombra, tentáculos seguram e drenam quem é atingido.";
         case ARCANO -> "Com Arcano, cada impacto abre um puxão que junta todo mundo.";
         case METAL -> "Com Metal, cada impacto espalha estilhaços de aço.";
         case SANGUE -> "Com Sangue, cada impacto rouba vida de quem estiver perto.";
      };
   }

   static {
      try (BufferedReader r = new BufferedReader(new InputStreamReader(Formula.class.getResourceAsStream("/glyphmagic/magias.txt"), StandardCharsets.UTF_8))) {
         String line;
         while ((line = r.readLine()) != null) {
            if (!line.isBlank() && !line.startsWith("#")) {
               String[] p = line.split("\\|", -1);
               ALL.put(p[0], new Formula(p[0], p[1], p[2].isEmpty() ? null : Rune.of(p[2].charAt(0)), p[3], p[4]));
            }
         }
      } catch (Exception e) {
         throw new IllegalStateException("magias.txt", e);
      }
   }
}
