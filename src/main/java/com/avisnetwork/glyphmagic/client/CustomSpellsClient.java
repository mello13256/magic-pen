package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.CustomLimits;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec;
import com.avisnetwork.glyphmagic.custom.CustomSpellCodec.Message;
import com.avisnetwork.glyphmagic.network.CustomSpellPacket.ToServer;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.recognizer.GlyphTemplates;
import com.avisnetwork.glyphmagic.recognizer.PointCloudRecognizer;
import com.avisnetwork.glyphmagic.spell.Spell;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class CustomSpellsClient {
   public static final String FOLDER = "drawnmagic";
   public static final String FILE = "custom_spells_v2.json";
   public static final String OLD_FILE = "custom_spells.json";
   private static List<CustomSpell> spells;
   private static PointCloudRecognizer recognizer;
   private static CustomLimits serverLimits;
   private static final List<CustomSpellsClient.Offer> OFFERS = new ArrayList();

   private CustomSpellsClient() {
   }

   public static List<CustomSpell> spells() {
      load();
      return Collections.unmodifiableList(spells);
   }

   public static int count() {
      return spells().size();
   }

   public static boolean full() {
      return count() >= 32;
   }

   public static CustomSpell byId(String id) {
      for (CustomSpell s : spells()) {
         if (s.id.equals(id)) {
            return s;
         }
      }

      return null;
   }

   public static int indexOf(String id) {
      List<CustomSpell> l = spells();

      for (int i = 0; i < l.size(); i++) {
         if (((CustomSpell)l.get(i)).id.equals(id)) {
            return i;
         }
      }

      return -1;
   }

   public static CustomSpell byGlyph(String glyph) {
      return !CustomSpell.isCustomGlyph(glyph) ? null : byId(glyph.substring("custom:".length()));
   }

   public static void put(CustomSpell spell) {
      load();
      CustomSpell s = spell.copy();
      s.sanitize();
      int i = indexOf(s.id);
      if (i >= 0) {
         spells.set(i, s);
      } else {
         if (spells.size() >= 32) {
            return;
         }

         spells.add(s);
      }

      changed();
   }

   public static void delete(String id) {
      load();
      int i = indexOf(id);
      if (i >= 0) {
         spells.remove(i);
         changed();
      }
   }

   private static void changed() {
      recognizer = null;
      save();
      upload();
   }

   public static PointCloudRecognizer recognizer() {
      if (recognizer == null) {
         PointCloudRecognizer r = GlyphTemplates.buildRecognizer();

         for (CustomSpell s : spells()) {
            for (double[][] d : s.drawings) {
               r.addTemplate(s.glyphKey(), d);
            }
         }

         recognizer = r;
      }

      return recognizer;
   }

   public static Map<String, List<double[][]>> existingGlyphs(String excludeId) {
      Map<String, List<double[][]>> m = new LinkedHashMap(GlyphTemplates.GLYPHS);

      for (CustomSpell s : spells()) {
         if (!s.id.equals(excludeId) && !s.drawings.isEmpty()) {
            m.put(s.glyphKey(), s.drawings);
         }
      }

      return m;
   }

   public static Component glyphTitle(String glyph) {
      CustomSpell c = byGlyph(glyph);
      if (c != null) {
         return Mc.lit(c.name);
      }

      Spell s = Spell.byGlyph(glyph);
      return (Component)(s != null ? s.displayName() : Mc.lit(String.valueOf(glyph)));
   }

   public static int glyphColor(String glyph) {
      CustomSpell c = byGlyph(glyph);
      if (c != null) {
         return c.color;
      }

      Spell s = Spell.byGlyph(glyph);
      return s != null ? s.color() : 8947848;
   }

   public static CustomLimits serverLimits() {
      return serverLimits;
   }

   public static void onServerData(byte[] data) {
      Message m;
      try {
         m = CustomSpellCodec.readClientbound(data);
      } catch (Exception e) {
         GlyphMagic.LOGGER.warn("Ignored a malformed custom spell message from the server: {}", e.toString());
         return;
      }

      if (m.type == 3 || m.type == 4) {
         MySounds.onServerMessage(m);
      } else if (m.type == 1) {
         serverLimits = m.limits;
         MySounds.onConnect();
         upload();
      } else if (m.type == 2) {
         if (m.spell.drawings.isEmpty()) {
            return;
         }

         for (CustomSpellsClient.Offer o : OFFERS) {
            if (o.spell.id.equals(m.spell.id) && o.from.equals(m.from)) {
               return;
            }
         }

         if (OFFERS.size() >= 8) {
            OFFERS.remove(0);
         }

         m.spell.author = m.from;
         OFFERS.add(new CustomSpellsClient.Offer(m.from, m.spell, false));
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            ClientCompat.chat(
               mc.player,
               Mc.tr("message.glyphmagic.custom.offer", m.from, m.spell.name, GlyphKeys.SPELLBOOK.getTranslatedKeyMessage()).withStyle(ChatFormatting.LIGHT_PURPLE)
            );
         }
      }
   }

   public static void upload() {
      if (serverLimits != null && Minecraft.getInstance().getConnection() != null) {
         MySounds.sendFiles(spells());
         List<CustomSpell> out = new ArrayList();

         for (CustomSpell s : spells()) {
            out.add(MySounds.forServer(s));
         }

         for (byte[] part : CustomSpellCodec.upload(out)) {
            Platform.get().sendToServer(new ToServer(part));
         }
      }
   }

   public static boolean testCast(CustomSpell spell) {
      if (!connected()) {
         return false;
      }

      CustomSpell s = spell.copyWithoutDrawings();
      s.sanitize();
      MySounds.sendFiles(Collections.singletonList(s));
      Platform.get().sendToServer(new ToServer(CustomSpellCodec.test(MySounds.forServer(s))));
      return true;
   }

   public static String exportToClipboard(CustomSpell spell) {
      String code = CustomSpellCodec.exportCode(spell);
      Minecraft.getInstance().keyboardHandler.setClipboard(code);
      return code;
   }

   public static boolean importFromClipboard() {
      String text = Minecraft.getInstance().keyboardHandler.getClipboard();
      CustomSpell s = CustomSpellCodec.importCode(text);
      if (s == null) {
         return false;
      }

      OFFERS.removeIf(o -> o.imported);
      OFFERS.add(0, new CustomSpellsClient.Offer("", s, true));
      return true;
   }

   public static boolean connected() {
      return serverLimits != null && Minecraft.getInstance().getConnection() != null;
   }

   public static void share(CustomSpell spell, int scope) {
      if (connected()) {
         Platform.get().sendToServer(new ToServer(CustomSpellCodec.share(MySounds.forServer(spell), scope)));
      }
   }

   public static List<CustomSpellsClient.Offer> offers() {
      return OFFERS;
   }

   public static CustomSpellsClient.AcceptResult accept(CustomSpellsClient.Offer o) {
      OFFERS.remove(o);
      CustomSpell existing = byId(o.spell.id);
      if (existing == null && full()) {
         return CustomSpellsClient.AcceptResult.FULL;
      }

      CustomSpell s = o.spell.copy();
      s.author = o.imported ? "" : o.from;
      MySounds.adopt(s);
      put(s);
      return existing == null ? CustomSpellsClient.AcceptResult.ADDED : CustomSpellsClient.AcceptResult.UPDATED;
   }

   public static void decline(CustomSpellsClient.Offer o) {
      OFFERS.remove(o);
   }

   public static void onLogout() {
      serverLimits = null;
      MySounds.onLogout();
      OFFERS.removeIf(o -> !o.imported);
   }

   public static File file() {
      return new File(new File(Minecraft.getInstance().gameDirectory, "drawnmagic"), "custom_spells_v2.json");
   }

   private static void load() {
      if (spells == null) {
         spells = new ArrayList();
         File f = file();
         if (!f.isFile()) {
            convertOldFile();
         } else {
            try {
               String json = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
               spells.addAll(CustomSpellCodec.fromJson(json));
               GlyphMagic.LOGGER.info("Loaded {} custom spell(s) from {}", spells.size(), f);
            } catch (Exception e) {
               File backup = new File(f.getParentFile(), "custom_spells_v2.json.broken-" + System.currentTimeMillis());
               boolean moved = f.renameTo(backup);
               GlyphMagic.LOGGER
                  .error("Could not read {} ({}); {}", new Object[]{f, e.toString(), moved ? "it was renamed to " + backup.getName() : "it was left as it is"});
            }
         }
      }
   }

   private static void convertOldFile() {
      File old = new File(file().getParentFile(), "custom_spells.json");
      if (old.isFile()) {
         try {
            String json = new String(Files.readAllBytes(old.toPath()), StandardCharsets.UTF_8);
            spells.addAll(CustomSpellCodec.fromJson(json));
            GlyphMagic.LOGGER.info("Converted {} custom spell(s) from {} to the 1.2 format", spells.size(), old);
            if (!spells.isEmpty()) {
               save();
            }
         } catch (Exception e) {
            GlyphMagic.LOGGER.error("Could not convert {} ({}); it was left as it is", old, e.toString());
         }
      }
   }

   private static void save() {
      File f = file();

      try {
         Path dir = f.getParentFile().toPath();
         Files.createDirectories(dir, new FileAttribute[0]);
         Path tmp = dir.resolve("custom_spells_v2.json.tmp");
         Files.write(tmp, CustomSpellCodec.toJson(spells).getBytes(StandardCharsets.UTF_8), new OpenOption[0]);

         try {
            Files.move(tmp, f.toPath(), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, f.toPath(), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         }
      } catch (IOException e) {
         GlyphMagic.LOGGER.error("Could not save custom spells to {}: {}", f, e.toString());
      }
   }

   public enum AcceptResult {
      ADDED,
      UPDATED,
      FULL;
   }

   public static final class Offer {
      public final String from;
      public final CustomSpell spell;
      public final boolean imported;

      Offer(String from, CustomSpell spell, boolean imported) {
         this.from = from;
         this.spell = spell;
         this.imported = imported;
      }
   }
}
