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

/** Guardiao de runa: flutua, muda de fase e luta com as mesmas magias do jogador. 8 e o Nulo, 11 o Escriba e 12 o Revisor. */
public class Guardian extends Monster {
   public static final int NULO = 8, SCRIBE = 11, EDITOR = 12, LAST = 12;
   private static final EntityDataAccessor<Integer> KEY = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> RUNE = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> WARD = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.INT);
   /** Gestos: recolhe a magia, solta, marca o chao, tonto, furia. */
   public static final int CHARGE = 1, LOOSE = 2, STUNT = 3, DAZE = 4, RAGE = 5;
   /** So no cliente: ha quantos ticks o gesto comecou. */
   public int actAge = 1000;
   private int seen, seq;
   private static final Set<String> NO = Set.of("A", "SS", "VL", "VA", "RA", "LS", "GL", "VS", "L", "RL", "MM", "HH", "VH", "LH", "SM", "AH", "GS");
   private final ServerBossEvent bar = new ServerBossEvent(Component.literal("Guardião"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
   private BlockPos home = BlockPos.ZERO;
   private int cool = 60, windup, phase = 1, alone, mood;
   private Formula next;
   private double orbit;
   private int special = 160, dazed, wardFor, tide, cracked;
   private boolean called;

   /** Runa de um altar ou guardiao; null para os que nao tem uma so. */
   public static Rune runeOf(int id) {
      return id >= 0 && id < 8 ? Rune.ALL[id] : id == 9 ? Rune.METAL : id == 10 ? Rune.SANGUE : null;
   }

   public static int idOf(Rune r) {
      return r.ordinal() < 8 ? r.ordinal() : r.ordinal() + 1;
   }

   public static boolean elemental(int id) {
      return runeOf(id) != null;
   }

   /** O contrario de cada runa: e o que quebra a redoma. */
   public static Rune against(Rune r) {
      return switch (r) {
         case FOGO -> Rune.GELO;
         case GELO -> Rune.FOGO;
         case RAIO -> Rune.TERRA;
         case TERRA -> Rune.RAIO;
         case VENTO -> Rune.METAL;
         case METAL -> Rune.VENTO;
         case LUZ -> Rune.SOMBRA;
         case SOMBRA -> Rune.LUZ;
         case ARCANO -> Rune.SANGUE;
         case SANGUE -> Rune.ARCANO;
      };
   }

   public static String nameOf(int r) {
      Rune u = runeOf(r);
      return r == NULO ? "Nulo, o Arquimago Apagado" : r == SCRIBE ? "O Escriba" : r == EDITOR ? "O Revisor"
         : "Guardião " + (u == Rune.ARCANO ? "Arcano" : (u == Rune.LUZ || u == Rune.SOMBRA || u == Rune.TERRA ? "da " : "do ") + u.title);
   }

   /** A runa que quebra a redoma agora. */
   public Rune key() {
      return Rune.ALL[Math.max(0, Math.min(Rune.ALL.length - 1, this.entityData.get(KEY)))];
   }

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
      double hard = hard((ServerLevel)this.level());
      this.getAttribute(Attributes.MAX_HEALTH).setBaseValue((rune == EDITOR ? 760.0 : rune == NULO ? 520.0 : rune == SCRIBE ? 420.0 : 200.0) * hard);
      this.setHealth(this.getMaxHealth());
      this.setPersistenceRequired();
      this.dress();
   }

   /** Mais gente perto, mais vida. */
   private double hard(ServerLevel l) {
      long n = l.players().stream().filter(p -> p.distanceToSqr(Vec3.atCenterOf(this.home)) < 4900.0 && !p.isSpectator()).count();
      return 1.0 + 0.5 * Math.max(0, Math.min(4, n - 1));
   }

   private void dress() {
      int r = this.rune();
      this.setCustomName(Component.literal(nameOf(r)));
      this.bar.setName(this.getCustomName());
      BossEvent.BossBarColor[] c = {BossEvent.BossBarColor.RED, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.GREEN, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.PINK, BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.WHITE, BossEvent.BossBarColor.RED, BossEvent.BossBarColor.PURPLE, BossEvent.BossBarColor.RED};
      this.bar.setColor(c[r]);
   }

   @Override
   protected void defineSynchedData() {
      super.defineSynchedData();
      this.entityData.define(RUNE, 0);
      this.entityData.define(WARD, 0);
      this.entityData.define(KEY, 0);
      this.entityData.define(ACT, 0);
   }

   private void gesture(int kind, int length) {
      this.entityData.set(ACT, kind + (Math.min(255, length) << 3) + ((++this.seq & 1023) << 11));
   }

   /** O gesto de agora, ou zero. */
   public int act() {
      return this.actAge <= this.actLength() ? this.entityData.get(ACT) & 7 : 0;
   }

   public int actLength() {
      return this.entityData.get(ACT) >> 3 & 255;
   }

   @Override
   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         int now = this.entityData.get(ACT);
         this.actAge = now != this.seen ? 0 : this.actAge + 1;
         this.seen = now;
      }
   }

   public int rune() {
      return Math.max(0, Math.min(LAST, this.entityData.get(RUNE)));
   }

   /** Quanto falta da redoma de troca de fase. */
   public int ward() {
      return this.entityData.get(WARD);
   }

   public int c1() {
      Rune r = runeOf(this.rune());
      return r != null ? r.c1 : this.rune() == EDITOR ? 0xF6F0E4 : this.rune() == SCRIBE ? 0x4B3AA8 : 0xDADAF0;
   }

   public int c2() {
      Rune r = runeOf(this.rune());
      return r != null ? r.c2 : this.rune() == EDITOR ? 0xE01A34 : this.rune() == SCRIBE ? 0xE8C27A : 0x8A4CFF;
   }

   @Override
   protected void registerGoals() {
   }

   private Rune element() {
      Rune r = runeOf(this.rune());
      return r != null ? r : Rune.ALL[this.mood % Rune.ALL.length];
   }

   private Formula pick() {
      // O Escriba so sabe copiar; o Revisor devolve o seu texto corrigido.
      if ((this.rune() == SCRIBE && this.random.nextInt(3) > 0 || this.rune() == EDITOR && this.random.nextInt(4) == 0) && this.getTarget() instanceof ServerPlayer p) {
         Formula f = Formula.of(com.avisnetwork.glyphmagic.magic.Mage.of(p).last);
         if (f != null && !NO.contains(f.form) && !f.form.equals("SSS") && f.level() <= this.phase + 1) {
            return f;
         }
      }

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
         this.entityData.set(WARD, 100);
         this.gesture(RAGE, 36);
         Rune r = runeOf(this.rune());
         this.entityData.set(KEY, (r != null ? against(r) : Rune.ALL[this.random.nextInt(Rune.ALL.length)]).ordinal());
         this.wardFor = 300;
         this.cool = 50;
         for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(this) < 3600.0) {
               com.avisnetwork.glyphmagic.magic.Mage.of(p).unban(p);
               Story.hint(p, "Redoma! Quebre com " + this.key().title, this.key().c1);
            }
         }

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

      if (this.ward() > 0 && --this.wardFor <= 0) {
         this.entityData.set(WARD, 0); // cansou de esperar
      }

      if (runeOf(this.rune()) == null && this.tickCount % 160 == 0) {
         this.mood = this.random.nextInt(Rune.ALL.length);
      }

      if (this.dazed > 0) { // redoma quebrada: cai e fica aberto
         this.dazed--;
         this.setDeltaMovement(0.0, this.getY() > this.home.getY() + 0.2 ? -0.12 : 0.0, 0.0);
         if (this.dazed % 8 == 0) {
            new Fx(FxMsg.BURST, this.position().add(0.0, 2.6, 0.0)).size(0.4).p(5).color(0xFFE28A, 0xFFFFFF).life(14).send(l);
         }

         return;
      }

      if (--this.special <= 0) {
         this.special = (this.phase == 1 ? 210 : this.phase == 2 ? 165 : 125) + this.random.nextInt(40);
         this.stunt(l, foe);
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
            Cast c = new Cast(this, this.next, look, 0.34 + 0.05 * this.phase + (elemental(this.rune()) ? 0.0 : 0.09));
            // Mira onde o jogador vai estar, mas com erro: da para desviar.
            Vec3 lead = Cast.center(foe).add(foe.getDeltaMovement().multiply(6.0, 0.0, 6.0)).add((this.random.nextDouble() - 0.5) * 1.6, 0.0, (this.random.nextDouble() - 0.5) * 1.6);
            c.look = lead.subtract(c.eye).normalize();
            Magic.cast(c);
            this.gesture(LOOSE, 14);
            this.next = null;
            this.cool = (this.phase == 1 ? 62 : this.phase == 2 ? 50 : 42) + this.random.nextInt(18);
         }
      } else if (--this.cool <= (this.ward() > 0 ? -45 : 0)) {
         this.next = this.pick();
         this.windup = 18 + 5 * this.next.level();
         this.gesture(CHARGE, this.windup + 2);
         Vec3 at = this.getEyePosition().add(look.normalize().scale(1.4));
         new Fx(FxMsg.CIRCLE, at).to(look.normalize()).size(0.9 + 0.5 * this.next.level()).p(2 + this.next.level()).color(this.next.c1(), this.next.c2()).life(this.windup).send(l);
         Fx.sound(l, at, SoundEvents.EVOKER_PREPARE_ATTACK, 1.2, 1.3 - 0.2 * this.next.level());
      }
   }

   // ---- golpes proprios ----

   /** Uma marca no chao que estoura depois: da tempo de sair. */
   private void mark(ServerLevel l, Vec3 at, double r, int wait, double damage) {
      Vec3 p = new Vec3(at.x, at.y + 0.08, at.z);
      Cast c = new Cast(this, Formula.of(String.valueOf(this.element().letter)), new Vec3(0.0, -1.0, 0.0), 0.4);
      new Fx(FxMsg.CIRCLE, p).size(r).p(4).color(this.c1(), this.c2()).life(wait + 4).send(l);
      c.delay(wait, () -> {
         if (!this.isAlive()) {
            return;
         }

         new Fx(FxMsg.PILLAR, p).size(r * 0.62).p(9).color(this.c1(), this.c2()).life(16).send(l);
         new Fx(FxMsg.BURST, p.add(0.0, 0.6, 0.0)).size(r * 0.5).p(this.element().style).color(this.c1(), this.c2()).life(20).send(l);
         Fx.sound(l, p, SoundEvents.GENERIC_EXPLODE, 0.6, 1.4);
         for (Player v : l.getEntitiesOfClass(Player.class, new net.minecraft.world.phys.AABB(p, p).inflate(r, 3.0, r))) {
            if (Math.hypot(v.getX() - p.x, v.getZ() - p.z) <= r && !v.isCreative()) {
               v.hurt(l.damageSources().indirectMagic(this, this), (float)damage);
               v.setDeltaMovement(v.getDeltaMovement().add(0.0, 0.45, 0.0));
               v.hurtMarked = true;
            }
         }
      });
   }

   private Vec3 under(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y + 1.5, at.z);
      for (int i = 0; i < 14 && !l.getBlockState(p.below()).blocksMotion(); i++) {
         p = p.below();
      }

      return new Vec3(at.x, p.getY(), at.z);
   }

   /** Cada um tem o seu jeito de tomar o chao. */
   private void stunt(ServerLevel l, Player foe) {
      if (this.windup == 0) {
         this.gesture(STUNT, 26);
      }

      Vec3 at = this.under(l, foe.position());
      double hit = elemental(this.rune()) ? 6.0 : 8.0;
      Fx.sound(l, this.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 1.6, 0.7);
      if (this.rune() == EDITOR) {
         this.revise(l, foe, at);
         return;
      }

      if (this.rune() == SCRIBE) {
         if (!this.called && this.phase > 1) {
            this.called = true;
            for (int i = 0; i < 4; i++) {
               this.call(l, com.avisnetwork.glyphmagic.world.Things.MOTH.get());
            }
         }

         for (int i = 0; i < 4 + this.phase; i++) { // uma frase inteira, letra por letra, ate voce
            Vec3 d = at.subtract(this.position()).multiply(1.0, 0.0, 1.0);
            this.mark(l, this.under(l, this.position().add(d.scale((i + 1) / (3.0 + this.phase)))), 1.9, 16 + i * 5, hit);
         }

         return;
      }

      switch (this.rune() % 4) {
         case 0 -> { // anel em volta e um buraco no meio
            for (int i = 0; i < 8; i++) {
               double a = Math.PI * i / 4.0;
               this.mark(l, this.under(l, at.add(Math.cos(a) * 4.4, 0.0, Math.sin(a) * 4.4)), 1.8, 22 + i % 2 * 8, hit);
            }

            if (this.phase > 1) {
               this.mark(l, at, 2.0, 44, hit);
            }
         }
         case 1 -> { // cruz
            for (int i = -3; i <= 3; i++) {
               this.mark(l, this.under(l, at.add(i * 2.4, 0.0, 0.0)), 1.4, 24, hit);
               if (i != 0) {
                  this.mark(l, this.under(l, at.add(0.0, 0.0, i * 2.4)), 1.4, 24, hit);
               }
            }
         }
         case 2 -> { // perseguicao
            Cast c = new Cast(this, Formula.of("F"), new Vec3(0.0, -1.0, 0.0), 0.4);
            for (int i = 0; i < 3 + this.phase * 2; i++) {
               c.delay(1 + i * 9, () -> {
                  if (this.isAlive() && foe.isAlive()) {
                     this.mark(l, this.under(l, foe.position().add(foe.getDeltaMovement().multiply(8.0, 0.0, 8.0))), 1.7, 15, hit);
                  }
               });
            }
         }
         default -> { // chuva
            for (int i = 0; i < 6 + this.phase * 3; i++) {
               this.mark(l, this.under(l, at.add((this.random.nextDouble() - 0.5) * 15.0, 0.0, (this.random.nextDouble() - 0.5) * 15.0)), 1.7, 16 + this.random.nextInt(26), hit);
            }
         }
      }
   }

   /** O Revisor corta uma runa sua, passa a caneta no chao e chama os copistas. */
   private void revise(ServerLevel l, Player foe, Vec3 at) {
      int turn = this.tide++ % 3;
      if (turn == 0) {
         for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(this) < 3600.0 && !p.isCreative()) {
               com.avisnetwork.glyphmagic.magic.Mage m = com.avisnetwork.glyphmagic.magic.Mage.of(p);
               Formula f = Formula.of(m.last);
               Rune r = f == null ? Rune.ALL[this.random.nextInt(Rune.ALL.length)] : f.runes.get(this.random.nextInt(f.runes.size()));
               if (this.ward() == 0 || r != this.key()) {
                  m.ban(p, r, 180 + 40 * this.phase);
                  Story.hint(p, "Riscou a sua runa de " + r.title + "!", 0xE01A34);
                  new Fx(FxMsg.SLASH, p.getEyePosition().add(p.getLookAngle().scale(1.6))).to(p.getLookAngle()).size(1.4).p(0.4).color(0xE01A34, 0xFFFFFF).life(-10).send(l);
               }
            }
         }

         Fx.sound(l, this.position(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 3.0, 0.5);
      } else if (turn == 1) {
         double a = Math.atan2(at.z - this.getZ(), at.x - this.getX());
         for (int k = this.phase > 1 ? -1 : 0; k <= (this.phase > 1 ? 1 : 0); k++) { // riscos de caneta
            Vec3 d = new Vec3(Math.cos(a + k * 0.55), 0.0, Math.sin(a + k * 0.55));
            for (int i = 1; i < 9; i++) {
               this.mark(l, this.under(l, this.position().add(d.scale(i * 2.3))), 1.5, 20 + i * 2, 9.0);
            }
         }
      } else if (this.phase > 1 && l.getEntitiesOfClass(Critters.Scribe.class, this.getBoundingBox().inflate(40.0)).size() < 2) {
         for (int i = 0; i < this.phase - 1; i++) {
            this.call(l, com.avisnetwork.glyphmagic.world.Things.SCRIBE.get());
         }

         this.call(l, com.avisnetwork.glyphmagic.world.Things.BLOT.get());
      } else {
         for (int i = 0; i < 10; i++) {
            double a = Math.PI * i / 5.0;
            this.mark(l, this.under(l, at.add(Math.cos(a) * 5.0, 0.0, Math.sin(a) * 5.0)), 1.9, 26, 8.0);
         }
      }
   }

   private void call(ServerLevel l, EntityType<? extends net.minecraft.world.entity.Mob> t) {
      net.minecraft.world.entity.Mob m = t.create(l);
      if (m != null) {
         Vec3 p = this.under(l, this.position().add((this.random.nextDouble() - 0.5) * 9.0, 0.0, (this.random.nextDouble() - 0.5) * 9.0));
         m.moveTo(p.x, p.y + 0.1, p.z, 0.0F, 0.0F);
         m.setTarget(this.getTarget());
         m.addTag("glyphmagic_ajudante");
         l.addFreshEntity(m);
         new Fx(FxMsg.BURST, p.add(0.0, 1.0, 0.0)).size(1.2).p(3).color(0x2A1650, 0xE8C27A).life(24).send(l);
      }
   }

   /** Uma magia encostou nele. Se a redoma estiver de pe, so a runa certa racha. */
   public void touched(Formula f, boolean element) {
      if (this.ward() <= 0 || this.tickCount - this.cracked < 8 || !(this.level() instanceof ServerLevel l) || !f.runes.contains(this.key())) {
         return;
      }

      this.cracked = this.tickCount;
      int left = this.ward() - (element ? 26 : 10) - 8 * f.level();
      this.entityData.set(WARD, Math.max(0, left));
      Vec3 at = this.position().add(0.0, 1.6, 0.0);
      Fx.sound(l, at, SoundEvents.GLASS_BREAK, 1.2, left <= 0 ? 0.6 : 1.3);
      new Fx(FxMsg.SHOCK, at).size(4.0).color(this.key().c1, this.key().c2).life(10).send(l);
      if (left <= 0) {
         this.dazed = 75;
         this.gesture(DAZE, 75);
         this.windup = 0;
         this.next = null;
         new Fx(FxMsg.BURST, at).size(3.0).p(1).color(this.key().c1, this.key().c2).life(36).send(l);
         new Fx(FxMsg.SHAKE, at).size(0.9).life(14).send(l);
         Fx.sound(l, at, SoundEvents.BEACON_DEACTIVATE, 1.6, 0.8);
         for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(this) < 3600.0) {
               Story.hint(p, "Redoma quebrada: bate agora!", 0xFFE28A);
            }
         }
      }
   }

   public boolean dazed() {
      return this.dazed > 0;
   }

   @Override
   public boolean hurt(DamageSource s, float amount) {
      if (this.ward() > 0 && !s.is(DamageTypes.GENERIC_KILL) && !s.is(DamageTypes.FELL_OUT_OF_WORLD) || s.is(DamageTypes.IN_FIRE) || s.is(DamageTypes.ON_FIRE) || s.is(DamageTypes.IN_WALL) || s.is(DamageTypes.FALL)) {
         return false;
      }

      return super.hurt(s, Math.min(amount * (this.dazed > 0 ? 1.5F : 1.0F), this.getMaxHealth() * 0.14F));
   }

   @Override
   public void die(DamageSource s) {
      boolean first = !this.isRemoved() && !this.dead;
      super.die(s);
      if (first && this.level() instanceof ServerLevel l) {
         l.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, this.getBoundingBox().inflate(60.0), m -> m.getTags().contains("glyphmagic_ajudante")).forEach(m -> m.kill());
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
