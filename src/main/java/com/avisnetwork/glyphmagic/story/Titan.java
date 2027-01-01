package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.Things;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os quatro chefes dos selos. Cada golpe avisa antes, e cada chefe tem uma hora certa de apanhar. */
public class Titan extends Monster {
   public static final int MORVANE = 0, NACAR = 1, SERAFEL = 2, REI = 3;
   public static final String[] NAMES = {"Morvane, a Fornalha que Anda", "Nácar, a Maré sem Mar", "Serafel, o Vitral Partido", "Rei Azinhavre"};
   private static final int[] C1 = {0xFF7A1E, 0x2EC4C8, 0xF2B8FF, 0x1FD487}, C2 = {0xFFE28A, 0xD8FFF6, 0xFFE9A0, 0xC9FFE4};
   private static final double[] HEALTH = {620, 640, 680, 1050};
   private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> TINT = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
   /** Zero parado; 9 tonto (a hora de bater); 10 troca de fase; 1 a 6 golpes. */
   public static final int IDLE = 0, OPEN = 9, ROAR = 10;
   private static final int[][] LAST = {{0, 46, 52, 66, 60, 0, 44}, {0, 44, 90, 60, 66, 74, 0}, {0, 52, 96, 0, 84, 48, 0}, {0, 54, 40, 34, 70, 66, 90}};
   private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Selo"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_12);
   private BlockPos home = BlockPos.ZERO;
   private int time, rest = 50, alone, seq, tired, helped, before, sweep = 1;
   private Vec3 aim = Vec3.ZERO, from = Vec3.ZERO;
   private double turn;
   /** So no cliente: ha quantos ticks o golpe comecou. */
   public int actAge;
   private int seen = -1;
   /** Por onde a enguia passou: o corpo segue a cabeca. */
   public final List<Vec3> trail = new ArrayList<>();
   public Vec3 oldHead = Vec3.ZERO;

   public Titan(EntityType<? extends Monster> t, Level l) {
      super(t, l);
      this.xpReward = 400;
      this.setMaxUpStep(1.6F);
      this.setNoGravity(this.flies());
      if (this.kind() == NACAR) {
         this.noPhysics = true;
      }
   }

