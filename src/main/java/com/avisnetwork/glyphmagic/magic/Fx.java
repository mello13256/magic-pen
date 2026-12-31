package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Monta e manda um efeito visual. */
public final class Fx {
   private static final AtomicInteger IDS = new AtomicInteger(1);
   private final FxMsg m = new FxMsg();
   /** Enquanto a magia de quem veste o Selo roda, todo efeito sai marcado. */
   static int now;

   public Fx(int kind, Vec3 at) {
      this.m.kind = kind;
      this.m.jade = now;
      this.m.a = at;
      this.m.b = new Vec3(0.0, 1.0, 0.0);
   }

   public Fx(int kind, Entity e) {
      this(kind, e.position());
      this.m.ea = e.getId();
   }

   Fx jade(int j) {
      this.m.jade = Math.max(this.m.jade, j);
      return this;
   }

   public Fx to(Vec3 b) {
      this.m.b = b;
      return this;
   }

   public Fx to(Entity e) {
      this.m.eb = e.getId();
      this.m.b = Cast.center(e);
      return this;
   }

   public Fx from(Entity e) {
      this.m.ea = e == null ? -1 : e.getId();
      return this;
   }

   public Fx size(double s) {
      this.m.size = (float)s;
      return this;
   }

   public Fx p(double p) {
      this.m.p = (float)p;
      return this;
   }

   public Fx block(BlockState s) {
      this.m.p = Block.getId(s);
      return this;
   }

   public Fx color(int c1, int c2) {
      this.m.c1 = c1;
      this.m.c2 = c2;
      return this;
   }

   public Fx life(int ticks) {
      this.m.ticks = ticks;
      return this;
   }

   public int send(ServerLevel level) {
      this.m.id = IDS.getAndIncrement();
      Net.near(level, this.m.a, this.m);
      return this.m.id;
   }

   public static void move(ServerLevel level, int id, Vec3 to, Vec3 b) {
      Net.near(level, to, new FxMsg.Move(id, to, b));
   }

   public static void end(ServerLevel level, int id, Vec3 near) {
      Net.near(level, near, new FxMsg.Move(id, null, null));
   }

   public static void sound(ServerLevel level, Vec3 at, SoundEvent s, double volume, double pitch) {
      level.playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, (float)volume, (float)pitch);
   }

   public static void particles(ServerLevel level, ParticleOptions p, Vec3 at, int n, double spread, double speed) {
      level.sendParticles(p, at.x, at.y, at.z, n, spread, spread, spread, speed);
   }
}
