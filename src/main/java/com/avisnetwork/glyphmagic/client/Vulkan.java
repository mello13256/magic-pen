package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.mojang.blaze3d.pipeline.RenderTarget;
import java.lang.reflect.Method;
import net.minecraftforge.fml.ModList;

/**
 * Convivio com o VulkanMod (o port de Forge). La a tela principal nao e um framebuffer do OpenGL, entao copiar a tela
 * passa pela funcao dele, achada por nome: o Glyph Magic nao depende do VulkanMod para compilar nem para rodar.
 */
final class Vulkan {
   static final boolean ON = ModList.get().isLoaded("vulkanmod");
   private static Method texture, image, blit;
   private static boolean broken;

   private Vulkan() {
   }

   /** Copia a tela principal para `to`. Devolve falso se nao deu: quem chamou desenha sem dobrar a imagem. */
   static boolean grab(RenderTarget to) {
      if (broken) {
         return false;
      }

      try {
         if (blit == null) {
            Class<?> t = Class.forName("net.vulkanmod.gl.VkGlTexture");
            texture = t.getMethod("getTexture", int.class);
            image = t.getMethod("getVulkanImage");
            for (Method m : Class.forName("net.vulkanmod.vulkan.texture.ImageUtil").getMethods()) {
               if (m.getName().equals("blitFramebuffer") && m.getParameterCount() == 9) {
                  blit = m;
               }
            }
         }

         Object img = image.invoke(texture.invoke(null, to.getColorTextureId()));
         blit.invoke(null, img, 0, 0, to.width, to.height, 0, 0, to.width, to.height);
         return true;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         broken = true;
         GlyphMagic.LOGGER.warn("Glyph Magic: esta versao do VulkanMod nao deixa copiar a tela; o buraco negro e as ondas saem sem dobrar a imagem", e);
         return false;
      }
   }
}
