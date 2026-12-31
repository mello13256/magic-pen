package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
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

/** Quem mora na Margem. */
public final class Critters {
   private Critters() {
   }

   /** Borrao: tinta que ficou brava. Quando estoura, vira dois menores. */
   public static final class Blot extends Monster {
      private static final EntityDataAccessor<Boolean> SMALL = SynchedEntityData.defineId(Blot.class, EntityDataSerializers.BOOLEAN);

      public Blot(EntityType<? extends Monster> t, Level l) {
         super(t, l);
         this.xpReward = 6;
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 26.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 5.0).add(Attributes.FOLLOW_RANGE, 28.0);
      }

      @Override
      protected void defineSynchedData() {
         super.defineSynchedData();
         this.entityData.define(SMALL, false);
      }

      public boolean small() {
         return this.entityData.get(SMALL);
      }

      void shrink() {
         this.entityData.set(SMALL, true);
         this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(9.0);
         this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.34);
         this.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(3.0);
         this.setHealth(9.0F);
         this.xpReward = 2;
         this.refreshDimensions();
      }

      @Override
      public EntityDimensions getDimensions(Pose p) {
         return super.getDimensions(p).scale(this.small() ? 0.55F : 1.0F);
      }

      @Override
      public void onSyncedDataUpdated(EntityDataAccessor<?> d) {
         super.onSyncedDataUpdated(d);
         if (SMALL.equals(d)) {
            this.refreshDimensions();
         }
      }

      @Override
      protected void registerGoals() {
         this.goalSelector.addGoal(0, new FloatGoal(this));
         this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
         this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
         this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
         this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      }

      @Override
      public boolean doHurtTarget(Entity e) {
         boolean ok = super.doHurtTarget(e);
         if (ok && e instanceof LivingEntity v && !this.small()) {
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), this);
            v.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0), this);
         }

         return ok;
      }

      @Override
      public void remove(RemovalReason r) {
         if (!this.level().isClientSide && r == RemovalReason.KILLED && !this.small() && this.isDeadOrDying()) {
            for (int i = -1; i <= 1; i += 2) {
               Blot b = Things.BLOT.get().create(this.level());
               if (b != null) {
                  b.moveTo(this.getX() + i * 0.35, this.getY() + 0.1, this.getZ(), this.random.nextFloat() * 360.0F, 0.0F);
                  b.shrink();
                  b.setTarget(this.getTarget());
                  this.getTags().forEach(b::addTag);
                  this.level().addFreshEntity(b);
                  Siege.child(this, b);
               }
            }
         }

         super.remove(r);
      }

      @Override
      public void addAdditionalSaveData(CompoundTag t) {
         super.addAdditionalSaveData(t);
         t.putBoolean("Pequeno", this.small());
      }

      @Override
      public void readAdditionalSaveData(CompoundTag t) {
         super.readAdditionalSaveData(t);
         this.entityData.set(SMALL, t.getBoolean("Pequeno"));
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.SLIME_SQUISH;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.SLIME_HURT;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.SLIME_DEATH;
      }

      @Override
      public float getVoicePitch() {
         return this.small() ? 1.4F : 0.6F;
      }
   }

   /** Traca: come paginas e, na falta delas, a sua mana. */
   public static final class Moth extends Monster {
      private Vec3 want = Vec3.ZERO;
      private int full;

      public Moth(EntityType<? extends Monster> t, Level l) {
         super(t, l);
         this.setNoGravity(true);
         this.xpReward = 4;
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.FOLLOW_RANGE, 30.0).add(Attributes.FLYING_SPEED, 0.4);
      }

      @Override
      protected void registerGoals() {
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      }

      @Override
      protected void customServerAiStep() {
         super.customServerAiStep();
         LivingEntity foe = this.getTarget();
         this.full = Math.max(0, this.full - 1);
         if (foe != null && foe.isAlive() && this.full == 0) {
            this.want = Cast.center(foe);
         } else if (this.tickCount % 30 == 0 || this.want == Vec3.ZERO) {
            Vec3 mid = foe != null ? foe.position().add(0.0, 4.0, 0.0) : this.position();
            this.want = mid.add(this.random.nextGaussian() * 6.0, this.random.nextGaussian() * 1.5 + (this.level().getBlockState(this.blockPosition().below(3)).isAir() ? -1.5 : 1.5), this.random.nextGaussian() * 6.0);
         }

         Vec3 d = this.want.subtract(this.position());
         Vec3 wob = new Vec3(Math.sin(this.tickCount * 0.5 + this.getId()), Math.cos(this.tickCount * 0.7 + this.getId()), Math.cos(this.tickCount * 0.43)).scale(0.05);
         if (d.length() > 0.4) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.88).add(d.normalize().scale(foe != null ? 0.05 : 0.025)).add(wob));
            Vec3 v = this.getDeltaMovement();
            this.setYRot((float)Math.toDegrees(Math.atan2(-v.x, v.z)));
            this.yBodyRot = this.yHeadRot = this.getYRot();
         }

         if (foe != null && this.full == 0 && this.getBoundingBox().inflate(0.35).intersects(foe.getBoundingBox())) {
            this.doHurtTarget(foe);
            this.full = 45;
            this.setDeltaMovement(d.normalize().scale(-0.4).add(0.0, 0.35, 0.0));
            if (foe instanceof ServerPlayer p) {
               Mage m = Mage.of(p);
               double bite = Math.min(m.mana, 14.0);
               m.mana -= bite;
               this.heal((float)bite * 0.4F);
               new Fx(FxMsg.THREAD, p).to(this).size(0.08).color(0x8A5CFF, 0xE8D8FF).life(12).send(p.serverLevel());
            }
         }
      }

      @Override
      public void travel(Vec3 v) {
         this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
      }

      @Override
      public boolean causeFallDamage(float a, float b, DamageSource s) {
         return false;
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.BOOK_PAGE_TURN;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.BAT_HURT;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.BOOK_PUT;
      }
   }

   /** Copista: nao inventa nada. Repete em voce a ultima magia que voce fez. */
   public static final class Scribe extends Monster {
      private static final Set<String> NO = Set.of("A", "SS", "VL", "VA", "RA", "LS", "GL", "VS", "L", "RL", "TL", "SSS", "MM", "HH", "VH", "LH", "SM", "TA", "GS");
      private int cool = 50, windup;
      private Formula next;

      public Scribe(EntityType<? extends Monster> t, Level l) {
         super(t, l);
         this.xpReward = 14;
      }

      public static AttributeSupplier.Builder attributes() {
         return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 44.0).add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.FOLLOW_RANGE, 34.0).add(Attributes.ARMOR, 3.0);
      }

      public boolean casting() {
         return this.isAggressive();
      }

      @Override
      protected void registerGoals() {
         this.goalSelector.addGoal(0, new FloatGoal(this));
         this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
         this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
         this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
         this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
         this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
      }

      @Override
      protected void customServerAiStep() {
         super.customServerAiStep();
         LivingEntity foe = this.getTarget();
         if (foe == null || !foe.isAlive()) {
            this.windup = 0;
            this.setAggressive(false);
            return;
         }

         ServerLevel l = (ServerLevel)this.level();
         this.getLookControl().setLookAt(foe, 30.0F, 30.0F);
         double d = this.distanceTo(foe);
         if (this.tickCount % 10 == 0 && this.windup == 0) { // mantem distancia de quem escreve
            Vec3 away = this.position().subtract(foe.position()).normalize();
            Vec3 side = new Vec3(-away.z, 0.0, away.x).scale(this.getId() % 2 == 0 ? 4.0 : -4.0);
            Vec3 to = d < 7.0 ? this.position().add(away.scale(6.0)) : d > 15.0 ? foe.position() : this.position().add(side);
            this.getNavigation().moveTo(to.x, to.y, to.z, d < 7.0 ? 1.35 : 1.0);
         }

         if (this.windup > 0) {
            this.getNavigation().stop();
            if (--this.windup == 0) {
               Cast c = new Cast(this, this.next, Cast.center(foe).subtract(this.getEyePosition()), 0.36);
               c.look = Cast.center(foe).add(foe.getDeltaMovement().multiply(4.0, 0.0, 4.0)).add(this.random.nextGaussian() * 0.6, 0.0, this.random.nextGaussian() * 0.6).subtract(c.eye).normalize();
               Magic.cast(c);
               this.setAggressive(false);
               this.cool = 70 + this.random.nextInt(40);
            }
         } else if (--this.cool <= 0 && this.hasLineOfSight(foe) && d < 26.0) {
            Formula f = foe instanceof ServerPlayer p ? Formula.of(Mage.of(p).last) : null;
            this.next = f == null || NO.contains(f.form) || f.level() == 3 && f.infusion == null ? Formula.of(String.valueOf("FGRVTM".charAt(this.random.nextInt(6)))) : f;
            this.windup = 20 + 6 * this.next.level();
            this.setAggressive(true);
            Vec3 at = this.getEyePosition().add(this.getLookAngle().scale(1.2));
            new Fx(FxMsg.CIRCLE, at).to(this.getLookAngle()).size(0.8 + 0.3 * this.next.level()).p(3 + this.next.level()).color(this.next.c1(), this.next.c2()).life(this.windup).send(l);
            Fx.sound(l, at, SoundEvents.BOOK_PAGE_TURN, 1.4, 0.7);
            Fx.sound(l, at, SoundEvents.EVOKER_PREPARE_ATTACK, 0.7, 1.5);
         }
      }

      @Override
      public boolean hurt(DamageSource s, float n) {
         boolean ok = super.hurt(s, n);
         if (ok && this.isAlive() && this.level() instanceof ServerLevel l && this.random.nextInt(4) == 0) {
            for (int i = 0; i < 8; i++) { // vira a pagina e aparece do outro lado
               Vec3 old = this.position();
               if (this.randomTeleport(this.getX() + this.random.nextGaussian() * 6.0, this.getY() + this.random.nextInt(5) - 2, this.getZ() + this.random.nextGaussian() * 6.0, false)) {
                  new Fx(FxMsg.BURST, old.add(0.0, 1.0, 0.0)).size(0.9).p(3).color(0x2A2140, 0xE8C27A).life(20).send(l);
                  Fx.sound(l, old, SoundEvents.BOOK_PAGE_TURN, 1.6, 0.5);
                  break;
               }
            }
         }

         return ok;
      }

      @Override
      protected SoundEvent getAmbientSound() {
         return SoundEvents.VILLAGER_WORK_LIBRARIAN;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.ILLUSIONER_HURT;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.ILLUSIONER_DEATH;
      }
   }

   /** Dobradura: um tsuru de papel. Nao faz mal a ninguem. */
   public static final class Crane extends PathfinderMob {
      private Vec3 want = Vec3.ZERO;
      private int scared;

      public Crane(EntityType<? extends PathfinderMob> t, Level l) {
         super(t, l);
         this.setNoGravity(true);
      }

      public static AttributeSupplier.Builder attributes() {
         return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.FLYING_SPEED, 0.4);
      }

      @Override
      protected void customServerAiStep() {
         super.customServerAiStep();
         this.scared = Math.max(0, this.scared - 1);
         if (this.want == Vec3.ZERO || this.position().distanceTo(this.want) < 2.0 || this.tickCount % 120 == 0) {
            int ground = this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, this.getBlockX(), this.getBlockZ());
            double y = Math.max(ground, com.avisnetwork.glyphmagic.world.Margin.is(this.level()) ? 60 : ground) + 5.0 + this.random.nextInt(9);
            this.want = new Vec3(this.getX() + this.random.nextGaussian() * 14.0, y, this.getZ() + this.random.nextGaussian() * 14.0);
         }

         Vec3 d = this.want.subtract(this.position()).normalize();
         this.setDeltaMovement(this.getDeltaMovement().scale(0.94).add(d.scale(this.scared > 0 ? 0.035 : 0.012)));
         Vec3 v = this.getDeltaMovement();
         float yaw = (float)Math.toDegrees(Math.atan2(-v.x, v.z));
         this.setYRot(net.minecraft.util.Mth.rotLerp(0.15F, this.getYRot(), yaw));
         this.yBodyRot = this.yHeadRot = this.getYRot();
      }

      @Override
      public boolean hurt(DamageSource s, float n) {
         this.scared = 100;
         return super.hurt(s, n);
      }

      @Override
      public void travel(Vec3 v) {
         this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
      }

      @Override
      public boolean causeFallDamage(float a, float b, DamageSource s) {
         return false;
      }

      @Override
      protected SoundEvent getHurtSound(DamageSource s) {
         return SoundEvents.BOOK_PAGE_TURN;
      }

      @Override
      protected SoundEvent getDeathSound() {
         return SoundEvents.BOOK_PUT;
      }
   }

   static Rune rune(int i) {
      return Rune.ALL[Math.floorMod(i, Rune.ALL.length)];
   }
}
