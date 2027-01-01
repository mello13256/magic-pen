package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** O motor: recebe uma formula, chama o comportamento certo e cuida de tudo que ficou vivo. */
public final class Magic {
   static final List<Live> LIVE = new ArrayList<>();
   private static final List<Live> FRESH = new ArrayList<>();
   private static final Map<String, Consumer<Cast>> FORMS = new HashMap<>();
   private static int errors;

   private Magic() {
   }

   static void form(String id, Consumer<Cast> c) {
      FORMS.put(id, c);
   }

   static {
      Basics.register();
      Fusions.register();
      Novas.register();
      Works.register();
   }

   public static boolean has(String form) {
      return FORMS.containsKey(form);
   }

   public static int errors() {
      return errors;
   }

   public static int alive() {
      return LIVE.size() + FRESH.size();
   }

   /** Conjura e devolve se deu certo. */
   public static boolean cast(Cast c) {
      Consumer<Cast> f = FORMS.get(c.f.form);
      if (f == null) {
         return false;
      }

      int old = Fx.now;
      Fx.now = c.jade;
      try {
         if (c.repeat == 0) {
            flourish(c);
            Regalia.pulse(c.caster);
         }

         f.accept(c);
         if (c.failed == null) {
            if (c.repeat == 0) {
               Echoes.cast(c);
            }

            if (c.inf != null && !c.f.form.equals("FH") && !c.f.form.equals("RH")) {
               Touch.spark(c);
            }

            return true;
         }
      } catch (RuntimeException e) {
         error(c, e);
      } finally {
         Fx.now = old;
      }

      return false;
   }

   private static void flourish(Cast c) {
      Vec3 at = c.eye.add(c.look.scale(2.6));
      Rune r = c.f.main();
      new Fx(FxMsg.CIRCLE, at).to(c.look).size(0.55 + 0.16 * c.f.level()).p(2 + c.f.level()).color(c.f.c1(), c.f.c2()).life(8 + 2 * c.f.level()).send(c.level);
      switch (r) {
         case FOGO -> Fx.sound(c.level, c.eye, SoundEvents.FIRECHARGE_USE, 0.7, 1.2);
         case GELO -> Fx.sound(c.level, c.eye, SoundEvents.GLASS_PLACE, 1.0, 1.5);
         case RAIO -> Fx.sound(c.level, c.eye, SoundEvents.TRIDENT_THUNDER, 0.35, 1.8);
         case VENTO -> Fx.sound(c.level, c.eye, SoundEvents.ENDER_DRAGON_FLAP, 0.6, 1.6);
         case TERRA -> Fx.sound(c.level, c.eye, SoundEvents.DEEPSLATE_BREAK, 1.2, 0.6);
         case LUZ -> Fx.sound(c.level, c.eye, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6, 1.2);
         case SOMBRA -> Fx.sound(c.level, c.eye, SoundEvents.SOUL_ESCAPE, 2.0, 0.7);
         case ARCANO -> Fx.sound(c.level, c.eye, SoundEvents.ILLUSIONER_CAST_SPELL, 0.7, 1.3);
         case METAL -> Fx.sound(c.level, c.eye, SoundEvents.ARMOR_EQUIP_NETHERITE, 1.2, 1.3);
         case SANGUE -> Fx.sound(c.level, c.eye, SoundEvents.HONEY_BLOCK_SLIDE, 1.4, 0.6);
      }
   }

   static void error(Cast c, RuntimeException e) {
      errors++;
      GlyphMagic.LOGGER.error("Magia {} falhou", c.f.id, e);
   }

   static Live add(Live l) {
      FRESH.add(l);
      return l;
   }

   public static void tick() {
      LIVE.addAll(FRESH);
      FRESH.clear();
      for (Live l : new ArrayList<>(LIVE)) {
         Fx.now = l.cast.jade;
         if (!l.dead && (l.cast.caster.isRemoved() || l.cast.caster.level() != l.cast.level)) {
            l.dead = true;
         }

         if (!l.dead) {
            try {
               if (l.tick != null) {
                  l.tick.run(l);
               }
            } catch (RuntimeException e) {
               error(l.cast, e);
               l.dead = true;
            }

            if (++l.age >= l.life) {
               l.dead = true;
            }
         }

         if (l.dead) {
            LIVE.remove(l);
            try {
               l.close();
            } catch (RuntimeException e) {
               error(l.cast, e);
            }
         }
      }

      Fx.now = 0;
      Boons.tick();
      TimeStop.tick();
      Lasso.tick();
      Possession.tick();
      Summons.tick();
      Rewind.tick();
   }

   /** Apaga a magia do jogador que estiver mais perto da mira; all apaga todas. */
   public static int dismiss(LivingEntity who, boolean all) {
      List<Live> mine = new ArrayList<>(LIVE);
      mine.addAll(FRESH);
      mine.removeIf(l -> l.cast.caster != who || l.dead || !l.dismissable);
      if (!all && mine.size() > 1) {
         Vec3 eye = who.getEyePosition(), look = who.getLookAngle();
         Live best = null;
         double top = -2.0;
         for (Live l : mine) {
            double s = l.pos.subtract(eye).normalize().dot(look) + l.cast.serial * 1.0E-9;
            if (s > top) {
               top = s;
               best = l;
            }
         }

         Cast chosen = best.cast;
         mine.removeIf(l -> l.cast != chosen);
      }

      for (Live l : mine) {
         l.dead = true;
         l.end = l.cast.quiet.get(l);
         new Fx(FxMsg.BURST, l.pos).size(1.2).p(l.cast.f.main().style).color(l.cast.c1, l.cast.c2).life(20).send(l.cast.level);
      }

      int n = mine.size();
      if (all) {
         n += Summons.dismiss(who);
         if (who instanceof ServerPlayer p) {
            Possession.leave(p);
            Lasso.release(p);
         }
      }

      if (n > 0 && who.level() instanceof net.minecraft.server.level.ServerLevel s) {
         Fx.sound(s, who.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.0, 0.7);
      }

      return n;
   }

   public static void clear() {
      LIVE.addAll(FRESH);
      FRESH.clear();
      for (Live l : new ArrayList<>(LIVE)) {
         l.end = l.cast.quiet.get(l);
         l.close();
      }

      LIVE.clear();
      FRESH.clear();
      TimeStop.releaseAll();
      Possession.leaveAll();
      Lasso.clear();
      Summons.clear();
      Mirrors.clear();
      Links.clear();
      Echoes.clear();
      Rewind.clear();
      Touch.clear();
      Boons.clear();
      Regalia.clear();
      Marks.clear();
      Weave.clear();
      Works.clear();
   }

   public static double damage() {
      return Config.DAMAGE.get();
   }
}