   public static AttributeSupplier.Builder attributes() {
      return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 600.0).add(Attributes.FOLLOW_RANGE, 64.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 12.0).add(Attributes.ARMOR, 8.0);
   }

   public int kind() {
      EntityType<?> t = this.getType();
      return t == Things.MORVANE.get() ? MORVANE : t == Things.NACAR.get() ? NACAR : t == Things.SERAFEL.get() ? SERAFEL : REI;
   }

   private boolean flies() {
      return this.kind() == NACAR || this.kind() == SERAFEL;
   }

   public int c1() {
      return C1[this.kind()];
   }

   public int c2() {
      return C2[this.kind()];
   }

   public int act() {
      return this.entityData.get(ACT) & 15;
   }

   /** Muda a cada golpe novo, mesmo repetido. */
   public int run() {
      return this.entityData.get(ACT);
   }

   public int phase() {
      return this.entityData.get(PHASE);
   }

   /** Cor do chao seguro do Serafel. */
   public int tint() {
      return this.entityData.get(TINT);
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(ACT, 0);
      this.entityData.define(PHASE, 1);
      this.entityData.define(TINT, 0);
   }

   @Override
   protected void registerGoals() {
   }

   public void setup(BlockPos home) {
      this.home = home;
      ServerLevel l = (ServerLevel)this.level();
      long n = l.players().stream().filter(p -> p.distanceToSqr(Vec3.atCenterOf(home)) < 6400.0 && !p.isSpectator()).count();
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[this.kind()] * (1.0 + 0.6 * Math.max(0, Math.min(4, n - 1))));
      this.setHealth(this.getMaxHealth());
      this.setPersistenceRequired();
      this.dress();
      this.begin(ROAR);
   }

   private void dress() {
      this.setCustomName(Component.literal(NAMES[this.kind()]));
      this.bar.setName(this.getCustomName());
      this.bar.setColor(new BossEvent.BossBarColor[]{BossEvent.BossBarColor.RED, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.GREEN}[this.kind()]);
   }

   private void begin(int act) {
      this.time = 0;
      this.entityData.set(ACT, act + 16 * (++this.seq & 1023));
   }

   private int length(int act) {
      return act == OPEN ? 90 : act == ROAR ? 44 : LAST[this.kind()][act];
   }

   // ---- cliente ----

   @Override
   public void tick() {
      this.oldHead = this.position();
      super.tick();
      if (this.kind() == NACAR) {
         if (this.trail.isEmpty() || this.trail.get(0).distanceToSqr(this.position()) > 0.02) {
            this.trail.add(0, this.position());
         }

         while (this.trail.size() > 90) {
            this.trail.remove(this.trail.size() - 1);
         }
      }

      if (this.level().isClientSide) {
         int now = this.entityData.get(ACT);
         this.actAge = now != this.seen ? 0 : this.actAge + 1;
         this.seen = now;
      }
   }

   /** Ponto do corpo da enguia a tantos blocos da cabeca. */
   public Vec3 along(double far, Vec3 head) {
      Vec3 at = head;
      double left = far;
      for (Vec3 p : this.trail) {
         double d = p.distanceTo(at);
         if (d >= left) {
            return at.lerp(p, left / Math.max(1.0E-6, d));
         }

         left -= d;
         at = p;
      }

      Vec3 back = this.trail.size() > 1 ? this.trail.get(this.trail.size() - 1).subtract(this.trail.get(this.trail.size() - 2)) : this.getLookAngle().scale(-1);
      return at.add((back.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : back.normalize()).scale(left));
   }

   // ---- cerebro ----

   @Override
   protected void customServerAiStep() {
      ServerLevel l = (ServerLevel)this.level();
      this.bar.setProgress(this.getHealth() / this.getMaxHealth());
      Player foe = null;
      double best = 80.0 * 80.0;
      for (ServerPlayer p : l.players()) {
         double d = p.distanceToSqr(this);
         if (d < best && p.isAlive() && !p.isCreative() && !p.isSpectator()) {
            best = d;
            foe = p;
         }
      }

      this.setTarget(foe);
      if (foe == null) {
         this.setDeltaMovement(this.getDeltaMovement().scale(0.8));
         if (++this.alone > 400) { // ninguem mais: o selo se fecha de novo
            new Fx(FxMsg.BURST, Cast.center(this)).size(3.0).p(5).color(this.c1(), this.c2()).life(30).send(l);
            this.discard();
         }

         return;
      }

      this.alone = 0;
      int want = this.getHealth() < this.getMaxHealth() * 0.33 ? 3 : this.getHealth() < this.getMaxHealth() * 0.66 ? 2 : 1;
      if (want > this.phase()) {
         this.entityData.set(PHASE, want);
         this.begin(ROAR);
      }

      int act = this.act();
      if (act == IDLE) {
         this.wander(l, foe);
         if (--this.rest <= 0) {
            this.begin(this.choose(foe));
         }

         return;
      }

      int t = this.time++;
      if (act == ROAR) {
         this.roar(l, t);
      } else if (act == OPEN) {
         this.setDeltaMovement(this.flies() ? new Vec3(0, this.getY() > this.floor(l, this.position()).y + 0.6 ? -0.16 : 0, 0) : new Vec3(0, this.getDeltaMovement().y, 0));
         if (t % 10 == 0) {
            new Fx(FxMsg.BURST, this.position().add(0, this.getBbHeight() + 0.3, 0)).size(0.5).p(5).color(0xFFE28A, 0xFFFFFF).life(14).send(l);
         }
      } else {
         switch (this.kind()) {
            case MORVANE -> this.morvane(l, foe, act, t);
            case NACAR -> this.nacar(l, foe, act, t);
            case SERAFEL -> this.serafel(l, foe, act, t);
            default -> this.rei(l, foe, act, t);
         }
      }

      if (this.time >= this.length(act)) {
         boolean weary = act != OPEN && act != ROAR && ++this.tired >= (this.kind() == REI ? 5 : 4);
         if (weary) { // cansou: agora e a sua vez
            this.tired = 0;
            this.begin(OPEN);
            Fx.sound(l, this.position(), SoundEvents.BEACON_DEACTIVATE, 2.0, 0.7);
            this.near(l, 60).forEach(p -> Story.hint(p, "Agora! Ele está aberto", 0xFFE28A));
         } else {
            this.begin(IDLE);
            this.rest = (act == OPEN ? 20 : 34 - 8 * this.phase()) + this.random.nextInt(14);
         }
      }
   }

   private int choose(Player foe) {
      double d = foe.distanceTo(this);
      int[] pool = switch (this.kind()) {
         case MORVANE -> d < 9 ? new int[]{1, 2, 1, 3} : new int[]{4, 6, 3, 1};
         case NACAR -> new int[]{1, 1, 2, 3, 4, 5};
         case SERAFEL -> new int[]{1, 2, 4, 5, 1};
         default -> d < 6 ? new int[]{1, 1, 4, 3} : new int[]{2, 5, 3, 2};
      };
      int a = pool[this.random.nextInt(pool.length)];
      if (this.kind() == REI && this.phase() == 3 && this.random.nextInt(4) == 0) {
         a = 6;
      }

      if (a == this.before) { // nao repete o mesmo golpe
         a = pool[(this.random.nextInt(pool.length - 1) + 1) % pool.length];
      }

      this.before = a;
      return a;
   }

   private List<ServerPlayer> near(ServerLevel l, double r) {
      List<ServerPlayer> n = new ArrayList<>();
      for (ServerPlayer p : l.players()) {
         if (p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) < r * r) {
            n.add(p);
         }
      }

      return n;
   }

   private void face(Vec3 at, float speed) {
      Vec3 d = at.subtract(this.position());
      float yaw = (float)Math.toDegrees(Math.atan2(-d.x, d.z));
      this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, speed));
      this.yBodyRot = this.yHeadRot = this.getYRot();
      Vec3 e = at.subtract(this.getEyePosition());
      this.setXRot((float)-Math.toDegrees(Math.atan2(e.y, e.horizontalDistance())));
   }

   private void step(Vec3 to, double speed) {
      Vec3 d = to.subtract(this.position()).multiply(1, 0, 1);
      double y = this.getDeltaMovement().y;
      Vec3 v = d.lengthSqr() < 0.04 ? Vec3.ZERO : d.normalize().scale(Math.min(speed, d.length()));
      this.setDeltaMovement(v.x, y, v.z);
   }

   private void glide(Vec3 to, double pull, double most) {
      Vec3 d = to.subtract(this.position());
      Vec3 v = this.getDeltaMovement().scale(0.86).add(d.scale(pull));
      this.setDeltaMovement(v.length() > most ? v.normalize().scale(most) : v);
   }

   private void wander(ServerLevel l, Player foe) {
      Vec3 h = Vec3.atBottomCenterOf(this.home);
      switch (this.kind()) {
         case MORVANE -> {
            this.face(foe.position(), 5);
            this.step(foe.position(), foe.distanceTo(this) > 5 ? 0.16 + 0.03 * this.phase() : 0);
            if (this.tickCount % 16 == 0 && this.getDeltaMovement().horizontalDistance() > 0.05) {
               Fx.sound(l, this.position(), SoundEvents.IRON_GOLEM_STEP, 2.0, 0.5);
               new Fx(FxMsg.SHAKE, this.position()).size(0.18).life(5).send(l);
            }
         }
         case NACAR -> {
            this.turn += 0.035 + 0.008 * this.phase();
            Vec3 to = foe.position().scale(0.5).add(h.scale(0.5)).add(Math.cos(this.turn) * 15, 5.5 + Math.sin(this.turn * 1.7) * 3, Math.sin(this.turn) * 15);
            this.glide(to, 0.02, 0.85);
            this.face(this.position().add(this.getDeltaMovement().scale(10)), 20);
         }
         case SERAFEL -> {
            this.turn += 0.02;
            this.glide(h.scale(0.4).add(foe.position().scale(0.6)).add(Math.cos(this.turn) * 9, 5.0 + Math.sin(this.tickCount * 0.06), Math.sin(this.turn) * 9), 0.012, 0.5);
            this.face(foe.position(), 14);
         }
         default -> {
            this.face(foe.position(), 18);
            this.turn += 0.05;
            Vec3 side = new Vec3(Math.cos(this.turn), 0, Math.sin(this.turn)).scale(3.4);
            this.step(foe.position().add(side), 0.26 + 0.03 * this.phase());
         }
      }

      if (this.position().subtract(h).horizontalDistance() > 40) { // nao sai da arena
         this.teleportTo(h.x, h.y + (this.flies() ? 6 : 0), h.z);
      }
   }

   private void roar(ServerLevel l, int t) {
      this.setDeltaMovement(0, this.flies() ? 0.02 : this.getDeltaMovement().y, 0);
      Vec3 at = Cast.center(this);
      if (t == 12) {
         new Fx(FxMsg.SHOCK, at).size(22).color(this.c1(), this.c2()).life(30).send(l);
         new Fx(FxMsg.BURST, at).size(3.6).p(this.style()).color(this.c1(), this.c2()).life(40).send(l);
         new Fx(FxMsg.SHAKE, at).size(1.4).life(20).send(l);
         Fx.sound(l, at, this.kind() == MORVANE ? SoundEvents.RAVAGER_ROAR : this.kind() == NACAR ? SoundEvents.ELDER_GUARDIAN_CURSE : this.kind() == SERAFEL ? SoundEvents.BELL_RESONATE : SoundEvents.WARDEN_ROAR, 3.0, this.kind() == SERAFEL ? 0.6 : 0.7);
         for (ServerPlayer p : this.near(l, 9)) {
            this.shove(p, this.position(), 1.1, 0.45);
         }

         if (this.phase() > 1) {
            this.near(l, 70).forEach(p -> Story.say(p, Tale.rage(this.kind(), this.phase())));
            this.help(l);
         }
      }
   }

   private int style() {
      return this.kind() == MORVANE ? 0 : this.kind() == NACAR ? 1 : this.kind() == SERAFEL ? 5 : 7;
   }

   /** Reforco na troca de fase. */
   private void help(ServerLevel l) {
      EntityType<? extends Mob> t = this.kind() == MORVANE ? Things.FAGULHA.get() : this.kind() == NACAR ? Things.LANTERNA.get() : this.kind() == SERAFEL ? Things.ESTILHACO.get() : Things.SENTINELA.get();
      for (int i = 0; i < (this.kind() == REI ? 2 : 3); i++) {
         Mob m = t.create(l);
         if (m != null) {
            double a = i * Math.PI * 2 / 3 + this.random.nextDouble();
            Vec3 p = this.floor(l, this.position().add(Math.cos(a) * 6, 1, Math.sin(a) * 6));
            m.moveTo(p.x, p.y + 0.1, p.z, 0, 0);
            m.setTarget(this.getTarget());
            m.addTag("glyphmagic_ajudante");
            l.addFreshEntity(m);
            new Fx(FxMsg.BURST, p.add(0, 1, 0)).size(1.2).p(this.style()).color(this.c1(), this.c2()).life(24).send(l);
         }
      }
   }

   // ---- ferramentas ----

   private Vec3 floor(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y + 1.5, at.z);
      for (int i = 0; i < 20 && !l.getBlockState(p.below()).blocksMotion(); i++) {
         p = p.below();
      }

      return new Vec3(at.x, p.getY(), at.z);
   }

   private void hurt(Player p, double damage) {
      if (!p.isCreative()) {
         p.hurt(this.level().damageSources().mobAttack(this), (float)damage);
      }
   }

   private void shove(Player p, Vec3 from, double out, double up) {
      if (!p.isCreative()) {
         Vec3 d = p.position().subtract(from).multiply(1, 0, 1);
         p.setDeltaMovement((d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : d.normalize()).scale(out).add(0, up, 0));
         p.hurtMarked = true;
      }
   }

   private Cast tool() {
      return new Cast(this, Formula.of("F"), new Vec3(0, -1, 0), 0.4);
   }

   private void later(int ticks, Runnable r) {
      this.tool().delay(ticks, () -> {
         if (this.isAlive() && !this.isRemoved()) {
            r.run();
         }
      });
   }

   /** Circulo no chao que estoura depois de `wait` ticks. */
   private void mark(ServerLevel l, Vec3 at, double r, int wait, double damage) {
      Vec3 p = new Vec3(at.x, at.y + 0.08, at.z);
      new Fx(FxMsg.CIRCLE, p).size(r).p(4).color(this.c1(), this.c2()).life(wait + 4).send(l);
      this.later(wait, () -> {
         new Fx(FxMsg.PILLAR, p).size(r * 0.6).p(this.kind() == NACAR ? 7 : 9).color(this.c1(), this.c2()).life(16).send(l);
         new Fx(FxMsg.BURST, p.add(0, 0.6, 0)).size(r * 0.45).p(this.style()).color(this.c1(), this.c2()).life(20).send(l);
         Fx.sound(l, p, this.kind() == NACAR ? SoundEvents.PLAYER_SPLASH_HIGH_SPEED : this.kind() == SERAFEL ? SoundEvents.GLASS_BREAK : SoundEvents.GENERIC_EXPLODE, 0.6, 1.2);
         for (ServerPlayer v : this.near(l, 90)) {
            if (Math.hypot(v.getX() - p.x, v.getZ() - p.z) <= r + 0.2 && Math.abs(v.getY() - p.y) < 4) {
               this.hurt(v, damage);
               this.shove(v, p, 0.3, 0.45);
               if (this.kind() == MORVANE) {
                  v.setSecondsOnFire(4);
               }
            }
         }
      });
   }

   /** Onda que corre pelo chao: pule para nao levar. */
   private void wave(ServerLevel l, Vec3 at, double most, double damage) {
      Set<Player> done = new java.util.HashSet<>();
      new Fx(FxMsg.SHOCK, at.add(0, 0.2, 0)).to(new Vec3(0, 1, 0)).p(1).size(most).color(this.c1(), this.c2()).life(26).send(l);
      for (int i = 1; i <= 24; i++) {
         double r = most * Math.pow(i / 26.0, 0.6);
         this.later(i, () -> {
            for (ServerPlayer v : this.near(l, 90)) {
               double d = Math.hypot(v.getX() - at.x, v.getZ() - at.z);
               if (Math.abs(d - r) < 1.1 && v.getY() < at.y + 0.75 && v.getY() > at.y - 2 && done.add(v)) {
                  this.hurt(v, damage);
                  this.shove(v, at, 0.8, 0.5);
               }
            }
         });
      }
   }

   /** Quem esta perto deste segmento? */
   private void beam(ServerLevel l, Vec3 a, Vec3 b, double w, double damage) {
      for (ServerPlayer v : this.near(l, 90)) {
         AABB box = v.getBoundingBox().inflate(w);
         if (box.contains(a) || box.clip(a, b).isPresent()) {
            this.hurt(v, damage);
            if (this.kind() == MORVANE) {
               v.setSecondsOnFire(5);
            }
         }
      }
   }

   private Vec3 front() {
      return Vec3.directionFromRotation(0, this.getYRot());
   }

   private double hit(double base) {
      return base * (1 + 0.14 * (this.phase() - 1)) * switch (this.level().getDifficulty()) {
         case EASY -> 0.7;
         case HARD -> 1.25;
         default -> 1.0;
      };
   }

   // ---- Morvane: pesado, lento, e o chao inteiro e dele ----

   private void morvane(ServerLevel l, Player foe, int act, int t) {
      Vec3 f = this.front(), at = this.position();
      switch (act) {
         case 1 -> { // martelada: uma fila de estouros para a frente
            if (t < 18) {
               this.face(foe.position(), 6);
            }

            this.step(at, 0);
            if (t == 4) {
               Fx.sound(l, at, SoundEvents.RAVAGER_ATTACK, 2.0, 0.6);
            }

            if (t == 24) {
               Vec3 hit = this.floor(l, at.add(f.scale(4.6)));
               new Fx(FxMsg.SHOCK, hit).size(9).color(this.c1(), this.c2()).life(18).send(l);
               new Fx(FxMsg.CLOUD, hit).p(1).size(2.6).color(this.c1(), this.c2()).life(24).send(l);
               new Fx(FxMsg.SHAKE, hit).size(1.1).life(14).send(l);
               Fx.sound(l, hit, SoundEvents.ANVIL_LAND, 2.0, 0.4);
               for (ServerPlayer p : this.near(l, 14)) {
                  if (p.position().distanceTo(hit) < 4.4) {
                     this.hurt(p, this.hit(17));
                     this.shove(p, at, 1.2, 0.6);
                  }
               }

               int arms = this.phase() == 1 ? 1 : 3;
               for (int k = 0; k < arms; k++) {
                  Vec3 d = f.yRot((float)((k - (arms - 1) / 2.0) * 0.45));
                  for (int i = 0; i < 7; i++) {
                     this.mark(l, this.floor(l, hit.add(d.scale(2.6 + i * 2.5))), 1.7, 6 + i * 3, this.hit(11));
                  }
               }
            }
         }
         case 2 -> { // pisao: ondas para pular
            this.step(at, 0);
            if (t == 16 || t == 30 && this.phase() > 1 || t == 42 && this.phase() > 2) {
               new Fx(FxMsg.SHAKE, at).size(0.9).life(10).send(l);
               Fx.sound(l, at, SoundEvents.GENERIC_EXPLODE, 1.4, 0.6);
               this.wave(l, this.floor(l, at), 17, this.hit(12));
            }
         }
         case 3 -> { // sopro que varre
            this.step(at, 0);
            if (t < 16) {
               this.face(foe.position(), 8);
               this.turn = this.getYRot() - 38;
               this.sweep = this.random.nextBoolean() ? 1 : -1;
               if (t == 2) {
                  Fx.sound(l, at, SoundEvents.FIRECHARGE_USE, 2.0, 0.4);
                  new Fx(FxMsg.CIRCLE, at.add(f.scale(2.4)).add(0, 3.2, 0)).to(f).size(1.8).p(6).color(this.c1(), this.c2()).life(16).send(l);
               }
            } else if (t < 58) {
               double yaw = this.turn + 76.0 * (this.sweep > 0 ? t - 16 : 58 - t) / 42.0;
               Vec3 d = Vec3.directionFromRotation(11, (float)yaw), a = at.add(0, 3.1, 0).add(d.scale(2.2));
               this.setYRot((float)yaw);
               this.yBodyRot = this.yHeadRot = (float)yaw;
               if (t % 2 == 0) {
                  Vec3 b = this.tool().level.clip(new net.minecraft.world.level.ClipContext(a, a.add(d.scale(22)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getLocation();
                  new Fx(FxMsg.BEAM, a).to(b).size(0.9).color(this.c1(), this.c2()).life(5).send(l);
                  new Fx(FxMsg.BURST, b).size(1.1).p(0).color(this.c1(), this.c2()).life(14).send(l);
                  this.beam(l, a, b, 0.8, this.hit(8));
               }

               if (t % 8 == 0) {
                  Fx.sound(l, at, SoundEvents.BLAZE_SHOOT, 1.4, 0.5);
               }
            }
         }
         case 4 -> { // chamines: chuva de escoria
            this.step(at, 0);
            if (t == 6) {
               Fx.sound(l, at, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3.0, 0.4);
               new Fx(FxMsg.PILLAR, at.add(0, 5, 0)).size(1.6).p(16).color(this.c1(), this.c2()).life(40).send(l);
            }

            if (t > 12 && t < 50 && t % (5 - this.phase()) == 0) {
               Vec3 q = foe.position().add((this.random.nextDouble() - 0.5) * 14, 0, (this.random.nextDouble() - 0.5) * 14);
               q = this.floor(l, t % 12 == 0 ? foe.position() : q);
               this.mark(l, q, 2.0, 24, this.hit(12));
               new Fx(FxMsg.ORB, q.add(0, 24, 0)).p(0).size(0.9).to(q).color(this.c1(), this.c2()).life(1).send(l);
            }
         }
         case 6 -> { // investida
            if (t < 16) {
               this.face(foe.position(), 12);
               this.step(at, 0);
               if (t == 3) {
                  Fx.sound(l, at, SoundEvents.RAVAGER_ROAR, 2.0, 0.8);
               }

               if (t == 6) {
                  for (int i = 1; i < 8; i++) {
                     new Fx(FxMsg.CIRCLE, this.floor(l, at.add(f.scale(i * 2.4))).add(0, 0.1, 0)).size(1.4).p(3).color(this.c1(), this.c2()).life(14).send(l);
                  }
               }

               this.aim = at.add(f.scale(19));
            } else if (t < 38) {
               this.step(this.aim, 0.95);
               for (ServerPlayer p : this.near(l, 4.4)) {
                  if (p.invulnerableTime < 10) {
                     this.hurt(p, this.hit(16));
                     this.shove(p, at, 1.5, 0.7);
                  }
               }

               if (t % 4 == 0) {
                  new Fx(FxMsg.CLOUD, at).size(1.4).color(0x6A5A50, 0x9A8A80).life(16).send(l);
                  Fx.sound(l, at, SoundEvents.IRON_GOLEM_STEP, 2.0, 0.4);
               }
            } else {
               this.step(at, 0);
            }
         }
         default -> {
         }
      }
   }

   // ---- Nacar: nada no ar; o corpo tambem machuca ----

   private void nacar(ServerLevel l, Player foe, int act, int t) {
      if (t % 6 == 0) { // encostar no corpo
         for (ServerPlayer p : this.near(l, 30)) {
            for (int i = 2; i < 13; i++) {
               if (Cast.center(p).distanceTo(this.along(i * 1.6, this.position().add(0, 1.2, 0))) < 1.5) {
                  this.hurt(p, this.hit(5));
                  break;
               }
            }
         }
      }

      switch (act) {
         case 1 -> { // bote
            if (t < 20) {
               Vec3 back = this.position().subtract(foe.position()).multiply(1, 0, 1);
               this.glide(foe.position().add(back.normalize().scale(13)).add(0, 3.5, 0), 0.05, 1.0);
               this.face(Cast.center(foe), 30);
               this.aim = Cast.center(foe).add(foe.getDeltaMovement().multiply(5, 0, 5));
               if (t == 12) {
                  Vec3 d = this.aim.subtract(this.position()).normalize();
                  new Fx(FxMsg.BEAM, this.position()).to(this.position().add(d.scale(26))).size(0.16).color(this.c1(), this.c2()).life(14).send(l);
                  Fx.sound(l, this.position(), SoundEvents.ELDER_GUARDIAN_AMBIENT, 3.0, 1.4);
               }

               if (t == 19) {
                  this.from = this.aim.subtract(this.position()).normalize();
               }
            } else if (t < 36) {
               this.setDeltaMovement(this.from.scale(1.7));
               this.face(this.position().add(this.from), 60);
               for (ServerPlayer p : this.near(l, 3.6)) {
                  if (p.invulnerableTime < 10) {
                     this.hurt(p, this.hit(15));
                     this.shove(p, this.position().subtract(this.from), 1.1, 0.5);
                  }
               }
            } else if (this.phase() > 1 && t == 40 && this.random.nextInt(2) == 0) {
               this.time = 6; // emenda outro
               this.entityData.set(ACT, 1 + 16 * (++this.seq & 1023));
            }
         }
         case 2 -> { // espiral: fecha um cerco em volta de voce
            double a = t * (0.16 + 0.02 * this.phase()), r = Math.max(4.4, 13 - t * 0.12);
            if (t == 0) {
               this.aim = foe.position();
            }

            this.aim = this.aim.lerp(foe.position(), 0.03);
            Vec3 to = this.aim.add(Math.cos(a) * r, 1.6 + Math.sin(a * 0.5) * 1.2, Math.sin(a) * r);
            this.setDeltaMovement(to.subtract(this.position()).scale(0.4));
            this.face(this.position().add(this.getDeltaMovement().scale(9)), 40);
            if (t % 14 == 8) {
               this.mark(l, this.floor(l, foe.position()), 2.3, 18, this.hit(12));
            }

            if (t == 84) {
               this.wave(l, this.floor(l, this.aim), 12, this.hit(12));
            }
         }
         case 3 -> { // isca: apaga a luz e puxa
            this.glide(Vec3.atBottomCenterOf(this.home).add(0, 7, 0), 0.03, 0.7);
            this.face(Cast.center(foe), 14);
            if (t == 4) {
               Fx.sound(l, this.position(), SoundEvents.CONDUIT_ACTIVATE, 3.0, 0.5);
               this.near(l, 40).forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0, false, false)));
            }

            Vec3 lure = this.position().add(this.front().scale(3.2)).add(0, 3, 0);
            if (t > 10 && t < 50) {
               if (t % 8 == 0) {
                  new Fx(FxMsg.ZONE, lure).p(4).size(2.0).color(this.c1(), this.c2()).life(9).send(l);
               }

               for (ServerPlayer p : this.near(l, 32)) {
                  if (!p.isCreative()) {
                     Vec3 d = lure.subtract(p.position());
                     p.setDeltaMovement(p.getDeltaMovement().add(d.normalize().scale(p.isShiftKeyDown() ? 0.02 : 0.075)));
                     p.hurtMarked = true;
                  }
               }
            }

            if (t == 50) {
               new Fx(FxMsg.SHOCK, lure).size(12).color(this.c1(), this.c2()).life(20).send(l);
               Fx.sound(l, lure, SoundEvents.GENERIC_EXPLODE, 1.6, 0.8);
               for (ServerPlayer p : this.near(l, 10)) {
                  if (Cast.center(p).distanceTo(lure) < 6.5) {
                     this.hurt(p, this.hit(17));
                     this.shove(p, lure, 1.3, 0.6);
                  }
               }
            }
         }
         case 4 -> { // jatos
            this.glide(foe.position().add(this.position().subtract(foe.position()).multiply(1, 0, 1).normalize().scale(12)).add(0, 4, 0), 0.03, 0.6);
            this.face(Cast.center(foe), 14);
            if (t % 16 == 4 && t < 60) {
               this.aim = Cast.center(foe).add(foe.getDeltaMovement().multiply(4, 0, 4));
               Vec3 a = this.getEyePosition(), d = this.aim.subtract(a).normalize();
               new Fx(FxMsg.THREAD, a).to(a.add(d.scale(30))).size(0.05).color(this.c1(), this.c2()).life(9).send(l);
               Vec3 b = a.add(d.scale(30));
               this.later(9, () -> {
                  for (int k = this.phase() > 1 ? -1 : 0; k <= (this.phase() > 1 ? 1 : 0); k++) {
                     Vec3 q = a.add(d.yRot(k * 0.22F).scale(30));
                     new Fx(FxMsg.BEAM, a).to(q).size(0.5).color(this.c1(), this.c2()).life(9).send(l);
                     this.beam(l, a, q, 0.5, this.hit(11));
                  }

                  Fx.sound(l, a, SoundEvents.TRIDENT_RIPTIDE_2, 2.0, 0.8);
               });
            }
         }
         default -> { // mergulha e sai embaixo de voce
            if (t < 18) {
               this.setDeltaMovement(this.getDeltaMovement().x * 0.8, -0.75, this.getDeltaMovement().z * 0.8);
               this.face(this.position().add(0, -5, 0).add(this.front()), 20);
            } else if (t < 48) {
               this.aim = this.floor(l, foe.position());
               this.setDeltaMovement(this.aim.add(0, -9, 0).subtract(this.position()).scale(0.3));
               if (t % 5 == 0) {
                  new Fx(FxMsg.CLOUD, this.aim).size(1.2).color(0x4A6A6C, 0x9AC8C8).life(14).send(l);
                  Fx.sound(l, this.aim, SoundEvents.GRAVEL_BREAK, 1.6, 0.6);
               }

               if (t == 47) {
                  new Fx(FxMsg.CIRCLE, this.aim.add(0, 0.1, 0)).size(3.6).p(5).color(this.c1(), this.c2()).life(14).send(l);
               }
            } else if (t == 58) {
               this.teleportTo(this.aim.x, this.aim.y - 3, this.aim.z);
               this.trail.clear();
               this.setDeltaMovement(0, 1.5, 0);
               this.setXRot(-88);
               new Fx(FxMsg.PILLAR, this.aim).size(3).p(12).color(this.c1(), this.c2()).life(24).send(l);
               new Fx(FxMsg.SHAKE, this.aim).size(1.2).life(14).send(l);
               Fx.sound(l, this.aim, SoundEvents.WARDEN_EMERGE, 2.0, 1.4);
               for (ServerPlayer p : this.near(l, 14)) {
                  if (p.position().distanceTo(this.aim) < 4) {
                     this.hurt(p, this.hit(18));
                     this.shove(p, this.aim, 0.6, 1.1);
                  }
               }
            } else if (t > 58) {
               this.setDeltaMovement(this.getDeltaMovement().scale(0.9));
            } else {
               this.setDeltaMovement(Vec3.ZERO);
            }
         }
      }
   }

   // ---- Serafel: luz, cor e geometria ----

   public static final int[] HUES = {0xFF5A6A, 0x4FA8FF, 0xFFD34F, 0x66E08A};

   private void serafel(ServerLevel l, Player foe, int act, int t) {
      Vec3 h = Vec3.atBottomCenterOf(this.home), at = this.position();
      this.face(foe.position(), 12);
      switch (act) {
         case 1 -> { // lancas de vidro
            this.glide(foe.position().add(at.subtract(foe.position()).multiply(1, 0, 1).normalize().scale(9)).add(0, 5, 0), 0.02, 0.5);
            int n = 3 + this.phase() * 2;
            if (t >= 6 && t < 6 + n * 5 && (t - 6) % 5 == 0) {
               Vec3 q = this.floor(l, foe.position().add(foe.getDeltaMovement().multiply(9, 0, 9)));
               this.mark(l, q, 1.8, 17, this.hit(12));
               Vec3 top = q.add(0, 15, 0);
               new Fx(FxMsg.SWORD, top).to(new Vec3(0, -1, 0)).size(3.4).color(HUES[t / 5 % 4], 0xFFFFFF).life(17).send(l);
               Fx.sound(l, q, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0, 0.8 + t * 0.01);
            }
         }
         case 2 -> { // raios girando no centro da arena
            this.glide(h.add(0, 3.6, 0), 0.05, 0.9);
            if (t == 4) {
               new Fx(FxMsg.CIRCLE, h.add(0, 0.12, 0)).size(16).p(7).color(this.c1(), this.c2()).life(90).send(l);
               Fx.sound(l, h, SoundEvents.BEACON_ACTIVATE, 3.0, 0.6);
               this.turn = this.random.nextDouble() * 6.28;
            }

            if (t >= 26 && t < 90 && t % 2 == 0) {
               int arms = 2 + this.phase();
               for (int i = 0; i < arms; i++) {
                  double a = this.turn + (t - 26) * (0.022 + 0.004 * this.phase()) + i * Math.PI * 2 / arms;
                  Vec3 s = h.add(0, 1.0, 0), e = s.add(Math.cos(a) * 24, 0, Math.sin(a) * 24);
                  new Fx(FxMsg.BEAM, s).to(e).size(0.34).color(HUES[i % 4], 0xFFFFFF).life(4).send(l);
                  this.beam(l, s, e, 0.25, this.hit(9));
               }

               if (t % 10 == 0) {
                  Fx.sound(l, h, SoundEvents.BEACON_AMBIENT, 2.0, 1.4);
               }
            }
         }
         case 4 -> { // o chao vira vitral: so a cor da aureola e segura
            this.glide(h.add(0, 6, 0), 0.04, 0.8);
            if (t == 2) {
               this.entityData.set(TINT, 1 + this.random.nextInt(4));
               this.turn = this.random.nextInt(4) * Math.PI / 2;
               int safe = this.tint() - 1;
               for (int k = 0; k < 4; k++) {
                  double a = this.turn + k * Math.PI / 2 + Math.PI / 4;
                  for (int i = 0; i < 3; i++) {
                     double r = i == 0 ? 6 : 14, b = a + (i == 0 ? 0 : i == 1 ? -0.32 : 0.32);
                     new Fx(FxMsg.CIRCLE, h.add(Math.cos(b) * r, 0.12, Math.sin(b) * r)).size(i == 0 ? 4 : 4.6).p(4 + k).color(HUES[k], 0xFFFFFF).life(56).send(l);
                  }
               }

               this.near(l, 60).forEach(p -> Story.hint(p, "Fique na cor da auréola: " + new String[]{"vermelho", "azul", "amarelo", "verde"}[safe], HUES[safe]));
               Fx.sound(l, h, SoundEvents.BELL_BLOCK, 3.0, 0.7);
            }

            if (t == 54) {
               int safe = this.tint() - 1;
               for (int k = 0; k < 4; k++) {
                  if (k != safe) {
                     double a = this.turn + k * Math.PI / 2 + Math.PI / 4;
                     for (int i = 0; i < 3; i++) {
                        double r = i == 0 ? 6 : 14, b = a + (i == 0 ? 0 : i == 1 ? -0.32 : 0.32);
                        new Fx(FxMsg.PILLAR, h.add(Math.cos(b) * r, 0, Math.sin(b) * r)).size(3).p(13).color(HUES[k], 0xFFFFFF).life(20).send(l);
                     }
                  }
               }

               Fx.sound(l, h, SoundEvents.GLASS_BREAK, 3.0, 0.5);
               Fx.sound(l, h, SoundEvents.LIGHTNING_BOLT_IMPACT, 2.0, 1.2);
               new Fx(FxMsg.SHAKE, h).size(1.0).life(14).send(l);
               for (ServerPlayer p : this.near(l, 60)) {
                  double a = Math.atan2(p.getZ() - h.z, p.getX() - h.x) - this.turn;
                  int k = (int)Math.floor(Math.floorMod((long)Math.floor(Math.toDegrees(a)), 360L) / 90.0);
                  if (k != safe) {
                     this.hurt(p, this.hit(20));
                     this.shove(p, h, 0.4, 0.6);
                  }
               }

               this.entityData.set(TINT, 0);
            }
         }
         default -> { // mergulho
            if (t < 22) {
               this.glide(foe.position().add(0, 11, 0), 0.06, 1.0);
               this.aim = this.floor(l, foe.position());
               if (t == 8) {
                  Fx.sound(l, at, SoundEvents.PHANTOM_SWOOP, 3.0, 0.7);
               }

               if (t == 21) {
                  new Fx(FxMsg.CIRCLE, this.aim.add(0, 0.1, 0)).size(4).p(6).color(this.c1(), this.c2()).life(14).send(l);
               }
            } else if (t < 34) {
               this.setDeltaMovement(this.aim.add(0, 0.4, 0).subtract(at).scale(0.34));
               if (t == 33) {
                  new Fx(FxMsg.SHOCK, this.aim.add(0, 0.5, 0)).size(9).color(this.c1(), this.c2()).life(18).send(l);
                  new Fx(FxMsg.SHAKE, this.aim).size(0.9).life(12).send(l);
                  Fx.sound(l, this.aim, SoundEvents.GLASS_BREAK, 3.0, 0.6);
                  for (int i = 0; i < 8; i++) {
                     double a = i * Math.PI / 4;
                     new Fx(FxMsg.CRYSTAL, this.aim.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6)).to(new Vec3(Math.cos(a) * 0.6, 1, Math.sin(a) * 0.6)).size(2.2).p(12 + i * 10).color(HUES[i % 4], 0xFFFFFF).life(40).send(l);
                  }

                  for (ServerPlayer p : this.near(l, 10)) {
                     if (p.position().distanceTo(this.aim) < 4.6) {
                        this.hurt(p, this.hit(17));
                        this.shove(p, this.aim, 1.0, 0.6);
                     }
                  }

                  if (this.phase() > 1) {
                     this.wave(l, this.aim, 14, this.hit(10));
                  }
               }
            } else {
               this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
            }
         }
      }
   }

   // ---- Rei Azinhavre: duelo ----

   private void rei(ServerLevel l, Player foe, int act, int t) {
      Vec3 at = this.position(), f = this.front();
      switch (act) {
         case 1 -> { // tres cortes
            int k = t / 16, q = t % 16;
            if (q < 7) {
               this.face(foe.position(), 26);
               this.step(foe.position(), foe.distanceTo(this) > 2.6 ? 0.42 : 0);
            } else {
               this.step(at, 0);
            }

            if (q == 8 && k < 3) {
               new Fx(FxMsg.SLASH, at.add(0, 1.5, 0).add(f.scale(1.4))).to(f).size(3.0 + k * 0.6).p(k == 0 ? 0.75 : k == 1 ? 0 : 1.5).color(this.c1(), this.c2()).life(-9).send(l);
               Fx.sound(l, at, SoundEvents.PLAYER_ATTACK_SWEEP, 1.6, 0.6 + k * 0.1);
               for (ServerPlayer p : this.near(l, 5.4 + k * 0.6)) {
                  Vec3 d = p.position().subtract(at).multiply(1, 0, 1).normalize();
                  if (d.dot(f) > 0.25) {
                     this.hurt(p, this.hit(k == 2 ? 14 : 10));
                     this.shove(p, at, k == 2 ? 1.1 : 0.4, 0.3);
                  }
               }

               if (k == 2 && this.phase() > 1) { // o ultimo solta uma lamina
                  Vec3 from = at.add(0, 1.3, 0);
                  for (int i = 1; i <= 14; i++) {
                     Vec3 a = from.add(f.scale(i * 1.6 - 1.6)), b = from.add(f.scale(i * 1.6));
                     this.later(i, () -> this.beam(l, a, b, 0.6, this.hit(11)));
                  }

                  int id = new Fx(FxMsg.SLASH, from).to(f).size(3.2).p(0).color(this.c1(), this.c2()).life(16).send(l);
                  for (int i = 1; i <= 14; i++) {
                     Vec3 b = from.add(f.scale(i * 1.6));
                     this.later(i, () -> Fx.move(l, id, b, f));
                  }
               }
            }
         }
         case 2 -> { // some e aparece nas costas
            this.step(at, 0);
            if (t == 8) {
               new Fx(FxMsg.BURST, Cast.center(this)).size(1.4).p(7).color(this.c1(), this.c2()).life(20).send(l);
               Vec3 b = foe.position().subtract(foe.getLookAngle().multiply(1, 0, 1).normalize().scale(2.8));
               b = this.floor(l, b.add(0, 1, 0));
               if (Math.abs(b.y - foe.getY()) < 3) {
                  this.teleportTo(b.x, b.y, b.z);
               }

               this.face(foe.position(), 360);
               Fx.sound(l, b, SoundEvents.ENDERMAN_TELEPORT, 1.6, 0.6);
               new Fx(FxMsg.CIRCLE, b.add(0, 0.1, 0)).size(1.6).p(5).color(this.c1(), this.c2()).life(16).send(l);
            }

            if (t == 23) {
               new Fx(FxMsg.BEAM, at.add(0, 1.5, 0).add(f.scale(2.2))).to(at.add(0, 1.45, 0).add(f.scale(6.4))).size(0.22).color(this.c1(), this.c2()).life(6).send(l); // estocada
               new Fx(FxMsg.SHOCK, at.add(0, 1.45, 0).add(f.scale(5.4))).to(f).size(2.4).color(this.c1(), this.c2()).life(9).send(l);
               Fx.sound(l, at, SoundEvents.TRIDENT_THROW, 2.0, 0.6);
               for (ServerPlayer p : this.near(l, 5.5)) {
                  if (p.position().subtract(at).multiply(1, 0, 1).normalize().dot(f) > 0.2) {
                     this.hurt(p, this.hit(17));
                     this.shove(p, at, 0.9, 0.4);
                  }
               }
            } else if (t > 8 && t < 14) {
               this.face(foe.position(), 30);
            }
         }
         case 3 -> { // devolve a sua ultima magia, em verde
            this.step(at, 0);
            this.face(foe.position(), 26);
            if (t == 4) {
               Vec3 q = this.getEyePosition().add(f.scale(1.4));
               new Fx(FxMsg.CIRCLE, q).to(f).size(1.6).p(8).color(this.c1(), this.c2()).life(20).send(l);
               Fx.sound(l, at, SoundEvents.EVOKER_PREPARE_ATTACK, 1.6, 0.6);
            }

            if (t == 22 || t == 30 && this.phase() == 3) {
               Formula m = foe instanceof ServerPlayer p ? Formula.of(Mage.of(p).last) : null;
               boolean bad = m == null || m.level() == 3 || Set.of("A", "SS", "VL", "VA", "RA", "LS", "GL", "VS", "L", "RL", "MM", "HH", "VH", "LH", "SM", "AH", "GS").contains(m.form);
               String[] pool = {"F", "R", "G", "FF", "RR", "GG", "S", "FR", "VV"};
               Formula u = bad ? Formula.of(pool[this.random.nextInt(pool.length)]) : m;
               Vec3 look = Cast.center(foe).subtract(this.getEyePosition());
               Cast c = new Cast(this, u, look, 0.62 + 0.06 * this.phase());
               Magic.cast(c);
            }
         }
         case 4 -> { // o selo no chao: aneis para dentro e para fora
            this.step(at, 0);
            if (t == 2) {
               new Fx(FxMsg.CIRCLE, at.add(0, 0.12, 0)).size(9).p(9).color(this.c1(), this.c2()).life(66).send(l);
               Fx.sound(l, at, SoundEvents.CONDUIT_ACTIVATE, 2.0, 0.6);
            }

            for (int w = 0; w < 3; w++) {
               if (t == 10 + w * 16) {
                  double r = w == 0 ? 3 : w == 1 ? 6 : 9;
                  int n = w == 0 ? 6 : w == 1 ? 11 : 16;
                  for (int i = 0; i < n; i++) {
                     double a = i * Math.PI * 2 / n;
                     this.mark(l, this.floor(l, at.add(Math.cos(a) * r, 0, Math.sin(a) * r)), 1.7, 16, this.hit(12));
                  }
               }
            }
         }
         case 5 -> { // chuva de espadas
            this.step(at, 0);
            this.face(foe.position(), 20);
            if (t >= 8 && t < 52 && t % (6 - this.phase()) == 0) {
               Vec3 q = this.floor(l, foe.position().add((this.random.nextDouble() - 0.5) * 9, 0, (this.random.nextDouble() - 0.5) * 9));
               this.mark(l, q, 1.5, 20, this.hit(11));
               int id = new Fx(FxMsg.SWORD, q.add(0, 12, 0)).to(new Vec3(0, -1, 0)).size(3).color(this.c1(), this.c2()).life(30).send(l);
               for (int i = 1; i <= 6; i++) {
                  Vec3 b = q.add(0, 12 - i * 1.85, 0);
                  this.later(14 + i, () -> Fx.move(l, id, b, new Vec3(0, -1, 0)));
               }
            }
         }
         default -> { // reescrever: sobe e apaga a arena; sobra um lugar seguro
            Vec3 h = Vec3.atBottomCenterOf(this.home);
            if (t == 0) {
               this.teleportTo(h.x, h.y + 0.1, h.z);
               double a = this.random.nextDouble() * 6.28;
               this.aim = this.floor(l, h.add(Math.cos(a) * 9, 1, Math.sin(a) * 9));
               new Fx(FxMsg.CIRCLE, h.add(0, 0.12, 0)).size(20).p(9).color(this.c1(), this.c2()).life(84).send(l);
               new Fx(FxMsg.PILLAR, this.aim).size(1.6).p(14).color(0xFFF3C4, 0xFFFFFF).life(78).send(l);
               this.near(l, 60).forEach(p -> Story.hint(p, "Corra para a luz branca!", 0xFFFFFF));
               Fx.sound(l, h, SoundEvents.WARDEN_SONIC_CHARGE, 3.0, 0.5);
            }

            this.setDeltaMovement(0, t < 14 ? 0.12 : t < 70 ? 0 : -0.1, 0);
            this.setNoGravity(t < 70);
            if (t == 72) {
               new Fx(FxMsg.SHOCK, h.add(0, 1, 0)).size(40).color(this.c1(), this.c2()).life(24).send(l);
               new Fx(FxMsg.SHAKE, h).size(1.6).life(20).send(l);
               Fx.sound(l, h, SoundEvents.WARDEN_SONIC_BOOM, 3.0, 0.5);
               for (ServerPlayer p : this.near(l, 50)) {
                  if (p.position().subtract(this.aim).horizontalDistance() > 3.2) {
                     this.hurt(p, this.hit(26));
                     this.shove(p, h, 1.0, 0.7);
                  } else {
                     Mage.of(p).gain(60);
                  }
               }
            }
         }
      }
   }

   // ---- vida ----

   public boolean dazed() {
      return this.act() == OPEN;
   }

   @Override
   public boolean hurt(DamageSource s, float amount) {
      if (s.is(DamageTypes.GENERIC_KILL) || s.is(DamageTypes.FELL_OUT_OF_WORLD)) {
         return super.hurt(s, amount);
      }

      if (this.act() == ROAR || s.is(DamageTypes.IN_FIRE) || s.is(DamageTypes.ON_FIRE) || s.is(DamageTypes.LAVA) || s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL) || s.is(DamageTypes.DROWN)) {
         return false;
      }

      // fechado, ele aguenta; aberto, sente dobrado. E ninguem derruba com um golpe so.
      return super.hurt(s, Math.min(amount * (this.dazed() ? 1.7F : 0.8F), this.getMaxHealth() * (this.dazed() ? 0.10F : 0.06F)));
   }

   /** Gelo na fornalha aberta, raio na agua, sombra no vidro, luz no verdete: a runa certa abre antes da hora. */
   public void touched(Formula f) {
      Rune weak = this.kind() == MORVANE ? Rune.GELO : this.kind() == NACAR ? Rune.RAIO : this.kind() == SERAFEL ? Rune.SOMBRA : Rune.LUZ;
      if (f.runes.contains(weak) && this.level() instanceof ServerLevel l && this.act() != OPEN && this.act() != ROAR && ++this.helped >= 14) {
         this.helped = 0;
         this.tired = 0;
         this.begin(OPEN);
         new Fx(FxMsg.BURST, Cast.center(this)).size(2.4).p(1).color(weak.c1, weak.c2).life(30).send(l);
         this.near(l, 60).forEach(p -> Story.hint(p, weak.title + " abriu a guarda dele!", weak.c1));
      }
   }

   @Override
   public void die(DamageSource s) {
      boolean first = !this.isRemoved() && !this.dead;
      super.die(s);
      if (first && this.level() instanceof ServerLevel l) {
         l.getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(70.0), m -> m.getTags().contains("glyphmagic_ajudante")).forEach(Mob::kill);
         Vec3 at = Cast.center(this);
         new Fx(FxMsg.PILLAR, this.position()).size(4.0).p(34).color(this.c1(), this.c2()).life(60).send(l);
         new Fx(FxMsg.SHOCK, at).size(26.0).color(this.c1(), this.c2()).life(34).send(l);
         new Fx(FxMsg.BURST, at).size(5.0).p(this.style()).color(this.c1(), this.c2()).life(50).send(l);
         new Fx(FxMsg.SHAKE, at).size(1.6).life(26).send(l);
         Fx.sound(l, at, SoundEvents.WITHER_DEATH, 1.0, 0.8);
         Seals.fell(this, l, this.home);
      }
   }

   @Override
   protected void tickDeath() {
      if (++this.deathTime >= 40 && !this.level().isClientSide) {
         this.remove(RemovalReason.KILLED);
      } else if (this.level() instanceof ServerLevel l && this.deathTime % 5 == 0) {
         new Fx(FxMsg.BURST, this.position().add((this.random.nextDouble() - 0.5) * this.getBbWidth(), this.random.nextDouble() * this.getBbHeight(), (this.random.nextDouble() - 0.5) * this.getBbWidth())).size(1.0).p(this.style()).color(this.c1(), this.c2()).life(20).send(l);
      }
   }

   @Override
   public void travel(Vec3 v) {
      if (!this.isNoGravity()) {
         this.setDeltaMovement(this.getDeltaMovement().add(0, -0.08, 0));
      }

      this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
      if (!this.isNoGravity() && this.onGround()) {
         this.setDeltaMovement(this.getDeltaMovement().multiply(1, 0, 1));
      }

      this.calculateEntityAnimation(false);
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
   public boolean isPushable() {
      return false;
   }

   @Override
   public AABB getBoundingBoxForCulling() {
      return this.getBoundingBox().inflate(this.kind() == NACAR ? 24 : 5);
   }

   @Override
   protected SoundEvent getHurtSound(DamageSource s) {
      return this.kind() == MORVANE ? SoundEvents.IRON_GOLEM_HURT : this.kind() == NACAR ? SoundEvents.ELDER_GUARDIAN_HURT_LAND : this.kind() == SERAFEL ? SoundEvents.GLASS_HIT : SoundEvents.ANVIL_HIT;
   }

   @Override
   protected SoundEvent getDeathSound() {
      return this.kind() == MORVANE ? SoundEvents.IRON_GOLEM_DEATH : this.kind() == NACAR ? SoundEvents.ELDER_GUARDIAN_DEATH_LAND : this.kind() == SERAFEL ? SoundEvents.GLASS_BREAK : SoundEvents.ANVIL_DESTROY;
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
      t.put("Arena", NbtUtils.writeBlockPos(this.home));
      t.putInt("Fase", this.phase());
   }

   @Override
   public void readAdditionalSaveData(CompoundTag t) {
      super.readAdditionalSaveData(t);
      this.home = NbtUtils.readBlockPos(t.getCompound("Arena"));
      this.entityData.set(PHASE, Math.max(1, t.getInt("Fase")));
      this.dress();
   }
}
