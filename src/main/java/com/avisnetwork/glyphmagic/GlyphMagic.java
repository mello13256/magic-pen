package com.avisnetwork.glyphmagic;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class GlyphMagic {
   public static final String MODID = "glyphmagic";
   public static final Logger LOGGER = LogUtils.getLogger();

   private GlyphMagic() {
   }

   public static ResourceLocation id(String path) {
      return new ResourceLocation("glyphmagic", path);
   }
}
