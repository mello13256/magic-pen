package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.spell.Spell;
import com.avisnetwork.glyphmagic.spell.SpellCaster;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** O que cada magia faz quando entra dentro de outra. */
final class Infusions {
   /** Feiticos longos rebobinam cada alvo por conta propria, sem esperar o fim. */
   private static final int LONG = 100;

   private Infusions() {
   }

   static void start(MagicCast c) {
      if (c.has(Spell.DOMINIO)) {
         c.radius *= 1.5;
         c.duration = (int)(c.duration * (instant(c.core()) ? 1.0 : 1.5));
      }

      if (c.has(Spell.ESPELHO)) {
         Mirrors.give(c, Math.max(80, Math.min(200, c.duration)), 0.5F, false);
         Fx.runeOn(c.caster, 1.2, Spell.ESPELHO.color(), 30);
      }

      if (c.has(Spell.PORTAL) && !c.core().onCaster() && c.core() != Spell.PORTAL) {
         Vec3 twin = Portals.otherMouth(c);
         if (twin != null) {
            Fx.disc(c.level, twin.add(0.0, 1.2, 0.0), c.look, 1.4, Spell.PORTAL.color(), 30);
            MagicEngine.launchAt(c.caster, c.level, c.formula.without(Spell.PORTAL), twin, c.look, c.power * 0.8F);
         }
      }
   }

   /** Bases de efeito imediato tem tempo fixo: esticar so atrasaria o golpe. */
   private static boolean instant(Spell core) {
      return core == Spell.CORTE || core == Spell.PUNHO || core == Spell.TROCA || core == Spell.RETROCESSO;
   }

