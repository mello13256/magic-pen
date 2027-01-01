package com.avisnetwork.glyphmagic.client;

import com.avisnetwork.glyphmagic.net.FxMsg;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Todos os efeitos vivos na tela. O servidor diz o que; aqui se decide como fica bonito. */
public final class Fxs {
   private static final List<V> ALL = new ArrayList<>();
   private static double clock;
   private static boolean warm;
   static double shake;

   private static final class V {
      FxMsg m;
      int age;
      int life;
      boolean still; // veio com duracao negativa: aparece parado ou voa sozinho de a ate b
      Vec3 pos, old, b, oldB;
      Vec3[] rope;
      Vec3[] ropeV;
      final List<Vec3> trail = new ArrayList<>();
      final double seed = Dust.RND.nextDouble() * 50;
      int kill = -1;

      double left(float pt) {
         return this.kill >= 0 ? this.kill - pt : this.life - this.age - pt;
      }
   }

   private Fxs() {
   }

   public static void clear() {
      ALL.clear();
      Dust.clear();
   }

   public static int count() {
      return ALL.size();
   }

   private static int fadeOut(int kind) {
      return switch (kind) {
         case FxMsg.ORB, FxMsg.ROCK, FxMsg.SLASH, FxMsg.SWORD, FxMsg.MOON, FxMsg.DISC -> 2;
         case FxMsg.ROPE, FxMsg.BOLT -> 3;
         case FxMsg.DRAGON -> 16;
         default -> 10;
      };
   }

   public static void add(FxMsg m) {
      if (Minecraft.getInstance().level == null) {
         return;
      }

      Shade.jade = jade(m);
      put(m);
      Shade.jade = false;
   }

   private static void put(FxMsg m) {

      if (m.kind == FxMsg.SHAKE) {
         double d = m.a.distanceTo(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
         shake = Math.min(1.6, Math.max(shake, m.size * Math.max(0, 1 - d / 48)));
         return;
      }

      if (m.kind == FxMsg.BURST) {
         Dust.burst((int)m.p, m.a, m.size, m.c1, m.c2);
         return;
      }

      V v = new V();
      v.m = m;
      v.still = m.ticks < 0;
      v.life = Math.max(1, Math.abs(m.ticks));
      v.pos = v.old = m.a;
      v.b = v.oldB = m.b;
      if (m.kind == FxMsg.CLOUD && m.p < 2) {
         puffs(m);
         return;
      }

      if (ALL.size() > 500) {
         ALL.remove(0);
      }

      ALL.add(v);
   }

   private static void puffs(FxMsg m) {
      int n = (int)(7 + m.size * 7);
      for (int i = 0; i < n; i++) {
         Vec3 d = Dust.ball(m.size * 0.7);
         d = new Vec3(d.x, Math.abs(d.y) * 0.8, d.z);
         if (m.p >= 1) {
            boolean hot = i % 3 != 0;
            Dust.smoke(m.a.add(d.scale(0.5)), d.scale(0.12).add(0, 0.03, 0), m.size * (0.45 + Dust.RND.nextDouble() * 0.4), m.ticks / 2 + Dust.RND.nextInt(Math.max(1, m.ticks / 2)), hot ? Dust.mix(m.c1, m.c2, Dust.RND.nextDouble() * 0.7) : 0x40302A, hot ? 1.0F : 0.7F);
         } else {
            Dust.smoke(m.a.add(d.scale(0.5)), d.scale(0.13).add(0, 0.02, 0), m.size * (0.5 + Dust.RND.nextDouble() * 0.5), m.ticks / 2 + Dust.RND.nextInt(Math.max(1, m.ticks / 2)), Dust.mix(m.c1, m.c2, Dust.RND.nextDouble()), 0.75F);
         }
      }

      if (m.p >= 1) { // clarao
         Dust.P p = Dust.add(0, m.a, Vec3.ZERO, m.size * 1.5, 6, 0xFFFFFF, m.c1);
         p.drag = 1;
      }
   }

   public static void move(FxMsg.Move m) {
      for (V v : ALL) {
         if (v.m.id == m.id()) {
            if (m.pos() == null) {
               if (v.kill < 0) {
                  v.kill = fadeOut(v.m.kind);
               }
            } else {
               v.pos = m.pos();
               v.b = m.b();
            }

            return;
         }
      }
   }

   /** Brilho em volta de um altar. */
   public static void altar(net.minecraft.core.BlockPos at, int rune) {
      com.avisnetwork.glyphmagic.core.Rune r = com.avisnetwork.glyphmagic.story.Guardian.runeOf(rune);
      int c1 = r != null ? r.c1 : rune == 12 ? 0xF6F0E4 : rune == 11 ? 0x4B3AA8 : 0xDADAF0, c2 = r != null ? r.c2 : rune == 12 ? 0xE01A34 : rune == 11 ? 0xE8C27A : 0x8A4CFF;
      Vec3 m = Vec3.atBottomCenterOf(at);
      for (int i = 0; i < 3; i++) {
         double a = Dust.RND.nextDouble() * 6.283;
         Dust.puff(r == null ? 3 : r.style, m.add(Math.cos(a) * 1.1, Dust.RND.nextDouble() * 1.6, Math.sin(a) * 1.1), new Vec3(0, 0.04, 0), 1, c1, c2);
      }

      long now = System.currentTimeMillis();
      if (now - ALTARS.getOrDefault(at, 0L) > 3600) {
         ALTARS.put(at.immutable(), now);
         FxMsg f = new FxMsg();
         f.id = -1;
         f.kind = FxMsg.CIRCLE;
         f.a = m.add(0, 1.9, 0);
         f.b = new Vec3(0, 1, 0);
         f.size = 1.3F;
         f.p = 5;
         f.c1 = c1;
         f.c2 = c2;
         f.ticks = 84;
         add(f);
      }
   }

   /** Brilhos dos blocos novos: 0-9 runa, 20 mesa, 21 brasa em perigo, 22 ancora. */
   public static void sparkle(net.minecraft.core.BlockPos at, int kind, double h) {
      Vec3 m = Vec3.atBottomCenterOf(at).add(0, h, 0);
      if (kind == 20) {
         double a = Dust.RND.nextDouble() * 6.283;
         Dust.puff(4, m.add(Math.cos(a) * 0.45, 0.1, Math.sin(a) * 0.45), new Vec3(0, 0.03, 0), 0.6, 0x6FB8FF, 0xE8D8FF);
      } else if (kind == 21) {
         for (int i = 0; i < 4; i++) {
            Dust.puff(0, m.add(Dust.ball(0.3)), new Vec3(Dust.r(0.03), 0.09, Dust.r(0.03)), 1.3, 0xFF7A1E, 0xFFE28A);
         }
      } else if (kind == 22) {
         for (int i = 0; i < 2; i++) {
            Vec3 d = Dust.ball(1.6);
            Dust.P p = Dust.add(1, m.add(d), d.scale(-0.08), 0.03, 14, 0x8A5CFF, 0xE8C27A);
            p.drag = 1;
         }
      } else {
         com.avisnetwork.glyphmagic.core.Rune r = com.avisnetwork.glyphmagic.core.Rune.ALL[Math.floorMod(kind, 10)];
         Dust.puff(r.style, m.add(Dust.r(0.3), 0.05, Dust.r(0.3)), new Vec3(0, 0.05, 0), 0.8, r.c1, r.c2);
      }
   }

   /** Quem segura uma arma gravada solta o elemento dela aos poucos. */
   static void held(ClientLevel level) {
      if ((int)clock % 4 != 0) {
         return;
      }

      for (net.minecraft.world.entity.player.Player p : level.players()) {
         com.avisnetwork.glyphmagic.core.Formula f = com.avisnetwork.glyphmagic.world.Engrave.formula(p.getMainHandItem());
         boolean mine = p == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
         if (f != null && !p.isInvisible() && !mine) {
            Vec3 look = Vec3.directionFromRotation(0, p.yBodyRot), s = Shade.side(look);
            Vec3 at = p.position().add(0, p.getBbHeight() * 0.45, 0).add(s.scale(0.42)).add(look.scale(0.45));
            Dust.puff(f.main().style, at.add(look.scale(Dust.RND.nextDouble() * 0.6)).add(0, Dust.RND.nextDouble() * 0.6, 0), new Vec3(0, 0.02, 0), 0.45, f.c1(), f.c2());
         }
      }
   }

   private static final java.util.Map<net.minecraft.core.BlockPos, Long> ALTARS = new java.util.HashMap<>();

   // ---- relogio ----

   public static void tick() {
      long begun = System.nanoTime();
      run();
      Meter.ticked(System.nanoTime() - begun);
   }

   private static void run() {
      clock++;
      shake *= 0.86;
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null) {
         clear();
         return;
      }

      Dust.tick();
      for (int i = ALL.size() - 1; i >= 0; i--) {
         V v = ALL.get(i);
         v.age++;
         if (v.kill > 0) {
            v.kill--;
         }

         if (v.age >= v.life || v.kill == 0) {
            if (v.m.kind == FxMsg.CRYSTAL && v.m.p < 200) {
               Shade.jade = jade(v.m);
               crack(v);
               Shade.jade = false;
            }

            ALL.remove(i);
            continue;
         }

         Shade.jade = jade(v.m);
         emit(v, level);
         Shade.jade = false;
      }
   }

   private static void crack(V v) {
      for (int k = 0; k < 7; k++) {
         Dust.P p = Dust.add(2, v.pos.add(v.b.scale(v.m.size * Dust.RND.nextDouble() * 0.7)).add(Dust.ball(0.2)), Dust.ball(0.13).add(0, 0.08, 0), 0.12 + v.m.size * 0.03, 16 + Dust.RND.nextInt(10), v.m.c1, v.m.c2);
         p.grav = 0.035;
      }
   }

   private static Vec3 now(V v, ClientLevel level, float pt) {
      if (v.m.ea >= 0) {
         Entity e = level.getEntity(v.m.ea);
         if (e != null) {
            return e.getPosition(pt);
         }
      }

      return v.old.lerp(v.pos, pt);
   }

   private static Vec3 mid(Entity e, float pt) {
      return e.getPosition(pt).add(0, e.getBbHeight() * 0.55, 0);
   }

