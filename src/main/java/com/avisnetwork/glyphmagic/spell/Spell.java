package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** As 14 magias. Cada uma pode ser a base de um feitico ou uma infusao dentro de outro. */
public enum Spell {
   GRAVIDADE("gravidade", "caret", 0xB48CFF, 8),
   SINGULARIDADE("singularidade", "spiral", 0x8A4DFF, 14),
   PORTAL("portal", "circle", 0x2ED9C3, 4),
   CORTE("corte", "line", 0xDDE8FF, 7),
   TEMPO("tempo", "plus", 0xFFD45A, 18),
   RETROCESSO("retrocesso", "s", 0x5AA8FF, 12),
   ECO("eco", "w", 0x9AA7B8, 16),
   POSSESSAO("possessao", "infinity", 0xE0409A, 20),
   FIO("fio", "wave", 0xFF6FB0, 10),
   TROCA("troca", "x", 0xF0383F, 15),
   ESPELHO("espelho", "diamond", 0x9FF0FF, 12),
   ARMADILHA("armadilha", "square", 0xFF9A3C, 6),
   PUNHO("punho", "triangle", 0xC98A50, 5),
   DOMINIO("dominio", "star", 0xD98CFF, 45);

   private final String id;
   private final String glyph;
   private final int color;
   private final int cooldownSeconds;

   Spell(String id, String glyph, int color, int cooldownSeconds) {
      this.id = id;
      this.glyph = glyph;
      this.color = color;
      this.cooldownSeconds = cooldownSeconds;
   }

   public String id() {
      return this.id;
   }

   public String glyph() {
      return this.glyph;
   }

   public int color() {
      return this.color;
   }

   public int cooldownSeconds() {
      return this.cooldownSeconds;
   }

   /** Magias que nascem no proprio jogador, e nao onde ele mira. */
   public boolean onCaster() {
      return switch (this) {
         case TEMPO, RETROCESSO, ECO, ESPELHO, DOMINIO -> true;
         default -> false;
      };
   }

   private MutableComponent text(String suffix) {
      return Mc.tr("spell.glyphmagic." + this.id + suffix);
   }

   public MutableComponent displayName() {
      return this.text("");
   }

   public Component description() {
      return this.text(".desc");
   }

   public Component details() {
      return this.text(".details");
   }

   /** Adjetivo que a magia empresta ao nome de uma combinacao. */
   public Component epithet() {
      return this.text(".epithet");
   }

   /** O que ela faz dentro de outra magia. */
   public Component infusion() {
      return this.text(".infusion");
   }

   public Component glyphName() {
      return Mc.tr("glyph.glyphmagic." + this.glyph);
   }

   public static Spell byGlyph(String glyph) {
      for (Spell s : values()) {
         if (s.glyph.equals(glyph)) {
            return s;
         }
      }

      return null;
   }

   public static Spell byIndex(int index) {
      Spell[] v = values();
      return index >= 0 && index < v.length ? v[index] : null;
   }
}
