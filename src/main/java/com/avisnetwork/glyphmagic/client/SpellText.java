package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.CustomDelivery;
import com.avisnetwork.glyphmagic.custom.CustomSpell;
import com.avisnetwork.glyphmagic.custom.OptionKind;
import com.avisnetwork.glyphmagic.custom.PartType;
import com.avisnetwork.glyphmagic.custom.SoundIds;
import com.avisnetwork.glyphmagic.custom.SpellPart;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class SpellText {
   private static final String[] ROMAN = new String[]{"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

   private SpellText() {
   }

   public static MutableComponent deliveryName(CustomDelivery d) {
      return Mc.tr("custom.glyphmagic.delivery." + d.id());
   }

   public static MutableComponent typeName(PartType t) {
      return Mc.tr("custom.glyphmagic.type." + t.id());
   }

   public static MutableComponent modeName(PartType t, int mode) {
      return Mc.tr("custom.glyphmagic.mode." + t.id() + "." + t.modeName(mode));
   }

   public static MutableComponent idName(OptionKind kind, String id, int variant) {
      if (id == null || id.isEmpty()) {
         return Mc.tr("custom.glyphmagic.choose").m_130940_(ChatFormatting.ITALIC);
      } else {
         return !SpellOptions.exists(kind, id) ? missingName(id).m_130940_(ChatFormatting.RED) : SpellOptions.name(kind, id, variant).m_6881_();
      }
   }

   public static MutableComponent part(CustomSpell s, SpellPart p, boolean asShot) {
      switch (p.type) {
         case SHOOT:
            return Mc.tr("custom.glyphmagic.part.shoot", s.multishot, idName(OptionKind.PROJECTILE, p.id, p.mode));
         case STATUS:
            String suffix = s.delivery != CustomDelivery.SELF && p.mode != 1 ? (p.mode == 2 ? ".both" : "") : ".self";
            return Mc.tr(
               "custom.glyphmagic.part.status" + suffix,
               idName(OptionKind.EFFECT, p.id, 0),
               ROMAN[Math.max(0, Math.min(ROMAN.length - 1, p.level - 1))],
               p.seconds
            );
         case SUMMON:
            return Mc.tr(
               p.mode == 0 ? "custom.glyphmagic.part.summon.ally" : "custom.glyphmagic.part.summon.hostile",
               p.level,
               idName(OptionKind.MOB, p.id, 0),
               p.seconds
            );
         case PLACE:
            return Mc.tr("custom.glyphmagic.part.place." + p.type.modeName(p.mode), idName(OptionKind.BLOCK, p.id, 0)).m_7220_(permanence(p));
         case TRANSFORM:
            return Mc.tr(
                  "custom.glyphmagic.part.transform",
                  p.from.isEmpty() ? Mc.tr("custom.glyphmagic.any_block") : idName(OptionKind.BLOCK, p.from, 0),
                  idName(OptionKind.BLOCK, p.id, 0)
               )
               .m_7220_(permanence(p));
         case DAMAGE:
            return Mc.tr("custom.glyphmagic.part.damage." + p.type.modeName(p.mode), hearts(1.5F * s.power));
         case ELEMENTAL:
            if (p.mode == 3) {
               return Mc.tr("custom.glyphmagic.part.elemental.explosion", p.level);
            }

            return Mc.tr("custom.glyphmagic.part.elemental." + p.type.modeName(p.mode));
         case MOVEMENT:
            boolean self = s.delivery == CustomDelivery.SELF && (p.mode == 0 || p.mode == 1 || p.mode == 2);
            boolean scatter = p.mode == 3 && (s.delivery == CustomDelivery.AREA || s.delivery == CustomDelivery.RING || s.delivery == CustomDelivery.CONE);
            boolean forward = p.mode == 3 && s.delivery == CustomDelivery.SELF;
            String k = scatter ? "scatter" : (forward ? "teleport_forward" : (self ? "self." : "") + p.type.modeName(p.mode));
            return Mc.tr("custom.glyphmagic.part.movement." + k);
         case UTILITY:
            return Mc.tr("custom.glyphmagic.part.utility." + p.type.modeName(p.mode));
         case WORLD:
            return Mc.tr("custom.glyphmagic.part.world." + p.type.modeName(p.mode));
         default:
            return Mc.lit(p.type.id());
      }
   }

   private static MutableComponent permanence(SpellPart p) {
      return Mc.tr(p.permanent ? "custom.glyphmagic.permanent_suffix" : "custom.glyphmagic.temporary_suffix");
   }

   private static String hearts(float damage) {
      float h = damage / 2.0F;
      return (h == (int)h ? Integer.toString((int)h) : String.format(Locale.ROOT, "%.1f", new Object[]{h})) + "❤";
   }

   public static MutableComponent summary(CustomSpell s) {
      SpellPart shoot = s.shootPart();
      boolean carried = shoot != null && (s.delivery == CustomDelivery.PROJECTILE || s.delivery == CustomDelivery.RAIN);
      List<MutableComponent> phrases = new ArrayList();

      for (SpellPart p : s.parts) {
         if ((!carried || p != shoot) && (p.type != PartType.SHOOT || !p.id.isEmpty())) {
            phrases.add(part(s, p, true));
         }
      }

      MutableComponent list = join(phrases);
      boolean none = phrases.isEmpty();
      MutableComponent out;
      switch (s.delivery) {
         case PROJECTILE:
            out = carried
               ? Mc.tr("custom.glyphmagic.sum.projectile_shoot", s.multishot, idName(OptionKind.PROJECTILE, shoot.id, shoot.mode))
               : Mc.tr("custom.glyphmagic.sum.projectile", s.multishot);
            if (!none) {
               out.m_130946_(" ").m_7220_(Mc.tr("custom.glyphmagic.sum.on_hit", list));
            }
            break;
         case RAIN:
            int drops = Math.min(30, s.multishot * 3);
            out = carried
               ? Mc.tr("custom.glyphmagic.sum.rain_shoot", drops, idName(OptionKind.PROJECTILE, shoot.id, shoot.mode))
               : Mc.tr("custom.glyphmagic.sum.rain", drops);
            if (!none) {
               out.m_130946_(" ").m_7220_(Mc.tr("custom.glyphmagic.sum.each", list));
            }
            break;
         case AREA:
            out = Mc.tr("custom.glyphmagic.sum.area", s.radius, none ? nothing() : list);
            break;
         case RING:
            out = Mc.tr("custom.glyphmagic.sum.ring", Math.max(3, s.radius), none ? nothing() : list);
            break;
         default:
            out = Mc.tr("custom.glyphmagic.sum." + s.delivery.id(), none ? nothing() : list);
      }

      if (s.repeat > 0) {
         out.m_130946_(" ").m_7220_(Mc.tr("custom.glyphmagic.sum.repeat", s.repeat));
      }

      if (s.delay > 0) {
         out.m_130946_(" ").m_7220_(Mc.tr("custom.glyphmagic.sum.delay", s.delay));
      }

      return out;
   }

   private static MutableComponent nothing() {
      return Mc.tr("custom.glyphmagic.sum.nothing");
   }

   private static MutableComponent join(List<MutableComponent> parts) {
      MutableComponent out = Mc.lit("");

      for (int i = 0; i < parts.size(); i++) {
         if (i > 0) {
            out.m_130946_(", ");
         }

         out.m_7220_((Component)parts.get(i));
      }

      return out;
   }

   public static MutableComponent details(CustomSpell s) {
      MutableComponent out = Mc.tr("custom.glyphmagic.details", s.power, s.radius, s.duration, s.range);
      if (s.multishot > 1) {
         out.m_130946_(" · ").m_7220_(Mc.tr("custom.glyphmagic.details.multishot", s.multishot, s.spread));
      }

      if (s.speed != 5) {
         out.m_130946_(" · ").m_7220_(Mc.tr("custom.glyphmagic.details.speed", s.speed));
      }

      if (s.repeat > 0) {
         out.m_130946_(" · ").m_7220_(Mc.tr("custom.glyphmagic.details.repeat", s.repeat));
      }

      if (s.delay > 0) {
         out.m_130946_(" · ").m_7220_(Mc.tr("custom.glyphmagic.details.delay", s.delay));
      }

      return out;
   }

   public static List<String> missing(CustomSpell s) {
      List<String> out = new ArrayList();

      for (SpellPart p : s.parts) {
         if (p.type.registry != null && !p.id.isEmpty() && !SpellOptions.exists(p.type.registry, p.id)) {
            out.add(p.id);
         }

         if (p.type.usesFrom() && !p.from.isEmpty() && !SpellOptions.exists(OptionKind.BLOCK, p.from)) {
            out.add(p.from);
         }
      }

      if (!s.particle.isEmpty() && !SpellOptions.exists(OptionKind.PARTICLE, s.particle)) {
         out.add(s.particle);
      }

      if (!s.castSound.isEmpty() && !SpellOptions.exists(OptionKind.SOUND, s.castSound)) {
         out.add(s.castSound);
      }

      if (!s.impactSound.isEmpty() && !SpellOptions.exists(OptionKind.SOUND, s.impactSound)) {
         out.add(s.impactSound);
      }

      return out;
   }

   public static MutableComponent missingName(String id) {
      if (SoundIds.isCustom(id)) {
         return Mc.tr("custom.glyphmagic.sound.not_included");
      }

      int c = id.indexOf(58);
      String mod = c > 0 ? id.substring(0, c) : "minecraft";
      return !SpellOptions.modInstalled(mod)
         ? Mc.tr("custom.glyphmagic.missing_mod", id, SpellOptions.modName(mod))
         : Mc.tr("custom.glyphmagic.missing_id", id);
   }

   public static Component missingLine(List<String> ids) {
      MutableComponent list = Mc.lit("");
      List<String> needs = new ArrayList();
      boolean first = true;

      for (String id : ids) {
         int c = id.indexOf(58);
         String mod = c > 0 ? id.substring(0, c) : "minecraft";
         if (!SoundIds.isCustom(id) && !SpellOptions.modInstalled(mod)) {
            String name = SpellOptions.modName(mod);
            if (!needs.contains(name)) {
               needs.add(name);
            }
         }

         if (!first) {
            list.m_130946_(", ");
         }

         first = false;
         list.m_7220_(missingName(id));
      }

      return !needs.isEmpty()
         ? Mc.tr("screen.glyphmagic.tome.missing_parts_needs", String.join(", ", needs), list).m_130940_(ChatFormatting.RED)
         : Mc.tr("screen.glyphmagic.tome.missing_parts", list).m_130940_(ChatFormatting.RED);
   }
}
