package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;

/** Janela para os testes olharem se o elemento extra agiu. */
public final class Probing {
   private Probing() {
   }

   public static void forget(String id) {
      Cast.SPICED.remove(id);
   }

   public static boolean spiced(String id) {
      return Cast.SPICED.contains(id);
   }

   /** Com que elemento sai uma magia conjurada agora, com o Coracao ligado. */
   public static Rune spice(LivingEntity who, String id) {
      return Works.charged(who) ? Works.spice(new Cast(who, Formula.of(id), who.getLookAngle(), 1.0)).inf : null;
   }

   /** As do Coracao ficam de fora: nelas o extra vai para a proxima magia, e isso tem teste proprio. */
   public static List<String> silent() {
      return Formula.all().stream().filter(f -> f.infusion != null && !f.form.equals("RH") && !Cast.SPICED.contains(f.id)).map(f -> f.id).toList();
   }
}
