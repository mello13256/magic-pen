package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import java.io.File;
import java.util.function.Consumer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

final class FileDialogs {
   private static volatile boolean open;

   private FileDialogs() {
   }

   static void openSound(String title, File folder, Consumer<String> done) {
      if (!open) {
         open = true;
         String start = folder.getAbsolutePath() + File.separator;
         String startPath = start.indexOf(39) < 0 && start.indexOf(34) < 0 ? start : "";
         Thread t = new Thread(() -> {
            String path;
            try {
               MemoryStack stack = MemoryStack.stackPush();

               try {
                  PointerBuffer filters = stack.mallocPointer(2);
                  filters.put(stack.UTF8("*.ogg"));
                  filters.put(stack.UTF8("*.wav"));
                  filters.flip();
                  path = TinyFileDialogs.tinyfd_openFileDialog(title.replace('\'', ' ').replace('"', ' '), startPath, filters, "Sounds (.ogg, .wav)", false);
               } catch (Throwable var8) {
                  if (stack != null) {
                     try {
                        stack.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (stack != null) {
                  stack.close();
               }
            } catch (Throwable e) {
               GlyphMagic.LOGGER.warn("Could not open the file picker: {}", e.toString());
               path = "";
            }

            open = false;
            done.accept(path);
         }, "Glyph Magic file picker");
         t.setDaemon(true);
         t.start();
      }
   }
}
