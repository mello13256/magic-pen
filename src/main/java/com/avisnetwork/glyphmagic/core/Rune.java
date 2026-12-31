package com.avisnetwork.glyphmagic.core;

/** As dez runas simples. Todo o resto do mod nasce delas. */
public enum Rune {
   FOGO('F', "Fogo", "triangle", "um triângulo", 0xFF6A14, 0xFFD978, 0),
   GELO('G', "Gelo", "caret", "uma ponta para cima", 0x4FC3FF, 0xE4FAFF, 1),
   RAIO('R', "Raio", "zigzag", "um raio, em zigue-zague", 0x6C8CFF, 0xF4F0FF, 2),
   VENTO('V', "Vento", "line", "um risco reto, em qualquer direção", 0x5FE0B4, 0xEFFFF8, 7),
   TERRA('T', "Terra", "square", "um quadrado", 0xC08A4E, 0xF0D09A, 6),
   LUZ('L', "Luz", "circle", "um círculo", 0xFFCB4F, 0xFFF8DC, 5),
   SOMBRA('S', "Sombra", "spiral", "um caracol", 0x7A35D6, 0xC9A0FF, 3),
   ARCANO('A', "Arcano", "infinity", "um oito deitado", 0xE43FCB, 0xFFC0F4, 4),
   METAL('M', "Metal", "magnet", "um ímã, um U de qualquer jeito", 0x8FA9C4, 0xF4FAFF, 10),
   SANGUE('H', "Sangue", "star", "uma estrela de cinco pontas, sem tirar a mão", 0xD4152F, 0xFF9A8C, 11);

   public final char letter;
   public final String title;
   public final String glyph;
   public final String how;
   public final int c1;
   public final int c2;
   /** Estilo das particulas e da esfera deste elemento. */
   public final int style;

   Rune(char letter, String title, String glyph, String how, int c1, int c2, int style) {
      this.letter = letter;
      this.title = title;
      this.glyph = glyph;
      this.how = how;
      this.c1 = c1;
      this.c2 = c2;
      this.style = style;
   }

   public static final Rune[] ALL = values();

   public static Rune of(char c) {
      for (Rune r : ALL) {
         if (r.letter == c) {
            return r;
         }
      }

      return null;
   }

   public static Rune byGlyph(String glyph) {
      for (Rune r : ALL) {
         if (r.glyph.equals(glyph)) {
            return r;
         }
      }

      return null;
   }
}
