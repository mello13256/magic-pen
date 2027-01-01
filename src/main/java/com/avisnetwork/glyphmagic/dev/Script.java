package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.client.BlocksScreen;
import com.avisnetwork.glyphmagic.client.Probe;
import com.avisnetwork.glyphmagic.client.TomeScreen;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.dev.Director.Clip;
import com.avisnetwork.glyphmagic.dev.Director.Shot;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Lasso;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.story.Guardian;
import com.avisnetwork.glyphmagic.story.Story;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Roteiro do trailer: cada cena, onde acontece e o que a camera faz. Coordenadas: direita, cima, frente. */
final class Script {
   static final List<Mob> FOES = new ArrayList<>();
   static final Set<String> DONE = new HashSet<>();

   private Script() {
   }

   interface Path {
      double[] at(double t);
   }

   static void write(List<Clip> out, String mode) {
      List<Clip> all = new ArrayList<>();
      draws(all);
      spells(all);
      extras(all);
      story(all);
      Script6.write(all);
      Script7.write(all);
      Script8.write(all);
      if (mode.equals("tudo")) {
         out.addAll(all);
      } else {
         Set<String> want = Set.of(mode.split(","));
         all.stream().filter(c -> want.stream().anyMatch(w -> c.name.equals(w) || w.endsWith("*") && c.name.startsWith(w.substring(0, w.length() - 1)))).forEach(out::add);
      }
   }

   // ---- cenas ----

   static void draws(List<Clip> l) {
      Clip c = field(l, "a1_risco", 6, 12850);
      mage(c, 0, 0, t -> aimAt(c, 0, 1.5, 16));
      strokes(c, "F", 0.6, 1.9, 0, 14);
      c.cam = move(c, 6, -1.7, 1.75, 4.6, 0.1, 1.55, 0, -1.0, 1.7, 3.7, 0.05, 1.6, 0, 42, 42);

      Clip d = field(l, "a2_fogo", 6, 12850);
      mage(d, 0, 0, t -> aimAt(d, 0, 1.0, 15));
      foes(d, 7, 13, 17, 4);
      strokes(d, "F", 0.3, 1.2, 0, 15);
      release(d, 2.0);
      d.cam = move(d, 6, 1.5, 2.1, -2.6, -0.2, 1.6, 8, 1.1, 2.0, -1.6, -0.2, 1.5, 10, 62, 58);

      Clip e = field(l, "a3_dragao", 7, 12950);
      mage(e, 0, 0, t -> aimAt(e, 0, 1.0, 22));
      foes(e, 9, 16, 24, 5);
      strokes(e, "F", 0.2, 0.5, -17, 13);
      strokes(e, "F", 0.8, 0.5, 15, 13);
      release(e, 1.7);
      e.cam = move(e, 7, -1.9, 1.5, -2.9, 0.4, 2.1, 8, -3.4, 1.6, -5.2, 0, 3.0, 14, 66, 72);

      Clip b = field(l, "a3b_dragao", 5, 12950);
      mage(b, 0, -16, t -> aimAt(b, 0, 1.0, 40));
      foes(b, 9, 21, 25, 5);
      b.cue(0.3, () -> cast(b, Director.me(), "FF", 0, 1, 24));
      b.cam = (t, s) -> {
         double z = -12 + Math.max(0, t - 0.45) * 21;
         set(b, s, -8.5, 1.6, 0 + t * 3, 0, 3.0, Math.min(22, z), 74);
      };

      Clip r = field(l, "b_FR", 5, 13200);
      mage(r, 0, 0, t -> new double[]{-24 + 48 * ease((t - 0.7) / 2.4), 3});
      foes(r, 11, 11, 14, 6, false);
      r.cue(0.3, () -> cast(r, Director.me(), "FR", -5, 1, 12));
      r.cam = move(r, 5, 2.6, 2.4, -3.4, -0.5, 1.6, 8, 2.0, 2.3, -3.0, 0.5, 1.6, 8, 68, 68);

      Clip f = field(l, "a4_sol", 9, 13050);
      mage(f, 0, 0, t -> aimAt(f, 0, 1.0, 24));
      foes(f, 14, 18, 30, 8);
      strokes(f, "F", 0.2, 0.4, -27, 10);
      strokes(f, "F", 0.7, 0.4, 0, 10);
      strokes(f, "F", 1.2, 0.4, 27, 10);
      release(f, 2.0);
      f.cam = (t, s) -> {
         double k = ease((t - 1.8) / 3.0);
         set(f, s, 0.9 + k * 3, 2.0 - k * 0.8, -3.0 - k * 4.5, 0, 2.2 + k * 6.5, 10 + k * 6, 66 + k * 12);
      };
   }

