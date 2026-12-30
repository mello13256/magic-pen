package com.avisnetwork.glyphmagic.custom;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public final class CustomSpellCodec {
   public static final int FORMAT = 2;
   public static final int C2S_UPLOAD = 1;
   public static final int C2S_SHARE = 2;
   public static final int C2S_TEST = 3;
   public static final int C2S_SOUND = 4;
   public static final int S2C_HELLO = 1;
   public static final int S2C_OFFER = 2;
   public static final int S2C_SOUND_DATA = 3;
   public static final int S2C_SOUND_PLAY = 4;
   public static final int SOUND_CHUNK = 24000;
   public static final int SCOPE_NEARBY = 0;
   public static final int SCOPE_ALL = 1;
   public static final int MAX_BYTES = 30000;
   private static final int UPLOAD_CHUNK = 24000;
   public static final String CODE_PREFIX = "DM-";
   public static final String OLD_CODE_PREFIX = "DM2-";
   private static final int CODE_VERSION = 1;
   private static final int CODE_POINTS = 48;

   private CustomSpellCodec() {
   }

   public static List<byte[]> upload(List<CustomSpell> spells) {
      try {
         int total = Math.min(spells.size(), 32);
         List<byte[]> encoded = new ArrayList();

         for (int i = 0; i < total; i++) {
            encoded.add(spellBytes((CustomSpell)spells.get(i), false));
         }

         List<byte[]> out = new ArrayList();
         int i = 0;

         do {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            DataOutputStream o = new DataOutputStream(bo);
            o.writeByte(1);
            o.writeByte(total);
            o.writeByte(i);
            int n = 0;

            for (int size = 4; i + n < total && (n == 0 || size + ((byte[])encoded.get(i + n)).length <= 24000); n++) {
               size += ((byte[])encoded.get(i + n)).length;
            }

            o.writeByte(n);

            for (int k = 0; k < n; k++) {
               o.write((byte[])encoded.get(i + k));
            }

            out.add(bo.toByteArray());
            i += n;
         } while (i < total);

         return out;
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static byte[] share(CustomSpell spell, int scope) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(2);
         out.writeByte(scope);
         writeSpell(out, spell, true);
         return bo.toByteArray();
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static byte[] test(CustomSpell spell) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(3);
         writeSpell(out, spell, false);
         return bo.toByteArray();
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static byte[] hello(CustomLimits l) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(1);
         out.writeBoolean(l.allowCustom);
         out.writeBoolean(l.allowSharing);
         out.writeByte(l.maxPower);
         out.writeByte(l.maxRadius);
         out.writeByte(l.maxDuration);
         out.writeByte(l.maxRange);
         out.writeBoolean(l.allowDestructive);
         out.writeShort(l.maxSummons);
         out.writeShort(l.maxBlocks);
         out.writeByte(l.maxExplosion);
         out.writeByte(l.maxProjectiles);
         out.writeBoolean(l.permanentBlocks);
         out.writeShort(l.revertSeconds);
         out.writeBoolean(l.worldSpells);
         writeIds(out, l.blockedMobs);
         writeIds(out, l.blockedBlocks);
         writeIds(out, l.blockedEffects);
         writeIds(out, l.blockedProjectiles);
         out.writeBoolean(l.allowCustomSounds);
         out.writeInt(l.maxSoundBytes);
         return bo.toByteArray();
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   private static void writeIds(DataOutputStream out, Set<String> ids) throws IOException {
      int n = Math.min(ids.size(), 1000);
      out.writeShort(n);
      int i = 0;

      for (String id : ids) {
         if (i++ >= n) {
            break;
         }

         out.writeUTF(id);
      }
   }

   private static Set<String> readIds(DataInputStream in) throws IOException {
      int n = in.readUnsignedShort();
      Set<String> out = new LinkedHashSet();

      for (int i = 0; i < n; i++) {
         out.add(in.readUTF());
      }

      return out;
   }

   public static byte[] offer(String from, CustomSpell spell) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(2);
         out.writeUTF(CustomSpell.cleanName(from));
         writeSpell(out, spell, true);
         return bo.toByteArray();
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static byte[] soundData(boolean toServer, String hash, int total, int offset, byte[] data, int from, int len) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream(len + 40);
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(toServer ? 4 : 3);
         out.writeUTF(hash);
         out.writeInt(total);
         out.writeInt(offset);
         out.writeInt(len);
         out.write(data, from, len);
         return bo.toByteArray();
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static List<byte[]> soundPieces(boolean toServer, String hash, byte[] data) {
      List<byte[]> out = new ArrayList();

      for (int at = 0; at < data.length; at += 24000) {
         out.add(soundData(toServer, hash, data.length, at, data, at, Math.min(24000, data.length - at)));
      }

      return out;
   }

   public static byte[] soundPlay(String hash, double x, double y, double z, float volume, float pitch) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(4);
         out.writeUTF(hash);
         out.writeDouble(x);
         out.writeDouble(y);
         out.writeDouble(z);
         out.writeFloat(volume);
         out.writeFloat(pitch);
         return bo.toByteArray();
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static boolean isSoundHash(String h) {
      if (h != null && h.length() == 16) {
         for (int i = 0; i < h.length(); i++) {
            char c = h.charAt(i);
            if ((c < '0' || c > '9') && (c < 'a' || c > 'f')) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static void readSound(DataInputStream in, CustomSpellCodec.Message m, int maxTotal) throws IOException {
      m.hash = in.readUTF();
      if (!isSoundHash(m.hash)) {
         throw new IOException("bad sound hash");
      }

      m.total = in.readInt();
      m.offset = in.readInt();
      int len = in.readInt();
      if (m.total > 0 && m.total <= maxTotal && m.offset >= 0 && len > 0 && len <= 24000 && (long)m.offset + len <= m.total) {
         m.data = new byte[len];
         in.readFully(m.data);
      } else {
         throw new IOException("bad sound piece");
      }
   }

   public static CustomSpellCodec.Message readServerbound(byte[] data) throws IOException {
      if (data.length > 30000) {
         throw new IOException("too large");
      }

      DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
      CustomSpellCodec.Message m = new CustomSpellCodec.Message();
      m.type = in.readUnsignedByte();
      if (m.type == 1) {
         m.total = in.readUnsignedByte();
         m.offset = in.readUnsignedByte();
         int n = in.readUnsignedByte();
         if (m.total > 32 || m.offset + n > m.total) {
            throw new IOException("bad upload range");
         }

         m.spells = new ArrayList();

         for (int i = 0; i < n; i++) {
            m.spells.add(readSpell(in, false));
         }
      } else if (m.type == 2) {
         m.scope = in.readUnsignedByte() == 1 ? 1 : 0;
         m.spell = readSpell(in, true);
      } else if (m.type == 3) {
         m.spell = readSpell(in, false);
      } else {
         if (m.type != 4) {
            throw new IOException("unknown message " + m.type);
         }

         readSound(in, m, 1048576);
      }

      return m;
   }

   public static CustomSpellCodec.Message readClientbound(byte[] data) throws IOException {
      DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
      CustomSpellCodec.Message m = new CustomSpellCodec.Message();
      m.type = in.readUnsignedByte();
      if (m.type == 1) {
         boolean allowCustom = in.readBoolean();
         boolean allowSharing = in.readBoolean();
         int power = in.readUnsignedByte();
         int radius = in.readUnsignedByte();
         int duration = in.readUnsignedByte();
         int range = in.readUnsignedByte();
         boolean destructive = in.readBoolean();
         int summons = in.readUnsignedShort();
         int blocks = in.readUnsignedShort();
         int explosion = in.readUnsignedByte();
         int projectiles = in.readUnsignedByte();
         boolean permanent = in.readBoolean();
         int revert = in.readUnsignedShort();
         boolean world = in.readBoolean();
         Set<String> mobs = readIds(in);
         Set<String> blocksL = readIds(in);
         Set<String> effects = readIds(in);
         Set<String> projs = readIds(in);
         boolean sounds = in.readBoolean();
         int soundBytes = in.readInt();
         m.limits = new CustomLimits(
            allowCustom,
            allowSharing,
            power,
            radius,
            duration,
            range,
            destructive,
            summons,
            blocks,
            explosion,
            projectiles,
            permanent,
            revert,
            world,
            mobs,
            blocksL,
            effects,
            projs,
            sounds,
            soundBytes
         );
      } else if (m.type == 2) {
         m.from = CustomSpell.cleanName(in.readUTF());
         m.spell = readSpell(in, true);
      } else if (m.type == 3) {
         readSound(in, m, 1048576);
      } else {
         if (m.type != 4) {
            throw new IOException("unknown message " + m.type);
         }

         m.hash = in.readUTF();
         if (!isSoundHash(m.hash)) {
            throw new IOException("bad sound hash");
         }

         m.x = in.readDouble();
         m.y = in.readDouble();
         m.z = in.readDouble();
         m.volume = in.readFloat();
         m.pitch = in.readFloat();
      }

      return m;
   }

   private static byte[] spellBytes(CustomSpell s, boolean drawings) throws IOException {
      ByteArrayOutputStream bo = new ByteArrayOutputStream();
      writeSpell(new DataOutputStream(bo), s, drawings);
      return bo.toByteArray();
   }

   private static void writeSpell(DataOutputStream out, CustomSpell s, boolean drawings) throws IOException {
      writeSpellBody(out, s);
      if (drawings) {
         int nd = Math.min(s.drawings.size(), 3);
         out.writeByte(nd);

         for (int d = 0; d < nd; d++) {
            double[][] strokes = (double[][])s.drawings.get(d);
            out.writeByte(strokes.length);

            for (double[] st : strokes) {
               out.writeShort(st.length / 2);

               for (double v : st) {
                  out.writeShort((int)Math.round(v * 1000.0));
               }
            }
         }
      }
   }

   private static void writeSpellBody(DataOutputStream out, CustomSpell s) throws IOException {
      out.writeUTF(s.id);
      out.writeUTF(s.name);
      out.writeUTF(s.author == null ? "" : s.author);
      out.writeByte(s.delivery.ordinal());
      int np = Math.min(s.parts.size(), 5);
      out.writeByte(np);

      for (int i = 0; i < np; i++) {
         SpellPart p = (SpellPart)s.parts.get(i);
         out.writeByte(p.type.ordinal());
         out.writeUTF(p.id);
         out.writeUTF(p.from);
         out.writeByte(p.mode);
         out.writeByte(p.level);
         out.writeByte(p.seconds);
         out.writeBoolean(p.permanent);
      }

      out.writeByte(s.power);
      out.writeByte(s.radius);
      out.writeByte(s.duration);
      out.writeByte(s.range);
      out.writeByte(s.speed);
      out.writeByte(s.multishot);
      out.writeByte(s.spread);
      out.writeByte(s.repeat);
      out.writeByte(s.delay);
      out.writeInt(s.color);
      out.writeUTF(s.particle);
      out.writeUTF(s.castSound);
      out.writeUTF(s.impactSound);
   }

   private static CustomSpell readSpellBody(DataInputStream in) throws IOException {
      CustomSpell s = new CustomSpell();
      s.id = in.readUTF();
      s.name = in.readUTF();
      s.author = in.readUTF();
      s.delivery = CustomDelivery.byIndex(in.readUnsignedByte());
      if (s.delivery == null) {
         throw new IOException("bad delivery");
      }

      int np = in.readUnsignedByte();
      if (np > 5) {
         throw new IOException("too many effects");
      }

      for (int i = 0; i < np; i++) {
         SpellPart p = new SpellPart();
         p.type = PartType.byIndex(in.readUnsignedByte());
         if (p.type == null) {
            throw new IOException("bad effect type");
         }

         p.id = in.readUTF();
         p.from = in.readUTF();
         p.mode = in.readUnsignedByte();
         p.level = in.readUnsignedByte();
         p.seconds = in.readUnsignedByte();
         p.permanent = in.readBoolean();
         s.parts.add(p);
      }

      s.power = in.readUnsignedByte();
      s.radius = in.readUnsignedByte();
      s.duration = in.readUnsignedByte();
      s.range = in.readUnsignedByte();
      s.speed = in.readUnsignedByte();
      s.multishot = in.readUnsignedByte();
      s.spread = in.readUnsignedByte();
      s.repeat = in.readUnsignedByte();
      s.delay = in.readUnsignedByte();
      s.color = in.readInt();
      s.particle = in.readUTF();
      s.castSound = in.readUTF();
      s.impactSound = in.readUTF();
      return s;
   }

   private static CustomSpell readSpell(DataInputStream in, boolean drawings) throws IOException {
      CustomSpell s = readSpellBody(in);
      if (drawings) {
         int nd = in.readUnsignedByte();
         if (nd > 3) {
            throw new IOException("too many drawings");
         }

         for (int d = 0; d < nd; d++) {
            int ns = in.readUnsignedByte();
            if (ns > 8) {
               throw new IOException("too many strokes");
            }

            double[][] strokes = new double[ns][];
            int total = 0;

            for (int k = 0; k < ns; k++) {
               int np = in.readUnsignedShort();
               total += np;
               if (np > 64 || total > 128) {
                  throw new IOException("too many points");
               }

               double[] st = new double[np * 2];

               for (int i = 0; i < st.length; i++) {
                  st[i] = in.readShort() / 1000.0;
               }

               strokes[k] = st;
            }

            s.drawings.add(strokes);
         }
      }

      s.sanitize();
      return s;
   }

   public static String exportCode(CustomSpell s) {
      try {
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         DataOutputStream out = new DataOutputStream(bo);
         out.writeByte(1);
         CustomSpell c = s.copyWithoutDrawings();
         c.author = "";
         writeSpellBody(out, c);
         int nd = Math.min(s.drawings.size(), 3);
         out.writeByte(nd);

         for (int d = 0; d < nd; d++) {
            double[][] strokes = thin((double[][])s.drawings.get(d), 48);
            out.writeByte(strokes.length);

            for (double[] st : strokes) {
               out.writeByte(st.length / 2);

               for (double v : st) {
                  out.writeByte((int)Math.round(Math.max(0.0, Math.min(1.0, v)) * 255.0));
               }
            }
         }

         byte[] raw = bo.toByteArray();
         Deflater def = new Deflater(9, true);
         def.setInput(raw);
         def.finish();
         byte[] buf = new byte[raw.length + 64];
         int n = def.deflate(buf);
         def.end();
         byte[] packed = new byte[n];
         System.arraycopy(buf, 0, packed, 0, n);
         return "DM-" + Base64.getUrlEncoder().withoutPadding().encodeToString(packed);
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static CustomSpell importCode(String text) {
      if (text == null) {
         return null;
      }

      int at = text.indexOf("DM-");
      int old = text.indexOf("DM2-");
      int start;
      if (at < 0 || old >= 0 && at >= old) {
         if (old < 0) {
            return null;
         }

         start = old + "DM2-".length();
      } else {
         start = at + "DM-".length();
      }

      StringBuilder b = new StringBuilder();

      for (int i = start; i < text.length() && b.length() < 8000; i++) {
         char c = text.charAt(i);
         if ((c < 'A' || c > 'Z') && (c < 'a' || c > 'z') && (c < '0' || c > '9') && c != '-' && c != '_') {
            if (c != '\n' && c != '\r') {
               break;
            }
         } else {
            b.append(c);
         }
      }

      try {
         byte[] packed = Base64.getUrlDecoder().decode(b.toString());
         Inflater inf = new Inflater(true);
         inf.setInput(packed);
         ByteArrayOutputStream bo = new ByteArrayOutputStream();
         byte[] buf = new byte[1024];

         while (!inf.finished()) {
            int n = inf.inflate(buf);
            if (n == 0 && (inf.needsInput() || inf.needsDictionary())) {
               break;
            }

            bo.write(buf, 0, n);
            if (bo.size() > 64000) {
               throw new IOException("too large");
            }
         }

         inf.end();
         DataInputStream in = new DataInputStream(new ByteArrayInputStream(bo.toByteArray()));
         if (in.readUnsignedByte() != 1) {
            return null;
         }

         CustomSpell s = readSpellBody(in);
         int nd = in.readUnsignedByte();
         if (nd > 3) {
            return null;
         }

         for (int d = 0; d < nd; d++) {
            int ns = in.readUnsignedByte();
            if (ns > 8) {
               return null;
            }

            double[][] strokes = new double[ns][];

            for (int k = 0; k < ns; k++) {
               int np = in.readUnsignedByte();
               double[] st = new double[np * 2];

               for (int i = 0; i < st.length; i++) {
                  st[i] = in.readUnsignedByte() / 255.0;
               }

               strokes[k] = st;
            }

            s.drawings.add(strokes);
         }

         s.author = "";
         s.sanitize();
         return s.drawings.isEmpty() ? null : s;
      } catch (IOException | DataFormatException | IllegalArgumentException e) {
         return null;
      }
   }

   private static double[][] thin(double[][] strokes, int max) {
      int total = 0;

      for (double[] st : strokes) {
         total += st.length / 2;
      }

      if (total <= max) {
         return strokes;
      }

      double[] lens = new double[strokes.length];
      double all = 0.0;

      for (int k = 0; k < strokes.length; k++) {
         double[] st = strokes[k];

         for (int i = 2; i < st.length; i += 2) {
            lens[k] += Math.hypot(st[i] - st[i - 2], st[i + 1] - st[i - 1]);
         }

         all += lens[k];
      }

      List<double[]> out = new ArrayList();

      for (int k = 0; k < strokes.length; k++) {
         int n = (int)Math.max(2L, Math.round(all > 0.0 ? lens[k] / all * max : (double)max / strokes.length));
         out.add(resampleFlat(strokes[k], Math.min(n, strokes[k].length / 2)));
      }

      return (double[][])out.toArray(new double[0][]);
   }

   private static double[] resampleFlat(double[] st, int n) {
      int pts = st.length / 2;
      if (n < pts && n >= 2) {
         double[] out = new double[n * 2];

         for (int i = 0; i < n; i++) {
            double t = (double)(i * (pts - 1)) / (n - 1);
            int a = (int)Math.floor(t);
            int b2 = Math.min(pts - 1, a + 1);
            double f = t - a;
            out[i * 2] = st[a * 2] + (st[b2 * 2] - st[a * 2]) * f;
            out[i * 2 + 1] = st[a * 2 + 1] + (st[b2 * 2 + 1] - st[a * 2 + 1]) * f;
         }

         return out;
      } else {
         return st;
      }
   }

   public static String toJson(List<CustomSpell> spells) {
      StringBuilder b = new StringBuilder();
      b.append("{\n  \"format\": ").append(2).append(",\n  \"spells\": [");

      for (int i = 0; i < spells.size(); i++) {
         CustomSpell s = (CustomSpell)spells.get(i);
         b.append(i == 0 ? "\n" : ",\n");
         b.append("    {\n");
         b.append("      \"id\": ").append(quote(s.id)).append(",\n");
         b.append("      \"name\": ").append(quote(s.name)).append(",\n");
         if (s.author != null && !s.author.isEmpty()) {
            b.append("      \"sharedBy\": ").append(quote(s.author)).append(",\n");
         }

         b.append("      \"delivery\": ").append(quote(s.delivery.id())).append(",\n");
         b.append("      \"effects\": [");

         for (int k = 0; k < s.parts.size(); k++) {
            b.append(k == 0 ? "\n        " : ",\n        ").append(partJson((SpellPart)s.parts.get(k)));
         }

         b.append(s.parts.isEmpty() ? "],\n" : "\n      ],\n");
         b.append("      \"modifiers\": { \"power\": ")
            .append(s.power)
            .append(", \"radius\": ")
            .append(s.radius)
            .append(", \"duration\": ")
            .append(s.duration)
            .append(", \"range\": ")
            .append(s.range)
            .append(", \"speed\": ")
            .append(s.speed)
            .append(", \"multishot\": ")
            .append(s.multishot)
            .append(", \"spread\": ")
            .append(s.spread)
            .append(", \"repeat\": ")
            .append(s.repeat)
            .append(", \"delay\": ")
            .append(s.delay)
            .append(" },\n");
         b.append("      \"look\": { \"color\": ")
            .append(quote(String.format(Locale.ROOT, "#%06X", new Object[]{s.color & 16777215})))
            .append(", \"particle\": ")
            .append(quote(s.particle))
            .append(", \"castSound\": ")
            .append(quote(s.castSound))
            .append(", \"impactSound\": ")
            .append(quote(s.impactSound))
            .append(" },\n");
         b.append("      \"drawings\": [");

         for (int d = 0; d < s.drawings.size(); d++) {
            b.append(d == 0 ? "\n        [" : ",\n        [");
            double[][] strokes = (double[][])s.drawings.get(d);

            for (int k = 0; k < strokes.length; k++) {
               if (k > 0) {
                  b.append(", ");
               }

               b.append('[');

               for (int p = 0; p < strokes[k].length; p++) {
                  if (p > 0) {
                     b.append(',');
                  }

                  b.append(num(strokes[k][p]));
               }

               b.append(']');
            }

            b.append(']');
         }

         b.append(s.drawings.isEmpty() ? "]\n" : "\n      ]\n");
         b.append("    }");
      }

      b.append(spells.isEmpty() ? "]\n}\n" : "\n  ]\n}\n");
      return b.toString();
   }

   private static String partJson(SpellPart p) {
      StringBuilder b = new StringBuilder("{ \"type\": ").append(quote(p.type.id()));
      if (p.type.usesFrom()) {
         b.append(", \"from\": ").append(quote(p.from.isEmpty() ? "any" : p.from));
      }

      if (p.type.idKey != null) {
         b.append(", ").append(quote(p.type.idKey)).append(": ").append(quote(p.id));
      }

      if (p.type.modeKey != null) {
         b.append(", ").append(quote(p.type.modeKey)).append(": ").append(quote(p.type.modeName(p.mode)));
      }

      if (p.type.levelKey != null) {
         b.append(", ").append(quote(p.type.levelKey)).append(": ").append(p.level);
      }

      if (p.type.usesSeconds) {
         b.append(", \"seconds\": ").append(p.seconds);
      }

      if (p.type.usesPermanent) {
         b.append(", \"permanent\": ").append(p.permanent);
      }

      return b.append(" }").toString();
   }

   private static SpellPart partFromJson(Map<?, ?> m) {
      PartType t = PartType.byId(str(m.get("type")));
      if (t == null) {
         return null;
      }

      SpellPart p = SpellPart.of(t);
      if (t.idKey != null) {
         p.id = str(m.get(t.idKey));
      }

      if (t.usesFrom()) {
         String f = str(m.get("from"));
         p.from = "any".equals(f) ? "" : f;
      }

      if (t.modeKey != null) {
         p.mode = t.modeIndex(str(m.get(t.modeKey)));
      }

      if (t.levelKey != null) {
         p.level = (int)dbl(m.get(t.levelKey), t.levelDefault);
      }

      if (t.usesSeconds) {
         p.seconds = (int)dbl(m.get("seconds"), t.secondsDefault);
      }

      if (t.usesPermanent) {
         p.permanent = Boolean.TRUE.equals(m.get("permanent"));
      }

      return p;
   }

   public static List<CustomSpell> fromJson(String json) {
      Object root = new CustomSpellCodec.Json(json).parse();
      List<CustomSpell> out = new ArrayList();
      if (!(root instanceof Map)) {
         return out;
      }

      Object list = ((Map)root).get("spells");
      if (!(list instanceof List)) {
         return out;
      }

      for (Object o : (List)list) {
         if (o instanceof Map<?, ?> m) {
            try {
               CustomSpell s = m.containsKey("effects") ? spellV2(m) : spellV1(m);
               if (s != null) {
                  s.drawings = drawingsFromJson(m.get("drawings"));
                  s.sanitize();
                  if (!s.drawings.isEmpty()) {
                     out.add(s);
                     if (out.size() >= 32) {
                        break;
                     }
                  }
               }
            } catch (RuntimeException var8) {
            }
         }
      }

      return out;
   }

   private static CustomSpell spellV2(Map<?, ?> m) {
      CustomSpell s = new CustomSpell();
      if (m.get("id") instanceof String) {
         s.id = (String)m.get("id");
      }

      s.name = str(m.get("name"));
      s.author = str(m.get("sharedBy"));
      s.delivery = CustomDelivery.byId(str(m.get("delivery")));
      if (s.delivery == null) {
         return null;
      }

      Object effects = m.get("effects");
      if (effects instanceof List) {
         for (Object e : (List)effects) {
            if (e instanceof Map) {
               SpellPart p = partFromJson((Map<?, ?>)e);
               if (p != null) {
                  s.parts.add(p);
               }
            }
         }
      }

      if (m.get("modifiers") instanceof Map<?, ?> md) {
         s.power = (int)dbl(md.get("power"), 5.0);
         s.radius = (int)dbl(md.get("radius"), 4.0);
         s.duration = (int)dbl(md.get("duration"), 10.0);
         s.range = (int)dbl(md.get("range"), 24.0);
         s.speed = (int)dbl(md.get("speed"), 5.0);
         s.multishot = (int)dbl(md.get("multishot"), 1.0);
         s.spread = (int)dbl(md.get("spread"), 10.0);
         s.repeat = (int)dbl(md.get("repeat"), 0.0);
         s.delay = (int)dbl(md.get("delay"), 0.0);
      }

      if (m.get("look") instanceof Map<?, ?> lk) {
         s.color = parseColor(lk.get("color"), s.color);
         s.particle = str(lk.get("particle"));
         s.castSound = str(lk.get("castSound"));
         s.impactSound = str(lk.get("impactSound"));
      }

      return s;
   }

   private static CustomSpell spellV1(Map<?, ?> m) {
      CustomEffect effect = CustomEffect.byId(str(m.get("effect")));
      CustomDelivery delivery = CustomDelivery.byId(str(m.get("delivery")));
      if (effect != null && delivery != null) {
         CustomSpell s = new CustomSpell();
         if (m.get("id") instanceof String) {
            s.id = (String)m.get("id");
         }

         s.name = str(m.get("name"));
         s.author = str(m.get("sharedBy"));
         s.delivery = delivery;
         s.power = (int)dbl(m.get("power"), 5.0);
         s.radius = (int)dbl(m.get("radius"), 4.0);
         s.duration = (int)dbl(m.get("duration"), 10.0);
         s.range = (int)dbl(m.get("range"), 24.0);
         s.color = parseColor(m.get("color"), effect.color());
         s.parts.addAll(convertV1(effect, delivery, CustomSpell.clamp(s.power, 1, 10), CustomSpell.clamp(s.duration, 1, 60)));
         return s;
      } else {
         return null;
      }
   }

   public static List<SpellPart> convertV1(CustomEffect effect, CustomDelivery delivery, int power, int duration) {
      List<SpellPart> parts = new ArrayList();
      boolean self = delivery == CustomDelivery.SELF;
      int amp = Math.max(1, Math.min(3, 1 + (power - 1) / 4));
      switch (effect) {
         case FIRE:
            if (self) {
               parts.add(status("minecraft:fire_resistance", 1, duration, 1));
            } else {
               parts.add(mode(PartType.ELEMENTAL, 0));
            }
            break;
         case ICE:
            if (self) {
               parts.add(status("minecraft:resistance", amp, duration, 1));
            } else {
               parts.add(mode(PartType.ELEMENTAL, 1));
            }
            break;
         case LIGHTNING:
            if (self) {
               parts.add(status("minecraft:speed", amp, duration, 1));
            } else {
               parts.add(mode(PartType.ELEMENTAL, 2));
            }
            break;
         case DAMAGE:
            if (self) {
               parts.add(status("minecraft:strength", amp, duration, 1));
            } else {
               parts.add(mode(PartType.DAMAGE, 0));
            }
            break;
         case HEAL:
            parts.add(mode(PartType.UTILITY, 0));
            break;
         case PUSH:
            parts.add(mode(PartType.MOVEMENT, self ? 5 : 0));
            break;
         case PULL:
            parts.add(mode(PartType.MOVEMENT, 1));
            break;
         case TELEPORT:
            parts.add(mode(PartType.MOVEMENT, 3));
            break;
         case LIGHT:
            parts.add(mode(PartType.UTILITY, 4));
            if (self) {
               parts.add(status("minecraft:night_vision", 1, Math.max(11, duration), 1));
            }
            break;
         case GROW:
            parts.add(mode(PartType.UTILITY, 3));
            break;
         case EXPLODE:
            SpellPart p = mode(PartType.ELEMENTAL, 3);
            p.level = Math.max(1, Math.min(6, 1 + power / 2));
            parts.add(p);
            break;
         case LEVITATE:
            parts.add(status("minecraft:levitation", amp, Math.min(duration, 20), self ? 1 : 0));
            break;
         case SHIELD:
            parts.add(mode(PartType.UTILITY, 9));
      }

      return parts;
   }

   private static SpellPart mode(PartType t, int mode) {
      SpellPart p = SpellPart.of(t);
      p.mode = mode;
      return p;
   }

   private static SpellPart status(String effect, int level, int seconds, int on) {
      SpellPart p = SpellPart.of(PartType.STATUS);
      p.id = effect;
      p.level = level;
      p.seconds = seconds;
      p.mode = on;
      return p;
   }

   private static List<double[][]> drawingsFromJson(Object ds) {
      List<double[][]> out = new ArrayList();
      if (!(ds instanceof List)) {
         return out;
      }

      for (Object d : (List)ds) {
         if (d instanceof List) {
            List<double[]> strokes = new ArrayList();

            for (Object st : (List)d) {
               if (st instanceof List<?> pts) {
                  double[] arr = new double[pts.size()];

                  for (int i = 0; i < arr.length; i++) {
                     arr[i] = dbl(pts.get(i), Double.NaN);
                  }

                  strokes.add(arr);
               }
            }

            out.add((double[][])strokes.toArray(new double[0][]));
         }
      }

      return out;
   }

   private static String str(Object o) {
      return o instanceof String ? (String)o : "";
   }

   private static double dbl(Object o, double def) {
      return o instanceof Number ? ((Number)o).doubleValue() : def;
   }

   private static int parseColor(Object o, int def) {
      if (o instanceof Number) {
         return ((Number)o).intValue() & 16777215;
      }

      if (o instanceof String) {
         String s = ((String)o).trim();
         if (s.startsWith("#")) {
            s = s.substring(1);
         }

         try {
            return Integer.parseInt(s, 16) & 16777215;
         } catch (NumberFormatException var4) {
         }
      }

      return def;
   }

   private static String num(double v) {
      long r = Math.round(v * 1000.0);
      return r % 1000L == 0L ? Long.toString(r / 1000L) : String.format(Locale.ROOT, "%.3f", new Object[]{r / 1000.0}).replaceAll("0+$", "");
   }

   static String quote(String s) {
      StringBuilder b = new StringBuilder("\"");

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         switch (c) {
            case '\t':
               b.append("\\t");
               break;
            case '\n':
               b.append("\\n");
               break;
            case '\r':
               b.append("\\r");
               break;
            case '"':
               b.append("\\\"");
               break;
            case '\\':
               b.append("\\\\");
               break;
            default:
               if (c < ' ') {
                  b.append(String.format(Locale.ROOT, "\\u%04x", new Object[]{Integer.valueOf(c)}));
               } else {
                  b.append(c);
               }
         }
      }

      return b.append('"').toString();
   }

   static final class Json {
      private final String s;
      private int i;

      Json(String s) {
         this.s = s;
      }

      Object parse() {
         Object v = this.value();
         this.ws();
         if (this.i != this.s.length()) {
            throw this.err("trailing characters");
         } else {
            return v;
         }
      }

      private RuntimeException err(String what) {
         return new IllegalArgumentException("JSON: " + what + " at " + this.i);
      }

      private void ws() {
         while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) {
            this.i++;
         }
      }

      private Object value() {
         this.ws();
         if (this.i >= this.s.length()) {
            throw this.err("unexpected end");
         } else {
            char c = this.s.charAt(this.i);
            if (c == '{') {
               return this.object();
            } else if (c == '[') {
               return this.array();
            } else if (c == '"') {
               return this.string();
            } else if (this.s.startsWith("true", this.i)) {
               this.i += 4;
               return Boolean.TRUE;
            } else if (this.s.startsWith("false", this.i)) {
               this.i += 5;
               return Boolean.FALSE;
            } else if (this.s.startsWith("null", this.i)) {
               this.i += 4;
               return null;
            } else {
               return this.number();
            }
         }
      }

      private Map<String, Object> object() {
         Map<String, Object> m = new LinkedHashMap();
         this.i++;
         this.ws();
         if (this.i < this.s.length() && this.s.charAt(this.i) == '}') {
            this.i++;
            return m;
         }

         while (true) {
            this.ws();
            if (this.i < this.s.length() && this.s.charAt(this.i) == '"') {
               String k = this.string();
               this.ws();
               if (this.i < this.s.length() && this.s.charAt(this.i) == ':') {
                  this.i++;
                  m.put(k, this.value());
                  this.ws();
                  if (this.i >= this.s.length()) {
                     throw this.err("unterminated object");
                  }

                  char c = this.s.charAt(this.i++);
                  if (c == '}') {
                     return m;
                  }

                  if (c != ',') {
                     throw this.err("expected ',' or '}'");
                  }
                  continue;
               }

               throw this.err("expected ':'");
            }

            throw this.err("expected key");
         }
      }

      private List<Object> array() {
         List<Object> l = new ArrayList();
         this.i++;
         this.ws();
         if (this.i < this.s.length() && this.s.charAt(this.i) == ']') {
            this.i++;
            return l;
         }

         char c;
         do {
            l.add(this.value());
            this.ws();
            if (this.i >= this.s.length()) {
               throw this.err("unterminated array");
            }

            c = this.s.charAt(this.i++);
            if (c == ']') {
               return l;
            }
         } while (c == ',');

         throw this.err("expected ',' or ']'");
      }

      private String string() {
         StringBuilder b = new StringBuilder();
         this.i++;

         while (this.i < this.s.length()) {
            char c = this.s.charAt(this.i++);
            if (c == '"') {
               return b.toString();
            }

            if (c != '\\') {
               b.append(c);
            } else {
               if (this.i >= this.s.length()) {
                  throw this.err("bad escape");
               }

               char e = this.s.charAt(this.i++);
               switch (e) {
                  case 'b':
                     b.append('\b');
                     break;
                  case 'c':
                  case 'd':
                  case 'e':
                  case 'g':
                  case 'h':
                  case 'i':
                  case 'j':
                  case 'k':
                  case 'l':
                  case 'm':
                  case 'o':
                  case 'p':
                  case 'q':
                  case 's':
                  default:
                     b.append(e);
                     break;
                  case 'f':
                     b.append('\f');
                     break;
                  case 'n':
                     b.append('\n');
                     break;
                  case 'r':
                     b.append('\r');
                     break;
                  case 't':
                     b.append('\t');
                     break;
                  case 'u':
                     if (this.i + 4 > this.s.length()) {
                        throw this.err("bad \\u escape");
                     }

                     b.append((char)Integer.parseInt(this.s.substring(this.i, this.i + 4), 16));
                     this.i += 4;
               }
            }
         }

         throw this.err("unterminated string");
      }

      private Double number() {
         int start = this.i;

         while (this.i < this.s.length() && "+-0123456789.eE".indexOf(this.s.charAt(this.i)) >= 0) {
            this.i++;
         }

         if (start == this.i) {
            throw this.err("unexpected character '" + this.s.charAt(this.i) + "'");
         } else {
            return Double.parseDouble(this.s.substring(start, this.i));
         }
      }
   }

   public static final class Message {
      public int type;
      public int total;
      public int offset;
      public List<CustomSpell> spells;
      public CustomSpell spell;
      public int scope;
      public CustomLimits limits;
      public String from;
      public String hash;
      public byte[] data;
      public double x;
      public double y;
      public double z;
      public float volume;
      public float pitch;
   }
}
