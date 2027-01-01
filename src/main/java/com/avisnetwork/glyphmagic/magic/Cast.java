package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.Config;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Uma conjuracao: quem, o que, para onde. Tambem guarda as ferramentas que toda magia usa. */
public final class Cast {
   private static int serials;
   public final LivingEntity caster;
   public final ServerLevel level;
   public final Formula f;
   /** Elemento extra. Nasce com a formula, mas uma magia viva troca de carga quando outra encosta nela. */
   public Rune inf;
   /** 1: esta guardada numa armadilha. */
   int trap;
   public final double power;
   public final int serial = serials++;
   /** Cor do Selo de Verdete: ver Regalia.jade. */
   final int jade;
   public Vec3 look;
   public Vec3 eye;
   /** Riscos desenhados: pares (comeco, fim) como direcoes no mundo. */
   public List<Vec3[]> strokes = List.of();
   public int c1;
   public int c2;
   /** 0 = conjurada pelo jogador; mais que isso = repeticao do eco ou bloco de programa. */
   public int repeat;
   public LivingEntity prey;
   public String failed;
   final RandomSource rnd;
   final Map<Live, Runnable> quiet = new HashMap<>();
   long lastImpact = -99L;
   long lastExtra = -99L;
   private long lastStrike = -99L;
   private int impacts;
   int chain;
   long chainTick;

   public Cast(LivingEntity caster, Formula f, Vec3 look, double power) {
      this.caster = caster;
      this.level = (ServerLevel)caster.level();
      this.f = f;
      this.inf = f.infusion;
      this.look = look.lengthSqr() < 1.0E-6 ? caster.getLookAngle() : look.normalize();
      this.eye = caster.getEyePosition();
      this.power = power;
      this.c1 = f.c1();
      this.c2 = f.c2();
      this.rnd = caster.getRandom();
      this.jade = Regalia.jade(caster, f);
   }

   /** Toque leve de elemento, para golpes com arma gravada. */
   public static void mark(LivingEntity who, Formula f, LivingEntity e, double k) {
      if (who.level() instanceof ServerLevel && !friend(who, e)) {
         Cast c = new Cast(who, f, who.getLookAngle(), 1.0);
         Touch.rune(c, f.main(), e, k);
         c.fx(FxMsg.BURST, center(e)).size(0.45).p(f.main().style).life(14).send(c.level);
      }
   }

   // ---- mira ----

   public static Vec3 center(Entity e) {
      return e.position().add(0.0, e.getBbHeight() * 0.55, 0.0);
   }

   /** Um pouco a frente e a direita, de onde os feixes saem. */
   Vec3 hand() {
      Vec3 side = this.look.cross(new Vec3(0.0, 1.0, 0.0));
      side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
      return this.eye.add(this.look.scale(0.9)).add(side.scale(0.35)).add(0.0, -0.3, 0.0);
   }

   /** Atualiza para onde o conjurador esta olhando agora. */
   void follow() {
      if (this.repeat == 0) {
         this.eye = this.caster.getEyePosition();
         if (this.caster instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null) {
            this.look = center(m.getTarget()).subtract(this.eye).normalize();
         } else if (this.caster instanceof Player) {
            this.look = this.caster.getLookAngle();
         }
      }
   }

