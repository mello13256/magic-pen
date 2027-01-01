package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.net.FxMsg;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Quem ficou guardando os selos: a sentinela das masmorras e um bicho para cada mundo. */
public final class Wardens {
   private Wardens() {
   }

   /** Armadura vazia de alabarda. De tempos em tempos fecha a guarda: espere ou bata pelas costas. */
   public static final class Sentry extends Monster {
      private static final EntityDataAccessor<Boolean> GUARD = SynchedEntityData.defineId(Sentry.class, EntityDataSerializers.BOOLEAN);
      private static final EntityDataAccessor<Integer> STRIKE = SynchedEntityData.defineId(Sentry.class, EntityDataSerializers.INT);
      /** Duracao do golpe e o tique em que a lamina chega. */
      public static final int SWING = 24, HIT = 9;
      private int stance = 80, blow = -1, seq;
      /** So no cliente: ha quantos ticks o golpe comecou. */
      public int strikeAge = SWING;
      private int seen;

      public Sentry(EntityType<? extends Monster> t, Level l) {
         super(t, l);
         this.xpReward = 12;
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 44.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 8.0).add(Attributes.ARMOR, 10.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 26.0);
      }

      @Override
      protected void defineSynchedData() {
         super.defineSynchedData();
         this.entityData.define(GUARD, false);
         this.entityData.define(STRIKE, 0);
      }

      /** 1 estocada, 2 machadada, 3 varrida. */
      public int strike() {
         return this.entityData.get(STRIKE) & 3;
      }

      public int run() {
         return this.entityData.get(STRIKE);
      }

      @Override
      public void tick() {
         super.tick();
         if (this.level().isClientSide) {
            int now = this.run();
            this.strikeAge = now != this.seen ? 0 : Math.min(SWING, this.strikeAge + 1);
            this.seen = now;
         }
      }

      /** Ergue a arma agora; o dano so vem quando ela desce. */
      public void swingAt(LivingEntity foe) {
         this.blow = 0;
         double d = this.distanceTo(foe);
         this.entityData.set(STRIKE, (d > 2.9 ? 1 : 2 + this.random.nextInt(2)) + 4 * (++this.seq & 1023));
         this.playSound(SoundEvents.ARMOR_EQUIP_CHAIN, 1.0F, 0.6F);
      }

