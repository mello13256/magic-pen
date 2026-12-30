package com.avisnetwork.glyphmagic.magic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** Uma magia que continua existindo depois de conjurada. Da para mandar embora com a tecla de desfazer. */
public final class Live {
   public final Cast cast;
   public final int life;
   public int age;
   public boolean dead;
   public Vec3 pos;
   /** Falso para detalhes que nao fazem sentido apagar sozinhos. */
   public boolean dismissable = true;
   final Tick tick;
   Runnable end;
   private final List<Integer> fx = new ArrayList<>();

   public interface Tick {
      void run(Live l);
   }

   Live(Cast cast, int life, Vec3 pos, Tick tick) {
      this.cast = cast;
      this.life = life;
      this.pos = pos;
      this.tick = tick;
   }

   /** Mostra um efeito que some junto com a magia. */
   public Live show(Fx f) {
      this.fx.add(f.send(this.cast.level));
      return this;
   }

   public void moveTo(Vec3 to) {
      this.moveTo(to, to.subtract(this.pos));
   }

   public void moveTo(Vec3 to, Vec3 b) {
      this.pos = to;
      if (!this.fx.isEmpty()) {
         Fx.move(this.cast.level, this.fx.get(0), to, b);
      }
   }

   public Live onEnd(Runnable r) {
      this.end = r;
      return this;
   }

   public void kill() {
      this.dead = true;
   }

   void close() {
      this.fx.forEach(i -> Fx.end(this.cast.level, i, this.pos));
      this.fx.clear();
      if (this.end != null) {
         Runnable r = this.end;
         this.end = null;
         r.run();
      }
   }
}
