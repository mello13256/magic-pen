package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.CustomAudio.BadSound;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec;
import com.avisnetwork.glyphmagic.custom.SoundIds;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec.Message;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import com.avisnetwork.glyphmagic.platform.Platform;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class MySounds {
   public static final String FOLDER = "sounds";
   private static List<MySounds.Entry> entries = new ArrayList();
   private static long scannedNanos;
   private static final Map<String, MySounds.Entry> PREVIOUS = new HashMap();
   private static final LinkedHashMap<String, byte[]> RECEIVED = new LinkedHashMap(16, 0.75F, true);
   private static long receivedBytes;
   private static final long RECEIVED_MAX = 50331648L;
   private static final Map<String, ByteArrayOutputStream> INCOMING = new HashMap();
   private static final Set<String> SENT = new HashSet();

   private MySounds() {
   }

   public static File folder() {
      return new File(new File(Minecraft.getInstance().gameDirectory, "drawnmagic"), "sounds");
   }

   private static boolean soundFile(String fileName) {
      String n = fileName.toLowerCase(Locale.ROOT);
      return n.endsWith(".ogg") || n.endsWith(".wav");
   }

   private static String baseName(String fileName) {
      int dot = fileName.lastIndexOf(46);
      return dot > 0 ? fileName.substring(0, dot) : fileName;
   }

   public static List<MySounds.Entry> list() {
      long now = System.nanoTime();
      if (scannedNanos != 0L && now - scannedNanos < 2000000000L) {
         return entries;
      }

      scannedNanos = now;
      File[] files = folder().listFiles();
      List<MySounds.Entry> out = new ArrayList();
      if (files != null) {
         List<File> sorted = new ArrayList();

         for (File f : files) {
            if (f.isFile() && soundFile(f.getName()) && f.length() > 0L && f.length() <= 1048576L) {
               sorted.add(f);
            }
         }

         sorted.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
         Set<String> names = new HashSet();

         for (File f : sorted) {
            String name = SoundIds.cleanName(baseName(f.getName()));
            if (!name.isEmpty() && names.add(name)) {
               MySounds.Entry old = (MySounds.Entry)PREVIOUS.get(name);
               MySounds.Entry e = new MySounds.Entry(name, f);
               if (old != null && old.file.equals(f) && old.size == e.size && old.modified == e.modified) {
                  e = old;
               } else if (old != null && old.hash != null) {
                  CustomAudio.forget(old.hash);
               }

               out.add(e);
               if (out.size() >= 50) {
                  break;
               }
            }
         }
      }

      PREVIOUS.clear();

      for (MySounds.Entry e : out) {
         PREVIOUS.put(e.name, e);
      }

      entries = Collections.unmodifiableList(out);
      return entries;
   }

   public static void rescan() {
      scannedNanos = 0L;
   }

   public static MySounds.Entry byName(String name) {
      for (MySounds.Entry e : list()) {
         if (e.name.equals(name)) {
            return e;
         }
      }

      return null;
   }

   public static MySounds.Entry byHash(String hash) {
      for (MySounds.Entry e : list()) {
         if (hash.equals(e.hash())) {
            return e;
         }
      }

      return null;
   }

   public static boolean exists(String id) {
      return SoundIds.isLocal(id) && byName(SoundIds.name(id)) != null;
   }

   public static MySounds.Added add(File src) {
      String n = src.getName().toLowerCase(Locale.ROOT);
      if (!soundFile(n)) {
         return fail("custom.glyphmagic.sound.wrong_type");
      }

      if (!src.isFile()) {
         return fail("custom.glyphmagic.sound.unreadable");
      }

      if (src.length() > 1048576L) {
         return fail("custom.glyphmagic.sound.too_big");
      }

      rescan();
      if (list().size() >= 50) {
         return fail("custom.glyphmagic.sound.too_many", 50);
      }

      byte[] data;
      try {
         data = Files.readAllBytes(src.toPath());
      } catch (IOException e) {
         return fail("custom.glyphmagic.sound.unreadable");
      }

      try {
         CustomAudio.decode(data, 10.0);
      } catch (BadSound e) {
         if ("too long".equals(e.getMessage())) {
            return fail("custom.glyphmagic.sound.too_long", 10);
         }

         GlyphMagic.LOGGER.info("Sound {} was not added: {}", src, e.getMessage());
         return fail("custom.glyphmagic.sound.unreadable");
      } catch (Throwable t) {
         GlyphMagic.LOGGER.warn("Sound {} could not be decoded: {}", src, t.toString());
         return fail("custom.glyphmagic.sound.unreadable");
      }

      String hash = SoundIds.hashOf(data);

      for (MySounds.Entry e : list()) {
         if (hash.equals(e.hash())) {
            return new MySounds.Added(Mc.tr("custom.glyphmagic.sound.already", e.name), e.id());
         }
      }

      String base = SoundIds.cleanName(baseName(src.getName()));
      if (base.isEmpty()) {
         base = "sound";
      }

      String ext = n.substring(n.lastIndexOf(46));
      File dir = folder();
      String name = base;

      for (int i = 2; byName(name) != null || new File(dir, name + ".ogg").exists() || new File(dir, name + ".wav").exists(); i++) {
         name = base + "_" + i;
      }

      try {
         Files.createDirectories(dir.toPath(), new FileAttribute[0]);
         Files.write(new File(dir, name + ext).toPath(), data, new OpenOption[0]);
      } catch (IOException e) {
         GlyphMagic.LOGGER.error("Could not copy {} into {}: {}", new Object[]{src, dir, e.toString()});
         return fail("custom.glyphmagic.sound.unreadable");
      }

      rescan();
      return new MySounds.Added(Mc.tr("custom.glyphmagic.sound.added", name), SoundIds.local(name));
   }

   private static MySounds.Added fail(String key, Object... args) {
      return new MySounds.Added(Mc.tr(key, args), null);
   }

   public static void pickAndAdd(Consumer<MySounds.Added> done) {
      Minecraft mc = Minecraft.getInstance();
      File dir = folder();

      try {
         Files.createDirectories(dir.toPath(), new FileAttribute[0]);
      } catch (IOException var4) {
      }

      FileDialogs.openSound(Mc.tr("custom.glyphmagic.sound.dialog_title").getString(), dir, path -> mc.execute(() -> {
         if (path == null) {
            done.accept(null);
         } else if (path.isEmpty()) {
            done.accept(fail("custom.glyphmagic.sound.no_dialog"));
         } else {
            done.accept(add(new File(path)));
         }
      }));
   }

   public static void openFolder() {
      File dir = folder();

      try {
         Files.createDirectories(dir.toPath(), new FileAttribute[0]);
         Util.getPlatform().openFile(dir);
      } catch (Exception e) {
         GlyphMagic.LOGGER.warn("Could not open {}: {}", dir, e.toString());
      }

      rescan();
   }

   public static void preview(String id) {
      MySounds.Entry e = SoundIds.isLocal(id) ? byName(SoundIds.name(id)) : null;
      if (e != null && e.hash() != null) {
         CustomAudio.stopAll();
         CustomAudio.play(e.hash(), CustomAudio.loaded(e.hash()) ? null : e.bytes(), false, 0.0, 0.0, 0.0, 1.0F, 1.0F);
      }
   }

   static void onServerMessage(Message m) {
      if (m.type != 3) {
         if (m.type == 4) {
            byte[] data = null;
            if (!CustomAudio.loaded(m.hash)) {
               data = (byte[])RECEIVED.get(m.hash);
               if (data == null) {
                  MySounds.Entry own = byHash(m.hash);
                  if (own != null) {
                     data = own.bytes();
                  }
               }

               if (data == null) {
                  return;
               }
            }

            CustomAudio.play(m.hash, data, true, m.x, m.y, m.z, m.volume, m.pitch);
         }
      } else {
         ByteArrayOutputStream b = (ByteArrayOutputStream)INCOMING.get(m.hash);
         if (m.offset == 0 || b == null) {
            b = new ByteArrayOutputStream(m.total);
            INCOMING.put(m.hash, b);
         }

         if (b.size() != m.offset) {
            INCOMING.remove(m.hash);
            return;
         }

         b.write(m.data, 0, m.data.length);
         if (b.size() < m.total) {
            return;
         }

         INCOMING.remove(m.hash);
         byte[] data = b.toByteArray();
         if (!SoundIds.hashOf(data).equals(m.hash) || RECEIVED.containsKey(m.hash)) {
            return;
         }

         RECEIVED.put(m.hash, data);
         receivedBytes += data.length;
         Iterator<java.util.Map.Entry<String, byte[]>> it = RECEIVED.entrySet().iterator();

         while (receivedBytes > 50331648L && it.hasNext()) {
            java.util.Map.Entry<String, byte[]> e = (java.util.Map.Entry<String, byte[]>)it.next();
            if (!((String)e.getKey()).equals(m.hash)) {
               receivedBytes = receivedBytes - ((byte[])e.getValue()).length;
               CustomAudio.forget((String)e.getKey());
               it.remove();
            }
         }
      }
   }

   static CustomSpell forServer(CustomSpell s) {
      String cast = hashedId(s.castSound);
      String impact = hashedId(s.impactSound);
      if (cast.equals(s.castSound) && impact.equals(s.impactSound)) {
         return s;
      }

      CustomSpell c = s.copy();
      c.castSound = cast;
      c.impactSound = impact;
      return c;
   }

   private static String hashedId(String id) {
      if (!SoundIds.isLocal(id)) {
         return id;
      }

      MySounds.Entry e = byName(SoundIds.name(id));
      String h = e == null ? null : e.hash();
      return h == null ? id : SoundIds.hashed(h);
   }

   static void sendFiles(Iterable<CustomSpell> spells) {
      CustomLimits limits = CustomSpellsClient.serverLimits();
      if (limits != null && limits.allowCustom && limits.allowCustomSounds) {
         for (CustomSpell s : spells) {
            sendFile(s.castSound, limits);
            sendFile(s.impactSound, limits);
         }
      }
   }

   private static void sendFile(String id, CustomLimits limits) {
      if (SoundIds.isLocal(id)) {
         MySounds.Entry e = byName(SoundIds.name(id));
         if (e != null) {
            String hash = e.hash();
            if (hash != null && !SENT.contains(hash) && SENT.size() < 50) {
               byte[] data = e.bytes();
               if (data != null && data.length <= limits.maxSoundBytes) {
                  SENT.add(hash);

                  for (byte[] piece : CustomSpellCodec.soundPieces(true, hash, data)) {
                     Platform.get().sendToServer(new ToServer(piece));
                  }
               }
            }
         }
      }
   }

   static boolean adopt(CustomSpell s) {
      boolean dropped = false;
      String c = adoptedId(s.castSound);
      String i = adoptedId(s.impactSound);
      if (!c.equals(s.castSound)) {
         dropped |= c.isEmpty();
         s.castSound = c;
      }

      if (!i.equals(s.impactSound)) {
         dropped |= i.isEmpty();
         s.impactSound = i;
      }

      return dropped;
   }

   private static String adoptedId(String id) {
      if (SoundIds.isHashed(id)) {
         MySounds.Entry e = byHash(SoundIds.hash(id));
         return e != null ? e.id() : "";
      } else if (SoundIds.isLocal(id)) {
         return exists(id) ? id : "";
      } else {
         return id;
      }
   }

   public static boolean lacksSound(CustomSpell s) {
      return lacks(s.castSound) || lacks(s.impactSound);
   }

   private static boolean lacks(String id) {
      return SoundIds.isHashed(id) ? byHash(SoundIds.hash(id)) == null : SoundIds.isLocal(id) && !exists(id);
   }

   static void onConnect() {
      SENT.clear();
   }

   static void onLogout() {
      SENT.clear();
      INCOMING.clear();
      CustomAudio.stopAll();
   }

   public static final class Added {
      public final Component message;
      public final String id;

      Added(Component message, String id) {
         this.message = message;
         this.id = id;
      }
   }

   public static final class Entry {
      public final String name;
      public final File file;
      final long size;
      final long modified;
      private String hash;

      Entry(String name, File file) {
         this.name = name;
         this.file = file;
         this.size = file.length();
         this.modified = file.lastModified();
      }

      public String id() {
         return SoundIds.local(this.name);
      }

      public String hash() {
         if (this.hash == null) {
            byte[] b = this.bytes();
            if (b != null) {
               this.hash = SoundIds.hashOf(b);
            }
         }

         return this.hash;
      }

      public byte[] bytes() {
         try {
            byte[] b = Files.readAllBytes(this.file.toPath());
            return b.length <= 1048576 ? b : null;
         } catch (IOException e) {
            return null;
         }
      }
   }
}
