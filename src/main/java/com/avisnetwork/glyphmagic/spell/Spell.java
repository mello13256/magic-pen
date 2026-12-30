package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import net.minecraft.network.chat.Component;

public enum Spell {
   FIREBALL("fireball", "triangle", 16742958),
   LIGHTNING("lightning", "zigzag", 9427199),
   SHIELD("shield", "circle", 6269183),
   LEVITATE("levitate", "caret", 15128319),
   BLINK("blink", "x", 12739839),
   FREEZE("freeze", "spiral", 11072767),
   HEAL("heal", "check", 6094714),
   STARFALL("starfall", "star", 16766023),
   GUST("gust", "wave", 12121552),
   WALL("wall", "square", 11905178),
   SHOCKWAVE("shockwave", "w", 14721370),
   TUNNEL("tunnel", "line", 9211135),
   GROW("grow", "plus", 10215773),
   LIGHT("light", "diamond", 16773544),
   RECALL("recall", "infinity", 16740312),
   SUMMON("summon", "s", 4186309);

   private final String id;
   private final String glyph;
   private final int color;

   Spell(String id, String glyph, int color) {
      this.id = id;
      this.glyph = glyph;
      this.color = color;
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

   public Component displayName() {
      return Mc.tr("spell.glyphmagic." + this.id);
   }

   public Component description() {
      return Mc.tr("spell.glyphmagic." + this.id + ".desc");
   }

   public Component details() {
      return Mc.tr("spell.glyphmagic." + this.id + ".details");
   }

   public Component glyphName() {
      return Mc.tr("glyph.glyphmagic." + this.glyph);
   }

   public static Spell byGlyph(String glyph) {
      if (glyph == null) {
         return null;
      }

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