   static void spells(List<Clip> l) {
      spell(l, "b_SA", "SA", 7, 13100, 12, 14, 20, 6, 0, 16);
      cam(l, (c, t, s) -> set(c, s, -9 + t * 0.9, 1.6 + t * 0.25, 3 + t * 0.5, 0, 4.4, 16, 70));
      spell(l, "b_RR", "RR", 4, 13300, 10, 12, 20, 6, 0, 16);
      cam(l, (c, t, s) -> set(c, s, 7 - t * 0.6, 1.1, 5, 0, 6.5, 16, 78));
      spell(l, "b_GT", "GT", 4, 12700, 8, 6, 12, 2, 0, 12);
      cam(l, (c, t, s) -> set(c, s, 3.4, 1.3, 15.5 + t * 0.6, -0.3, 1.8, 2, 66));
      spell(l, "b_LLL", "LLL", 6, 12900, 14, 14, 24, 7, 0, 18);
      cam(l, (c, t, s) -> set(c, s, -15 + t * 0.6, 1.5, -3, 0, 12.5 - ease((t - 1.5) / 0.8) * 5, 18, 84));
      spell(l, "b_TT", "TT", 4, 12800, 6, 11, 14, 2, 0, 12.5);
      cam(l, (c, t, s) -> set(c, s, 8, 1.4, 5 + t, 0, 4.4, 12.5, 72));
      spell(l, "b_GA", "GA", 6, 13000, 9, 16, 24, 6, 0, 20);
      cam(l, (c, t, s) -> set(c, s, -4.6 + t * 0.4, 2.2, -5.5, 0.4, 2.4, 6, 70));
      spell(l, "b_FV", "FV", 7, 13200, 12, 8, 26, 5, 0, 24);
      cam(l, (c, t, s) -> set(c, s, 10, 2.0, 4 + t * 1.8, 0, 4.2, 5 + t * 2.4, 72));
      spell(l, "b_FL", "FL", 5, 13500, 10, 12, 30, 3, 0, 26);
      cam(l, (c, t, s) -> set(c, s, -9 + t * 0.7, 2.0, 7, 0, 2.0, 6.5, 74));
      spell(l, "b_AAA", "AAA", 8, 12600, 14, 14, 26, 8, 0, 20);
      cam(l, (c, t, s) -> set(c, s, -10, 1.5, 6 + t * 0.6, 0, 10 - ease((t - 4.4) / 0.8) * 4.5, 20, 84));
      Clip v = spell(l, "b_VVV", "VVV", 5, 12700, 10, 10, 18, 5, 0, 14);
      cam(l, (c, t, s) -> set(c, s, 7 - t * 0.6, 2.2, 5.5, 0, 2.2, 14, 68));
      spell(l, "b_TL", "TL", 6, 13000, 6, 24, 29, 6, 0, 14);
      cam(l, (c, t, s) -> set(c, s, 3.4 - t * 0.5, 0.9, 8.5 - t * 0.35, 0, 2.9, 3, 74));
      spell(l, "b_LA", "LA", 7, 13350, 14, 12, 24, 9, 0, 18);
      cam(l, (c, t, s) -> set(c, s, 9, 1.5, -1 + t * 0.6, 0, 7, 18, 80));
      spell(l, "b_FA", "FA", 7, 13100, 12, 12, 24, 8, 0, 18);
      cam(l, (c, t, s) -> set(c, s, -8, 1.4, 0 + t * 0.5, 0, 7, 18, 82));
      spell(l, "b_AA", "AA", 7, 12700, 14, 10, 20, 7, 0, 16);
      cam(l, (c, t, s) -> set(c, s, 9 - t * 0.6, 1.4, 4, 0, 5, 16, 74));
      spell(l, "b_TS", "TS", 5, 13600, 8, 9, 15, 4, 0, 12);
      cam(l, (c, t, s) -> set(c, s, -4.5, 1.0, 5 + t * 0.4, 0, 1.6, 12, 66));
      spell(l, "b_GG", "GG", 4, 12800, 8, 10, 22, 2, 0, 20);
      cam(l, (c, t, s) -> set(c, s, 5, 1.5, 3 + t, 0, 1.8, 14, 68));
   }

