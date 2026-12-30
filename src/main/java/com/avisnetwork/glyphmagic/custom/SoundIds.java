package com.avisnetwork.glyphmagic.custom;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;

public final class SoundIds {
   public static final String LOCAL = "mysound";
   public static final String HASHED = "mysound_hash";

   private SoundIds() {
   }

   public static boolean isCustom(String id) {
      return isLocal(id) || isHashed(id);
   }

   public static boolean isLocal(String id) {
      return id != null && id.startsWith("mysound:");
   }

   public static boolean isHashed(String id) {
      return id != null && id.startsWith("mysound_hash:") && CustomSpellCodec.isSoundHash(id.substring("mysound_hash".length() + 1));
   }

   public static String name(String id) {
      return id.substring(id.indexOf(58) + 1);
   }

   public static String hash(String id) {
      return isHashed(id) ? id.substring("mysound_hash".length() + 1) : null;
   }

   public static String local(String name) {
      return "mysound:" + name;
   }

   public static String hashed(String hash) {
      return "mysound_hash:" + hash;
   }

   public static String cleanName(String base) {
      if (base == null) {
         return "";
      }

      StringBuilder b = new StringBuilder();

      for (char c : base.trim().toLowerCase(Locale.ROOT).toCharArray()) {
         if ((c < 'a' || c > 'z') && (c < '0' || c > '9') && c != '_' && c != '-' && c != '.') {
            if (c == ' ' && b.length() > 0 && b.charAt(b.length() - 1) != '_') {
               b.append('_');
            }
         } else {
            b.append(c);
         }

         if (b.length() >= 48) {
            break;
         }
      }

      while (b.length() > 0 && (b.charAt(b.length() - 1) == '_' || b.charAt(b.length() - 1) == '.')) {
         b.setLength(b.length() - 1);
      }

      return b.toString();
   }

   public static String hashOf(byte[] data) {
      try {
         byte[] d = MessageDigest.getInstance("SHA-1").digest(data);
         StringBuilder b = new StringBuilder();

         for (int i = 0; i < 8; i++) {
            b.append(String.format(Locale.ROOT, "%02x", new Object[]{d[i] & 255}));
         }

         return b.toString();
      } catch (NoSuchAlgorithmException e) {
         throw new IllegalStateException(e);
      }
   }
}
