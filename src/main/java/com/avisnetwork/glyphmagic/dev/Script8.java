package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.client.PageScreen;
import com.avisnetwork.glyphmagic.client.Probe;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.dev.Director.Clip;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Marks;
import com.avisnetwork.glyphmagic.magic.Weave;
import com.avisnetwork.glyphmagic.world.Mythic;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** As cenas novas do trailer da 7.0. */
final class Script8 {
   private Script8() {
   }

   private static Clip night(List<Clip> l, String name, double sec) {
      Clip c = Script.field(l, name, sec, 13050);
      c.heading = 270;
      return c;
   }

   private static void hold(Clip c, Item i) {
      Runnable old = c.setup;
      c.setup = () -> {
         old.run();
         Director.me().setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i));
      };
   }

   /** O servidor acompanha o corpo que o cliente move. */
   private static void loose(Clip c) {
      Runnable old = c.each;
      c.each = () -> {
         old.run();
         Vec3 at = Minecraft.getInstance().player.position();
         Director.server(() -> Director.me().setPos(at));
      };
   }

   private static void use(Clip c, double from, double to) {
      c.cue(from, () -> Minecraft.getInstance().options.keyUse.setDown(true));
      c.cue(to, () -> Minecraft.getInstance().options.keyUse.setDown(false));
   }

   private static void swing(Runnable r) {
      Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
      Director.server(r);
   }

   static void write(List<Clip> l) {
      // primeira pessoa, com a tela de verdade: um triangulo e a bola que quica
      Clip a = night(l, "7a_abre", 6);
      a.time = 12500;
      a.hud = true;
      double[] base = {0, 4};
      Script.mage(a, 0, 0, t -> t > 0.8 && t < 1.7 ? Script.tip("F", (t - 0.8) / 0.8, 0, 13, base) : base);
      Script.foes(a, 7, 10, 15, 5);
      a.cue(0.2, () -> Probe.key(true));
      Script.strokes(a, "F", 0.8, 0.85, 0, 13);
      Script.release(a, 2.2);
      Runnable hand = a.each;
      a.each = () -> {
         hand.run();
         if (Director.sec() < 2.3) {
            com.avisnetwork.glyphmagic.client.Mine.style = 0;
         }
      };
      a.cam = (t, s) -> {
         s.self = true;
         s.fov = 72;
      };

      // vento no chao, fogo em cima: vira tornado; raio no tornado: carrega
      Clip b = night(l, "7a_reage", 8);
      Script.mage(b, 0, 0, t -> Script.aimAt(b, 0, 0.2, 9));
      Script.foes(b, 6, 11, 15, 5);
      b.cue(0.4, () -> Script.cast(b, Director.me(), "V", 0, 0, 9));
      b.cue(1.7, () -> Script.cast(b, Director.me(), "F", 0, 0, 9));
      b.cue(3.9, () -> Script.cast(b, Director.me(), "R", 0, 1.5, 12));
      b.cam = (t, s) -> Script.set(b, s, 5.6 - t * 0.2, 2.0, 2.2 + t * 0.3, 0, 2.2, 9 + t * 0.5, 62);

      // cinco armadilhas ligadas, a horda pisa na primeira
      Clip d = night(l, "7a_armadilha", 8);
      Script.mage(d, 0, 0, t -> Script.aimAt(d, 0, 0.5, 10));
      Script.foes(d, 12, 19, 25, 4);
      String[] id = {"GT", "RR", "FT", "TT", "TH"};
      for (int i = 0; i < id.length; i++) {
         int k = i;
         d.cue(0.2 + i * 0.22, () -> swing(() -> {
            ServerPlayer p = Director.me();
            Vec3 to = d.w((k % 2 == 0 ? -1 : 1) * 1.7, 0.1, 15 - k * 2.3);
            Weave.trap(p, new Cast(p, Formula.of(id[k]), to.subtract(p.getEyePosition()), 1.0));
         }));
      }

      for (double t = 1.2; t < 7; t += 0.4) {
         d.cue(t, () -> Director.server(() -> {
            Vec3 p = d.w(0, 0, 0);
            for (Mob m : Script.FOES) {
               if (m.isAlive()) {
                  m.getNavigation().moveTo(p.x, m.getY(), p.z, 1.25);
               }
            }
         }));
      }

      d.cam = (t, s) -> Script.set(d, s, 8.6 - t * 0.3, 3.4, 3.5 + t * 0.4, 0, 1.2, 11.5, 62);

      // a pagina flutuando, e o que aparece ao tocar nela
      Clip p = night(l, "7a_pagina", 9);
      p.time = 11800;
      p.hud = true;
      Script.mage(p, 0, 0, t -> t < 2.4 ? new double[]{0, 10 + t * 3} : new double[]{0, 17});
      Runnable set = p.setup;
      p.setup = () -> {
         set.run();
         BlockPos q = BlockPos.containing(Script.feet(p, 0, 6.5));
         Director.me().serverLevel().setBlock(q.above(), Blocks.AIR.defaultBlockState(), 2);
         Director.me().serverLevel().setBlock(q, Things.LOOSE.get().defaultBlockState(), 3);
         Director.me().setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
      };
      walk(p, 0.2, 2.3, 0.19);
      p.cue(2.9, () -> {
         Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
         CompoundTag t = new CompoundTag();
         t.putString("id", "VLA");
         t.putBoolean("nova", true);
         Minecraft.getInstance().setScreen(new PageScreen(t));
      });
      p.cue(8.9, () -> Minecraft.getInstance().setScreen(null));
      p.cam = (t, s) -> {
         s.self = true;
         s.fov = 62;
      };

      mythics(l);
   }

   private static void walk(Clip c, double from, double to, double v) {
      Runnable old = c.each;
      c.each = () -> {
         old.run();
         LocalPlayer p = Minecraft.getInstance().player;
         double t = Director.sec();
         if (t > from && t < to) {
            Vec3 d = c.w(0, 0, 1).subtract(c.w(0, 0, 0)).scale(v * 0.55);
            p.setDeltaMovement(d.x, p.getDeltaMovement().y, d.z);
         }
      };
   }

   private static void mythics(List<Clip> l) {
      Mythic hammer = (Mythic)Things.HAMMER.get(), glass = (Mythic)Things.HOURGLASS.get(), rope = (Mythic)Things.HARPOON.get();
      Clip a = night(l, "7e_malho", 5);
      a.time = 12500;
      Script.mage(a, 0, 0, t -> Script.aimAt(a, 0, 1.2, 14));
      hold(a, hammer);
      Script.foes(a, 7, 9, 16, 2.4, false);
      a.cue(0.4, () -> swing(() -> Marks.hurl(Director.me(), hammer)));
      a.cue(2.3, () -> swing(() -> Marks.hurl(Director.me(), hammer)));
      a.cam = (t, s) -> Script.set(a, s, 5.4, 1.9, 0.5 + t * 0.6, 0, 1.3, 7.5, 62);

      Clip v = night(l, "7e_vulcao", 6);
      Script.mage(v, 0, -3, t -> new double[]{0, 4});
      hold(v, hammer);
      loose(v);
      Script.foes(v, 9, 1.5, 7, 4, false);
      v.cue(0.1, () -> Director.server(() -> Marks.heat(Director.me(), 8)));
      v.cue(0.4, () -> swing(() -> Marks.slam(Director.me(), hammer)));
      v.cam = (t, s) -> Script.set(v, s, 9.5 - t * 0.4, 2.2, -5, 0, 3.2, 4, 66);

      // balanca de arvore em arvore: duas torres de pedra servem de gancho
      Clip f = night(l, "7e_corda", 6);
      f.time = 11600;
      Script.mage(f, 0, 0, t -> t < 2.0 ? new double[]{0, -36} : new double[]{0, t < 2.5 ? -20 : -8});
      hold(f, rope);
      loose(f);
      Runnable old = f.setup;
      f.setup = () -> {
         old.run();
         for (int z = 9; z <= 13; z++) {
            for (int x = -2; x <= 2; x++) {
               for (int y = 9; y <= 11; y++) {
                  if (Math.abs(x) + Math.abs(z - 11) + Math.abs(y - 10) < 5) {
                     Director.me().serverLevel().setBlock(BlockPos.containing(f.w(x, y, z)), (x + y + z) % 3 == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState(), 2);
                  }
               }
            }
         }
      };
      use(f, 0.4, 2.3);
      f.cam = (t, s) -> {
         Vec3 p = Minecraft.getInstance().player.position();
         s.self = false;
         s.pos = f.w(11, 4, 7 + t * 1.2);
         s.look = p.add(0, 1.4, 0).lerp(f.w(0, 5, 10), 0.3);
         s.fov = 62;
         s.roll = 0;
      };

      Clip g = night(l, "7e_mangual", 6);
      g.time = 12300;
      Script.mage(g, 0, 0, t -> Script.aimAt(g, 0, 1.2, 9));
      hold(g, rope);
      Script.foes(g, 1, 9, 9.1, 0, false);
      Runnable more = g.setup;
      g.setup = () -> {
         more.run();
         List<Mob> keep = List.copyOf(Script.FOES);
         for (int i = 0; i < 8; i++) {
            Mob m = net.minecraft.world.entity.EntityType.HUSK.create(Director.me().serverLevel());
            double q = i * Math.PI / 4 + 0.4;
            Script.put(g, m, Math.sin(q) * 4.3, Math.cos(q) * 4.3 + (Math.cos(q) > 0.9 ? 9 : 0));
            Script.calm(m, 60);
            Script.FOES.add(m);
         }
      };
      use(g, 0.4, 4.0);
      g.cam = (t, s) -> Script.set(g, s, 6.6, 3.4, -4.4 + t * 0.4, 0, 1.2, 1.0, 56);

      Clip h = night(l, "7e_leviata", 5);
      Script.mage(h, 0, 0, t -> Script.aimAt(h, 0, 1.2, 14));
      hold(h, rope);
      Script.foes(h, 9, 8, 19, 3, false);
      h.cue(0.3, () -> swing(() -> Marks.leviathan(Director.me(), rope)));
      h.cam = (t, s) -> Script.set(h, s, 7.4, 2.0, 2 + t, 0, 2.4, 8 + t * 1.4, 62);

      Clip b = night(l, "7e_arco", 6);
      Script.mage(b, 0, 0, t -> t < 2.6 ? new double[]{Math.sin(t * 2.6) * 26, 1} : new double[]{0, 0});
      hold(b, Things.BOW.get());
      Script.foes(b, 7, 13, 17, 7, false);
      use(b, 0.3, 2.9);
      b.cam = (t, s) -> Script.set(b, s, 1.7, 1.9, -2.5 + t * 0.15, -0.3, 2.0, 9, 54);

      Clip r = night(l, "7e_chuva", 6);
      Script.mage(r, 0, 0, t -> Script.aimAt(r, 0, 0.6, 14));
      hold(r, Things.BOW.get());
      Script.foes(r, 9, 11, 17, 5, false);
      r.cue(0.4, () -> swing(() -> {
         Director.me().setShiftKeyDown(true);
         Marks.shoot(Director.me(), 1.0);
         Director.me().setShiftKeyDown(false);
      }));
      r.cam = (t, s) -> Script.set(r, s, 9.5 - t * 0.4, 1.8, -1, 0, 6.2, 14, 76);

      // marca o instante, bate, volta: o dano cai outra vez
      Clip e = night(l, "7e_ampulheta", 7);
      Script.mage(e, 0, 0, t -> Script.aimAt(e, 0, 1.0, 11));
      hold(e, glass);
      Script.foes(e, 7, 9, 13, 5, false);
      e.cue(0.3, () -> swing(() -> Marks.moment(Director.me(), glass)));
      e.cue(1.0, () -> Script.cast(e, Director.me(), "FF", 0, 1, 11));
      e.cue(1.8, () -> Director.server(() -> Director.me().connection.teleport(e.w(4, 0, 4).x, Director.me().getY(), e.w(4, 0, 4).z, 240, 4)));
      e.cue(2.1, () -> Script.cast(e, Director.me(), "VV", 0, 1, 11));
      e.cue(4.0, () -> swing(() -> {
         Director.me().getCooldowns().removeCooldown(glass);
         Marks.moment(Director.me(), glass);
      }));
      e.cam = (t, s) -> Script.set(e, s, 6.2 - t * 0.2, 2.3, -2.8, 0.2, 1.5, 5, 60);
   }
}