   static void extras(List<Clip> l) {
      Clip c = field(l, "c_laco", 8, 12750);
      mage(c, 0, 0, t -> t < 0.6 ? new double[]{0, 4} : t < 4.6 ? new double[]{Math.sin((t - 0.6) * 2.9) * 58, -10 - 13 * Math.cos((t - 0.6) * 5.8)} : aimAt(c, 0, 1.0, 16));
      foes(c, 9, 6.5, 8.5, 8, false);
      Runnable old = c.setup;
      c.setup = () -> {
         old.run();
         Mob cow = EntityType.PIG.create(Director.me().serverLevel());
         put(c, cow, 0, 7);
         calm(cow, 400);
      };
      c.cue(0.3, () -> cast(c, Director.me(), "A", 0, 0.7, 7));
      c.cue(5.2, () -> Director.server(() -> Lasso.hurl(Director.me())));
      c.cam = move(c, 8, -3.2, 3.6, -5.0, 0, 2.0, 7, -2, 3.0, -5.6, 0, 2.2, 8, 72, 72);

      Clip p = field(l, "c_portal", 7, 12700);
      p.pre = 260;
      mage(p, 0, 0, t -> new double[]{0, 0});
      Runnable set = p.setup;
      p.setup = () -> {
         set.run();
         ServerPlayer m = Director.me();
         PortalEntity.open(m, PortalEntity.place("Nether", Level.NETHER, new Vec3(20.5, 70, 20.5), 0.0F));
      };
      p.cue(0, () -> Minecraft.getInstance().level.entitiesForRendering().forEach(e -> {
         if (e instanceof PortalEntity) {
            Vec3 d = e.position().subtract(p.w(0, 0, 0));
            net.minecraft.client.Minecraft.getInstance();
            com.avisnetwork.glyphmagic.GlyphMagic.LOGGER.info("TRAILER portal a {} blocos, alto {}", d.horizontalDistance(), d.y);
         }
      }));
      p.cam = (t, s) -> {
         double k = ease(t / 6.5);
         set(p, s, 2.6 - 2.6 * ease(t / 4), 2.1, -5 + 8.8 * k, 0, 1.75, 5 + k * 4, 68);
      };

      Clip t1 = field(l, "c_tomo", 9, 12700);
      mage(t1, 0, 0, t -> new double[]{0, 0});
      t1.cam = (t, s) -> s.self = true;
      t1.cue(0, () -> page(0, 0));
      t1.cue(2.2, () -> page(1, 0));
      t1.cue(4.0, () -> page(2, 0));
      t1.cue(6.4, () -> page(3, 0));
      Clip t2 = field(l, "c_blocos", 4, 12700);
      mage(t2, 0, 0, t -> new double[]{0, 0});
      t2.cam = (t, s) -> s.self = true;
      t2.cue(0, () -> Minecraft.getInstance().setScreen(new BlocksScreen(null)));

      // primeira pessoa, com a tela de verdade
      Clip q = field(l, "c_primeira", 6, 12700);
      q.hud = true;
      double[] base = {0, 3};
      mage(q, 0, 0, t -> t > 1.0 && t < 1.7 ? tip("G", (t - 1.0) / 0.6, -11, 11, base) : t >= 1.7 && t < 1.95 ? new double[]{8, 3} : t >= 1.95 && t < 2.9 ? tip("T", (t - 1.95) / 0.85, 13, 11, base) : base);
      foes(q, 7, 13, 17, 4);
      q.cue(0.3, () -> Probe.key(true));
      strokes(q, "G", 1.0, 0.6, -11, 11);
      strokes(q, "T", 1.95, 0.85, 13, 11);
      release(q, 3.2);
      q.cam = (t, s) -> {
         s.self = true;
         s.fov = 75;
      };
   }

