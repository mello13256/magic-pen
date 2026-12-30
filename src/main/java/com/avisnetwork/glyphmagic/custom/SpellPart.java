package com.avisnetwork.glyphmagic.custom;

import java.util.Locale;

public final class SpellPart {
   public static final int MAX_ID = 128;
   public PartType type = PartType.STATUS;
   public String id = "";
   public String from = "";
   public int mode;
   public int level;
   public int seconds;
   public boolean permanent;

   public static SpellPart of(PartType type) {
      SpellPart p = new SpellPart();
      p.type = type;
      p.level = type.levelDefault;
      p.seconds = type.secondsDefault;
      return p;
   }

   public SpellPart copy() {
      SpellPart p = new SpellPart();
      p.type = this.type;
      p.id = this.id;
      p.from = this.from;
      p.mode = this.mode;
      p.level = this.level;
      p.seconds = this.seconds;
      p.permanent = this.permanent;
      return p;
   }

   public void sanitize() {
      if (this.type == null) {
         this.type = PartType.STATUS;
      }

      this.id = this.type.registry != null ? cleanId(this.id) : "";
      this.from = this.type.usesFrom() ? cleanId(this.from) : "";
      this.mode = this.type.modeCount() == 0 ? 0 : CustomSpell.clamp(this.mode, 0, this.type.modeCount() - 1);
      this.level = this.type.levelKey == null ? 0 : CustomSpell.clamp(this.level, this.type.levelMin, this.type.levelMax);
      this.seconds = this.type.usesSeconds ? CustomSpell.clamp(this.seconds, 1, 60) : 0;
      if (!this.type.usesPermanent) {
         this.permanent = false;
      }
   }

   public static String cleanId(String s) {
      if (s == null) {
         return "";
      }

      s = s.trim().toLowerCase(Locale.ROOT);
      if (!s.isEmpty() && s.length() <= 128) {
         int colon = s.indexOf(58);
         if (colon < 0) {
            s = "minecraft:" + s;
         } else if (colon == 0 || colon == s.length() - 1 || s.indexOf(58, colon + 1) >= 0) {
            return "";
         }

         colon = s.indexOf(58);

         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean ok = c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.' || c == '/' && i > colon || i == colon;
            if (!ok) {
               return "";
            }
         }

         return s;
      } else {
         return "";
      }
   }

   public String toString() {
      return this.type.id() + (this.id.isEmpty() ? "" : " " + this.id);
   }
}
