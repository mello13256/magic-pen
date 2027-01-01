package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Os videozinhos das magias: uma folha com todos os quadros, mostrada um por vez. Foram filmados dentro do proprio jogo. */
final class Reel {
   private static final int COLS = 6, ROWS = 5, FRAMES = COLS * ROWS;
   private static final double FPS = 12;
   private static final Map<String, ResourceLocation> SHEETS = new HashMap<>();

   private Reel() {
   }

   private static ResourceLocation sheet(String form) {
      return SHEETS.computeIfAbsent(form, k -> {
         try (InputStream in = Reel.class.getResourceAsStream("/glyphmagic/paginas/" + k + ".jpg")) {
            if (in == null) {
               return GlyphMagic.id("nada");
            }

            BufferedImage b = ImageIO.read(in);
            NativeImage n = new NativeImage(b.getWidth(), b.getHeight(), false);
            for (int y = 0; y < b.getHeight(); y++) {
               for (int x = 0; x < b.getWidth(); x++) {
                  int c = b.getRGB(x, y);
                  n.setPixelRGBA(x, y, 0xFF000000 | (c & 0xFF) << 16 | c & 0xFF00 | c >> 16 & 0xFF);
               }
            }

            DynamicTexture t = new DynamicTexture(n);
            t.setFilter(true, false);
            ResourceLocation id = GlyphMagic.id("pagina_" + k.toLowerCase(java.util.Locale.ROOT));
            Minecraft.getInstance().getTextureManager().register(id, t);
            return id;
         } catch (Exception e) {
            GlyphMagic.LOGGER.warn("Nao deu para abrir o video de {}", k, e);
            return GlyphMagic.id("nada");
         }
      });
   }

   /** Solta as folhas da memoria de video ao fechar a tela. */
   static void drop() {
      SHEETS.values().forEach(id -> {
         if (!id.getPath().equals("nada")) {
            Minecraft.getInstance().getTextureManager().release(id);
         }
      });
      SHEETS.clear();
   }

   /** Desenha o video em looping. Falso se esta magia nao tiver um. */
   static boolean draw(GuiGraphics g, Formula f, double x, double y, double w, double h, double alpha) {
      if (SHEETS.size() > 12 && !SHEETS.containsKey(f.form)) {
         drop();
      }

      ResourceLocation id = sheet(f.form);
      if (id.getPath().equals("nada")) {
         return false;
      }

      int i = (int)(Fxs.time(0) * FPS) % FRAMES;
      g.fill((int)x - 2, (int)y - 2, (int)(x + w) + 2, (int)(y + h) + 2, (int)(alpha * 255) << 24 | 0x1A0E2C);
      g.renderOutline((int)x - 2, (int)y - 2, (int)w + 4, (int)h + 4, (int)(alpha * 255) << 24 | Dust.mix(f.c1(), 0xE8C27A, 0.4));
      RenderSystem.enableBlend();
      g.setColor(1, 1, 1, (float)alpha);
      // meio pixel para dentro: o filtro nao puxa o quadro vizinho
      int fw = 192, fh = 108;
      g.blit(id, (int)x, (int)y, (int)w, (int)h, i % COLS * fw + 1, i / COLS * fh + 1, fw - 2, fh - 2, COLS * fw, ROWS * fh);
      g.setColor(1, 1, 1, 1);
      return true;
   }
}