   /** De onde sai um efeito preso a alguem: a mao, se for o proprio jogador em primeira pessoa. */
   private static Vec3 grip(int id, Vec3 other, ClientLevel level, float pt) {
      Entity e = id >= 0 ? level.getEntity(id) : null;
      if (e == null) {
         return other;
      }

      if (e == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
         Vec3 look = e.getViewVector(pt), s = Shade.side(look);
         return e.getEyePosition(pt).add(look.scale(0.7)).add(s.scale(0.36)).add(0, -0.28, 0);
      }

      return e instanceof net.minecraft.world.entity.player.Player ? e.getPosition(pt).add(0, e.getBbHeight() * 0.62, 0).add(e.getViewVector(pt).scale(0.5)) : mid(e, pt);
   }

   private static void emit(V v, ClientLevel level) {
      FxMsg m = v.m;
      Vec3 move = v.pos.subtract(v.old);
      v.old = v.pos;
      v.oldB = v.b;
      switch (m.kind) {
         case FxMsg.ORB -> {
            Vec3 at = helix(v, v.pos, 0);
            int style = (int)m.p == 6 ? 0 : (int)m.p;
            int n = m.p == 6 ? 10 : move.lengthSqr() > 0.01 ? m.size < 0.8 ? 2 : 4 : 1;
            for (int i = 0; i < n; i++) {
               Vec3 p = m.p == 6 ? at.add(Dust.ball(m.size * 0.6 * Math.min(1, v.age / 60.0))) : at.subtract(move.scale(Dust.RND.nextDouble())).add(Dust.ball(m.size * 0.22));
               Dust.puff(style, p, move.scale(0.08).add(Dust.ball(0.03)), 0.7 + m.size * 0.6, m.c1, m.c2);
            }

            if (style == 0 && move.lengthSqr() > 0.2 && m.size > 0.6) {
               Dust.smoke(at.subtract(move), move.scale(0.05), m.size * 0.28, 16, 0x4A3A34, 0.45F);
            }
         }
         case FxMsg.DRAGON -> {
            v.trail.add(0, v.pos);
            while (v.trail.size() > 22) {
               v.trail.remove(v.trail.size() - 1);
            }

            for (int i = 0; i < 4; i++) {
               Vec3 p = v.trail.get(Dust.RND.nextInt(v.trail.size()));
               Dust.puff(0, p.add(Dust.ball(0.5)), Dust.ball(0.06), 0.8, i % 2 == 0 ? m.c1 : m.c2, 0xFFD978);
            }

            Dust.smoke(v.trail.get(v.trail.size() - 1), Vec3.ZERO, 0.5, 20, 0x3A2A26, 0.5F);
         }
         case FxMsg.SLASH -> {
            if (!v.still) {
               Vec3 x = across(v.b, m.p);
               for (int i = 0; i < 5; i++) {
                  Dust.puff(7, v.pos.add(x.scale(Dust.r(m.size))), v.b.scale(-0.1).add(Dust.ball(0.04)), 0.9, m.c1, m.c2);
               }
            }
         }
         case FxMsg.CRYSTAL -> {
            if (m.p >= 200) {
               Dust.puff(1, v.pos.subtract(move.scale(Dust.RND.nextDouble())).add(Dust.ball(0.15 * m.size)), Dust.ball(0.03), 0.8, m.c1, m.c2);
               if (move.lengthSqr() > 0.5) {
                  Dust.puff(5, v.pos.subtract(move.scale(Dust.RND.nextDouble())), Vec3.ZERO, 0.9, m.c1, m.c2);
               }
            } else if (v.age == 1) {
               for (int i = 0; i < 4; i++) {
                  Dust.puff(1, v.pos.add(Dust.ball(0.3)), Dust.ball(0.12).add(0, 0.1, 0), 0.9, m.c1, m.c2);
               }
            }
         }
         case FxMsg.SWORD -> {
            if (move.lengthSqr() > 0.05) {
               for (int i = 0; i < 2 + m.size / 3; i++) {
                  Dust.puff(5, v.pos.subtract(move.scale(Dust.RND.nextDouble())).add(Dust.ball(0.08 * m.size)), Dust.ball(0.02), 0.6 + m.size * 0.12, m.c1, m.c2);
               }
            }
         }
         case FxMsg.DISC -> {
            for (int i = 0; i < 2; i++) {
               Dust.puff(m.p == 1 ? 0 : 10, v.pos.subtract(move.scale(Dust.RND.nextDouble())).add(Dust.ball(m.size * 0.6)), move.scale(-0.05).add(Dust.ball(0.05)), 0.8, m.c1, m.c2);
            }
         }
         case FxMsg.ROCK -> {
            if (!v.still && move.lengthSqr() > 0.3) {
               Dust.smoke(v.pos.subtract(move), Dust.ball(0.02), m.size * 0.35, 14, 0x9A8E7C, 0.5F);
            }
         }
         case FxMsg.WHIRL -> {
            Vec3 at = now(v, level, 1);
            int style = Dust.rune(-1) != null && m.c1 == 0xFF6A14 ? 0 : 7;
            for (int i = 0; i < 9; i++) {
               double h = Dust.RND.nextDouble(), a = Dust.RND.nextDouble() * 6.283, r = m.size * (0.3 + 0.75 * Math.pow(h, 1.3));
               Vec3 p = at.add(Math.cos(a) * r, h * m.p, Math.sin(a) * r);
               Dust.puff(style, p, new Vec3(-Math.sin(a), 0.25, Math.cos(a)).scale(0.28), 1.2, m.c1, m.c2);
            }

            if (v.age % 2 == 0) {
               double a = Dust.RND.nextDouble() * 6.283;
               Dust.smoke(at.add(Math.cos(a) * m.size * 0.8, 0.2, Math.sin(a) * m.size * 0.8), new Vec3(-Math.sin(a) * 0.15, 0.03, Math.cos(a) * 0.15), 0.6, 18, style == 0 ? 0x5A4238 : 0xB8C4BE, 0.5F);
            }
         }
         case FxMsg.ITEM -> {
            for (int i = 0; i < 5; i++) {
               Dust.puff(0, v.pos.subtract(move.scale(Dust.RND.nextDouble())).add(Dust.ball(0.4)), Dust.ball(0.05).add(0, 0.03, 0), 1.0, m.c1, m.c2);
            }
         }
         case FxMsg.TRAIN -> {
            Vec3 f = v.b.normalize(), s = Shade.side(f);
            Dust.smoke(v.pos.add(f.scale(0.8)).add(0, 3.6, 0), new Vec3(Dust.r(0.03), 0.14, Dust.r(0.03)), 0.7, 34, 0x8894A8, 0.7F);
            for (int i = 0; i < 6; i++) {
               int w = Dust.RND.nextInt(5);
               Dust.puff(i % 2 == 0 ? 2 : 10, v.pos.subtract(f.scale(w * 2.0)).add(s.scale(Dust.RND.nextBoolean() ? 1.1 : -1.1)).add(0, 0.15, 0), f.scale(-0.2).add(Dust.ball(0.12)).add(0, 0.1, 0), 1.1, m.c1, 0xFFE2A8);
            }
         }
         case FxMsg.VOLCANO -> {
            Vec3 top = v.pos.add(0, 7.4 * Math.min(1, v.age / 26.0), 0);
            for (int i = 0; i < 4; i++) {
               Dust.puff(0, top.add(Dust.ball(0.9)), new Vec3(Dust.r(0.09), 0.22 + Dust.RND.nextDouble() * 0.16, Dust.r(0.09)), 1.7, 0xFF6A14, 0xFFD978);
            }

            if (v.age % 2 == 0) {
               Dust.smoke(top.add(0, 1, 0), new Vec3(Dust.r(0.05), 0.16, Dust.r(0.05)), 1.3, 46, 0x2E2624, 0.75F);
            }
         }
         case FxMsg.WHALE -> {
            for (int i = 0; i < 3; i++) {
               Dust.puff(5, v.pos.add(Dust.ball(4.5)), new Vec3(0, -0.05, 0), 0.9, m.c1, m.c2);
            }
         }
         case FxMsg.AURORA -> {
            for (int i = 0; i < 4; i++) {
               double a = Dust.RND.nextDouble() * Math.PI * 2, r = Math.sqrt(Dust.RND.nextDouble()) * m.size;
               Dust.puff(5, v.pos.add(Math.cos(a) * r, 0.2 + Dust.RND.nextDouble() * 5, Math.sin(a) * r), new Vec3(0, 0.03, 0), 0.5, m.c1, m.c2);
            }
         }
         case FxMsg.EYE -> {
            Vec3 d = Dust.ball(m.size * 1.2);
            Dust.puff(11, v.pos.add(d), d.scale(-0.03), 0.9, m.c1, m.c2);
         }
         case FxMsg.HOLE -> {
            for (int i = 0; i < 5; i++) {
               Vec3 d = Dust.ball(m.size * 4.2);
               Dust.P p = Dust.add(1, v.pos.add(d), d.scale(-0.11).add(d.cross(new Vec3(0, 1, 0)).scale(0.06)), 0.05, 11, m.c2, m.c1);
               p.drag = 1.02;
            }
         }
         case FxMsg.AURA -> {
            Entity e = level.getEntity(m.ea);
            if (e != null) {
               boolean mine = e == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson();
               for (int i = 0; i < (mine ? 1 : 2); i++) {
                  double a = Dust.RND.nextDouble() * 6.283, r = (e.getBbWidth() * 0.5 + 0.25) * (m.size > 1.5 ? m.size : 1);
                  Vec3 p = e.position().add(Math.cos(a) * r, Dust.RND.nextDouble() * e.getBbHeight() * (mine ? 0.5 : 1), Math.sin(a) * r);
                  Dust.puff((int)m.p, p, new Vec3(0, 0.05, 0).add(Dust.ball(0.015)), 0.8 + e.getBbWidth() * 0.2, m.c1, m.c2);
               }
            }
         }
         case FxMsg.ZONE -> {
            int style = m.p == 8 ? 1 : (int)m.p;
            Vec3 at = now(v, level, 1);
            for (int i = 0; i < Math.min(22, 2 + m.size * (m.p == 8 ? 2.6 : 1.3)); i++) {
               double a = Dust.RND.nextDouble() * 6.283, r = Math.sqrt(Dust.RND.nextDouble()) * m.size;
               Vec3 p = at.add(Math.cos(a) * r, m.p == 8 ? Dust.r(3.5) + 2 : Dust.r(Math.min(2.5, m.size * 0.5)), Math.sin(a) * r);
               if (m.p == 8) {
                  Vec3 w = new Vec3(-Math.sin(a) * 0.34, -0.11, Math.cos(a) * 0.34);
                  Dust.P q = i % 4 == 0 ? Dust.add(1, p, w.scale(1.4), 0.03, 14, 0xFFFFFF, m.c1) : Dust.add(0, p, w, 0.05 + Dust.RND.nextDouble() * 0.05, 18, 0xFFFFFF, 0xCFEFFF);
                  q.drag = 0.99;
                  if (i == 0) {
                     Dust.smoke(p, w, 1.1, 22, 0xDCE8F2, 0.3F);
                  }
               } else {
                  Dust.puff(style, p, new Vec3(0, 0.03, 0).add(Dust.ball(0.03)), 1.0, m.c1, m.c2);
               }
            }
         }
         case FxMsg.CLOUD -> {
            for (int i = 0; i < 3; i++) {
               double a = Dust.RND.nextDouble() * 6.283, r = Math.sqrt(Dust.RND.nextDouble()) * m.size;
               Dust.smoke(v.pos.add(Math.cos(a) * r, Dust.r(0.8), Math.sin(a) * r), new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(0.05), 2.2 + Dust.RND.nextDouble() * 1.8, 46, Dust.mix(m.c1, m.c2, Dust.RND.nextDouble() * 0.7), 0.85F);
            }
         }
         case FxMsg.PILLAR -> {
            for (int i = 0; i < 3; i++) {
               double a = Dust.RND.nextDouble() * 6.283, r = m.size * (0.4 + 0.5 * Dust.RND.nextDouble());
               Dust.puff(m.c1 == 0xFF6A14 ? 0 : 5, v.pos.add(Math.cos(a) * r, Dust.RND.nextDouble() * 2, Math.sin(a) * r), new Vec3(0, 0.14 + Dust.RND.nextDouble() * 0.2, 0), 1.4, m.c1, m.c2);
            }
         }
         case FxMsg.ROPE -> rope(v, level);
         default -> {
         }
      }
   }

