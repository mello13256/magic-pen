package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.spell.SpellCaster;
import com.avisnetwork.glyphmagic.spell.Spell;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Um feitico em andamento. As bases chamam hit(); as infusoes entram sozinhas a partir dai. */
final class MagicCast {
   final ServerPlayer caster;
   final ServerLevel level;
   final Formula formula;
   final Vec3 look;
   final float power;
   Vec3 pos;
   double radius = 4.0;
   int duration = 20;
   int age;
   boolean done;
   LivingEntity target;
   /** Quem ja foi atingido e onde estava nesse momento. */
   final Map<LivingEntity, Vec3> touched = new LinkedHashMap<>();
   final Map<LivingEntity, Float> dealt = new LinkedHashMap<>();
   int counter;
   Object data;

   MagicCast(ServerPlayer caster, ServerLevel level, Formula formula, Vec3 pos, Vec3 look, float power) {
      this.caster = caster;
      this.level = level;
      this.formula = formula;
      this.pos = pos;
      this.look = look;
      this.power = power;
   }

   Spell core() {
      return this.formula.core();
   }

   boolean has(Spell s) {
      return this.formula.has(s);
   }

   int color() {
      return this.formula.color();
   }

   boolean canAffect(Entity e) {
      if (!e.isAlive() || e.isSpectator() || SpellCaster.isFriendly(this.caster, e) || Possession.isBodyOrHost(e, this.caster)) {
         return false;
      }

      return !(e instanceof Player p) || !p.isCreative() && this.caster.canHarmPlayer(p);
   }

   List<LivingEntity> living(Vec3 at, double r) {
      List<LivingEntity> out = new ArrayList<>();
      for (LivingEntity e : this.level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, r * 2.0, r * 2.0, r * 2.0), this::canAffect)) {
         if (e.getBoundingBox().getCenter().distanceTo(at) <= r + e.getBbWidth() / 2.0) {
            out.add(e);
         }
      }

      return out;
   }

   DamageSource source() {
      return this.level.damageSources().indirectMagic(this.caster, this.caster);
   }

   void hit(LivingEntity e, float damage) {
      if (!this.canAffect(e)) {
         return;
      }

      boolean first = this.touched.putIfAbsent(e, e.position()) == null;
      if (damage > 0.0F) {
         this.damage(e, damage);
      }

      if (first) {
         Infusions.hit(this, e);
      }
   }

   void damage(LivingEntity e, float amount) {
      float real = amount * this.power;
      e.invulnerableTime = 0;
      e.hurt(this.source(), real);
      this.dealt.merge(e, real, Float::sum);
      if (this.has(Spell.TROCA)) {
         this.caster.heal(real * 0.35F);
      }
   }
}