   static void story(List<Clip> l) {
      String[] n = {"vento", "terra", "gelo", "raio", "luz", "sombra", "arcano", "fogo"};
      int[] time = {12600, 1000, 12800, 13300, 500, 13500, 18000, 13000};
      for (int i = 0; i < n.length; i++) {
         Clip c = shrine(l, "s_" + n[i], n[i], 4, time[i]);
         int k = i;
         c.cam = (t, s) -> {
            double a = 0.7 + k * 0.9 + t * 0.16;
            double up = n[k].equals("sombra") ? 7 : 0;
            set(c, s, Math.sin(a) * 19, 6.5 + up - t * 0.5, Math.cos(a) * 19, 0, 3.6 + up * 0.2, 0, 68);
         };
      }

      Clip g = shrine(l, "s_guardiao", "arcano", 6, 13300);
      mage(g, 0, -11, t -> aimAt(g, 0, 5, 11));
      g.cue(0.3, () -> Director.server(() -> Story.altar(Director.me(), g.at.above(3), 7)));
      g.cam = move(g, 6, -4.0, 3.4, -9.5, 0, 5.4, 0, -2.6, 3.0, -7.5, 0, 6.0, 0, 66, 62);

      Clip t = shrine(l, "s_torre", "torre", 5, 12700);
      t.cam = (x, s) -> set(t, s, 27 - x * 1.6, 19 + x * 1.6, -27, 0, 22 + x * 0.6, 0, 70);

      Clip v = shrine(l, "s_cidadela", "cidadela", 7, 13300);
      v.cam = move(v, 7, -11, 6, -60, 0, 10, 0, -3, 15, -34, 0, 7, 0, 66, 66);

      Clip u = shrine(l, "s_nulo", "cidadela", 7, 13700);
      mage(u, 0, -13, x -> aimAt(u, 0, 6, 13));
      u.cue(0.3, () -> Director.server(() -> Story.altar(Director.me(), u.at.above(3), 8)));
      u.cam = move(u, 7, 1.2, 2.2, -10.5, 0, 6.0, 0, 0.4, 3.4, -6.6, 0, 6.6, 0, 62, 52);

      String[][] f = {{"n_estrelas", "LA", "0"}, {"n_buraco", "SA", "0"}, {"n_meteoros", "FA", "0"}};
      for (String[] a : f) {
         Clip c = shrine(l, a[0], "cidadela", 6, 13150);
         mage(c, 0, -13, x -> aimAt(c, 0, 5, 13));
         boss(c);
         c.cue(0.3, () -> cast(c, nulo(), a[1], 0, 1, -13));
         c.cam = (x, s) -> set(c, s, 3.2 - x * 0.3, 5.0, -18, 0, 5.2, 0, 74);
      }

      Clip r = shrine(l, "n_espelho", "cidadela", 6, 13150);
      mage(r, 0, -10, x -> aimAt(r, 0, 5, 10));
      boss(r);
      r.cue(0.1, () -> cast(r, Director.me(), "GL", 0, 5, 0));
      for (int i = 0; i < 6; i++) {
         String id = i % 2 == 0 ? "F" : "G";
         r.cue(1.0 + i * 0.45, () -> cast(r, nulo(), id, 0, 1.2, -10));
      }

      r.cam = (x, s) -> set(r, s, -7.5 + x * 0.5, 4.6, -14, 0.5, 4.4, -5, 70);

      Clip w = shrine(l, "n_asas", "cidadela", 7, 12900);
      mage(w, 0, -14, x -> new double[]{0, 0});
      boss(w);
      w.cue(0, () -> cast(w, Director.me(), "VL", 0, 3, 0));
      Runnable each = w.each;
      w.each = () -> {
         each.run();
         double x = Math.max(0, Director.sec() - 0.6);
         if (x > 0) {
            double a = Math.PI - x * 0.75;
            LocalPlayer p = Minecraft.getInstance().player;
            p.getAbilities().flying = true;
            Vec3 b = w.w(Math.sin(a) * 14, 3 + Math.min(7, x * 3.2), Math.cos(a) * 14), n0 = w.w(Math.sin(a - 0.02) * 14, 0, Math.cos(a - 0.02) * 14);
            Vec3 d = n0.subtract(b);
            p.setPos(b.x, b.y, b.z);
            turn(p, (float)Math.toDegrees(Math.atan2(-d.x, d.z)), 4);
         }
      };
      for (int i = 0; i < 9; i++) {
         w.cue(1.0 + i * 0.5, () -> Director.server(() -> {
            LivingEntity b = nulo();
            if (b != null) {
               Magic.cast(new Cast(b, Formula.of("R"), Director.me().getEyePosition().add(0, 1.5, 0).subtract(b.getEyePosition()), 1.0));
            }
         }));
      }

      w.cam = (x, s) -> {
         double a = Math.PI - Math.max(0, x - 0.6) * 0.75 + 0.42;
         set(w, s, Math.sin(a) * 13, 4.4 + Math.min(7, Math.max(0, x - 0.6) * 3.2), Math.cos(a) * 13, 0, 0, 0, 74);
         s.look = Minecraft.getInstance().player.position().add(0, 1.2, 0).lerp(w.w(0, 5, 0), 0.22);
      };

      Clip z = shrine(l, "n_fim", "cidadela", 7, 13150);
      mage(z, 0, -14, x -> aimAt(z, 0, 2, 14));
      boss(z);
      strokes(z, "L", 0.2, 0.35, -27, 9);
      strokes(z, "L", 0.6, 0.35, 0, 9);
      strokes(z, "L", 1.0, 0.35, 27, 9);
      release(z, 1.6);
      z.cam = (x, s) -> {
         double k = ease((x - 1.5) / 1.4);
         set(z, s, 1.2 + k * 1.6, 4.8 - k * 0.6, -17.6, 0, 5 + k * 5, 0, 68 + k * 20);
      };

      Clip h = field(l, "z_final", 10, 13500);
      mage(h, 0, 0, x -> new double[]{0, -4});
      h.cam = move(h, 10, 0.0, 1.3, -4.6, 0, 3.0, 12, 0.0, 4.6, -8.5, 0, 4.6, 12, 60, 60);
   }

