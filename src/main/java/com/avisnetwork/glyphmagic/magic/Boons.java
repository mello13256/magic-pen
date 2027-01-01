package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Estados que duram: pacto, nevoa, boneco, armadura viva e sangramento. */
public final class Boons {
   record Doll(Cast cast, LivingEntity prey) {
   }

   private static final class Bleed {
      Cast cast;
      int left;
   }

   static final Map<UUID, Cast> PACT = new HashMap<>(), MIST = new HashMap<>(), ARMOR = new HashMap<>();
   static final Map<UUID, Doll> DOLL = new HashMap<>();
   private static final Map<LivingEntity, Bleed> BLEED = new HashMap<>();
   private static final Map<UUID, Long> WAVE = new HashMap<>();
   private static boolean busy;

   private Boons() {
   }

   /** Esta magia ainda esta vestida em quem a conjurou? */
   static boolean holds(Cast c) {
      UUID id = c.caster.getUUID();
      return PACT.get(id) == c || MIST.get(id) == c || ARMOR.get(id) == c;
   }

   static void clear() {
      PACT.clear();
      MIST.clear();
      ARMOR.clear();
      DOLL.clear();
      BLEED.clear();
      WAVE.clear();
   }

   /** Com que forca este jogador conjura esta formula agora. */
   public static double power(LivingEntity who, Formula f) {
      double k = PACT.containsKey(who.getUUID()) ? 1.5 : 1.0;
      if (who instanceof ServerPlayer p) {
         k *= Mage.of(p).strength() * com.avisnetwork.glyphmagic.world.RelicItem.power(p, f) * com.avisnetwork.glyphmagic.world.Gear.power(p) * Regalia.power(p);
      }

      return k;
   }

   static void bleed(Cast c, LivingEntity e, int ticks) {
      Bleed b = BLEED.computeIfAbsent(e, k -> new Bleed());
      b.cast = c;
      b.left = Math.min(120, Math.max(b.left, ticks));
   }

   static void tick() {
      if (BLEED.isEmpty()) {
         return;
      }

      for (LivingEntity e : new ArrayList<>(BLEED.keySet())) {
         Bleed b = BLEED.get(e);
         if (!e.isAlive() || e.isRemoved() || --b.left <= 0) {
            BLEED.remove(e);
         } else if (b.left % 15 == 0) {
            b.cast.poke(e, 0.9);
            new Fx(FxMsg.BURST, Cast.center(e)).size(0.25).p(11).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(10).send((net.minecraft.server.level.ServerLevel)e.level());
         }
      }
   }

   /** Uma magia do conjurador acertou alguem. */
   static void struck(Cast c, double dealt) {
      if (PACT.containsKey(c.caster.getUUID())) {
         c.caster.heal((float)Math.min(3.0, dealt * 0.12));
      }
   }

   /** Verdadeiro quando o golpe nao deve pegar. */
   public static boolean attacked(LivingEntity v, DamageSource s, float amount) {
      if (s.is(DamageTypes.FELL_OUT_OF_WORLD) || s.is(DamageTypes.GENERIC_KILL)) {
         return false;
      }

      if (MIST.containsKey(v.getUUID())) {
         return true;
      }

      Cast a = ARMOR.get(v.getUUID());
      if (a != null && !busy && s.getEntity() instanceof LivingEntity foe && foe != v) {
         long now = v.level().getGameTime();
         if (now - WAVE.getOrDefault(v.getUUID(), -99L) >= 16L) {
            WAVE.put(v.getUUID(), now);
            busy = true;
            try {
               Vec3 at = Cast.center(v);
               a.fx(FxMsg.SHOCK, at).size(5.0).life(14).send(a.level);
               a.burst(at, 1.0);
               a.sound(at, SoundEvents.ANVIL_LAND, 0.35, 1.7);
               for (LivingEntity e : a.living(at, 4.5)) {
                  a.hit(e, 4.5);
                  a.push(e, Cast.center(e).subtract(at).multiply(1.0, 0.0, 1.0).normalize().scale(0.8).add(0.0, 0.3, 0.0));
               }

               a.impact(Cast.center(foe));
            } finally {
               busy = false;
            }
         }
      }

      return false;
   }

   /** Dano que passou: o boneco divide a dor. */
   public static void damaged(LivingEntity v, float amount) {
      Doll d = busy ? null : DOLL.get(v.getUUID());
      if (d != null && d.prey.isAlive() && amount > 0.0F) {
         busy = true;
         try {
            d.cast.hit(d.prey, Math.min(40.0, amount * 2.0));
            d.cast.fx(FxMsg.THREAD, v).to(d.prey).size(0.24).life(10).send(d.cast.level);
            d.cast.impact(Cast.center(d.prey));
            d.cast.sound(d.prey.position(), SoundEvents.SOUL_ESCAPE, 2.0, 0.5);
         } finally {
            busy = false;
         }
      }
   }

   static List<LivingEntity> bleeding() {
      return new ArrayList<>(BLEED.keySet());
   }
}
