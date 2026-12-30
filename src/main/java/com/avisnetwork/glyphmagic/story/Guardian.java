package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Guardiao de runa: flutua, muda de fase e luta com as mesmas magias do jogador. Runa 8 e o Nulo. */
public class Guardian extends Monster {
   private static final EntityDataAccessor<Integer> RUNE = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> WARD = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
   private static final Set<String> NO = Set.of("A", "SS", "VL", "VA", "RA", "LS", "GL", "VS", "L", "RL");
   private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Guardião"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
   private BlockPos home = BlockPos.ZERO;
   private int cool = 60, windup, phase = 1, alone, mood;
   private Formula next;
   private double orbit;

   public Guardian(EntityType<? extends Monster> t, Level l) {
      super(t, l);
      this.setNoGravity(true);
      this.xpReward = 120;
   }

   public static AttributeSupplier.Builder attributes() {
      return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 180.0).add(Attributes.FOLLOW_RANGE, 48.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.ARMOR, 4.0);
   }

   void setup(int rune, BlockPos home) {
      this.entityData.set(RUNE, rune);
      this.home = home;
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(rune == 8 ? 520.0 : 180.0);
      this.setHealth(this.getMaxHealth());
      this.setPersistenceRequired();
      this.dress();
   }

   private void dress() {
      int r = this.rune();
      this.setCustomName(Component.literal(r == 8 ? "Nulo, o Arquimago Apagado" : "Guardião " + (r == 7 ? "Arcano" : r == 5 || r == 6 || r == 4 ? "da " + Rune.ALL[r].title : "do " + Rune.ALL[r].title)));
      this.bar.setName(this.getCustomName());
      BossEvent.BossBarColor[] c = {BossEvent.BossBarColor.RED, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.WHITE};
      this.bar.setColor(c[r]);
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(RUNE, 0);
      this.entityData.define(WARD, 0);
   }

   public int rune() {
      return Math.max(0, Math.min(8, this.entityData.get(RUNE)));
   }

   /** Quanto falta da redoma de troca de fase. */
   public int ward() {
      return this.entityData.get(WARD);
   }

   public int c1() {
      return this.rune() == 8 ? 0xDADAF0 : Rune.ALL[this.rune()].c1;
   }

   public int c2() {
      return this.rune() == 8 ? 0x8A4CFF : Rune.ALL[this.rune()].c2;
   }

   @Override
   protected void registerGoals() {
   }

   private Rune element() {
      return this.rune() == 8 ? Rune.ALL[this.mood] : Rune.ALL[this.rune()];
   }

   private Formula pick() {
      List<Formula> l = new ArrayList<>();
      Rune r = this.element();
      for (Formula f : Formula.all()) {
         if (f.runes.contains(r) && !NO.contains(f.form)) {
            int k = f.level();
            int weight = this.phase == 1 ? k == 1 ? 5 : k == 2 ? 1 : 0 : this.phase == 2 ? k == 1 ? 2 : k == 2 ? 3 : 0 : k == 2 ? 3 : k == 3 ? 1 : 0;
            if (f.form.equals("SSS") && this.level().getEntitiesOfClass(Monster.class, this.getBoundingBox().inflate(24.0)).size() > 3) {
               weight = 0;
            }

            for (int i = 0; i < weight; i++) {
               l.add(f);
            }
         }
      }

      // A magia simples de Luz e a de Arcano nao servem para atacar: usa uma fusao no lugar.
      return l.isEmpty() ? Formula.of("F") : l.get(this.random.nextInt(l.size()));
   }

   @Override
   protected void customServerAiStep() {
      this.bar.setProgress(this.getHealth() / this.getMaxHealth());
      ServerLevel l = (ServerLevel)this.level();
      Player foe = null;
      double best = 60.0 * 60.0;
      for (ServerPlayer p : l.players()) {
         double d = p.distanceToSqr(this);
         if (d < best && p.isAlive() && !p.isCreative() && !p.isSpectator()) {
            best = d;
            foe = p;
         }
      }

      this.setTarget(foe);
      if (foe == null) {
         if (++this.alone > 300) { // todo mundo foi embora: volta a dormir
            new Fx(FxMsg.BURST, this.position().add(0.0, 1.5, 0.0)).size(2.0).p(5).color(this.c1(), this.c2()).life(30).send(l);
            this.discard();
         }

         this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
         return;
      }

      this.alone = 0;
      int want = this.getHealth() < this.getMaxHealth() * 0.33 ? 3 : this.getHealth() < this.getMaxHealth() * 0.66 ? 2 : 1;
      if (want > this.phase) {
         this.phase = want;
         this.entityData.set(WARD, 50);
         this.cool = 60;
         this.next = null;
         Vec3 at = this.position().add(0.0, 1.5, 0.0);
         new Fx(FxMsg.SHOCK, at).size(14.0).color(this.c1(), this.c2()).life(24).send(l);
         new Fx(FxMsg.BURST, at).size(3.0).p(this.element().style).color(this.c1(), this.c2()).life(40).send(l);
         new Fx(FxMsg.SHAKE, at).size(1.2).life(18).send(l);
         Fx.sound(l, at, SoundEvents.WARDEN_ROAR, 1.6, this.rune() == 8 ? 0.6 : 1.2);
         for (Player p : l.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(9.0))) {
            Vec3 d = p.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
            p.setDeltaMovement(d.scale(1.1).add(0.0, 0.45, 0.0));
            p.hurtMarked = true;
         }
      }

      if (this.ward() > 0) {
         this.entityData.set(WARD, this.ward() - 1);
      }

      if (this.rune() == 8 && this.tickCount % 160 == 0) {
         this.mood = this.random.nextInt(8);
      }

      // Rodeia o jogador sem ficar longe do altar.
      this.orbit += 0.018 + 0.006 * this.phase;
      Vec3 mid = foe.position().add(Vec3.atBottomCenterOf(this.home).subtract(foe.position()).scale(0.4));
      Vec3 to = mid.add(Math.cos(this.orbit) * 8.5, 0.0, Math.sin(this.orbit) * 8.5);
      to = new Vec3(to.x, Math.max(foe.getY(), this.home.getY() - 1) + 2.4 + Math.sin(this.tickCount * 0.07) * 0.7, to.z);
      Vec3 d = to.subtract(this.position());
      double sp = this.windup > 0 ? 0.03 : 0.075;
      this.setDeltaMovement(this.getDeltaMovement().scale(0.86).add(d.normalize().scale(Math.min(sp, d.length() * 0.05))));
      if (d.length() > 26.0) {
         this.teleportTo(to.x, to.y, to.z);
         Fx.sound(l, to, SoundEvents.ENDERMAN_TELEPORT, 1.0, 0.7);
      }

      Vec3 look = Cast.center(foe).subtract(this.getEyePosition());
      float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
      this.setYRot(yaw);
      this.yBodyRot = this.yHeadRot = yaw;
      this.setXRot((float)-Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
      if (this.windup > 0) {
         if (--this.windup == 0 && this.next != null) {
            Cast c = new Cast(this, this.next, look, 0.34 + 0.05 * this.phase + (this.rune() == 8 ? 0.10 : 0.0));
            // Mira onde o jogador vai estar, mas com erro: da para desviar.
            Vec3 lead = Cast.center(foe).add(foe.getDeltaMovement().multiply(6.0, 0.0, 6.0)).add((this.random.nextDouble() - 0.5) * 1.6, 0.0, (this.random.nextDouble() - 0.5) * 1.6);
            c.look = lead.subtract(c.eye).normalize();
            Magic.cast(c);
            this.next = null;
            this.cool = (this.phase == 1 ? 62 : this.phase == 2 ? 50 : 42) + this.random.nextInt(18);
         }
      } else if (--this.cool <= 0 && this.ward() == 0) {
         this.next = this.pick();
         this.windup = 18 + 5 * this.next.level();
         Vec3 at = this.getEyePosition().add(look.normalize().scale(1.4));
         new Fx(FxMsg.CIRCLE, at).to(look.normalize()).size(0.9 + 0.5 * this.next.level()).p(2 + this.next.level()).color(this.next.c1(), this.next.c2()).life(this.windup).send(l);
         Fx.sound(l, at, SoundEvents.EVOKER_PREPARE_ATTACK, 1.2, 1.3 - 0.2 * this.next.level());
      }
   }

   @Override
   public boolean hurt(DamageSource s, float amount) {
      if (this.ward() > 0 && !s.is(DamageTypes.GENERIC_KILL) && !s.is(DamageTypes.FELL_OUT_OF_WORLD) || s.is(DamageTypes.IN_FIRE) || s.is(DamageTypes.ON_FIRE) || s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL)) {
         return false;
      }

      return super.hurt(s, Math.min(amount, this.getMaxHealth() * 0.14F));
   }

   @Override
   public void die(DamageSource s) {
      boolean first = !this.isRemoved() && !this.dead;
      super.die(s);
      if (first && this.level() instanceof ServerLevel l) {
         Vec3 at = this.position().add(0.0, 1.5, 0.0);
         new Fx(FxMsg.PILLAR, this.position()).size(3.0).p(30).color(this.c1(), this.c2()).life(50).send(l);
         new Fx(FxMsg.SHOCK, at).size(18.0).color(this.c1(), this.c2()).life(30).send(l);
         new Fx(FxMsg.BURST, at).size(4.0).p(this.element().style).color(this.c1(), this.c2()).life(50).send(l);
         new Fx(FxMsg.SHAKE, at).size(1.4).life(20).send(l);
         Fx.sound(l, at, SoundEvents.WITHER_DEATH, 0.7, 1.4);
         Fx.sound(l, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0, 0.6);
         Story.won(this, this.rune());
      }
   }

   @Override
   protected void tickDeath() {
      if (++this.deathTime >= 12 && !this.level().isClientSide) {
         this.remove(RemovalReason.KILLED);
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
   public boolean fireImmune() {
      return true;
   }

   @Override
   public boolean removeWhenFarAway(double d) {
      return false;
   }

   @Override
   public boolean canChangeDimensions() {
      return false;
   }

   @Override
   protected boolean canRide(net.minecraft.world.entity.Entity e) {
      return false;
   }

   @Override
   protected SoundEvent getHurtSound(DamageSource s) {
      return SoundEvents.AMETHYST_BLOCK_BREAK;
   }

   @Override
   protected SoundEvent getDeathSound() {
      return SoundEvents.AMETHYST_BLOCK_RESONATE;
   }

   @Override
   public void startSeenByPlayer(ServerPlayer p) {
      super.startSeenByPlayer(p);
      this.bar.addPlayer(p);
   }

   @Override
   public void stopSeenByPlayer(ServerPlayer p) {
      super.stopSeenByPlayer(p);
      this.bar.removePlayer(p);
   }

   @Override
   public void addAdditionalSaveData(CompoundTag t) {
      super.addAdditionalSaveData(t);
      t.putInt("Runa", this.rune());
      t.put("Altar", NbtUtils.writeBlockPos(this.home));
   }

   @Override
   public void readAdditionalSaveData(CompoundTag t) {
      super.readAdditionalSaveData(t);
      this.entityData.set(RUNE, t.getInt("Runa"));
      this.home = NbtUtils.readBlockPos(t.getCompound("Altar"));
      this.dress();
   }
}