   // ---- pecas ----

   static Clip field(List<Clip> l, String name, double sec, long time) {
      Clip c = new Clip();
      c.name = name;
      c.frames = (int)(sec * 30);
      c.time = time;
      c.at = Director.PLACES.get("cidadela").offset(58, 0, 0);
      c.heading = 90;
      c.land = () -> {
         c.at = plain(c.at, "campo");
      };
      l.add(c);
      return c;
   }

   static Clip shrine(List<Clip> l, String name, String place, double sec, long time) {
      Clip c = new Clip();
      c.name = name;
      c.frames = (int)(sec * 30);
      c.time = time;
      c.at = Director.PLACES.get(place);
      c.heading = 90;
      l.add(c);
      return c;
   }

   interface Cam3 {
      void frame(Clip c, double t, Shot s);
   }

   static void cam(List<Clip> l, Cam3 k) {
      Clip c = l.get(l.size() - 1);
      c.cam = (t, s) -> k.frame(c, t, s);
   }

   static Clip spell(List<Clip> l, String name, String id, double sec, long time, int foes, double z0, double z1, double wide, double ax, double az) {
      Clip c = field(l, name, sec, time);
      mage(c, 0, 0, t -> aimAt(c, ax, 0.8, az));
      foes(c, foes, z0, z1, wide);
      c.cue(0.3, () -> cast(c, Director.me(), id, ax, 0.8, az));
      return c;
   }