   BlockHitResult block(Vec3 from, Vec3 to) {
      return this.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.caster));
   }

   /** O que esta na mira: criatura (com folga) ou parede ou o ar no fim do alcance. */
   Vec3 aim(double range) {
      LivingEntity e = this.mark(range);
      return e != null ? center(e) : this.wall(range);
   }

   Vec3 wall(double range) {
      BlockHitResult h = this.block(this.eye, this.eye.add(this.look.scale(range)));
      return h.getType() == HitResult.Type.MISS ? h.getLocation() : h.getLocation().subtract(this.look.scale(0.15));
   }

   /** A mira, mas encostada no chao. */
   Vec3 ground(double range) {
      return this.floor(this.aim(range));
   }

   Vec3 floor(Vec3 p) {
      BlockHitResult h = this.block(p.add(0.0, 1.2, 0.0), p.add(0.0, -24.0, 0.0));
      return h.getType() == HitResult.Type.MISS ? p : h.getLocation();
   }

   LivingEntity mark(double range) {
      if (this.prey != null && this.prey.isAlive()) {
         return this.prey;
      }

      LivingEntity best = null;
      double score = 0.0;
      double wall = this.wall(range).distanceTo(this.eye) + 1.0;
      for (LivingEntity e : this.living(this.eye.add(this.look.scale(range / 2.0)), range / 2.0 + 2.0)) {
         Vec3 to = center(e).subtract(this.eye);
         double d = to.length();
         double off = to.subtract(this.look.scale(to.dot(this.look))).length() - e.getBbWidth() * 0.5;
         double s = 1.0 / (1.0 + Math.max(0.0, off) + d * 0.02);
         if (d <= wall && to.dot(this.look) > 0.0 && off < 0.6 + d * 0.07 && s > score) {
            score = s;
            best = e;
         }
      }

      return best;
   }

   // ---- quem ----

   public boolean ally(Entity e) {
      return friend(this.caster, e);
   }

   public static boolean friend(LivingEntity who, Entity e) {
      if (e == who) {
         return true;
      }

      if (Summons.ownerOf(e) == who) {
         return true;
      }

      if (who instanceof net.minecraft.world.entity.Mob && !Summons.isSummon(who)) {
         return !(e instanceof Player) && !Summons.isSummon(e); // chefes so machucam jogadores e invocados
      }

      if (Summons.ownerOf(e) == who || who.isAlliedTo(e) || e instanceof net.minecraft.world.entity.TamableAnimal t && t.getOwner() == who) {
         return true;
      }

      return e instanceof Player && !Config.PVP.get();
   }

   List<LivingEntity> living(Vec3 at, double r) {
      return this.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> e.isAlive() && !(e instanceof ArmorStand) && !(e instanceof Player p && (p.isCreative() || p.isSpectator())) && !this.ally(e)
         && center(e).distanceToSqr(at) <= (r + e.getBbWidth() * 0.5) * (r + e.getBbWidth() * 0.5));
   }

   List<LivingEntity> nearest(Vec3 at, double r) {
      List<LivingEntity> l = new ArrayList<>(this.living(at, r));
      l.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
      return l;
   }

   List<LivingEntity> allies(Vec3 at, double r) {
      return this.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> e.isAlive() && (e == this.caster || Summons.ownerOf(e) == this.caster || this.caster instanceof Player && e instanceof Player && this.ally(e)));
   }

   /** Todos que um segmento atravessa. */
   List<LivingEntity> along(Vec3 a, Vec3 b, double width) {
      List<LivingEntity> l = new ArrayList<>();
      for (LivingEntity e : this.living(a.add(b).scale(0.5), a.distanceTo(b) / 2.0 + width + 2.0)) {
         AABB box = e.getBoundingBox().inflate(width);
         Optional<Vec3> hit = box.clip(a, b);
         if (hit.isPresent() || box.contains(a)) {
            l.add(e);
         }
      }

      return l;
   }

   // ---- o que acontece ----

   public boolean hit(LivingEntity e, double damage) {
      return Touch.hit(this, e, damage, true);
   }

   /** Dano sem espalhar elemento (para golpes repetidos). */
   public boolean poke(LivingEntity e, double damage) {
      return Touch.hit(this, e, damage, false);
   }

   void blast(Vec3 at, double r, double damage) {
      for (LivingEntity e : this.living(at, r)) {
         double k = 1.0 - 0.5 * Math.min(1.0, center(e).distanceTo(at) / r);
         this.hit(e, damage * k);
      }
   }

   void push(LivingEntity e, Vec3 v) {
      double k = 1.0 - Math.min(0.9, e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
      e.setDeltaMovement(e.getDeltaMovement().add(v.scale(k)));
      e.hurtMarked = true;
      e.hasImpulse = true;
      e.fallDistance = 0.0F;
   }

   void pull(LivingEntity e, Vec3 to, double force) {
      Vec3 d = to.subtract(center(e));
      double n = d.length();
      if (n > 0.3) {
         double k = 1.0 - Math.min(0.85, e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE));
         e.setDeltaMovement(e.getDeltaMovement().scale(0.75).add(d.scale(force * k * Math.min(1.0, n / 2.0) / n)));
         e.hurtMarked = true;
         e.fallDistance = 0.0F;
      }
   }

   /** A carga extra acontece em cada impacto, com folego para nao virar bagunca. */
   public void impact(Vec3 at) {
      long now = this.level.getGameTime();
      if (now - this.lastStrike >= 4L) {
         this.lastStrike = now;
         Weave.strike(this, at);
      }

      if (this.inf != null && this.impacts < 14 && now - this.lastImpact >= 5L) {
         this.lastImpact = now;
         this.impacts++;
         Touch.impact(this, this.inf, at);
      }
   }

   /** Formulas cujo elemento extra ja agiu de verdade (para o teste). */
   static final java.util.Set<String> SPICED = new java.util.HashSet<>();

   /** O elemento extra agiu agora. */
   void spiced() {
      SPICED.add(this.f.id);
      this.lastExtra = this.level.getGameTime();
   }

   void charge(Rune r) {
      this.inf = r;
      this.impacts = 0;
      this.lastImpact = -99L;
      this.c2 = r.c1;
   }

   // ---- coisas vivas ----

   Live live(int life, Vec3 at, Live.Tick t) {
      return Magic.add(new Live(this, life, at, t));
   }

   void later(int ticks, Runnable r) {
      Live l = this.live(Math.max(1, ticks), this.eye, null).onEnd(r);
      l.dismissable = true;
   }

   /** Para quem esta fora do pacote: roda daqui a alguns ticks. */
   public void delay(int ticks, Runnable r) {
      Live l = this.live(Math.max(1, ticks), this.eye, null).onEnd(r);
      l.dismissable = false;
   }

   /** O que rodar se a magia for desfeita antes da hora (sem o estouro final). */
   void onDismiss(Live l, Runnable r) {
      this.quiet.put(l, r);
   }

   // ---- enfeites ----

   Fx fx(int kind, Vec3 at) {
      return new Fx(kind, at).jade(this.jade).color(this.c1, this.c2);
   }

   Fx fx(int kind, Entity e) {
      return new Fx(kind, e).jade(this.jade).color(this.c1, this.c2);
   }

   void burst(Vec3 at, double size, Rune r) {
      new Fx(FxMsg.BURST, at).jade(this.jade).size(size).p(r.style).color(r.c1, r.c2).life(30).send(this.level);
   }

   void burst(Vec3 at, double size) {
      this.burst(at, size, this.f.main());
      if (this.f.second() != this.f.main()) {
         this.burst(at, size * 0.8, this.f.second());
      }

      if (this.inf != null) {
         this.burst(at, size * 0.8, this.inf);
      }
   }

   void shock(Vec3 at, double r) {
      this.fx(FxMsg.SHOCK, at).size(r).life(10 + (int)(r * 1.3)).send(this.level);
   }

   void shake(Vec3 at, double k) {
      this.fx(FxMsg.SHAKE, at).size(k).life((int)(6 + k * 10)).send(this.level);
   }

   void sound(Vec3 at, SoundEvent s, double v, double p) {
      Fx.sound(this.level, at, s, v, p);
   }

   /** O bloco do chao ali embaixo, para as pedras combinarem com o lugar. */
   BlockState soil(Vec3 at) {
      BlockPos p = BlockPos.containing(at.x, at.y + 0.4, at.z);
      for (int i = 0; i < 6; i++) {
         BlockState s = this.level.getBlockState(p);
         if (s.isCollisionShapeFullBlock(this.level, p) && !s.hasBlockEntity()) {
            return s;
         }

         p = p.below();
      }

      return Blocks.STONE.defaultBlockState();
   }

   double rand(double r) {
      return (this.rnd.nextDouble() * 2.0 - 1.0) * r;
   }

   Vec3 around(Vec3 at, double r) {
      double a = this.rnd.nextDouble() * Math.PI * 2.0, d = Math.sqrt(this.rnd.nextDouble()) * r;
      return at.add(Math.cos(a) * d, 0.0, Math.sin(a) * d);
   }
}