   static void hit(MagicCast c, LivingEntity e) {
      for (Spell s : c.formula.infusions()) {
         switch (s) {
            case GRAVIDADE -> {
               if (c.core() != Spell.SINGULARIDADE) {
                  double y = e.getY() + 3.5;
                  MagicEngine.run(34, t -> Cores.lift(e, y), () -> {
                     Cores.slam(e);
                     MagicEngine.later(5, () -> later(c, e, 6.0F));
                  });
               } else {
                  later(c, e, 3.0F);
               }
            }
            case SINGULARIDADE -> Cores.drag(e, c.core().onCaster() ? c.caster.position().add(c.look.scale(3.0)) : c.pos, 1.1);
            case CORTE -> {
               Vec3 at = Aim.center(e);
               MagicEngine.later(16, () -> {
                  if (e.isAlive()) {
                     Vec3 now = Aim.center(e);
                     Vec3 dir = Vec3.directionFromRotation(0.0F, c.level.random.nextFloat() * 360.0F);
                     Fx.slash(c.level, now.subtract(dir.scale(2.2)), dir, 4.4, Spell.CORTE.color(), 10);
                     SpellCaster.sound(c.level, now, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 1.5F);
                     later(c, e, 6.0F);
                  }
               });
               c.level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.2, 0.3, 0.2, 0.1);
            }
            case TEMPO -> {
               // Um instante depois, para o golpe (e o empurrao) da base acontecer primeiro.
               MagicEngine.later(6, () -> TimeStop.freeze(e, 45));
            }
            case POSSESSAO -> {
               if (e instanceof Mob m) {
                  Charm.charm(m, c.caster, 160);
               }
            }
            case FIO -> SoulLinks.link(new ArrayList<>(c.touched.keySet()), 140, Spell.FIO.color(), 0.6F);
            case TROCA -> {
               curse(c, e);
               later(c, e, 2.0F);
            }
            case PUNHO -> {
               BlockPos p = Mc.pos(e.position().add(0.0, -0.4, 0.0));
               BlockState b = c.level.getBlockState(p);
               if (b.isAir() || !b.getFluidState().isEmpty()) {
                  b = Blocks.STONE.defaultBlockState();
               }

               Debris.spike(c.level, e.position(), b);
               SpellCaster.sound(c.level, e.position(), b.getSoundType().getBreakSound(), 1.2F, 0.6F);
               later(c, e, 3.0F + Cores.hardness(b, c.level, p) * 0.5F);
               e.setDeltaMovement(e.getDeltaMovement().x, 0.65, e.getDeltaMovement().z);
               e.hurtMarked = true;
            }
            case DOMINIO -> Seals.keep(c, e);
            case RETROCESSO -> {
               if (c.duration >= LONG) {
                  Vec3 back = c.touched.get(e);
                  MagicEngine.later(40, () -> goBack(c, e, back));
               }
            }
            default -> {
            }
         }
      }
   }

   private static void later(MagicCast c, LivingEntity e, float damage) {
      if (e.isAlive()) {
         c.damage(e, damage);
      }
   }

   /** Passa seus efeitos ruins para o alvo. */
   private static void curse(MagicCast c, LivingEntity e) {
      List<MobEffectInstance> bad = new ArrayList<>();
      for (MobEffectInstance i : c.caster.getActiveEffects()) {
         if (i.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
            bad.add(new MobEffectInstance(i));
         }
      }

      for (MobEffectInstance i : bad) {
         c.caster.removeEffect(i.getEffect());
         e.addEffect(i);
      }

      Fx.link(e, c.caster, Spell.TROCA.color(), 14);
   }

   /** A cada meio segundo, enquanto o feitico durar. */
   static void pulse(MagicCast c) {
      if (c.has(Spell.SINGULARIDADE)) {
         Vec3 at = c.core().onCaster() ? c.caster.position().add(0.0, 1.0, 0.0) : c.pos.add(0.0, 1.0, 0.0);
         double r = Math.min(16.0, Math.max(6.0, c.core() == Spell.CORTE ? 8.0 : c.radius + 4.0));
         if (c.age <= 200) {
            Fx.hole(c.level, at, 2.4, Spell.SINGULARIDADE.color(), 12);
            for (LivingEntity e : c.living(at, r)) {
               Cores.drag(e, at, 0.9);
            }
         }
      }
   }

   static void end(MagicCast c) {
      if (c.has(Spell.RETROCESSO) && c.duration < LONG) {
         rewind(c);
      }

      if (c.has(Spell.PORTAL) && c.core().onCaster()) {
         Vec3 to = Aim.point(c.caster, c.level, c.caster.getLookAngle(), 24.0);
         Fx.disc(c.level, Aim.center(c.caster), c.look, 1.3, Spell.PORTAL.color(), 16);
         if (SpellCaster.isSafe(c.caster, c.level, to)) {
            Cores.blink(c.caster, to);
            Fx.disc(c.level, to.add(0.0, 1.0, 0.0), c.look, 1.3, Spell.PORTAL.color(), 16);
         }
      }

      // Eco dentro do proprio Eco nao existe; nas outras bases o feitico inteiro se repete mais fraco.
      if (c.has(Spell.ECO)) {
         MagicEngine.later(12, () -> {
            if (!c.caster.hasDisconnected() && c.caster.level() == c.level) {
               Vec3 at = c.core().onCaster() ? c.caster.position() : c.core() == Spell.SINGULARIDADE ? c.pos.add(0.0, -2.2, 0.0) : c.pos;
               Fx.sphere(c.level, at.add(0.0, 1.0, 0.0), 1.5, Spell.ECO.color(), 16);
               MagicEngine.launchAt(c.caster, c.level, c.formula.without(Spell.ECO), at, c.look, c.power * 0.6F, c.target);
            }
         });
      }
   }

   /** Rebobina: cada atingido volta para onde estava e sente metade do dano outra vez. */
   private static void rewind(MagicCast c) {
      for (Entry<LivingEntity, Vec3> t : new ArrayList<>(c.touched.entrySet())) {
         goBack(c, t.getKey(), t.getValue());
      }

      if (!c.touched.isEmpty()) {
         SpellCaster.sound(c.level, c.pos, SoundEvents.PORTAL_TRAVEL, 0.25F, 1.9F);
      }
   }

   private static void goBack(MagicCast c, LivingEntity e, Vec3 to) {
      if (to == null || e.level() != c.level || !c.canAffect(e)) {
         return;
      }

      Fx.sphere(c.level, Aim.center(e), 1.2, Spell.RETROCESSO.color(), 12);
      e.teleportTo(to.x, to.y, to.z);
      e.setDeltaMovement(Vec3.ZERO);
      e.hurtMarked = true;
      Fx.sphere(c.level, Aim.center(e), 1.2, Spell.RETROCESSO.color(), 16);
      c.damage(e, Math.max(3.0F, c.dealt.getOrDefault(e, 0.0F) / c.power * 0.5F));
   }
}