   /** Aplaina um circulo e tira as arvores, com borda suave. */
   static BlockPos plain(BlockPos at, String key) {
      ServerLevel l = Director.me().serverLevel();
      if (!DONE.add(key)) {
         return at;
      }

      int R = 40, in = 28, mid = l.getHeight(Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ());
      mid = Math.max(mid, l.getSeaLevel() + 1);
      Random r = new Random(4);
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      boolean sand = key.equals("patio6");
      BlockState air = Blocks.AIR.defaultBlockState(), dirt = (sand ? Blocks.SANDSTONE : Blocks.DIRT).defaultBlockState(), grass = (sand ? Blocks.SAND : Blocks.GRASS_BLOCK).defaultBlockState();
      for (int x = -R; x <= R; x++) {
         for (int z = -R; z <= R; z++) {
            double d = Math.hypot(x, z);
            int X = at.getX() + x, Z = at.getZ() + z;
            if (d > R || Math.hypot(X - Director.PLACES.get("cidadela").getX(), Z - Director.PLACES.get("cidadela").getZ()) < 26) {
               continue;
            }

            int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z), g = top - 1;
            while (g > 50 && !solid(l.getBlockState(q.set(X, g, Z)))) {
               g--;
            }

            double k = Math.max(0, Math.min(1, (d - in) / (R - in)));
            int want = (int)Math.round((mid - 1) * (1 - k) + g * k + (d < in ? 0 : 0));
            for (int y = top + 1; y > want; y--) {
               q.set(X, y, Z);
               if (!l.getBlockState(q).isAir()) {
                  l.setBlock(q, air, 2);
               }
            }

            for (int y = Math.min(g, want - 1); y < want; y++) {
               l.setBlock(q.set(X, y, Z), dirt, 2);
            }

            l.setBlock(q.set(X, want, Z), grass, 2);
            double u = r.nextDouble();
            if (u < 0.16 && d > 3 && !sand) {
               l.setBlock(q.set(X, want + 1, Z), (u < 0.13 ? Blocks.GRASS : u < 0.145 ? Blocks.ALLIUM : Blocks.OXEYE_DAISY).defaultBlockState(), 2);
            }
         }
      }

