package com.avisnetwork.glyphmagic.client;

import net.minecraft.client.KeyMapping;

public final class GlyphKeys {
   public static final String CATEGORY = "key.categories.glyphmagic";
   public static final String DETACH_NAME = "key.glyphmagic.detach";
   public static final String DRAW_NAME = "key.glyphmagic.draw";
   public static final String CAST_NAME = "key.glyphmagic.cast";
   public static final String SPELLBOOK_NAME = "key.glyphmagic.spellbook";
   public static final int DETACH_DEFAULT = 86;
   public static final int DRAW_DEFAULT = 0;
   public static final int CAST_DEFAULT = 1;
   public static final int SPELLBOOK_DEFAULT = 75;
   public static KeyMapping DETACH;
   public static KeyMapping DRAW;
   public static KeyMapping CAST;
   public static KeyMapping SPELLBOOK;
   public static KeyMapping SEAL;
   public static final GlyphKeys.Input VANILLA = new GlyphKeys.Input() {
      @Override
      public boolean drawDown() {
         return GlyphKeys.DRAW.isDown();
      }

      @Override
      public boolean consumeDraw() {
         return GlyphKeys.DRAW.consumeClick();
      }

      @Override
      public boolean consumeCast() {
         return GlyphKeys.CAST.consumeClick();
      }

      @Override
      public boolean consumeDetach() {
         return GlyphKeys.DETACH.consumeClick();
      }

      @Override
      public boolean consumeSpellbook() {
         return GlyphKeys.SPELLBOOK.consumeClick();
      }

      @Override
      public boolean consumeSeal() {
         return GlyphKeys.SEAL.consumeClick();
      }
   };
   public static GlyphKeys.Input input = VANILLA;

   private GlyphKeys() {
   }

   public static boolean isOurs(KeyMapping k) {
      return k != null && (k == DETACH || k == DRAW || k == CAST || k == SPELLBOOK || k == SEAL);
   }

   public interface Input {
      boolean drawDown();

      boolean consumeDraw();

      boolean consumeCast();

      boolean consumeDetach();

      boolean consumeSpellbook();

      boolean consumeSeal();
   }
}