      private void land() {
         int kind = this.strike();
         Vec3 f = Vec3.directionFromRotation(0, this.getYRot());
         this.playSound(kind == 2 ? SoundEvents.ANVIL_LAND : SoundEvents.PLAYER_ATTACK_SWEEP, kind == 2 ? 0.4F : 1.0F, kind == 1 ? 1.3F : 0.7F);
         for (LivingEntity v : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(4.2), v -> v == this.getTarget() || v instanceof Player && kind == 3)) {
            Vec3 to = v.position().subtract(this.position()).multiply(1, 0, 1);
            if (v != this && to.length() < (kind == 1 ? 4.1 : 3.5) && (to.lengthSqr() < 1 || to.normalize().dot(f) > (kind == 3 ? 0 : 0.72))) {
               this.doHurtTarget(v);
            }
         }
      }

      public boolean guard() {
         return this.entityData.get(GUARD);
      }

      @Override
      protected void registerGoals() {
         this.goalSelector.addGoal(0, new FloatGoal(this));
         this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false) {
            @Override
            protected double getAttackReachSqr(LivingEntity e) {
               return 11.0 + e.getBbWidth(); // alabarda comprida
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity e, double far) {
               if (far <= this.getAttackReachSqr(e) && this.getTicksUntilNextAttack() <= 0 && !Sentry.this.guard() && Sentry.this.blow < 0) {
                  this.resetAttackCooldown();
                  Sentry.this.swingAt(e);
               }
            }
         });
         this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
         this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
         this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      }

      @Override
      protected void customServerAiStep() {
         super.customServerAiStep();
         if (this.blow >= 0) { // planta os pes enquanto golpeia
            this.getNavigation().stop();
            LivingEntity foe = this.getTarget();
            if (foe != null && this.blow < HIT - 2) {
               this.getLookControl().setLookAt(foe, 60, 60);
               Vec3 d = foe.position().subtract(this.position());
               this.setYRot((float)Math.toDegrees(Math.atan2(-d.x, d.z)));
               this.yBodyRot = this.getYRot();
            }

            if (++this.blow == HIT) {
               this.land();
            } else if (this.blow >= SWING - 4) {
               this.blow = -1;
            }
         }

         if (--this.stance <= 0) {
            boolean now = !this.guard() && this.getTarget() != null;
            this.entityData.set(GUARD, now);
            this.stance = now ? 36 : 90 + this.random.nextInt(50);
         }
      }

      @Override
      public boolean hurt(DamageSource s, float amount) {
         if (this.guard() && s.getSourcePosition() != null && !s.is(DamageTypes.GENERIC_KILL) && s.getSourcePosition().subtract(this.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, this.getYRot())) > 0.1) {
            this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 0.8F);
            amount *= 0.25F;
         }

         return super.hurt(s, amount);
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.CHAIN_STEP;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.ARMOR_EQUIP_IRON;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.ARMOR_STAND_BREAK;
      }
   }

   /** Besouro de brasa: pula em voce e estoura quando morre. */
   public static final class Spark extends Monster {
      public Spark(EntityType<? extends Monster> t, Level l) {
         super(t, l);
         this.xpReward = 5;
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18.0).add(Attributes.MOVEMENT_SPEED, 0.33).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.ARMOR, 4.0).add(Attributes.FOLLOW_RANGE, 28.0);
      }

      @Override
      protected void registerGoals() {
         this.goalSelector.addGoal(1, new LeapAtTargetGoal(this, 0.45F));
         this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
         this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
         this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      }

      @Override
      public boolean doHurtTarget(Entity e) {
         boolean ok = super.doHurtTarget(e);
         if (ok) {
            e.setSecondsOnFire(3);
         }

         return ok;
      }

      @Override
      public void remove(RemovalReason r) {
         if (r == RemovalReason.KILLED && this.isDeadOrDying() && this.level() instanceof ServerLevel l) {
            Vec3 at = Cast.center(this);
            new Fx(FxMsg.BURST, at).size(1.3).p(0).color(0xFF7A1E, 0xFFE28A).life(22).send(l);
            new Fx(FxMsg.SHOCK, at).size(3.6).color(0xFF7A1E, 0xFFE28A).life(12).send(l);
            Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE, 0.7, 1.5);
            for (Player p : l.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(2.4), p -> !p.isCreative() && !p.isSpectator())) {
               p.hurt(l.damageSources().mobAttack(this), 5.0F);
               p.setSecondsOnFire(3);
            }
         }

         super.remove(r);
      }

      @Override
      public boolean fireImmune() {
         return true;
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.FIRE_AMBIENT;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.SILVERFISH_HURT;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.SILVERFISH_DEATH;
      }
   }

   private abstract static class Flyer extends Monster {
      int busy;

      Flyer(EntityType<? extends Monster> t, Level l) {
         super(t, l);
         this.setNoGravity(true);
         this.xpReward = 6;
      }

      @Override
      protected void registerGoals() {
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      }

      @Override
      public void travel(Vec3 v) {
         this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
      }

      @Override
      public boolean causeFallDamage(float a, float b, DamageSource s) {
         return false;
      }

      void drift(Vec3 to, double pull, double most) {
         Vec3 d = to.subtract(this.position());
         Vec3 v = this.getDeltaMovement().scale(0.9).add(d.normalize().scale(Math.min(pull, d.length() * 0.1)));
         this.setDeltaMovement(v.length() > most ? v.normalize().scale(most) : v);
         if (v.horizontalDistance() > 0.01) {
            this.setYRot((float)Math.toDegrees(Math.atan2(-v.x, v.z)));
            this.yBodyRot = this.yHeadRot = this.getYRot();
         }
      }

      Vec3 roam() {
         double a = this.getId() * 1.7 + this.tickCount * 0.006;
         double low = this.level().getBlockState(this.blockPosition().below(4)).isAir() ? -1.0 : 1.2;
         return this.position().add(Math.cos(a) * 5, low, Math.sin(a) * 5);
      }
   }

   /** Sino de luz que boia no Fundo: devagar, mas o choque puxa e deixa lento. */
   public static final class Lantern extends Flyer {
      public Lantern(EntityType<? extends Monster> t, Level l) {
         super(t, l);
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26.0).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.FOLLOW_RANGE, 24.0).add(Attributes.FLYING_SPEED, 0.3);
      }

      @Override
      protected void customServerAiStep() {
         super.customServerAiStep();
         LivingEntity foe = this.getTarget();
         this.busy = Math.max(0, this.busy - 1);
         this.drift(foe != null ? foe.position().add(0, 2.2, 0) : this.roam(), foe != null ? 0.016 : 0.006, 0.2);
         if (foe != null && this.busy == 0 && Cast.center(foe).distanceTo(this.position()) < 4.2 && this.level() instanceof ServerLevel l) {
            this.busy = 70;
            this.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            new Fx(FxMsg.BOLT, Cast.center(this)).to(Cast.center(foe)).size(0.12).color(0x2EC4C8, 0xD8FFF6).life(9).send(l);
            Fx.sound(l, this.position(), SoundEvents.GUARDIAN_ATTACK, 0.7, 1.6);
            foe.hurt(l.damageSources().mobAttack(this), (float)this.getAttributeValue(Attributes.ATTACK_DAMAGE));
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
         }
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.PUFFER_FISH_HURT;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.PUFFER_FISH_DEATH;
      }
   }

   /** Caco de vitral que mira, espera um instante e se joga. */
   public static final class Splinter extends Flyer {
      private Vec3 aim = Vec3.ZERO;

      public Splinter(EntityType<? extends Monster> t, Level l) {
         super(t, l);
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.FOLLOW_RANGE, 34.0).add(Attributes.FLYING_SPEED, 0.5);
      }

      @Override
      protected void customServerAiStep() {
         super.customServerAiStep();
         LivingEntity foe = this.getTarget();
         this.busy--;
         if (foe == null) {
            this.drift(this.roam(), 0.012, 0.3);
            this.busy = 40;
            return;
         }

         if (this.busy > 14) { // roda por cima
            double a = this.tickCount * 0.08 + this.getId();
            this.drift(foe.position().add(Math.cos(a) * 6, 4.0, Math.sin(a) * 6), 0.05, 0.5);
         } else if (this.busy > 0) { // para e mira
            this.setDeltaMovement(this.getDeltaMovement().scale(0.7));
            this.aim = Cast.center(foe).subtract(this.position()).normalize();
            if (this.busy == 12 && this.level() instanceof ServerLevel l) {
               Fx.sound(l, this.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.6, 1.8);
            }
         } else if (this.busy > -14) {
            this.setDeltaMovement(this.aim.scale(0.95));
            this.setYRot((float)Math.toDegrees(Math.atan2(-this.aim.x, this.aim.z)));
            if (this.getBoundingBox().inflate(0.4).intersects(foe.getBoundingBox())) {
               this.doHurtTarget(foe);
               this.busy = 60;
               this.setDeltaMovement(this.aim.scale(-0.5).add(0, 0.4, 0));
            }
         } else {
            this.busy = 40 + this.random.nextInt(30);
         }
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.AMETHYST_BLOCK_HIT;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.GLASS_HIT;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.GLASS_BREAK;
      }
   }
}