      return new BlockPos(at.getX(), mid, at.getZ());
   }

   static boolean solid(BlockState s) {
      return s.blocksMotion() && !s.is(net.minecraft.tags.BlockTags.LEAVES) && !s.is(net.minecraft.tags.BlockTags.LOGS);
   }

   static Vec3 feet(Clip c, double x, double z) {
      ServerLevel l = Director.me().serverLevel();
      Vec3 p = c.w(x, c.base, z);
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos(p.x, p.y, p.z);
      for (int i = 0; i < 14 && !l.getBlockState(q).blocksMotion(); i++) {
         q.move(0, -1, 0);
      }

      return new Vec3(p.x, q.getY() + 1, p.z);
   }

   /** Para onde olhar (giro em relacao a frente, inclinacao) para mirar um ponto a partir da origem do mago. */
   static double[] aimAt(Clip c, double dx, double y, double dz) {
      return new double[]{Math.toDegrees(Math.atan2(dx, dz)), Math.toDegrees(Math.atan2(1.62 - y, Math.hypot(dx, dz)))};
   }

   static double[] tip(String key, double q, double off, double size, double[] base) {
      double[] p = Probe.point(key, q);
      return new double[]{base[0] + off + p[0] * size, base[1] - 4 + p[1] * size};
   }

   static void turn(LocalPlayer p, float yaw, float pitch) {
      p.setYRot(yaw);
      p.yRotO = yaw;
      p.setXRot(pitch);
      p.xRotO = pitch;
      p.yHeadRot = p.yHeadRotO = yaw;
      p.yBodyRot = p.yBodyRotO = yaw;
      Vec3 at = p.position();
      boolean fly = p.getAbilities().flying;
      Director.server(() -> { // com a camera solta o cliente nao avisa o servidor para onde o mago olha
         ServerPlayer s = Director.me();
         s.setYRot(yaw);
         s.setXRot(pitch);
         s.setYHeadRot(yaw);
         if (fly) {
            s.setPos(at.x, at.y, at.z);
         }
      });
   }

   static void mage(Clip c, double x, double z, Path look) {
      Runnable before = c.setup;
      c.actor = true;
      c.setup = () -> {
         before.run();
         ServerPlayer p = Director.me();
         Vec3 f = feet(c, x, z);
         double[] a = look.at(0);
         p.getAbilities().flying = false;
         p.onUpdateAbilities();
         p.teleportTo(p.serverLevel(), f.x, f.y, f.z, c.yaw() + (float)a[0], (float)a[1]);
         if (c.mortal) {
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 99999, 4, false, false));
         }

         p.getInventory().clearContent();
         if (c.armor) {
            return;
         }

         p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Things.TOME.get()));
         p.setItemSlot(EquipmentSlot.HEAD, robe(Items.LEATHER_HELMET));
         p.setItemSlot(EquipmentSlot.CHEST, robe(Items.LEATHER_CHESTPLATE));
         p.setItemSlot(EquipmentSlot.LEGS, robe(Items.LEATHER_LEGGINGS));
         p.setItemSlot(EquipmentSlot.FEET, robe(Items.LEATHER_BOOTS));
      };
      c.each = () -> {
         double[] a = look.at(Director.sec());
         turn(Minecraft.getInstance().player, c.yaw() + (float)a[0], (float)a[1]);
      };
   }

   static ItemStack robe(Item i) {
      ItemStack s = new ItemStack(i);
      s.getOrCreateTagElement("display").putInt("color", 0x6A35C8);
      if (i != Items.LEATHER_CHESTPLATE && i != Items.LEATHER_LEGGINGS) {
         return s;
      }

      CompoundTag t = new CompoundTag();
      t.putString("material", "minecraft:gold");
      t.putString("pattern", "minecraft:sentry");
      s.getOrCreateTag().put("Trim", t);
      return s;
   }

   static void put(Clip c, Mob m, double x, double z) {
      Vec3 f = feet(c, x, z);
      m.moveTo(f.x, f.y, f.z, c.yaw() + 180, 0);
      m.setYHeadRot(c.yaw() + 180);
      m.setYBodyRot(c.yaw() + 180);
      Director.me().serverLevel().addFreshEntity(m);
   }

   static void calm(Mob m, double hp) {
      m.goalSelector.removeAllGoals(g -> true);
      m.targetSelector.removeAllGoals(g -> true);
      m.setPersistenceRequired();
      m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
      m.setHealth((float)hp);
   }

   /** Uma horda que marcha na direcao do mago. */
   static void foes(Clip c, int n, double z0, double z1, double wide) {
      foes(c, n, z0, z1, wide, true);
   }

   static void foes(Clip c, int n, double z0, double z1, double wide, boolean march) {
      Runnable before = c.setup;
      c.setup = () -> {
         before.run();
         FOES.clear();
         Random r = new Random(c.name.hashCode());
         for (int i = 0; i < n; i++) {
            EntityType<? extends Mob> t = switch (i % 5) {
               case 1 -> EntityType.STRAY;
               case 3 -> EntityType.VINDICATOR;
               case 4 -> n > 9 && i == 4 ? EntityType.RAVAGER : EntityType.PILLAGER;
               default -> EntityType.HUSK;
            };
            Mob m = t.create(Director.me().serverLevel());
            put(c, m, (n == 1 ? 0 : (i * 2.0 / (n - 1) - 1) * wide) + r.nextDouble() - 0.5, z0 + r.nextDouble() * (z1 - z0));
            calm(m, 60);
            if (t == EntityType.VINDICATOR) {
               m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
               m.setAggressive(true);
            } else if (t == EntityType.HUSK && i % 2 == 0) {
               m.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
               m.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
            }

            FOES.add(m);
         }
      };
      for (double s = 0; march && s < c.frames / 30.0; s += 0.5) {
         c.cue(s, () -> Director.server(() -> {
            Vec3 p = c.w(0, 0, 0);
            for (Mob m : FOES) {
               if (m.isAlive()) {
                  m.getNavigation().moveTo(p.x, m.getY(), p.z, 0.75);
               }
            }
         }));
      }
   }

   static void boss(Clip c) {
      Runnable before = c.setup;
      c.setup = () -> {
         before.run();
         Story.altar(Director.me(), c.at.above(3), 8);
      };
      c.pre = 70;
   }

   static LivingEntity nulo() {
      for (Entity e : Director.me().serverLevel().getAllEntities()) {
         if (e instanceof Guardian g) {
            return g;
         }
      }

      return null;
   }

   static void cast(Clip c, LivingEntity who, String id, double x, double y, double z) {
      if (who == null) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (who instanceof ServerPlayer) {
         mc.player.swing(InteractionHand.MAIN_HAND);
      }

      Vec3 to = c.w(x, y, z);
      Director.server(() -> {
         Cast k = new Cast(who, Formula.of(id), to.subtract(who.getEyePosition()), 1.0);
         Vec3 side = k.look.cross(new Vec3(0, 1, 0)).normalize();
         List<Vec3[]> s = new ArrayList<>();
         double[][] cut = {{-0.3, 0.2, 0.3, -0.2}, {0.3, 0.25, -0.3, -0.15}, {-0.35, 0, 0.35, 0.03}};
         for (int i = 0; i < Math.min(3, id.length()); i++) {
            double[] d = cut[i];
            s.add(new Vec3[]{k.look.add(side.scale(d[0])).add(0, d[1], 0).normalize(), k.look.add(side.scale(d[2])).add(0, d[3], 0).normalize()});
         }

         k.strokes = s;
         Magic.cast(k);
         if (k.failed != null) {
            com.avisnetwork.glyphmagic.GlyphMagic.LOGGER.info("TRAILER {} falhou: {}", id, k.failed);
         }
      });
   }

   /** Desenha uma runa no ar entre from e from+dur, a off graus da mira. */
   static void strokes(Clip c, String key, double from, double dur, double off, double size) {
      int i = COUNT.merge(c, 1, Integer::sum) - 1;
      Runnable before = c.each;
      c.each = () -> {
         before.run();
         double q = (Director.sec() - from) / dur;
         if (q >= 0 && q < 1 + 0.12 / dur) {
            LocalPlayer p = Minecraft.getInstance().player;
            Probe.stroke(i, key, Math.min(1, q < 1 ? q * q * (3 - 2 * q) : 1), p.getEyePosition(), c.yaw() + (float)off, -4, size);
         }
      };
      if (i == 0) {
         Runnable set = c.setup;
         c.setup = () -> {
            set.run();
            Minecraft.getInstance().execute(Probe::stop);
         };
      }
   }

   static final java.util.Map<Clip, Integer> COUNT = new java.util.HashMap<>();

   static void release(Clip c, double sec) {
      c.cue(sec, () -> {
         Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
         Probe.cast();
      });
   }

   static void page(int tab, int n) {
      if (tab == 2) {
         TomeScreen.mixSample();
      }

      TomeScreen.show(tab, n);
      if (!(Minecraft.getInstance().screen instanceof TomeScreen)) {
         Minecraft.getInstance().setScreen(new TomeScreen());
      }
   }

   static double ease(double x) {
      x = Math.max(0, Math.min(1, x));
      return x * x * (3 - 2 * x);
   }

   static void set(Clip c, Shot s, double x, double y, double z, double lx, double ly, double lz, double fov) {
      s.self = false;
      s.pos = c.w(x, y, z);
      s.look = c.w(lx, ly, lz);
      s.fov = fov;
      s.roll = 0;
   }

   static Director.Cam move(Clip c, double dur, double x, double y, double z, double lx, double ly, double lz, double X, double Y, double Z, double LX, double LY, double LZ, double f, double F) {
      return (t, s) -> {
         double k = t / dur;
         set(c, s, x + (X - x) * k, y + (Y - y) * k, z + (Z - z) * k, lx + (LX - lx) * k, ly + (LY - ly) * k, lz + (LZ - lz) * k, f + (F - f) * k);
      };
   }
}