   // ---- desenho ----

   public static boolean busy() {
      return !ALL.isEmpty() || Dust.any();
   }

   public static double time(float pt) {
      return (clock % 72000 + pt) / 20.0;
   }

   /** Relogio dos efeitos, em ticks. */
   static double ticks(float pt) {
      return clock + pt;
   }

   /** Esta peca do efeito sai em verde? Pedra, lua, gelo e buraco negro ficam como sao. */
   private static boolean jade(FxMsg m) {
      if (m.jade == 0) {
         return false;
      }

      return m.jade == 2 ? m.kind == FxMsg.CIRCLE || m.kind == FxMsg.BURST && m.id % 2 == 0 : switch (m.kind) {
         case FxMsg.HOLE, FxMsg.ROCK, FxMsg.MOON, FxMsg.FIST, FxMsg.TRAIN, FxMsg.VOLCANO, FxMsg.MODEL -> false;
         case FxMsg.CRYSTAL -> m.c1 != com.avisnetwork.glyphmagic.core.Rune.GELO.c1;
         default -> true;
      };
   }

   static void setup(Camera c, PoseStack pose) {
      Shade.cam = c.getPosition();
      Vector3f l = c.getLeftVector(), u = c.getUpVector();
      Shade.right = new Vec3(-l.x, -l.y, -l.z);
      Shade.up = new Vec3(u.x, u.y, u.z);
      Shade.matrix(pose.last().pose());
   }

