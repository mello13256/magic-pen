package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Recebe os pedidos, cobra a espera e toca os feiticos ativos a cada tick. */
public final class MagicEngine {
   private static final List<MagicCast> ACTIVE = new ArrayList<>();
   private static final List<Run> RUNS = new ArrayList<>();
   private static final Map<UUID, Map<Spell, Long>> READY_AT = new HashMap<>();
   private static int errors;

   private MagicEngine() {
   }

   /** Falhas internas desde que o servidor ligou (usado nos testes). */
   public static int errors() {
      return errors;
   }

   public static int active() {
      return ACTIVE.size() + RUNS.size();
   }

   public static void cast(ServerPlayer player, Formula formula, Vec3 look, Vec3 origin, float score) {
      ServerLevel level = player.serverLevel();
      long now = level.getServer().getTickCount();
      boolean free = player.isCreative() || Cores.insideOwnDomain(player);
      Map<Spell, Long> ready = READY_AT.computeIfAbsent(player.getUUID(), k -> new EnumMap<>(Spell.class));

      for (Spell s : formula.all()) {
         if (!GlyphConfig.isEnabled(s)) {
            Mc.actionBar(player, Mc.tr("message.glyphmagic.disabled", s.displayName()));
            SpellCaster.fizzle(level, origin);
            return;
         }

         long left = ready.getOrDefault(s, 0L) - now;
         if (!free && left > 0L) {
            Mc.actionBar(
               player, Mc.tr("message.glyphmagic.cooldown", s.displayName(), String.format(Locale.ROOT, "%.1f", left / 20.0)).withStyle(ChatFormatting.GRAY)
            );
            SpellCaster.fizzle(level, origin);
            return;
         }
      }

      if (!free) {
         for (Spell s : formula.all()) {
            ready.put(s, now + formula.cooldownTicks(s));
         }
      }

      // Desenho no limite do reconhecimento = 90% da forca; desenho perfeito = 120%.
      float precision = Float.isFinite(score) ? Math.max(0.0F, Math.min(1.0F, (score - 0.8F) / 0.17F)) : 0.0F;
      float power = 0.9F + 0.3F * precision + (Cores.insideOwnDomain(player) ? 0.25F : 0.0F);
      SpellCaster.burst(level, origin.add(look.scale(1.6)), Mc.dust(formula.color(), 0.7F), 14, 0.22, 0.02);
      if (formula.infusions().isEmpty()) {
         SpellCaster.sound(level, origin, SoundEvents.ILLUSIONER_CAST_SPELL, 0.8F, 1.3F);
      } else {
         SpellCaster.sound(level, origin, SoundEvents.EVOKER_PREPARE_ATTACK, 0.8F, 1.1F + 0.2F * formula.infusions().size());
      }

      if (!Traps.absorb(player, formula, power)) {
         Vec3 at = formula.core().onCaster() ? player.position() : Aim.point(player, level, look, 40.0);
         MagicCast c = launchAt(player, level, formula, at, look, power, null);
         Echoes.onCast(player, level, formula, at, look, power, c == null ? null : c.target);
      }
   }

   static void launchAt(ServerPlayer caster, ServerLevel level, Formula formula, Vec3 at, Vec3 look, float power) {
      launchAt(caster, level, formula, at, look, power, null);
   }

   /** Com um alvo indicado (nas repeticoes), o feitico persegue esse alvo em vez de mirar de novo. */
   static MagicCast launchAt(ServerPlayer caster, ServerLevel level, Formula formula, Vec3 at, Vec3 look, float power, LivingEntity prey) {
      if (formula.has(Spell.ARMADILHA)) {
         Traps.place(caster, level, at, formula.without(Spell.ARMADILHA), power);
         return null;
      }

      MagicCast c = new MagicCast(caster, level, formula, at, look, power);
      if (prey != null && prey.level() == level && c.canAffect(prey)) {
         c.target = prey;
         c.pos = prey.position();
      }

      guard(c, () -> {
         Cores.prepare(c);
         Infusions.start(c);
         Cores.start(c);
         Infusions.pulse(c);
         if (!c.done) {
            ACTIVE.add(c);
         }
      });
      return c;
   }

   /** Roda algo por alguns ticks, fora do ciclo de um feitico. */
   static void run(int ticks, IntConsumer each, Runnable end) {
      RUNS.add(new Run(ticks, each, end));
   }

   static void later(int ticks, Runnable action) {
      run(ticks, t -> {}, action);
   }

   static List<MagicCast> activeCasts() {
      return ACTIVE;
   }

   public static void tick() {
      for (MagicCast c : new ArrayList<>(ACTIVE)) {
         boolean gone = c.caster.hasDisconnected() || c.caster.isRemoved() || c.core().onCaster() && c.caster.level() != c.level;
         guard(c, () -> {
            if (!c.done && !gone) {
               c.age++;
               Cores.tick(c);
               if (c.age % 10 == 0) {
                  Infusions.pulse(c);
               }
            }

            if (c.done || gone || c.age >= c.duration) {
               ACTIVE.remove(c);
               Cores.end(c);
               if (!gone) {
                  Infusions.end(c);
               }
            }
         });
      }

      for (Run r : new ArrayList<>(RUNS)) {
         try {
            if (r.age < r.ticks) {
               r.each.accept(r.age++);
            } else {
               RUNS.remove(r);
               r.end.run();
            }
         } catch (Exception e) {
            RUNS.remove(r);
            errors++;
            GlyphMagic.LOGGER.error("Glyph Magic: efeito interrompido", e);
         }
      }

      TimeStop.tick();
      SoulLinks.tick();
      Charm.tick();
      Portals.tick();
      Traps.tick();
      Possession.tick();
   }

   private static void guard(MagicCast c, Runnable action) {
      try {
         action.run();
      } catch (Exception e) {
         errors++;
         c.done = true;
         ACTIVE.remove(c);
         GlyphMagic.LOGGER.error("Glyph Magic: falha em {}", c.formula, e);
      }
   }

   public static void forget(ServerPlayer p) {
      Possession.leave(p);
      Echoes.forget(p.getUUID());
      Portals.forget(p.getUUID());
      Traps.forget(p.getUUID());
      Rewind.forget(p.getUUID());
      Mirrors.forget(p.getUUID());
      TimeStop.release(p);
   }

   public static void stopping() {
      Possession.leaveAll();
      TimeStop.releaseAll();
   }

   public static void clear() {
      ACTIVE.clear();
      RUNS.clear();
      READY_AT.clear();
      Echoes.clear();
      Portals.clear();
      Traps.clear();
      Rewind.clear();
      Mirrors.clear();
      SoulLinks.clear();
      Charm.clear();
      TimeStop.clear();
      Seals.clear();
   }

   private static final class Run {
      final int ticks;
      final IntConsumer each;
      final Runnable end;
      int age;

      Run(int ticks, IntConsumer each, Runnable end) {
         this.ticks = ticks;
         this.each = each;
         this.end = end;
      }
   }
}