   public static void render(PoseStack pose, Camera camera, float pt) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level == null || !Shade.ready()) {
         return;
      }

      if (!warm) {
         warm = true;
         setup(camera, pose);
         Shade.warm();
      }

      if (!busy() && !Regal.lit()) {
         return;
      }

      Meter.frame();
      MultiBufferSource.BufferSource src = Minecraft.getInstance().renderBuffers().bufferSource();
      boolean lens = false;
      for (V v : ALL) {
         switch (v.m.kind) {
            case FxMsg.ROCK, FxMsg.FIST, FxMsg.MOON, FxMsg.TRAIN, FxMsg.VOLCANO, FxMsg.ITEM, FxMsg.MODEL -> blocks(v, pose, src, camera, level, pt);
            case FxMsg.HOLE, FxMsg.SHOCK -> lens = true;
            default -> {
            }
         }
      }

      src.endBatch();
      setup(camera, pose);
      RenderSystem.enableDepthTest();
      Shade.on();
      double t = time(pt);
      RenderSystem.depthMask(true);
      for (V v : ALL) {
         if (v.m.kind == FxMsg.CRYSTAL || v.m.kind == FxMsg.SWORD || v.m.kind == FxMsg.DISC || v.m.kind == FxMsg.CHAIN) {
            Shade.jade = jade(v.m);
            solid(v, level, t, pt);
            Shade.jade = false;
         }
      }

      RenderSystem.depthMask(false);
      double fog = Dust.cover(pt);
      for (V v : ALL) {
         if (v.m.kind == FxMsg.WHIRL) {
            fog += 4 * area(now(v, level, pt).add(0, v.m.p * 0.5, 0), Math.max(v.m.size, v.m.p * 0.5));
         } else {
            glow(v, level, t, pt, false);
         }
      }

      if (fog > 0) {
         int k = Vulkan.ON ? 1 : fog > 9 ? 4 : fog > 3 ? 3 : fog > 0.4 ? 2 : 1;
         if (k > 1) {
            Shade.shrink(k);
         }

         for (V v : ALL) {
            if (v.m.kind == FxMsg.WHIRL) {
               glow(v, level, t, pt, false);
            }
         }

         Dust.fog(t, pt);
         if (k > 1) {
            Shade.shrunk(t);
         }
      }

      if (Dust.any()) {
         Dust.draw(t, pt);
      }

      Regal.light(t, pt);
      if (lens && Shade.copyScreen()) {
         for (V v : ALL) {
            glow(v, level, t, pt, true);
         }
      }

      RenderSystem.depthMask(true);
      Shade.off();
      Meter.done(Dust.count(), ALL.size());
   }

   /** Quantas telas um quadrado de meio lado `half` cobre, mais ou menos. */
   static double area(Vec3 at, double half) {
      Vec3 d = at.subtract(Shade.cam);
      double z = d.dot(Shade.up.cross(Shade.right));
      if (z < -half) {
         return 0;
      }

      double k = half / Math.max(0.3, z) * 1.1;
      return Math.min(1, k * k * 0.6);
   }

   static Vec3 across(Vec3 dir, double roll) {
      Vec3 r = Shade.side(dir), u = r.cross(dir).normalize();
      return r.scale(Math.cos(roll)).add(u.scale(Math.sin(roll)));
   }

   private static double ease(double x) {
      x = Math.max(0, Math.min(1, x));
      return 1 - (1 - x) * (1 - x) * (1 - x);
   }

   /** Desvio em helice para projeteis gemeos: b.x = raio, b.y = fase (so no comeco). */
   private static Vec3 helix(V v, Vec3 p, float pt) {
      double r = v.m.b.y == 1 && v.m.b.x == 0 || v.m.p == 6 ? 0 : v.m.b.x;
      if (r <= 0 || r > 2) {
         return p;
      }

      Vec3 d = v.b.lengthSqr() > 0.01 ? v.b.normalize() : new Vec3(0, 0, 1);
      double a = (v.age + pt) * 0.75 + v.m.b.y;
      return p.add(across(d, a).scale(r));
   }

   private static void glow(V v, ClientLevel level, double t, float pt, boolean lens) {
      Shade.jade = jade(v.m);
      shine(v, level, t, pt, lens);
      Shade.jade = false;
   }

   private static void shine(V v, ClientLevel level, double t, float pt, boolean lens) {
      FxMsg m = v.m;
      if (lens != (m.kind == FxMsg.HOLE || m.kind == FxMsg.SHOCK)) {
         return;
      }

      double age = v.age + pt, left = v.left(pt);
      double out = Math.max(0, Math.min(1, left / 10));
      Vec3 at = now(v, level, pt);
      switch (m.kind) {
         case FxMsg.ORB -> {
            boolean sun = m.p == 6;
            double k = m.size * (sun ? 0.12 + 0.88 * ease(age / Math.max(1, m.b.x)) : Math.min(1, 0.3 + age / 5)) * Math.min(1, left / 2);
            int mode = m.p == 6 ? Shade.SUN : Shade.orb((int)m.p);
            Vec3 p = helix(v, at, pt);
            Shade.begin(mode, t, v.seed, 1, 1, m.c1, m.c2);
            Shade.board(p, k * (sun ? 1 : 1.0));
            Shade.end();
         }
         case FxMsg.CIRCLE -> {
            Vec3 p = m.ea >= 0 ? at.add(0, 0.07, 0) : at;
            Shade.begin(Shade.CIRCLE, t, v.seed, Math.min(1, age / 9 * 0.3 + 0.02) + (age > 9 ? 0.7 : 0), Math.min(1, left / 6) * (m.b.y != 1 && m.ticks < 24 && m.size < 1.3 ? 0.55 : 1), m.c1, m.c2, m.p >= 9 ? 12 : m.p, m.p >= 9 ? 1 : 0, 0, 0);
            Shade.plane(p, v.b.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : v.b.normalize(), m.size * (0.75 + 0.25 * ease(age / 8)));
            Shade.end();
         }
         case FxMsg.BEAM -> {
            Vec3 a = m.ea >= 0 ? grip(m.ea, at, level, pt) : v.old.lerp(v.pos, pt), b = m.ea >= 0 ? v.old.lerp(v.pos, pt) : v.b;
            double w = m.size * ease(age / 3) * (left < 8 ? Math.max(0, left / 8) : 1) * (1 + 0.08 * Math.sin(t * 40));
            Shade.begin(Shade.BEAM, t, v.seed, 1, 1, m.c1, m.c2);
            boolean mine = m.ea >= 0;
            List<Vec3> l = new ArrayList<>();
            for (int i = 0; i <= 24; i++) {
               l.add(a.lerp(b, i * i / 576.0));
            }

            Shade.ribbon(l, mine ? w * 0.35 : w * 1.6, w * 1.6, 0, 0.5 / Math.max(0.3, m.size));
            Shade.end();
            Shade.begin(Shade.LIGHT, t, v.seed, 1, 1, m.c1, m.c2);
            Shade.board(b, w * 3.2);
            if (!mine) {
               Shade.board(a, w * 1.8);
            }

            Shade.end();
         }
         case FxMsg.BOLT -> {
            Vec3 b = v.b;
            double w = m.size * Math.min(1, left / 4);
            Shade.begin(Shade.BOLT, t, v.seed, 1, 1, m.c1, m.c2);
            Random r = new Random((long)(v.seed * 1000) + v.age / 2);
            zap(v.pos, b, w * 1.5, r, 2);
            Shade.end();
            Shade.begin(Shade.BOLT_ORB, t, v.seed, 1, Math.min(1, left / 4), m.c1, m.c2);
            Shade.board(b, 0.5 + m.size * 2.2);
            Shade.end();
         }
         case FxMsg.SLASH -> {
            double k = v.still ? ease(age / 2.5) : Math.min(1, 0.4 + age / 3), f = v.still ? Math.min(1, left / (v.life * 0.6)) : Math.min(1, left / 3);
            slash(at, v.b.normalize(), m.p, m.size, k, f, t, v.seed, m.c1, m.c2);
         }
         case FxMsg.DOME -> dome(m.ea >= 0 ? at.add(0, 0.9, 0) : at, m.size * ease(age / 10), m, v.seed, t, Math.min(1, left / 8), m.p == 1);
         case FxMsg.PILLAR -> {
            Vec3 d = Shade.cam.subtract(at).multiply(1, 0, 1);
            Vec3 x = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : new Vec3(-d.z, 0, d.x).normalize();
            double w = m.size * 1.7 * ease(age / 5) * Math.min(1, left / 6), h = m.p * ease(age / 4);
            Shade.begin(Shade.PILLAR, t, v.seed, 1, 1, m.c1, m.c2);
            Vec3 top = at.add(0, h, 0);
            Shade.v(at.subtract(x.scale(w)), -1, 0);
            Shade.v(at.add(x.scale(w)), 1, 0);
            Shade.v(top.add(x.scale(w)), 1, 1);
            Shade.v(top.subtract(x.scale(w)), -1, 1);
            Shade.end();
            Shade.begin(Shade.LIGHT, t, v.seed, 1, 0.8, m.c1, m.c2);
            Shade.plane(at.add(0, 0.1, 0), new Vec3(0, 1, 0), w * 1.6);
            Shade.end();
         }
         case FxMsg.WHIRL -> {
            double k = ease(age / 14);
            Shade.begin(Shade.WHIRL, t, v.seed, 1, 1, m.c1, m.c2, m.c1 == 0xFF6A14 ? 0.35 : 0.45, 0, 0, 0);
            for (int layer = 0; layer < 2; layer++) {
               windy = out * (layer == 0 ? 1 : 0.7) * k * (Shade.cam.subtract(at).horizontalDistance() < m.size * 1.3 ? 0.2 : 1);
               int N = 20, H = 7;
               for (int j = 0; j < H; j++) {
                  for (int i = 0; i < N; i++) {
                     tornado(at, m, layer, k, t, i, j, N, H);
                     tornado(at, m, layer, k, t, i + 1, j, N, H);
                     tornado(at, m, layer, k, t, i + 1, j + 1, N, H);
                     tornado(at, m, layer, k, t, i, j + 1, N, H);
                  }
               }
            }

            Shade.end();
         }
         case FxMsg.HOLE -> {
            double k = ease(age / 16) * (left < 7 ? Math.max(0, left / 7) : 1) * m.size;
            double half = k * 3.2, dist = Math.max(half * 0.5, Shade.cam.distanceTo(at));
            Vec3 n = v.b.normalize().add(Shade.cam.subtract(at).normalize().scale(0.42)).normalize(), fwd = Shade.right.cross(Shade.up);
            Shade.begin(Shade.HOLE, t, v.seed, 1, 1, m.c1, m.c2, n.dot(Shade.right), n.dot(Shade.up), n.dot(fwd), Math.min(0.2, 0.13 * half / dist));
            Shade.board(at.add(Shade.cam.subtract(at).normalize().scale(Math.min(half * 0.32, dist * 0.6))), half);
            Shade.end();
            if (m.jade > 0) { // o Selo so assina: um anel de runas em volta
               Shade.begin(Shade.CIRCLE, t, v.seed, 1, 0.55, com.avisnetwork.glyphmagic.magic.Regalia.GREEN, com.avisnetwork.glyphmagic.magic.Regalia.PALE, 7, 0, 0, 0);
               Shade.plane(at, v.b.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : v.b.normalize(), half * 0.98);
               Shade.end();
            }
         }
         case FxMsg.SHOCK -> {
            double p = age / v.life;
            Shade.begin(Shade.SHOCK, t, v.seed, Math.min(0.999, Math.pow(p, 0.6)), 1, m.c1, m.c2);
            if (m.p == 1) {
               Shade.plane(at, v.b.normalize(), m.size);
            } else {
               Shade.board(at, m.size * 0.8);
               if (m.size > 2) {
                  Shade.plane(at.add(0, 0.1, 0), new Vec3(0, 1, 0), m.size);
               }
            }

            Shade.end();
         }
         case FxMsg.THREAD -> {
            Entity ea = m.ea >= 0 ? level.getEntity(m.ea) : null, eb = m.eb >= 0 ? level.getEntity(m.eb) : null;
            Vec3 a = ea != null ? grip(m.ea, at, level, pt) : v.pos, b = eb != null ? mid(eb, pt) : v.b;
            if (m.eb >= 0 && eb == null || m.ea >= 0 && ea == null) {
               return;
            }

            List<Vec3> l = new ArrayList<>();
            Vec3 d = b.subtract(a);
            Vec3 x = Shade.side(d.normalize()), y = x.cross(d.normalize());
            for (int i = 0; i <= 14; i++) {
               double q = i / 14.0, s = Math.sin(q * Math.PI);
               l.add(a.lerp(b, q).add(x.scale(Math.sin(q * 9 - t * 5 + v.seed) * 0.16 * s)).add(y.scale(Math.cos(q * 7 - t * 4) * 0.16 * s - 0.15 * s)));
            }

            Shade.begin(Shade.ROPE, m.p == 1 ? -t : t, v.seed, 1, Math.min(1, Math.min(age / 4, left / 5)), m.c1, m.c2);
            Shade.ribbon(l, m.size * (ea != null ? 0.45 : 1.4), m.size * 1.4, 0, 1.1);
            Shade.end();
         }
         case FxMsg.ROPE -> {
            if (v.rope != null) {
               Entity prey = level.getEntity(m.eb);
               List<Vec3> l = new ArrayList<>();
               for (int i = 0; i < v.rope.length; i++) {
                  l.add(v.ropeV[i].lerp(v.rope[i], pt));
               }

               l.set(0, grip(m.ea, at, level, pt));
               if (prey != null) {
                  l.set(l.size() - 1, mid(prey, pt));
               }

               l = smooth(l);
               Shade.begin(Shade.ROPE, t, v.seed, 1, Math.min(1, left / 3), m.c1, m.c2);
               Shade.ribbon(l, m.size * 0.4, m.size * 1.2, 0, 1.3);
               if (prey != null) { // as voltas apertando a criatura
                  Vec3 c = prey.getPosition(pt);
                  double r = prey.getBbWidth() * 0.62 + 0.12;
                  for (int j = 0; j < 3; j++) {
                     List<Vec3> ring = new ArrayList<>();
                     for (int i = 0; i <= 16; i++) {
                        double a = i * Math.PI / 8 + t * 3 * (j % 2 == 0 ? 1 : -1);
                        ring.add(c.add(Math.cos(a) * r, prey.getBbHeight() * (0.38 + 0.15 * j) + Math.sin(a + j * 2) * 0.09, Math.sin(a) * r));
                     }

                     Shade.ribbon(ring, m.size * 0.9, m.size * 0.9, j, 1.3);
                  }
               }

               Shade.end();
            }
         }
         case FxMsg.FIELD, FxMsg.TRAP -> {
            boolean trap = m.kind == FxMsg.TRAP, pad = trap && m.p == 8;
            Vec3 y = pad ? v.b.normalize() : new Vec3(0, 0, 1), x = new Vec3(-y.z, 0, y.x);
            Shade.begin(Shade.FIELD, t, v.seed, Math.min(1, age / 16), Math.min(1, left / 14), m.c1, m.c2, trap ? 20 : m.p, pad ? 1 : 0, 0, 0);
            Shade.quad(at, x.scale(m.size), y.scale(m.size), -1, -1, 1, 1);
            Shade.end();
         }
         case FxMsg.AURORA -> aurora(at, v.b, m.size, t, v.seed, ease(age / 40) * Math.min(1, left / 24), m);
         case FxMsg.EYE -> {
            Vec3 see = Shade.cam.subtract(at).normalize(), n = v.oldB.lerp(v.b, pt).normalize().add(see.scale(1.1)).normalize(), x = Shade.side(n), y = x.cross(n).normalize(), look = v.oldB.lerp(v.b, pt).normalize();
            Shade.begin(Shade.EYE, t, v.seed, Math.min(1, age / 20), Math.min(1, left / 10), m.c1, m.c2, look.dot(x), look.dot(y), 0, 0);
            Shade.quad(at.add(0, Math.sin(t * 0.9) * 0.25, 0), x.scale(m.size), y.scale(m.size * 0.8), -1, -1, 1, 1);
            Shade.end();
         }
         case FxMsg.WHALE -> whale(at, v.oldB.lerp(v.b, pt).normalize(), t, v.seed, m.size * ease(age / 22) * Math.min(1, left / 18), m);
         case FxMsg.TENDRIL -> tendril(v, level, at, t, pt, ease(age / 9) * Math.min(1, left / 9));
         case FxMsg.WINGS -> wings(v, level, t, pt, ease(age / 12) * Math.min(1, left / 8));
         case FxMsg.DRAGON -> dragon(v, t, pt, left);
         case FxMsg.GHOST -> {
            Vec3 d = Shade.cam.subtract(at).multiply(1, 0, 1);
            Vec3 x = d.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : new Vec3(-d.z, 0, d.x).normalize();
            Shade.begin(Shade.GHOST, t, v.seed, 1, Math.min(1, Math.min(age / 6, left / 8)), m.c1, m.c2);
            Shade.quad(at.add(0, m.size * 0.5, 0), x.scale(-m.size * 0.52), new Vec3(0, m.size * 0.52, 0), -1, -1, 1, 1);
            Shade.end();
         }
         case FxMsg.SWORD -> {
            Vec3 d = dir(v, pt);
            double k = m.size * ease(age / 5);
            Shade.begin(Shade.BOLT, t, v.seed, 1, Math.min(1, left / 5) * 0.75, m.c1, m.c2);
            Shade.ribbon(List.of(at.subtract(d.scale(k * 0.55)), at, at.add(d.scale(k * 0.62))), k * 0.13, k * 0.13, 0, 1);
            Shade.end();
         }
         default -> {
         }
      }
   }

   private static Vec3 dir(V v, float pt) {
      Vec3 d = v.oldB.lerp(v.b, pt);
      return d.lengthSqr() < 1.0E-5 ? new Vec3(0, 1, 0) : d.normalize();
   }

   private static List<Vec3> smooth(List<Vec3> p) {
      List<Vec3> l = new ArrayList<>();
      for (int i = 0; i < p.size() - 1; i++) {
         Vec3 a = p.get(Math.max(0, i - 1)), b = p.get(i), c = p.get(i + 1), d = p.get(Math.min(p.size() - 1, i + 2));
         for (int k = 0; k < 3; k++) {
            double t = k / 3.0, t2 = t * t, t3 = t2 * t;
            l.add(b.scale(2).add(c.subtract(a).scale(t)).add(a.scale(2).subtract(b.scale(5)).add(c.scale(4)).subtract(d).scale(t2)).add(b.scale(3).subtract(a).subtract(c.scale(3)).add(d).scale(t3)).scale(0.5));
         }
      }

      l.add(p.get(p.size() - 1));
      return l;
   }

   private static void rope(V v, ClientLevel level) {
      Entity prey = level.getEntity(v.m.eb);
      Vec3 a = grip(v.m.ea, v.pos, level, 1), b = prey == null ? v.b : mid(prey, 1);
      int n = 12;
      if (v.rope == null) {
         v.rope = new Vec3[n];
         v.ropeV = new Vec3[n];
         for (int i = 0; i < n; i++) {
            v.rope[i] = v.ropeV[i] = a.lerp(b, i / (n - 1.0));
         }
      }

      Vec3[] old = v.ropeV;
      v.ropeV = v.rope;
      v.rope = new Vec3[n];
      for (int i = 0; i < n; i++) {
         v.rope[i] = v.ropeV[i].add(v.ropeV[i].subtract(old[i]).scale(0.86)).add(0, -0.03, 0);
      }

      double seg = a.distanceTo(b) * 1.04 / (n - 1);
      for (int it = 0; it < 14; it++) {
         v.rope[0] = a;
         v.rope[n - 1] = b;
         for (int i = 0; i < n - 1; i++) {
            Vec3 d = v.rope[i + 1].subtract(v.rope[i]);
            double len = Math.max(0.001, d.length());
            Vec3 k = d.scale((len - seg) / len * 0.5);
            v.rope[i] = v.rope[i].add(k);
            v.rope[i + 1] = v.rope[i + 1].subtract(k);
         }
      }

      v.rope[0] = a;
      v.rope[n - 1] = b;
      if (prey != null) {
         Dust.puff(4, b.add(Dust.ball(prey.getBbWidth() * 0.7)), Dust.ball(0.03), 0.7, v.m.c1, v.m.c2);
      }
   }

   /** Relampago de verdade: quebra no meio, treme e solta galhos. */
   private static void zap(Vec3 a, Vec3 b, double w, Random r, int branches) {
      List<Vec3> l = new ArrayList<>(List.of(a, b));
      double amp = a.distanceTo(b) * 0.13;
      while (l.size() < 33 && l.size() < a.distanceTo(b) * 3 + 3) {
         List<Vec3> n = new ArrayList<>();
         for (int i = 0; i < l.size() - 1; i++) {
            n.add(l.get(i));
            Vec3 m = l.get(i).lerp(l.get(i + 1), 0.4 + r.nextDouble() * 0.2);
            n.add(m.add((r.nextDouble() - 0.5) * 2 * amp, (r.nextDouble() - 0.5) * 2 * amp, (r.nextDouble() - 0.5) * 2 * amp));
         }

         n.add(b);
         l = n;
         amp *= 0.52;
      }

      Shade.ribbon(l, w, w, 0, 1);
      for (int i = 0; branches > 0 && i < 2 + l.size() / 10; i++) {
         Vec3 s = l.get(1 + r.nextInt(l.size() - 1));
         Vec3 d = b.subtract(a).scale(0.12 + r.nextDouble() * 0.16).add(new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).scale(a.distanceTo(b) * 0.09));
         zap(s, s.add(d), w * 0.5, r, branches - 1);
      }
   }

   static void slash(Vec3 at, Vec3 dir, double roll, double size, double k, double fade, double t, double seed, int c1, int c2) {
      Vec3 x = across(dir, roll);
      int n = 16;
      Shade.begin(Shade.SLASH, t, seed, 1, fade, c1, c2, 0.25, 0, 0, 0);
      List<Vec3> front = new ArrayList<>();
      for (int i = 0; i < n; i++) {
         double a = -1 + 2.0 * i / n, b = -1 + 2.0 * (i + 1) / n;
         Vec3 p = at.add(x.scale(a * size * k)).subtract(dir.scale(a * a * size * 0.42)), q = at.add(x.scale(b * size * k)).subtract(dir.scale(b * b * size * 0.42));
         Vec3 tail = dir.scale(-size * 0.75);
         front.add(p);
         Shade.v(p, a, 0);
         Shade.v(q, b, 0);
         Shade.v(q.add(tail), b, 1);
         Shade.v(p.add(tail), a, 1);
      }

      front.add(at.add(x.scale(size * k)).subtract(dir.scale(size * 0.42)));
      Shade.end();
      // Fio brilhante, visivel de qualquer angulo (o corte de perfil sumiria).
      Shade.begin(Shade.BOLT, t, seed, 1, fade, c1, c2);
      int h = front.size() / 2;
      double w = 0.10 + size * 0.075;
      Shade.ribbon(front.subList(0, h + 1), 0.01, w, 0, 1);
      Shade.ribbon(front.subList(h, front.size()), w, 0.01, 0, 1);
      Shade.end();
   }

   static void ward(Vec3 c, double r, int c1, int c2, double t, double fade) {
      FxMsg m = new FxMsg();
      m.c1 = c1;
      m.c2 = c2;
      dome(c, r, m, 4, t, fade, true);
   }

   private static void dome(Vec3 c, double r, FxMsg m, double seed, double t, double fade, boolean small) {
      int N = 30, H = 14;
      double cells = small ? 0.75 : Math.max(1.2, r * 0.32);
      Shade.begin(Shade.DOME, t, seed, 1, fade, m.c1, m.c2);
      for (int j = 0; j < H; j++) {
         for (int i = 0; i < N; i++) {
            dv(c, r, i, j, N, H, cells);
            dv(c, r, i + 1, j, N, H, cells);
            dv(c, r, i + 1, j + 1, N, H, cells);
            dv(c, r, i, j + 1, N, H, cells);
         }
      }

      Shade.end();
   }

   private static void dv(Vec3 c, double r, int i, int j, int N, int H, double cells) {
      double a = i * Math.PI * 2 / N, h = -Math.PI / 2 + j * Math.PI / H;
      Vec3 n = new Vec3(Math.cos(a) * Math.cos(h), Math.sin(h), Math.sin(a) * Math.cos(h));
      Vec3 p = c.add(n.scale(r));
      double f = 1 - Math.abs(n.dot(Shade.cam.subtract(p).normalize()));
      Shade.tint(1, 1, 1, f * f * f);
      Shade.v(p, i * Math.round(cells * 6) / (double)N * 2, h * cells * 2.2);
   }

   private static double windy;

   private static void tornado(Vec3 at, FxMsg m, int layer, double k, double t, int i, int j, int N, int H) {
      double h = j / (double)H, a = i * Math.PI * 2 / N + layer;
      double r = m.size * k * (0.22 + 0.78 * Math.pow(h, 1.25)) * (layer == 0 ? 1 : 0.6);
      double sx = Math.sin(t * 2.3 + h * 4) * 0.25 * h * m.size * 0.5, sz = Math.cos(t * 1.9 + h * 3) * 0.25 * h * m.size * 0.5;
      Vec3 p = at.add(Math.cos(a) * r + sx, h * m.p * k, Math.sin(a) * r + sz), see = Shade.cam.subtract(p).multiply(1, 0, 1);
      double face = see.lengthSqr() < 0.01 ? 1 : Math.abs(new Vec3(Math.cos(a), 0, Math.sin(a)).dot(see.normalize()));
      Shade.tint(1, 1, 1, windy * Math.min(1, face * 1.5));
      Shade.v(p, i * 2.0 / N - 1, h);
   }

   private static void tendril(V v, ClientLevel level, Vec3 at, double t, float pt, double k) {
      Entity prey = v.m.eb >= 0 ? level.getEntity(v.m.eb) : null;
      List<Vec3> l = new ArrayList<>();
      int n = 14;
      for (int i = 0; i <= n * k; i++) {
         double q = i / (double)n;
         if (prey != null) { // sobe enroscando no corpo
            Vec3 c = prey.getPosition(pt);
            double a = v.seed + q * 6.5 + Math.sin(t * 2 + v.seed) * 0.25, r = (prey.getBbWidth() * 0.62 + 0.12) * Math.min(1, q * 4);
            Vec3 coil = c.add(Math.cos(a) * r, q * prey.getBbHeight() * 0.95, Math.sin(a) * r);
            l.add(at.lerp(coil, Math.min(1, q * 3.5)));
         } else {
            double s = q * q * v.m.size * 0.42;
            l.add(at.add(Math.sin(t * 2.4 + v.seed + q * 3.5) * s, q * v.m.size - 0.1, Math.cos(t * 2.0 + v.seed * 2 + q * 3) * s));
         }
      }

      if (l.size() > 1) {
         Shade.begin(Shade.TENDRIL, t, v.seed, 1, 1, v.m.c1, v.m.c2);
         Shade.ribbon(l, 0.17 + v.m.size * 0.045, 0.02, 0, 1);
         Shade.end();
      }
   }

   private static void wings(V v, ClientLevel level, double t, float pt, double k) {
      Entity e = level.getEntity(v.m.ea);
      if (e == null || e == Minecraft.getInstance().getCameraEntity() && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
         return;
      }

      float yaw = e instanceof net.minecraft.world.entity.LivingEntity x ? net.minecraft.util.Mth.rotLerp(pt, x.yBodyRotO, x.yBodyRot) : e.getViewYRot(pt);
      Vec3 f = Vec3.directionFromRotation(0, yaw), s = Shade.side(f);
      Vec3 root = e.getPosition(pt).add(0, e.getBbHeight() * 0.72, 0).subtract(f.scale(e.getBbWidth() * 0.35));
      double flap = e.onGround() ? Math.sin(t * 1.6) * 0.07 + 0.25 : Math.sin(t * 7) * 0.32;
      Shade.begin(Shade.FEATHER, t, v.seed, 1, 0.95, v.m.c1, v.m.c2);
      for (int w = -1; w <= 1; w += 2) {
         for (int layer = 0; layer < 2; layer++) {
            for (int i = 0; i < 10; i++) {
               double q = i / 9.0, open = -0.75 + 1.75 * q + flap * (0.4 + q);
               double len = v.m.size * k * (layer == 0 ? 1 : 0.6) * (1.0 + 1.1 * Math.sin(q * 2.4));
               Vec3 d = s.scale(w * Math.cos(open)).add(0, Math.sin(open), 0).add(f.scale(-0.28 - 0.1 * layer)).normalize();
               Vec3 a = root.add(s.scale(w * (0.10 + 0.30 * q) * v.m.size)).add(0, 0.12 * q, 0), b = a.add(d.scale(len));
               Vec3 x = d.cross(f).normalize().scale((layer == 0 ? 0.27 : 0.22) * v.m.size);
               Shade.v(a.subtract(x), -1, 0);
               Shade.v(a.add(x), 1, 0);
               Shade.v(b.add(x), 1, 1);
               Shade.v(b.subtract(x), -1, 1);
            }
         }
      }

      Shade.end();
   }

   private static void dragon(V v, double t, float pt, double left) {
      if (v.trail.size() < 2) {
         return;
      }

      double fade = v.kill >= 0 ? Math.max(0, left / 16) : 1;
      List<Vec3> l = new ArrayList<>(v.trail);
      if (v.kill < 0) {
         l.set(0, v.old.lerp(v.pos, pt));
      }

      int main = v.m.c1, extra = v.m.c2;
      List<Vec3> body = smooth(l);
      // gomos do corpo, um e outro com a cor da carga; de tras para a frente, cada um tapa o anterior
      List<double[]> order = new ArrayList<>();
      double walked = 0;
      for (int i = 1; i < body.size(); i++) {
         walked += body.get(i).distanceTo(body.get(i - 1));
         if (walked > 0.55) {
            walked = 0;
            order.add(new double[]{i, order.size(), body.get(i).distanceToSqr(Shade.cam)});
         }
      }

      order.sort((x, y) -> Double.compare(y[2], x[2]));
      for (double[] o : order) {
         int i = (int)o[0], n = (int)o[1];
         double q = 1 - i / (double)body.size();
         Shade.begin(Shade.FIRE, t + n * 0.3, v.seed + n, 1, fade, n % 2 == 1 ? extra : main, n % 2 == 1 ? Dust.mix(extra, 0xFFFFFF, 0.3) : 0xFFA030);
         Shade.board(body.get(i), 0.22 + 0.62 * q);
         Shade.end();
      }

      // barbatanas ao longo da espinha
      Shade.begin(Shade.FLAKE, t, v.seed, 1, fade, 0, 0);
      for (int i = 3; i < body.size() - 3; i += 4) {
         double q = 1 - i / (double)body.size();
         Vec3 along = body.get(i - 1).subtract(body.get(i + 1));
         if (along.lengthSqr() > 1.0E-4) {
            Vec3 dd = along.normalize();
            blade(body.get(i), Shade.side(dd).cross(dd).normalize().add(dd.scale(-0.8)), dd, 0.13 + 0.10 * q, 0.35 + 0.6 * q, Dust.mix(extra, 0xFFE6B0, 0.35));
         }
      }

      Shade.end();

      Vec3 h = l.get(0), d = h.subtract(l.get(1));
      d = d.lengthSqr() < 1.0E-5 ? new Vec3(0, 0, 1) : d.normalize();
      Vec3 s = Shade.side(d), u = s.cross(d).normalize();
      Shade.begin(Shade.FIRE, t * 1.4, v.seed, 1, fade, main, 0xFFB040);
      Shade.board(h, 1.05);
      Shade.end();
      // focinho, mandibula, chifres e barbatanas: laminas de chama solida
      Shade.begin(Shade.FLAKE, t, v.seed, 1, fade, 0, 0);
      double jaw = 0.22 + 0.16 * Math.sin(t * 9);
      blade(h, d.add(u.scale(0.12)), s, 0.42, 1.25, 0xFFB648);
      blade(h.subtract(u.scale(0.16)), d.subtract(u.scale(jaw)), s, 0.34, 1.0, 0xFF7A1E);
      for (int w = -1; w <= 1; w += 2) {
         blade(h.add(s.scale(0.3 * w)).add(u.scale(0.28)), d.scale(-0.8).add(u.scale(0.75)).add(s.scale(0.35 * w)), d, 0.17, 1.15, 0xFFF1C4);
         blade(h.add(s.scale(0.42 * w)), d.scale(-0.7).add(s.scale(0.9 * w)), u, 0.2, 0.9, 0xFF8A2A);
      }

      Shade.end();
      Shade.begin(Shade.DOT, t, 0, 1, fade, 0, 0);
      for (int w = -1; w <= 1; w += 2) {
         Shade.tint(0xFFFFFF, 1);
         Shade.board(h.add(d.scale(0.42)).add(s.scale(0.3 * w)).add(u.scale(0.24)), 0.2);
      }

      Shade.end();
   }

   private static void blade(Vec3 root, Vec3 d, Vec3 s, double w, double len, int color) {
      d = d.normalize();
      Vec3 x = s.subtract(d.scale(s.dot(d))).normalize();
      Shade.tint(color, 1);
      Shade.quad(root.add(d.scale(len * 0.42)), x.scale(w), d.scale(len * 0.62), -1, -1, 1, 1);
      Shade.quad(root.add(d.scale(len * 0.42)), x.cross(d).scale(w * 0.7), d.scale(len * 0.62), -1, -1, 1, 1);
   }

   // ---- cristais e espadas ----

   private static void solid(V v, ClientLevel level, double t, float pt) {
      FxMsg m = v.m;
      double age = v.age + pt, left = v.left(pt);
      if (m.kind == FxMsg.SWORD) {
         Vec3 at = v.old.lerp(v.pos, pt), d = dir(v, pt);
         double k = m.size * ease(age / 5);
         Shade.begin(Shade.CRYSTAL, t, v.seed, 1, Math.min(1, left / 4), m.c1, m.c2, 0.8, 0, 0, 0);
         Vec3 s = Shade.side(d), u = s.cross(d).normalize();
         Vec3 hilt = at.subtract(d.scale(k * 0.42));
         gem(hilt, d, s.scale(k * 0.085), u.scale(k * 0.028), k * 0.98, 0.78, 4);
         gem(hilt.subtract(d.scale(k * 0.26)), d, s.scale(k * 0.03), u.scale(k * 0.03), k * 0.27, 0.95, 4);
         gem(hilt.subtract(s.scale(k * 0.24)), s, d.scale(k * 0.035), u.scale(k * 0.04), k * 0.48, 0.8, 4);
         Shade.end();
         return;
      }

      if (m.kind == FxMsg.DISC) { // serra: um cubo fino com dentes, girando
         Vec3 at = v.old.lerp(v.pos, pt), up = v.b.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : v.b.normalize(), s = Shade.side(up), u = s.cross(up).normalize();
         double k = m.size * ease(age / 4) * Math.min(1, left / 3), a = t * 26 + v.seed;
         Shade.begin(Shade.CRYSTAL, t, v.seed, 1, 1, m.c1, m.c2, 1, 0, 0, 0);
         for (int i = 0; i < 10; i++) {
            double q = a + i * Math.PI / 5;
            Vec3 o = s.scale(Math.cos(q)).add(u.scale(Math.sin(q))), g = s.scale(-Math.sin(q)).add(u.scale(Math.cos(q)));
            gem(at.add(o.scale(k * 0.30)), o.add(g.scale(0.55)).normalize(), g.scale(k * 0.20), up.scale(k * 0.045), k * 0.78, 0.45, 4);
            if (i % 2 == 0) {
               gem(at.add(o.scale(k * 0.34)).subtract(g.scale(k * 0.2)), g, o.scale(k * 0.09), up.scale(k * 0.07), k * 0.42, 0.9, 4);
            }
         }

         Shade.end();
         return;
      }

      if (m.kind == FxMsg.CHAIN) { // corrente: elos alternados
         Entity ea = m.ea >= 0 ? level.getEntity(m.ea) : null, eb = m.eb >= 0 ? level.getEntity(m.eb) : null;
         if (m.eb >= 0 && eb == null || m.ea >= 0 && ea == null) {
            return;
         }

         Vec3 a = ea != null ? grip(m.ea, now(v, level, pt), level, pt) : v.old.lerp(v.pos, pt), b = eb != null ? mid(eb, pt) : v.b;
         b = a.lerp(b, ease(age / 5));
         Vec3 d = b.subtract(a);
         double len = d.length(), step = 0.30 * Math.max(0.5, m.size);
         if (len < 0.2) {
            return;
         }

         d = d.normalize();
         Vec3 s = Shade.side(d), u = s.cross(d).normalize();
         int n = (int)Math.min(90, len / step);
         Shade.begin(Shade.CRYSTAL, t, v.seed, 1, Math.min(1, left / 4), m.c1, m.c2, 1, 0, 0, 0);
         for (int i = 0; i < n; i++) {
            double q = i / (double)n;
            Vec3 at = a.add(d.scale(len * q)).add(0, -Math.sin(q * Math.PI) * Math.min(0.5, len * 0.03), 0), x = i % 2 == 0 ? s : u, y = i % 2 == 0 ? u : s;
            for (int w = -1; w <= 1; w += 2) {
               gem(at.add(x.scale(w * step * 0.28)), d, x.scale(step * 0.13), y.scale(step * 0.13), step * 1.25, 0.9, 4);
            }
         }

         Shade.end();
         return;
      }

      double shrink = Math.min(1, left / 4);
      double alpha = m.c1 == com.avisnetwork.glyphmagic.core.Rune.TERRA.c1 || m.c1 == com.avisnetwork.glyphmagic.core.Rune.METAL.c1 ? 1 : 0.78;
      if (m.p >= 200) {
         Vec3 at = v.old.lerp(v.pos, pt), d = dir(v, pt);
         double k = m.size * ease(age / 5);
         Vec3 s = Shade.side(d), u = s.cross(d).normalize();
         double a = t * 4;
         Vec3 x = s.scale(Math.cos(a)).add(u.scale(Math.sin(a))), y = s.scale(-Math.sin(a)).add(u.scale(Math.cos(a)));
         Shade.begin(Shade.CRYSTAL, t, v.seed, 1, shrink, m.c1, m.c2, alpha, 0, 0, 0);
         Vec3 mid = at.subtract(d.scale(k * 0.2));
         gem(mid, d, x.scale(k * 0.09), y.scale(k * 0.09), k * 0.62, 0.35, 6);
         gem(mid, d.scale(-1), x.scale(k * 0.09), y.scale(k * 0.09), k * 0.38, 0.1, 6);
         Shade.end();
         return;
      }

      Shade.begin(Shade.CRYSTAL, t, v.seed, 1, 1, m.c1, m.c2, alpha, 0, 0, 0);
      if (m.p >= 100) { // estatua: cristais em volta da criatura
         Vec3 at = now(v, level, pt);
         double w = m.p - 100, k = ease(age / 4) * (left < 2 ? left / 2 : 1);
         for (int i = 0; i < 5; i++) {
            double a = v.seed + i * 1.2566, r = w * 0.42;
            Vec3 o = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 d = o.scale(0.16).add(0, 1, 0).normalize(), s = Shade.side(d), u = s.cross(d).normalize();
            double h = m.size * (0.62 + 0.38 * Math.abs(Math.sin(v.seed + i * 2.1))) * k;
            gem(at.add(o.scale(r)).add(0, -0.1, 0), d, s.scale(w * 0.40), u.scale(w * 0.40), h, 0.66, 6);
         }
      } else {
         Vec3 d = v.b.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : v.b.normalize();
         Vec3 s = Shade.side(d), u = s.cross(d).normalize();
         double k = m.size * ease(age / 4) * (left < 3 ? left / 3 : 1);
         double a = m.p;
         Vec3 x = s.scale(Math.cos(a)).add(u.scale(Math.sin(a))), y = s.scale(-Math.sin(a)).add(u.scale(Math.cos(a)));
         double w = 0.10 + m.size * 0.11;
         gem(v.pos.subtract(d.scale(0.2)), d, x.scale(w), y.scale(w), k, 0.68, 6);
         Vec3 d2 = d.add(x.scale(0.55)).normalize(), d3 = d.add(y.scale(-0.6)).normalize();
         gem(v.pos.subtract(d.scale(0.2)), d2, y.scale(w * 0.6), d2.cross(y).normalize().scale(w * 0.6), k * 0.55, 0.65, 5);
         gem(v.pos.subtract(d.scale(0.2)), d3, x.scale(w * 0.55), d3.cross(x).normalize().scale(w * 0.55), k * 0.42, 0.65, 5);
      }

      Shade.end();
   }

   /** Prisma pontudo: corpo ate `neck` da altura e depois a ponta. */
   static void gem(Vec3 base, Vec3 d, Vec3 x, Vec3 y, double h, double neck, int n) {
      Vec3 up = d.scale(h), mid = d.scale(h * neck);
      for (int i = 0; i < n; i++) {
         double a = i * Math.PI * 2 / n, b = (i + 1) * Math.PI * 2 / n;
         Vec3 p = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), q = x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
         Vec3 nn = p.add(q).normalize();
         double light = 0.45 + 0.35 * nn.y + 0.2 * nn.x - 0.12 * nn.z;
         Shade.tint(Math.max(0.05, Math.min(1, light + 0.15)), 1, 1, 1);
         Shade.v(base.add(p.scale(0.75)), -1, 0);
         Shade.v(base.add(q.scale(0.75)), 1, 0);
         Shade.v(base.add(mid).add(q), 1, neck);
         Shade.v(base.add(mid).add(p), -1, neck);
         Shade.tint(Math.max(0.05, Math.min(1, light + 0.3)), 1, 1, 1);
         Shade.v(base.add(mid).add(p), -1, neck);
         Shade.v(base.add(mid).add(q), 1, neck);
         Shade.v(base.add(up), 0.1, 1);
         Shade.v(base.add(up), -0.1, 1);
      }
   }

   // ---- pedras de verdade ----

   private static final float[][] FIST = {
      {0, -0.6F, 0, 1.1F}, {0, 0.4F, 0, 1.1F}, {-0.85F, 1.4F, -0.4F, 0.9F}, {0, 1.4F, -0.4F, 0.9F}, {0.85F, 1.4F, -0.4F, 0.9F}, {-0.85F, 1.4F, 0.4F, 0.9F}, {0, 1.4F, 0.4F, 0.9F},
      {0.85F, 1.4F, 0.4F, 0.9F}, {-0.85F, 2.2F, -0.4F, 0.9F}, {0, 2.3F, -0.4F, 0.9F}, {0.85F, 2.2F, -0.4F, 0.9F}, {-0.95F, 2.2F, 0.5F, 0.62F}, {-0.32F, 2.35F, 0.5F, 0.62F},
      {0.32F, 2.35F, 0.5F, 0.62F}, {0.95F, 2.2F, 0.5F, 0.62F}, {-0.95F, 1.7F, 0.95F, 0.58F}, {-0.32F, 1.8F, 0.95F, 0.58F}, {0.32F, 1.8F, 0.95F, 0.58F}, {0.95F, 1.7F, 0.95F, 0.58F},
      {1.35F, 1.5F, 0.7F, 0.6F}, {0.8F, 1.35F, 1.2F, 0.55F}, {0, -1.6F, 0, 1.2F}, {0, -2.6F, 0, 1.3F}
   };

   private static void blocks(V v, PoseStack pose, MultiBufferSource src, Camera cam, ClientLevel level, float pt) {
      FxMsg m = v.m;
      BlockState s = Block.stateById((int)m.p);
      double age = v.age + pt, left = v.left(pt);
      Vec3 at = v.old.lerp(v.pos, pt);
      double size = m.size;
      if (m.kind == FxMsg.ROCK && v.still) {
         double q = Math.min(1, age / v.life);
         Vec3 to = v.b;
         if (v.life > 60) { // boiando
            double k = ease(age / 24);
            at = v.pos.lerp(to, k).add(0, Math.sin(age * 0.08 + v.seed) * 0.15, 0);
            size *= Math.min(1, age / 6) * Math.min(1, left / 6);
         } else if (to.distanceTo(v.pos) > 5.5 && v.life >= 20) { // sugado
            at = v.pos.lerp(to, q * q);
            size *= 1 - 0.75 * q * q;
         } else { // salta e cai
            at = v.pos.lerp(to, q).add(0, Math.sin(q * Math.PI) * 0.9 - q * q * 1.2, 0);
            size *= Math.min(1, left / 5);
         }
      }

      int light = LevelRenderer.getLightColor(level, BlockPos.containing(at.x, at.y + 0.8, at.z));
      if (size <= 0.01) {
         return;
      }

      pose.pushPose();
      pose.translate(at.x - cam.getPosition().x, at.y - cam.getPosition().y, at.z - cam.getPosition().z);
      if (m.kind == FxMsg.TRAIN) {
         pose.mulPose(Axis.YP.rotationDegrees((float)-Math.toDegrees(Math.atan2(-v.b.x, v.b.z))));
         float k = (float)(ease(age / 7) * Math.min(1, left / 6));
         pose.scale(k, k, k);
         train(pose, src, age, light);
      } else if (m.kind == FxMsg.ITEM) { // arma mitica voando: gira na direcao do voo
         boolean fly = v.pos.distanceToSqr(v.old) > 0.05;
         pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(v.b.x, v.b.z))));
         pose.mulPose(Axis.XP.rotationDegrees(fly ? (float)(age * 46 % 360) : 205));
         pose.scale(m.size, -m.size, -m.size);
         Shape.of("malho").rest().draw(pose, src, 0xF000F0, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 1);
      } else if (m.kind == FxMsg.MODEL) {
         Vec3 face = v.oldB.lerp(v.b, pt);
         pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees(Math.atan2(face.x, face.z))));
         pose.scale((float)size, (float)size, (float)size);
         Props.draw((int)m.p, pose, src, age, left, light, v.seed);
      } else if (m.kind == FxMsg.VOLCANO) {
         volcano(pose, src, ease(age / 26) * Math.min(1, left / 16), age, light);
      } else if (m.kind == FxMsg.FIST) {
         pose.mulPose(Axis.YP.rotationDegrees((float)(-Math.toDegrees(Math.atan2(-v.b.x, v.b.z)))));
         double rise = age < 5 ? -4.6 * (1 - ease(age / 5)) : left < 12 ? -4.6 * (1 - left / 12) : 0;
         pose.scale((float)size, (float)size, (float)size);
         pose.translate(0, rise, 0);
         for (float[] f : FIST) {
            cube(s, pose, src, f[0], f[1] + 0.3 + f[3] / 2, f[2], f[3], light);
         }
      } else if (m.kind == FxMsg.MOON) {
         pose.mulPose(Axis.YP.rotationDegrees((float)(age * 1.6)));
         pose.mulPose(Axis.XP.rotationDegrees((float)(age * 0.9)));
         int n = (int)(170 * Math.min(1, age / 58));
         for (int i = 0; i < n; i++) {
            double h = 1 - 2 * ((i * 61 % 170) + 0.5) / 170, a = (i * 61 % 170) * 2.39996, r = Math.sqrt(1 - h * h);
            double k = size * (0.92 + 0.1 * Math.sin(i * 12.9));
            cube(i % 7 == 0 ? net.minecraft.world.level.block.Blocks.STONE.defaultBlockState() : s, pose, src, Math.cos(a) * r * k, h * k, Math.sin(a) * r * k, (float)(size * 0.34), light);
         }
      } else {
         boolean wall = v.life >= 255; // muro da prensa: alinhado, sem girar
         double a = wall ? 0 : age * (v.life > 200 ? 3 : 11) + v.seed * 20;
         pose.mulPose(Axis.YP.rotationDegrees((float)a));
         pose.mulPose(Axis.XP.rotationDegrees((float)(a * 0.7)));
         cube(s, pose, src, 0, wall ? size * 0.4 : 0, 0, (float)size * 0.8F, light);
         if (size > 1.1 && !wall) { // pedregulho: cacos grudados
            for (int i = 0; i < 6; i++) {
               double h = i * 1.047;
               cube(s, pose, src, Math.cos(h) * 0.42 * size, Math.sin(h * 2) * 0.34 * size, Math.sin(h) * 0.42 * size, (float)size * 0.45F, light);
            }
         }
      }

      pose.popPose();
   }

   /** x, y, z, tamanho, material. A frente e +z; o que fica para tras vem em vagoes. */
   private static final float[][] LOCO;
   private static final BlockState[] MAT = {net.minecraft.world.level.block.Blocks.POLISHED_BLACKSTONE.defaultBlockState(), net.minecraft.world.level.block.Blocks.IRON_BLOCK.defaultBlockState(), net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState(), net.minecraft.world.level.block.Blocks.COAL_BLOCK.defaultBlockState(),
      net.minecraft.world.level.block.Blocks.SEA_LANTERN.defaultBlockState(), net.minecraft.world.level.block.Blocks.BLACK_CONCRETE.defaultBlockState(), net.minecraft.world.level.block.Blocks.LAPIS_BLOCK.defaultBlockState(), net.minecraft.world.level.block.Blocks.NETHERITE_BLOCK.defaultBlockState()};

   static {
      List<float[]> l = new ArrayList<>();
      for (int i = 0; i < 4; i++) { // caldeira
         l.add(new float[]{0, 1.55F, 0.9F - i * 1.0F, 1.45F, i == 1 ? 2 : 0});
         l.add(new float[]{0, 0.75F, 0.9F - i * 1.0F, 1.1F, 7});
      }

      l.add(new float[]{0, 1.55F, 1.75F, 1.1F, 1});
      l.add(new float[]{0, 1.55F, 2.15F, 0.62F, 4});
      l.add(new float[]{0, 2.55F, 0.9F, 0.62F, 7}); // chamine
      l.add(new float[]{0, 3.05F, 0.9F, 0.74F, 7});
      l.add(new float[]{0, 3.5F, 0.9F, 0.9F, 2});
      l.add(new float[]{0, 2.45F, -0.5F, 0.6F, 2});
      for (int i = 0; i < 3; i++) { // limpa-trilhos
         l.add(new float[]{-0.7F + i * 0.7F, 0.35F, 2.1F - Math.abs(i - 1) * 0.35F, 0.7F, 1});
      }

      for (int s = -1; s <= 1; s += 2) { // cabine e rodas
         l.add(new float[]{s * 0.75F, 1.7F, -2.9F, 1.0F, 6});
         l.add(new float[]{s * 0.75F, 2.6F, -2.9F, 0.8F, 6});
         for (int i = 0; i < 4; i++) {
            l.add(new float[]{s * 0.85F, 0.45F, 1.1F - i * 1.25F, 0.9F, 5});
            l.add(new float[]{s * 1.25F, 0.45F, 1.1F - i * 1.25F, 0.3F, 2});
         }
      }

      l.add(new float[]{0, 3.25F, -2.9F, 1.3F, 7});
      l.add(new float[]{-0.9F, 3.2F, -2.9F, 0.9F, 7});
      l.add(new float[]{0.9F, 3.2F, -2.9F, 0.9F, 7});
      for (int w = 0; w < 2; w++) { // vagoes
         float z = -5.4F - w * 3.6F;
         for (int i = 0; i < 3; i++) {
            for (int s = -1; s <= 1; s += 2) {
               l.add(new float[]{s * 0.55F, 1.15F, z + 1 - i, 1.05F, i == 1 ? 6 : 0});
               l.add(new float[]{s * 0.55F, 2.0F, z + 1 - i, w == 0 ? 0.8F : 1.05F, w == 0 ? 3 : i == 1 ? 4 : 0});
               if (i != 1) {
                  l.add(new float[]{s * 0.8F, 0.4F, z + 1 - i, 0.8F, 5});
               }
            }
         }
      }

      LOCO = l.toArray(new float[0][]);
   }

   /** Cortinas de luz penduradas no ceu, que ondulam em volta do lugar. */
   private static void aurora(Vec3 at, Vec3 dir, double size, double t, double seed, double k, FxMsg m) {
      for (int c = 0; c < 4; c++) {
         double r = size * (0.75 + 0.34 * c), turn = seed + c * 1.7, high = 9 + c * 3.2;
         Shade.begin(Shade.AURORA, t, seed + c * 7.3, 1, k * (1 - c * 0.14), c % 2 == 0 ? m.c1 : 0x52E8FF, c % 2 == 0 ? m.c2 : 0xFF7CCB);
         int n = 34;
         Vec3 was = null;
         for (int i = 0; i <= n; i++) {
            double a = turn + (i / (double)n - 0.5) * (3.9 - c * 0.45), q = r + 2.6 * Math.sin(a * 3 + t * 0.35 + c) + 1.1 * Math.sin(a * 8 - t * 0.5);
            Vec3 p = at.add(Math.cos(a) * q, high + 1.4 * Math.sin(a * 4 + t * 0.4 + c), Math.sin(a) * q);
            if (was != null) {
               double u = i - 1, h = 9 + 2.5 * c;
               Shade.v(was, u / n, 0);
               Shade.v(p, (u + 1) / n, 0);
               Shade.v(p.add(0, h, 0), (u + 1) / n, 1);
               Shade.v(was.add(0, h, 0), u / n, 1);
            }

            was = p;
         }

         Shade.end();
      }
   }

   private static void train(PoseStack pose, MultiBufferSource src, double age, int light) {
      for (float[] f : LOCO) {
         double j = Math.sin(age * 1.9 + f[2]) * 0.03;
         cube(MAT[(int)f[4]], pose, src, f[0], f[1] + j, f[2], f[3], f[4] == 4 ? 0xF000F0 : light);
      }
   }

   private static void volcano(PoseStack pose, MultiBufferSource src, double k, double age, int light) {
      BlockState[] rock = {net.minecraft.world.level.block.Blocks.BASALT.defaultBlockState(), net.minecraft.world.level.block.Blocks.BLACKSTONE.defaultBlockState(), net.minecraft.world.level.block.Blocks.MAGMA_BLOCK.defaultBlockState(), net.minecraft.world.level.block.Blocks.SMOOTH_BASALT.defaultBlockState()};
      int id = 0;
      for (int y = 0; y < 8; y++) {
         double r = 6.0 - y * 0.68;
         int n = (int)(r * 4.6);
         for (int i = 0; i < n; i++, id++) {
            double a = i * Math.PI * 2 / n + y * 0.4, q = 0.86 + 0.2 * Math.sin(id * 12.9);
            boolean vein = id % 4 == 0 || y == 7;
            cube(vein ? rock[2] : rock[id % 4 == 2 ? 3 : id % 2], pose, src, Math.cos(a) * r * q, (y * 1.05 + 0.3 + 0.2 * Math.sin(id * 7.1)) * k - 1.4 * (1 - k), Math.sin(a) * r * q, 1.35F, vein ? 0xF000F0 : light);
         }
      }

      cube(rock[2], pose, src, 0, 6.9 * k - 1, 0, 2.3F, 0xF000F0);
   }

   /** A baleia e uma constelacao: estrelas ligadas por fios de luz, com o rabo batendo devagar. */
   private static void whale(Vec3 at, Vec3 dir, double t, double seed, double k, FxMsg m) {
      Vec3 f = dir, s = Shade.side(f), u = s.cross(f).normalize();
      double[][] body = {{7.2, 0.25, -0.1}, {6.4, 1.5, 0.0}, {4.6, 2.3, 0.1}, {2.0, 2.5, 0.1}, {-0.8, 2.1, 0.2}, {-3.4, 1.35, 0.35}, {-5.8, 0.65, 0.6}, {-7.6, 0.3, 0.8}};
      int n = 7;
      Vec3[][] p = new Vec3[body.length][n];
      for (int i = 0; i < body.length; i++) {
         double wave = Math.sin(t * 1.7 - body[i][0] * 0.32) * 0.12 * (8 - body[i][0]) * 0.5;
         for (int j = 0; j < n; j++) {
            double a = j * Math.PI * 2 / n + 0.3, r = body[i][1] * k;
            p[i][j] = at.add(f.scale(body[i][0] * k)).add(s.scale(Math.cos(a) * r)).add(u.scale(Math.sin(a) * r * 0.82 + body[i][2] + wave));
         }
      }

      List<List<Vec3>> lines = new ArrayList<>();
      for (int j = 0; j < n; j++) {
         List<Vec3> l = new ArrayList<>();
         for (Vec3[] q : p) {
            l.add(q[j]);
         }

         lines.add(l);
      }

      for (int i = 1; i < body.length - 1; i += 2) {
         List<Vec3> l = new ArrayList<>(List.of(p[i]));
         l.add(p[i][0]);
         lines.add(l);
      }

      double flap = Math.sin(t * 1.7 + 2.6) * 1.3, oar = Math.sin(t * 1.1) * 0.7;
      Vec3 tail = p[7][0].lerp(p[7][3], 0.5);
      for (int w = -1; w <= 1; w += 2) {
         Vec3 tip = tail.add(f.scale(-1.9 * k)).add(s.scale(w * 3.0 * k)).add(u.scale(flap * k));
         lines.add(List.of(tail, tip, tail.add(f.scale(-0.9 * k)).add(u.scale(flap * 0.4 * k)), tail));
         Vec3 root = at.add(f.scale(3.0 * k)).add(s.scale(w * 2.0 * k)).add(u.scale(-0.9 * k)), fin = root.add(s.scale(w * 3.4 * k)).add(f.scale(-2.2 * k)).add(u.scale((-0.7 + oar) * k));
         lines.add(List.of(root, fin, root.add(f.scale(-1.5 * k)), root));
      }

      Shade.begin(Shade.BOLT, t, seed, 1, 0.8 * k, m.c1, m.c2);
      for (List<Vec3> l : lines) {
         Shade.ribbon(l, 0.17, 0.17, 0, 1);
      }

      Shade.end();
      Shade.begin(Shade.DOT, t, seed, 1, k, 0, 0);
      int id = 0;
      for (List<Vec3> l : lines) {
         for (Vec3 q : l) {
            double b = 0.6 + 0.4 * Math.sin(t * 3 + id++ * 2.1);
            Shade.tint(m.c2, b);
            Shade.board(q, 0.42 + 0.26 * b);
         }
      }

      Shade.tint(0xFFFFFF, 1);
      for (int w = -1; w <= 1; w += 2) {
         Shade.board(at.add(f.scale(5.4 * k)).add(s.scale(w * 1.95 * k)).add(u.scale(0.1)), 0.8);
      }

      Shade.end();
   }

   private static void cube(BlockState s, PoseStack pose, MultiBufferSource src, double x, double y, double z, float size, int light) {
      pose.pushPose();
      pose.translate(x, y, z);
      pose.scale(size, size, size);
      pose.translate(-0.5, -0.5, -0.5);
      Minecraft.getInstance().getBlockRenderer().renderSingleBlock(s, pose, src, light, OverlayTexture.NO_OVERLAY);
      pose.popPose();
   }
}
