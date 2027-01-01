package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.Peek;
import com.avisnetwork.glyphmagic.client.Probe;
import com.avisnetwork.glyphmagic.client.TomeScreen;
import com.avisnetwork.glyphmagic.dev.Director.Clip;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Marks;
import com.avisnetwork.glyphmagic.magic.Regalia;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.story.Seals;
import com.avisnetwork.glyphmagic.story.Titan;
import com.avisnetwork.glyphmagic.world.Mythic;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.avisnetwork.glyphmagic.world.SealItem;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.phys.Vec3;

/** Roteiro do trailer da 6.0. Nas masmorras, d(x, y, z) sao as coordenadas do desenho dela (ferramentas/masmorras.py), com o portao em +z. */
final class Script6 {
   private static Titan boss;
   private static Vec3 last;

   private Script6() {
   }

   // ---- lugares ----

   private static final Map<String, Integer> BASE = Map.of("fortaleza", 22, "galeao", 10, "nau", 11, "catedral", 36, "castelo", 4);

   static void places(ServerLevel l) {
      String mode = System.getenv("TRAILER");
      if (!mode.matches("(?s).*[67].*")) {
         return;
      }

      BASE.forEach((n, up) -> {
         try {
            var h = l.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, GlyphMagic.id(n)));
            var r = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h), l.getSharedSpawnPos(), 100, false);
            var start = l.getChunk(r.getFirst().getX() >> 4, r.getFirst().getZ() >> 4, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(h.value());
            TemplateStructurePiece p = (TemplateStructurePiece)start.getPieces().get(0);
            BlockPos at = p.templatePosition().offset(p.placeSettings().getRotationPivot().getX(), up, p.placeSettings().getRotationPivot().getZ());
            Rotation t = p.placeSettings().getRotation();
            Director.PLACES.put(n, at);
            Director.YAW.put(n, t == Rotation.CLOCKWISE_90 ? 90F : t == Rotation.CLOCKWISE_180 ? 180F : t == Rotation.COUNTERCLOCKWISE_90 ? 270F : 0F);
            GlyphMagic.LOGGER.info("TRAILER masmorra {} {} giro {}", n, at.toShortString(), t);
         } catch (RuntimeException x) {
            GlyphMagic.LOGGER.error("TRAILER nao achou " + n, x);
         }
      });
   }

   /** Veste ou tira a armadura do Selo entre as cenas. */
   static void dress(ServerPlayer p, boolean on) {
      Mage m = Mage.of(p);
      m.tale.putBoolean("selo_visto", true);
      if (on && m.seal == null) {
         Regalia.wear(p, new ItemStack(Things.AMULET.get()));
      } else if (!on && m.seal != null) {
         Regalia.rune(p, true);
      }

      if (on && m.seal != null && !m.seal.getBoolean("elmo") && !Regalia.busy(p)) {
         Regalia.rune(p, false);
      }

      p.getInventory().clearContent();
   }

   // ---- pecas ----

   private static Clip giant(List<Clip> l, String name, String place, double sec, long time, int view) {
      Clip c = new Clip();
      c.name = name;
      c.frames = (int)(sec * 30);
      c.time = time;
      c.at = Director.PLACES.getOrDefault(place, BlockPos.ZERO);
      c.heading = Director.YAW.getOrDefault(place, 0F) + 180;
      c.fixed = true;
      c.view = view;
      if (Director.PLACES.containsKey(place)) {
         l.add(c);
      }

      return c;
   }

   /** Arena de um selo: o chefe fica na frente (z positivo) e a chegada atras. */
   private static Clip arena(List<Clip> l, String name, int seal, double sec) {
      Clip c = new Clip();
      c.name = name;
      c.frames = (int)(sec * 30);
      c.at = new BlockPos(0, Seals.FLOOR[seal] + 1, 0);
      c.heading = 180;
      c.dim = Seals.KEYS[seal];
      c.fixed = true;
      c.view = 9;
      c.land = () -> {
         Seals.raise(Director.me().serverLevel());
      };
      l.add(c);
      return c;
   }

   /** Campo aberto com o castelo ao fundo. */
   private static Clip yard(List<Clip> l, String name, double sec, long time) {
      Clip c = giant(l, name, "castelo", sec, time, 11);
      c.fixed = false;
      BlockPos o = c.at;
      Vec3 p = c.w(0, 0, -112);
      c.at = new BlockPos((int)Math.floor(p.x), o.getY(), (int)Math.floor(p.z));
      c.land = () -> c.at = Script.plain(c.at, "patio6");
      return c;
   }

   /** Camera em coordenadas do desenho da masmorra. */
   private static Director.Cam fly(Clip c, double dur, double x, double y, double z, double lx, double ly, double lz, double X, double Y, double Z, double LX, double LY, double LZ, double f, double F) {
      return Script.move(c, dur, x, y, -z, lx, ly, -lz, X, Y, -Z, LX, LY, -LZ, f, F);
   }

   private static Director.Cam orbit(Clip c, double dur, double r, double R, double y, double Y, double a, double A, double ly, double lz, double f) {
      return (t, s) -> {
         double k = t / dur, q = Math.toRadians(a + (A - a) * k), n = r + (R - r) * k;
         Script.set(c, s, Math.sin(q) * n, y + (Y - y) * k, -Math.cos(q) * n - lz, 0, ly, -lz, f);
      };
   }

   private static void foes(Clip c, List<EntityType<? extends Mob>> kinds, double[][] at) {
      Runnable before = c.setup;
      c.setup = () -> {
         before.run();
         Script.FOES.clear();
         for (int i = 0; i < at.length; i++) {
            Mob m = kinds.get(i % kinds.size()).create(Director.me().serverLevel());
            Script.put(c, m, at[i][0], at[i][1]);
            m.setPersistenceRequired();
            m.setTarget(Director.me());
            Script.FOES.add(m);
         }
      };
   }

   private static void titan(Clip c, int kind, double life, double bx, double by, double bz) {
      Runnable before = c.setup;
      c.mortal = true;
      c.pre = life < 1 ? 118 : 60;
      c.setup = () -> {
         before.run();
         ServerLevel l = Director.me().serverLevel();
         Vec3 h = c.w(0, kind == Titan.REI && c.dim != Seals.KEYS[0] ? 0 : 0, 0);
         boss = Seals.summon(l, BlockPos.containing(h), kind);
         boss.setHealth((float)(boss.getMaxHealth() * life));
         Vec3 b = c.w(bx, by, bz);
         boss.moveTo(b.x, b.y, b.z, c.yaw() + 180, 0);
      };
   }

   private static void act(Clip c, double sec, int a, double bx, double by, double bz) {
      c.cue(sec, () -> Director.server(() -> {
         Vec3 b = c.w(bx, by, bz);
         boss.teleportTo(b.x, b.y, b.z);
         act(a);
      }));
   }

   private static void act(int a) {
      try {
         var g = Titan.class.getDeclaredMethod("begin", int.class);
         g.setAccessible(true);
         g.invoke(boss, a);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   /** Empurrao no proprio corpo do mago, para ele andar, pular e desviar. */
   private static void push(Clip c, double sec, double x, double y, double z) {
      c.cue(sec, () -> {
         LocalPlayer p = Minecraft.getInstance().player;
         Vec3 d = c.w(x, 0, z).subtract(c.w(0, 0, 0));
         p.setDeltaMovement(d.x, y == 0 ? p.getDeltaMovement().y : y, d.z);
      });
   }

   private static void walk(Clip c, double from, double to, double speed, double dir) {
      for (double s = from; s < to; s += 0.1) {
         push(c, s, Math.sin(Math.toRadians(dir)) * speed, 0, Math.cos(Math.toRadians(dir)) * speed);
      }
   }

   /** O servidor acompanha o corpo que o cliente moveu. */
   private static void loose(Clip c) {
      Runnable each = c.each;
      c.each = () -> {
         each.run();
         Vec3 at = Minecraft.getInstance().player.position();
         boolean ground = Minecraft.getInstance().player.onGround();
         Director.server(() -> {
            Director.me().setPos(at.x, at.y, at.z);
            Director.me().setOnGround(ground);
         });
      };
   }

   private static void hold(Clip c, Item i) {
      Runnable before = c.setup;
      c.setup = () -> {
         before.run();
         Director.me().setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i));
      };
   }

   /** O chefe como o cliente o ve agora. */
   private static Titan foe() {
      for (var e : Minecraft.getInstance().level.entitiesForRendering()) {
         if (e instanceof Titan t && !t.isRemoved()) {
            return t;
         }
      }

      return null;
   }

   /** Camera que anda de um ponto a outro e olha para algum lugar entre o mago (0) e o chefe (1). */
   private static Director.Cam watch(Clip c, double dur, double x, double y, double z, double X, double Y, double Z, double up, double mix, double f, double F) {
      Vec3[] last = {null};
      return (t, s) -> {
         double k = t / dur;
         Script.set(c, s, x + (X - x) * k, y + (Y - y) * k, z + (Z - z) * k, 0, 0, 0, f + (F - f) * k);
         float pt = Minecraft.getInstance().getFrameTime();
         Titan b = foe();
         Vec3 m = Minecraft.getInstance().player.getPosition(pt).add(0, 1.3, 0), to = b == null ? m : m.lerp(b.getPosition(pt).add(0, up, 0), mix);
         last[0] = last[0] == null || t < 0.02 ? to : last[0].lerp(to, 0.14); // a camera acompanha com um atraso macio
         s.look = last[0];
      };
   }

   private static void freeze(Clip c, boolean on) {
      Runnable before = c.setup;
      c.setup = () -> {
         before.run();
         boss.setNoAi(on);
         Vec3 to = Director.me().position().subtract(boss.position());
         float yaw = (float)Math.toDegrees(Math.atan2(-to.x, to.z));
         boss.setYRot(yaw);
         boss.yRotO = yaw;
         boss.setYBodyRot(yaw);
         boss.yBodyRotO = yaw;
         boss.setYHeadRot(yaw);
         boss.yHeadRotO = yaw;
         act(0);
      };
   }

   /** Luzes de cinema: blocos de luz invisiveis. */
   private static void lamps(Clip c, int level, double[]... at) {
      Runnable before = c.land;
      c.land = () -> {
         before.run();
         ServerLevel l = Director.me().serverLevel();
         for (double[] a : at) {
            BlockPos q = BlockPos.containing(c.w(a[0], a[1], a[2]));
            if (l.getBlockState(q).isAir()) {
               l.setBlock(q, net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, level), 3);
            }
         }
      };
   }

   /** Poda as arvores que nasceram dentro ou na frente da masmorra. */
   private static void prune(Clip c, int x0, int x1, int z0, int z1) {
      c.land = () -> {
         ServerLevel l = Director.me().serverLevel();
         for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
               for (int y = 1; y < 34; y++) {
                  BlockPos q = BlockPos.containing(c.w(x, y, -z));
                  BlockState b = l.getBlockState(q);
                  if (b.is(net.minecraft.tags.BlockTags.LEAVES) || b.is(net.minecraft.tags.BlockTags.OVERWORLD_NATURAL_LOGS) || b.canBeReplaced() && !b.isAir() && b.getFluidState().isEmpty()) {
                     l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                  }
               }
            }
         }
      };
   }

   // ---- cenas ----

   static void write(List<Clip> l) {
      scout(l);
      if (System.getenv("TRAILER").matches("(?s).*[67].*")) {
         prologue(l);
         dungeons(l);
         seals(l);
         amulet(l);
         duel(l);
         tests(l);
         coda(l);
      }
   }

   private static void still(List<Clip> l, String place, int k, long time, double x, double y, double z, double lx, double ly, double lz, double f) {
      Clip c = giant(l, "6loc_" + place + "_" + k, place, 0.04, time, 14);
      c.frames = 1;
      c.cam = fly(c, 1, x, y, z, lx, ly, lz, x, y, z, lx, ly, lz, f, f);
   }

   private static void scout(List<Clip> l) {
      double[][] around = {{80, 45, 80}, {-80, 45, 80}, {-80, 45, -80}, {80, 45, -80}, {0, 14, 100}, {100, 14, 0}, {-100, 14, 0}, {0, 14, -100}};
      for (String n : List.of("fortaleza", "castelo", "galeao", "nau", "catedral")) {
         for (int i = 0; i < around.length; i++) {
            double[] a = around[i];
            still(l, n, i, i % 2 == 0 ? 12300 : 23400, a[0], a[1], a[2], 0, 12, 0, 70);
         }
      }
   }

   private static void prologue(List<Clip> l) {
      Clip r = Script.field(l, "6a_runa", 7, 13150);
      Script.mage(r, 0, 0, t -> new double[]{0, 2});
      Script.strokes(r, "H", 0.8, 2.8, 0, 21);
      r.cam = Script.move(r, 7, 0, 1.66, 0.46, 0, 1.95, 6, 0, 1.66, 0.86, 0, 2.0, 6, 62, 58);

      Clip r2 = Script.field(l, "6a_runas", 6, 13150);
      Script.mage(r2, 0, 0, t -> new double[]{0, 2});
      Script.strokes(r2, "S", 0.2, 0.9, -31, 13);
      Script.strokes(r2, "L", 1.0, 0.9, 0, 13);
      Script.strokes(r2, "A", 1.8, 0.9, 31, 13);
      r2.cam = Script.move(r2, 6, 0, 1.64, 0.52, 0, 2.0, 6, 0, 1.64, 0.4, 0, 2.05, 6, 66, 70);

      Clip c = giant(l, "6a_castelo", "castelo", 8, 12480, 15);
      c.cam = fly(c, 8, -118, 12, -84, 0, 26, 0, -86, 17, -62, 0, 34, 0, 56, 52);

      Clip n = giant(l, "6a_nave", "castelo", 8, 13800, 7);
      statue(n);
      lamps(n, 13, new double[]{-3, 8, 21}, new double[]{3, 8, 21}, new double[]{0, 12, 22});
      n.cam = fly(n, 8, 0, 2.6, 4, 0, 6.0, -25.4, 0, 4.9, -17.5, 0, 6.0, -25.4, 56, 44);

      Clip k = giant(l, "6a_rei", "castelo", 6, 13800, 6);
      statue(k);
      lamps(k, 13, new double[]{-3, 8, 21}, new double[]{3, 8, 21});
      k.cue(3.2, () -> Director.server(() -> act(Titan.ROAR)));
      k.cam = fly(k, 6, 1.5, 5.7, -21.6, 0, 6.1, -25.4, 0.4, 5.8, -22.9, 0, 6.35, -25.4, 40, 38);

      Clip p0 = giant(l, "6a_porta0", "fortaleza", 4, 13800, 6);
      p0.cam = fly(p0, 4, 1.8, -18.4, -1, 0, -16.4, -12, 0.6, -17.4, -4.5, 0, -16.2, -12, 60, 56);
      Clip p1 = giant(l, "6a_porta1", "galeao", 4, 13800, 6);
      p1.cam = fly(p1, 4, -0.9, -3.2, -23.4, 0, -2.6, -30, -0.2, -2.9, -25.6, 0, -2.6, -30, 62, 58);
      Clip p2 = giant(l, "6a_porta2", "nau", 4, 500, 6);
      p2.cam = fly(p2, 4, 1.4, 8.4, 20, 0, 9.4, 32, 0.4, 9.0, 24.5, 0, 9.4, 32, 60, 56);

      Clip h = giant(l, "6a_chave", "fortaleza", 6, 13800, 6);
      h.base = -14;
      Script.mage(h, 0, 5.2, t -> new double[]{0, -4});
      hold(h, Things.KEY_CALDEIRA.get());
      h.cue(2.2, () -> {
         Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
         Director.server(() -> {
            BlockPos q = BlockPos.containing(h.w(0, -17, 12));
            BlockState s = Director.me().serverLevel().getBlockState(q);
            if (s.is(Things.SEAL_DOOR.get())) {
               Seals.knock(Director.me(), q, s);
            } else {
               GlyphMagic.LOGGER.info("TRAILER sem porta em {}: {}", q, s);
            }
         });
      });
      h.cam = fly(h, 6, 2.2, -18.0, -0.4, 0, -17.0, -12, 1.5, -18.0, -2.6, 0, -16.6, -12, 62, 56);

      Clip g = giant(l, "6a_passagem", "fortaleza", 6, 13800, 7);
      g.base = -14;
      Script.mage(g, 0, 1, t -> new double[]{0, 0});
      Runnable set = g.setup;
      g.setup = () -> {
         set.run();
         ServerPlayer m = Director.me();
         BlockPos q = BlockPos.containing(g.w(0, -17, 12));
         BlockState s = m.serverLevel().getBlockState(q);
         if (s.is(Things.SEAL_DOOR.get())) {
            Seals.knock(m, q, s);
         }
      };
      g.pre = 100;
      g.ready = () -> gate() != null && gate().tickCount > 90;
      g.cue(0, () -> GlyphMagic.LOGGER.info("TRAILER passagem em {} dono {}", gate() == null ? null : gate().position().subtract(g.w(0, 0, 0)), g.w(0, 0, 0)));
      g.cam = (t, s) -> {
         PortalEntity e = gate();
         Vec3 to = e == null ? g.w(0, -18, 6) : e.position().add(0, 1.65, 0), from = g.w(3.4, -18.0, -5.4), way = g.w(2.0, -18.2, 2.4);
         double q = Math.min(1, t / 5.0);
         q = q * q * (1.6 - 0.6 * q);
         Vec3 on = g.w(0, 0, 1).subtract(g.w(0, 0, 0));
         double u = Math.min(0.985, q);
         s.self = false;
         s.pos = from.scale((1 - u) * (1 - u)).add(way.scale(2 * u * (1 - u))).add(to.scale(u * u));
         s.look = to.add(on.scale(1 + 8 * u)).add(0, -0.1, 0);
         s.fov = 66 - 6 * q;
         s.roll = 0;
      };
   }

   private static PortalEntity gate() {
      for (var e : Minecraft.getInstance().level.entitiesForRendering()) {
         if (e instanceof PortalEntity p) {
            return p;
         }
      }

      return null;
   }

   /** O Rei parado diante do trono, sem ninguem dentro. */
   private static void statue(Clip c) {
      Runnable before = c.setup;
      c.pre = 60;
      c.setup = () -> {
         before.run();
         Vec3 t = c.w(0, 4.02, 25.4);
         boss = Seals.summon(Director.me().serverLevel(), BlockPos.containing(t), Titan.REI);
         boss.setNoAi(true);
         boss.moveTo(t.x, t.y, t.z, c.yaw() + 180, 0);
         boss.setYBodyRot(c.yaw() + 180);
         boss.setYHeadRot(c.yaw() + 180);
         act(0);
      };
   }

   private static void dungeons(List<Clip> l) {
      Clip a = giant(l, "6b_forte", "fortaleza", 6, 12250, 14);
      a.cam = orbit(a, 6, 100, 84, 20, 40, 30, 54, 18, 0, 58);
      Clip a2 = giant(l, "6b_forte_portao", "fortaleza", 5, 12500, 10);
      prune(a2, -30, 30, 14, 66);
      a2.cam = fly(a2, 5, 0, 2.4, 58, 0, 11, 0, 0, 2.8, 24, 0, 15, 0, 66, 74);
      Clip a3 = giant(l, "6b_forte_luta", "fortaleza", 5, 12800, 7);
      a3.mortal = true;
      Script.mage(a3, 0, -8, t -> Script.aimAt(a3, 0, 1.2, 9));
      lamps(a3, 12, new double[]{-4, 6, 0}, new double[]{4, 6, 4}, new double[]{0, 6, -7});
      foes(a3, List.of(Things.SENTINELA.get(), Things.FAGULHA.get()), new double[][]{{-2.6, 2}, {2.6, 1}, {-0.8, 4}, {1.8, 5}, {3.6, 4}, {-4, 5}});
      a3.pre = 20;
      a3.cue(0.3, () -> Script.cast(a3, Director.me(), "RR", 0, 1.0, 3));
      a3.cue(1.7, () -> Script.cast(a3, Director.me(), "GG", 0, 1.0, 2));
      Clip a5 = giant(l, "6b_sentinela", "fortaleza", 6, 12800, 7);
      a5.mortal = true;
      Script.mage(a5, 0, -4.6, t -> new double[]{0, 2});
      lamps(a5, 13, new double[]{-4, 6, 0}, new double[]{4, 6, 4}, new double[]{0, 6, -3}, new double[]{2.5, 2.5, -2}, new double[]{-3, 2.5, -4});
      foes(a5, List.of(Things.SENTINELA.get()), new double[][]{{0.2, -0.6}});
      a5.pre = 12;
      a5.each = () -> {
         if (!Script.FOES.isEmpty() && Minecraft.getInstance().level.getEntity(Script.FOES.get(0).getId()) instanceof Mob m) {
            Vec3 want = m.getPosition(Minecraft.getInstance().getFrameTime()).add(0, 1.25, 0);
            last = Director.sec() < 0.05 || last == null ? want : last.lerp(want, 0.2);
         }
      };
      a5.cam = (t, s) -> {
         Script.set(a5, s, 3.0 - t * 0.1, 1.5, -4.4, 0, 1.2, -2, 56);
         s.look = last == null ? s.look : last.lerp(a5.w(0, 1.2, -4.4), 0.25);
      };
      a3.cam = Script.move(a3, 5, 1.9, 2.0, -11.0, -0.4, 1.5, 2, 1.3, 1.9, -10.4, -0.2, 1.5, 3, 62, 60);

      Clip b = giant(l, "6b_galeao", "galeao", 6, 23380, 14);
      b.cam = fly(b, 6, 98, 5, -34, 0, 17, -4, 72, 7, -44, 0, 17, -10, 60, 58);
      Clip b2 = giant(l, "6b_galeao_luta", "galeao", 5, 12900, 11);
      b2.base = 11.5;
      b2.mortal = true;
      Script.mage(b2, -2.5, 6, t -> Script.aimAt(b2, 2.0, 1.0, 9));
      foes(b2, List.of(Things.SENTINELA.get(), Things.LANTERNA.get()), new double[][]{{-2.4, 13}, {1.4, 12}, {-0.4, 15}, {2.6, 15}, {-3.4, 16}});
      b2.pre = 20;
      b2.cue(0.3, () -> Script.cast(b2, Director.me(), "FR", 0, 10.4, 13));
      b2.cue(1.9, () -> Script.cast(b2, Director.me(), "TV", 0, 10.4, 11));
      b2.cam = Script.move(b2, 5, -0.6, 11.4, 2.9, -0.6, 10.6, 14, -0.9, 11.4, 3.5, -0.4, 10.6, 14, 64, 62);

      Clip d = giant(l, "6b_nau", "nau", 6, 12330, 15);
      d.cam = fly(d, 6, -96, 26, 70, 0, 16, 0, -62, 6, 70, 4, 16, 0, 60, 56);
      Clip d2 = giant(l, "6b_nau_conves", "nau", 5, 12450, 13);
      d2.base = 11;
      Script.mage(d2, 0, 25, t -> new double[]{0, 4});
      d2.cam = Script.move(d2, 5, 1.6, 8.6, 20.4, 0, 9.0, 34, 0.7, 9.1, 22.2, 0, 9.0, 34, 66, 62);

      Clip d3 = giant(l, "6b_nau_proa", "nau", 5, 12400, 13);
      d3.base = 11;
      Script.mage(d3, 0, 27, t -> new double[]{0, 2});
      d3.cam = Script.move(d3, 5, 11, 7.5, 46, 0, 12.5, 24, 7.5, 9.0, 41, 0, 12.0, 24, 62, 60);
      for (Clip q : List.of(d2, d3)) { // sem bicho na frente da lente
         for (double k = 0; k < 5; k += 0.1) {
            q.cue(k, () -> Director.server(() -> Director.me().serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, Director.me().getBoundingBox().inflate(48)).forEach(net.minecraft.world.entity.Entity::discard)));
         }
      }

      Clip e = giant(l, "6b_catedral", "catedral", 6, 12330, 15);
      e.cam = orbit(e, 6, 112, 90, 4, 30, -46, -26, 20, 0, 58);
      Clip e2 = giant(l, "6b_catedral_nave", "catedral", 6, 1000, 8);
      e2.cam = fly(e2, 6, 0, 2.4, 19, 0, 8, -24, 0, 6.0, -6, 0, 9.5, -24, 70, 62);

      Clip g = giant(l, "6b_castelo_patio", "castelo", 5, 13150, 11);
      g.cam = fly(g, 5, 5, 2.4, 40, 0, 17, 0, 3.4, 6.0, 33, 0, 25, 0, 72, 68);
   }

   private static void seals(List<Clip> l) {
      String[] w = {"6c_caldeira", "6c_fundo", "6c_zenite"};
      for (int i = 0; i < 3; i++) {
         Clip c = arena(l, w[i], i, 6);
         c.view = 12;
         c.cam = Script.move(c, 6, 0, 1.7, -58, 0, 6.5, 0, 0, 3.6, -34, 0, 10, 0, 64, 62);
         Clip v = arena(l, w[i] + "_alto", i, 5);
         v.view = 13;
         int k = i;
         v.cam = orbit(v, 5, 74, 62, k == 2 ? 6 : 26, k == 2 ? 24 : 18, -50, -28, 6, 0, 66);
      }

      // Morvane
      Clip a = arena(l, "6c_mor_rugido", 0, 5);
      Script.mage(a, 0, -12, t -> Script.aimAt(a, 0, 4, 16));
      titan(a, 0, 1, 0, 0, 5);
      a.pre = 48;
      act(a, 0.5, Titan.ROAR, 0, 0, 5);
      a.cam = watch(a, 5, -2.8, 0.7, -3.4, -1.8, 0.8, -2.2, 3.9, 1, 58, 52);
      Clip a2 = arena(l, "6c_mor_sopro", 0, 5);
      Script.mage(a2, 0, -9, t -> Script.aimAt(a2, 0, 3, 14));
      titan(a2, 0, 1, 0, 0, 5);
      act(a2, 0.1, 3, 0, 0, 5);
      a2.cam = watch(a2, 5, 2.0, 2.0, -12.4, 1.5, 1.9, -11.8, 3.4, 0.62, 56, 54);
      Clip a3 = arena(l, "6c_mor_investida", 0, 4);
      Script.mage(a3, 0, -10, t -> Script.aimAt(a3, 0, 3, 14));
      loose(a3);
      titan(a3, 0, 1, 0, 0, 8);
      act(a3, 0.1, 6, 0, 0, 8);
      push(a3, 1.25, 0.95, 0.36, 0);
      a3.cam = watch(a3, 4, -4.4, 1.2, -14.0, -4.0, 1.2, -13.4, 3.0, 0.6, 62, 62);
      Clip a4 = arena(l, "6c_mor_chuva", 0, 5);
      Script.mage(a4, 0, -9, t -> Script.aimAt(a4, 0, 3, 14));
      titan(a4, 0, 1, 0, 0, 6);
      act(a4, 0.1, 4, 0, 0, 6);
      a4.cam = watch(a4, 5, -5.4, 1.4, -14.4, -4.4, 1.5, -13.6, 5.0, 0.6, 66, 64);
      Clip a5 = arena(l, "6c_mor_gelo", 0, 5);
      Script.mage(a5, 0, -10, t -> Script.aimAt(a5, 0, 3, 13));
      titan(a5, 0, 1, 0, 0, 4);
      act(a5, 0.1, Titan.OPEN, 0, 0, 4);
      a5.cue(0.5, () -> Script.cast(a5, Director.me(), "GGG", 0, 3, 4));
      a5.cam = watch(a5, 5, 2.4, 1.7, -13.4, 1.9, 1.7, -12.6, 3.2, 0.75, 56, 54);

      Clip a6 = arena(l, "6c_mor_malho", 0, 4);
      Script.mage(a6, 7.4, -4.0, t -> new double[]{0, -6});
      loose(a6);
      titan(a6, 0, 1, 7, 0, 3);
      act(a6, 0.1, 1, 7, 0, 3);
      push(a6, 1.05, 0.55, 0.42, -0.35);
      a6.cam = watch(a6, 4, 2.2, 0.7, -5.4, 2.8, 0.9, -4.8, 2.6, 0.85, 62, 60);
      Clip a7 = arena(l, "6c_mor_pisao", 0, 4);
      Script.mage(a7, 0, -10, t -> new double[]{0, -6});
      titan(a7, 0, 1, 7, 0, 4);
      act(a7, 0.1, 2, 7, 0, 4);
      a7.cam = watch(a7, 4, 9.0, 0.5, -3.6, 8.6, 0.6, -3.0, 2.3, 1, 62, 60);

      // Nacar
      Clip b = arena(l, "6c_nac_rugido", 1, 5);
      Script.mage(b, 0, -12, t -> Script.aimAt(b, 0, 7, 16));
      titan(b, 1, 1, -14, 8, 10);
      b.pre = 48;
      act(b, 0.4, Titan.ROAR, 0, 5, 3);
      b.cam = watch(b, 5, 2.6, 3.6, -3.6, 2.0, 4.0, -2.6, 0.8, 1, 44, 42);
      Clip b2 = arena(l, "6c_nac_espiral", 1, 6);
      Script.mage(b2, 0, -2, t -> new double[]{t * 60, -6});
      titan(b2, 1, 1, 13, 3, -2);
      act(b2, 0, 2, 13, 2, -2);
      b2.cam = Script.move(b2, 6, 0, 8.5, -17.5, 0, 1.4, -2, 0, 6.5, -14.5, 0, 1.4, -2, 66, 64);
      Clip b3 = arena(l, "6c_nac_mergulho", 1, 5);
      Script.mage(b3, 0, -4, t -> new double[]{0, t < 2.9 ? 24 : -40});
      loose(b3);
      titan(b3, 1, 1, 0, 6, 6);
      act(b3, 0, 5, 0, 4, 6);
      push(b3, 2.45, -0.7, 0.42, -0.7);
      b3.cam = Script.move(b3, 5, 5.6, 1.1, -9.6, -0.4, 1.9, -4, 5.2, 1.0, -9.0, -0.4, 4.6, -4, 62, 66);
      Clip b4 = arena(l, "6c_nac_jato", 1, 5);
      Script.mage(b4, 0, -9, t -> Script.aimAt(b4, 0, 5, 12));
      titan(b4, 1, 0.6, 0, 6, 4);
      act(b4, 0.1, 4, 0, 5, 4);
      b4.cam = watch(b4, 5, -3.0, 2.2, -14.4, -2.4, 2.3, -13.8, 0.8, 0.6, 58, 56);

      Clip b5 = arena(l, "6c_nac_bote", 1, 4);
      Script.mage(b5, 0, -7, t -> Script.aimAt(b5, 0, 4, 12));
      loose(b5);
      titan(b5, 1, 1, -12, 6, 8);
      act(b5, 0, 1, 0, 4.5, 7);
      push(b5, 1.3, 0.7, 0.42, 0.2);
      b5.cam = watch(b5, 4, 3.4, 1.4, -10.2, 3.0, 1.5, -9.4, 0.4, 0.72, 62, 60);

      // Serafel
      Clip d = arena(l, "6c_ser_rugido", 2, 5);
      Script.mage(d, 0, -12, t -> Script.aimAt(d, 0, 6, 16));
      titan(d, 2, 1, 0, 4, 5);
      d.pre = 48;
      act(d, 0.5, Titan.ROAR, 0, 3.4, 4);
      d.cam = watch(d, 5, -1.8, 1.6, -4.4, -1.2, 2.0, -3.2, 2.4, 1, 58, 52);
      Clip d2 = arena(l, "6c_ser_raios", 2, 6);
      Script.mage(d2, 0, -12, t -> Script.aimAt(d2, 0, 4, 12));
      loose(d2);
      titan(d2, 2, 0.6, 0, 4, 2);
      act(d2, 0, 2, 0, 4, 0);
      for (double s = 1.8; s < 5.4; s += 1.15) {
         push(d2, s, 0.16, 0.44, 0.0);
      }

      d2.cam = Script.move(d2, 6, 5.0, 3.6, -18.4, 0, 2.2, -4, 3.6, 3.0, -17.2, 0, 2.2, -4, 66, 64);
      Clip d3 = arena(l, "6c_ser_vitral", 2, 5);
      Script.mage(d3, 0, -8, t -> new double[]{0, 10});
      titan(d3, 2, 1, 0, 6, 0);
      act(d3, 0, 4, 0, 6, 0);
      d3.cam = Script.move(d3, 5, 0, 16.5, -19.5, 0, 0, -4, 0, 14.5, -18, 0, 0.6, -4, 68, 66);
      Clip d4 = arena(l, "6c_ser_mergulho", 2, 4);
      Script.mage(d4, 0, -6, t -> new double[]{0, -30 + 30 * Math.min(1, t / 1.5)});
      loose(d4);
      titan(d4, 2, 0.6, 0, 10, -4);
      act(d4, 0, 5, 0, 10, -4);
      push(d4, 1.3, 1.0, 0.4, -0.3);
      d4.cam = watch(d4, 4, -4.8, 1.1, -11.4, -4.4, 1.1, -10.8, 2.0, 0.55, 64, 62);
      Clip d6 = arena(l, "6c_ser_casulo", 2, 5);
      Script.mage(d6, 0, -14, t -> new double[]{0, -10});
      titan(d6, 2, 1, 0, 3.8, 0);
      act(d6, 0.1, 2, 0, 3.8, 0);
      d6.cam = watch(d6, 5, -2.6, 1.8, -6.6, -1.6, 2.4, -5.6, 1.5, 1, 60, 62);
      Clip d5 = arena(l, "6c_ser_lancas", 2, 5);
      Script.mage(d5, 0, -9, t -> Script.aimAt(d5, 0, 5, 12));
      loose(d5);
      titan(d5, 2, 0.6, 0, 5, 3);
      act(d5, 0, 1, 0, 5, 3);
      walk(d5, 0.2, 3.6, 0.22, 90);
      d5.cam = watch(d5, 5, -2.4, 2.0, -14.4, 3.6, 2.0, -14.6, 1.8, 0.45, 62, 60);
   }

   private static void amulet(List<Clip> l) {
      for (int i = 0; i < 3; i++) {
         int k = i;
         Clip c = yard(l, "6d_rito" + i, 8, 13050);
         Script.mage(c, 0, 0, t -> new double[]{180, 0});
         Runnable set = c.setup;
         c.setup = () -> {
            set.run();
            ServerPlayer p = Director.me();
            for (EquipmentSlot s : EquipmentSlot.values()) {
               p.setItemSlot(s, ItemStack.EMPTY);
            }

            p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Things.AMULET.get()));
            Mage.of(p).tale.putBoolean("selo_visto", false);
         };
         c.cue(1.0, () -> Director.server(() -> Regalia.wear(Director.me(), Director.me().getMainHandItem())));
         c.cam = (t, s) -> {
            double q = Script.ease(t / 8), up = Math.max(0, Minecraft.getInstance().player.getY() - c.at.getY());
            if (k == 0) { // de frente, subindo junto
               double a = Math.toRadians(-26 + 40 * q);
               Script.set(c, s, Math.sin(a) * (4.4 - q * 0.7), 1.1 + up * 0.7, -Math.cos(a) * (4.4 - q * 0.7), 0, 1.15 + up, 0, 54);
            } else if (k == 1) { // perto do peito
               double a = Math.toRadians(16 - 26 * q);
               Script.set(c, s, Math.sin(a) * 1.9, 1.35 + up, -Math.cos(a) * 1.9, 0, 1.25 + up, 0, 56);
            } else { // de longe e de baixo, com o castelo atras
               Script.set(c, s, 2.4 - q * 1.4, 0.45, -5.6 + q, 0, 1.9 + up * 0.7, 2, 62);
            }
         };
      }

      Clip w = yard(l, "6d_anda", 6, 12950);
      w.armor = true;
      Script.mage(w, 0, 6, t -> new double[]{180, 0});
      loose(w);
      walk(w, 0, 6, 0.13, 180);
      w.cam = Script.move(w, 6, -1.0, 0.7, -4.6, 0, 1.6, 6, -0.8, 0.8, -6.0, 0, 1.7, 2, 58, 54);

      Object[][] g = {
         {"FF", 5.0, 5, 10.0, 16.0, 16.0}, {"FFF", 8.0, 12, 16.0, 28.0, 24.0}, {"FA", 7.0, 9, 12.0, 24.0, 18.0}, {"LLL", 6.0, 10, 12.0, 24.0, 18.0}, {"VVV", 5.0, 10, 9.0, 18.0, 14.0},
         {"HHH", 6.0, 8, 8.0, 16.0, 12.0}, {"AA", 6.0, 8, 9.0, 18.0, 14.0}, {"SA", 7.0, 10, 12.0, 20.0, 16.0}, {"FV", 6.0, 9, 8.0, 24.0, 16.0}, {"AAA", 8.0, 10, 13.0, 26.0, 20.0}, {"RR", 4.0, 9, 10.0, 20.0, 16.0}, {"GG", 4.0, 7, 9.0, 20.0, 18.0}
      };
      for (int i = 0; i < g.length; i++) {
         Object[] o = g[i];
         String id = (String)o[0];
         double z0 = (Double)o[3], z1 = (Double)o[4], az = (Double)o[5];
         Clip c = yard(l, "6d_v_" + id, (Double)o[1], 12850);
         c.armor = true;
         Script.mage(c, 0, 0, t -> Script.aimAt(c, 0, 1.0, az));
         Script.foes(c, (Integer)o[2], z0, z1, 7);
         c.cue(0.3, () -> Script.cast(c, Director.me(), id, 0, 0.9, az));
         double side = i % 2 == 0 ? 1 : -1;
         boolean big = id.length() == 3 || id.equals("SA") || id.equals("FA");
         c.cam = (t, s) -> {
            double q = Script.ease(t / 5);
            if (big) {
               Script.set(c, s, side * (2.4 + 1.5 * q), 1.2 + 0.4 * q, -3.2 - 1.3 * q, 0, 3.4 + 2.2 * q, 12, 62 + 6 * q);
            } else {
               Script.set(c, s, side * (1.7 + 0.5 * q), 1.75, -2.7 - 0.5 * q, -side * 0.4, 1.7, 9, 52);
            }
         };
      }

      Clip e = yard(l, "6d_elmo", 5, 12950);
      e.armor = true;
      Script.mage(e, 0, 0, t -> new double[]{180, 0});
      Script.strokes(e, "coroa", 0.4, 1.3, 180, 13);
      e.cue(2.1, () -> {
         Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
         Probe.stop();
         Director.server(() -> Regalia.rune(Director.me(), false));
      });
      e.cam = Script.move(e, 5, -1.0, 1.5, -3.6, 0.35, 1.6, 0, -0.5, 1.6, -2.6, 0.05, 1.6, 0, 52, 44);

      // os quatro que se completam
      Clip m = yard(l, "6e_fisga", 4, 12800);
      Script.mage(m, 0, 0, t -> Script.aimAt(m, 0, 1.2, 14));
      hold(m, Things.HARPOON.get());
      Script.foes(m, 1, 13, 13.5, 0, false);
      m.cue(0.8, () -> swing(() -> Marks.leviathan(Director.me(), (Mythic)Things.HARPOON.get())));
      m.cam = Script.move(m, 4, 3.6, 1.5, -1.6, 0, 1.5, 6, 3.2, 1.4, -1.2, 0, 1.4, 4, 58, 56);

      Clip m2 = yard(l, "6e_malho", 4, 12800);
      Script.mage(m2, 0, -5, t -> new double[]{0, 4});
      loose(m2);
      hold(m2, Things.HAMMER.get());
      Script.foes(m2, 9, 0.5, 5, 4.5, false);
      m2.cue(0.7, () -> swing(() -> Marks.slam(Director.me(), (Mythic)Things.HAMMER.get())));
      m2.cam = Script.move(m2, 4, 4.6, 1.0, -3.4, 0, 1.9, 0.5, 4.2, 1.1, -3.0, 0, 1.5, 1.0, 60, 56);

      Clip m3 = yard(l, "6e_arco", 4, 12800);
      Script.mage(m3, 0, 0, t -> Script.aimAt(m3, 0, 1.2, 14));
      hold(m3, Things.BOW.get());
      Script.foes(m3, 8, 12, 16, 5, false);
      m3.cue(0.7, () -> swing(() -> Marks.shoot(Director.me(), 1.0)));
      m3.cue(1.9, () -> swing(() -> Marks.shoot(Director.me(), 1.0)));
      m3.cam = Script.move(m3, 4, 2.7, 1.6, -1.5, -0.4, 1.5, 6, 2.5, 1.6, -1.2, -0.4, 1.4, 7, 60, 56);

      Clip m4 = yard(l, "6e_ampulheta", 6, 12800);
      Script.mage(m4, 0, 0, t -> new double[]{0, 2});
      hold(m4, Things.HOURGLASS.get());
      Script.foes(m4, 9, 3.5, 7.5, 6, true);
      for (int i = 0; i < 3; i++) {
         int kind = i;
         m4.cue(0.3 + i * 0.35, () -> Director.server(() -> Script.FOES.stream().limit(5).forEach(x -> Marks.write(Director.me(), x, kind))));
      }

      m4.cue(1.6, () -> swing(() -> Marks.turn(Director.me(), (Mythic)Things.HOURGLASS.get())));
      m4.cam = Script.move(m4, 6, 4.4, 1.6, -5.6, 0, 1.8, 3, 5.6, 2.6, -7.4, 0, 2.6, 3, 64, 68);
   }

   private static void give(Item i) {
      Director.me().setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i));
   }

   private static void swing(Runnable r) {
      Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
      Director.server(r);
   }

   // ---- o duelo na nave do trono ----

   private static Clip hall(List<Clip> l, String name, double sec, double mz, double life, double bz) {
      Clip c = giant(l, name, "castelo", sec, 13800, 7);
      BlockPos o = c.at;
      Vec3 p = c.w(0, 1, 9);
      c.at = BlockPos.containing(p);
      c.armor = true;
      Script.mage(c, 0, mz, t -> Script.aimAt(c, 0, 1.4, bz - mz));
      titan(c, Titan.REI, life, 0, 0, bz);
      lamps(c, 13, new double[]{-3, 6.5, -6}, new double[]{3, 6.5, -6}, new double[]{-3, 6.5, 2}, new double[]{3, 6.5, 2}, new double[]{0, 7, 9}, new double[]{0, 7, -12}, new double[]{-4.5, 2.5, -7}, new double[]{4.5, 2.5, -7}, new double[]{-4.5, 2.5, 0}, new double[]{4.5, 2.5, 0}, new double[]{-4.5, 2.5, 6}, new double[]{4.5, 2.5, 6});
      Runnable set = c.setup;
      c.setup = () -> {
         set.run();
         if (Mage.of(Director.me()).seal.getBoolean("elmo")) {
            Regalia.rune(Director.me(), false);
         }
      };
      return c;
   }

   private static void duel(List<Clip> l) {
      Clip a = hall(l, "6f_encara", 5, -3.4, 1, 2.4);
      freeze(a, true);
      a.cam = Script.move(a, 5, -5.6, 1.1, -0.5, 0, 1.5, -0.5, -5.0, 1.1, -0.5, 0, 1.5, -0.5, 56, 52);
      Clip a2 = hall(l, "6f_rosto", 4, -4, 1, 6);
      freeze(a2, true);
      a2.cam = Script.move(a2, 4, 1.7, 1.7, -6.6, -0.3, 1.6, 6, 1.4, 1.7, -5.8, -0.2, 1.7, 6, 42, 36);
      Clip a3 = hall(l, "6f_olhos", 4, -4, 1, 6);
      freeze(a3, true);
      a3.cam = Script.move(a3, 4, -0.9, 1.7, 2.6, 0, 1.75, 6, -0.4, 1.7, 3.5, 0, 1.8, 6, 44, 40);
      Clip b = hall(l, "6f_cortes", 5, -2, 1, 3.5);
      act(b, 0.1, 1, 0, 0, 3.2);
      b.cam = watch(b, 5, -4.4, 1.3, -2.6, -4.0, 1.4, -1.6, 1.4, 0.5, 58, 56);
      Clip d = hall(l, "6f_costas", 4, 0, 1, 6);
      act(d, 0.1, 2, 0, 0, 6);
      d.cam = Script.move(d, 4, 3.0, 1.3, 3.8, 0, 1.4, -1.2, 2.6, 1.3, 3.4, 0, 1.4, -1.2, 58, 54);
      Clip e = hall(l, "6f_choque", 5, -8, 1, 5);
      freeze(e, true);
      e.cue(0.2, () -> Script.cast(e, Director.me(), "AR", 0, 1.4, 5));
      e.cue(0.4, () -> Director.server(() -> boss.setNoAi(false)));
      act(e, 0.45, 3, 0, 0, 5);
      e.cue(2.0, () -> Script.cast(e, Director.me(), "RR", 0, 1.4, 5));
      e.cam = watch(e, 5, 1.7, 1.75, -11.2, 1.3, 1.7, -10.6, 1.5, 0.7, 56, 54);
      Clip f = hall(l, "6f_espadas", 5, -4, 0.6, 5);
      act(f, 0.1, 5, 0, 0, 5);
      f.cam = watch(f, 5, 3.6, 1.2, -8.6, 3.0, 1.2, -8.0, 2.4, 0.5, 66, 66);
      Clip g = hall(l, "6f_final", 6, -5, 0.3, 5);
      act(g, 0.1, 6, 0, 0, 5);
      g.cam = watch(g, 6, 3.4, 0.9, -9.0, 2.4, 1.0, -8.2, 2.4, 0.6, 68, 72);
      Clip h = hall(l, "6f_dragao", 5, -9, 1, 5);
      freeze(h, true);
      h.cue(0.3, () -> Script.cast(h, Director.me(), "FF", 0, 1.4, 5));
      h.cam = Script.move(h, 5, 1.5, 1.7, -11.9, 0, 1.7, 2, 1.9, 1.75, -12.4, 0, 1.9, 2, 58, 58);
      Clip w = hall(l, "6f_espada_luz", 6, -9, 1, 5);
      freeze(w, true);
      w.cue(0.2, () -> Script.cast(w, Director.me(), "LLL", 0, 1.0, 5));
      w.cam = Script.move(w, 6, -2.4, 0.9, -11.6, 0, 4.6, 5, -2.0, 0.9, -11.0, 0, 3.4, 5, 72, 70);
      Clip k = hall(l, "6f_queda", 6, -5, 1, 3);
      act(k, 0, Titan.OPEN, 0, 0, 3);
      k.cue(0.8, () -> swing(() -> boss.hurt(Director.me().damageSources().genericKill(), 1.0E9F)));
      k.cam = Script.move(k, 6, -1.9, 1.1, -8.2, 0, 1.6, 3, -1.3, 1.2, -7.4, 0, 2.0, 3, 56, 52);
      // de perto, para ver cada golpe
      Clip c1 = hall(l, "6f_corte1", 4, -1.2, 1, 2.0);
      act(c1, 0.1, 1, 0, 0, 2.0);
      c1.cam = watch(c1, 4, -4.1, 1.0, -1.4, -3.5, 1.1, -0.8, 1.35, 0.72, 66, 64);
      Clip c3 = hall(l, "6f_corte3", 4, -1.6, 1, 2.0);
      act(c3, 0.1, 1, 0, 0, 2.0);
      c3.cam = watch(c3, 4, 1.5, 0.35, -3.4, 1.2, 0.35, -3.0, 1.5, 0.95, 62, 62);
      Clip c4 = hall(l, "6f_estocada", 4, 0, 1, 6);
      act(c4, 0.1, 2, 0, 0, 6);
      c4.cam = Script.move(c4, 4, 3.9, 1.2, -2.6, 0, 1.25, -1.4, 3.5, 1.15, -2.3, 0, 1.25, -1.3, 62, 58);
      Clip c5 = hall(l, "6f_crava", 5, -4.5, 1, 3);
      act(c5, 0.1, 4, 0, 0, 3);
      c5.cam = watch(c5, 5, -2.8, 0.5, -0.9, -2.2, 0.7, -1.2, 1.2, 1, 64, 70);
      Clip c6 = hall(l, "6f_gira", 6, -6, 1, 1);
      act(c6, 0.1, 6, 0, 0, 1);
      c6.cam = watch(c6, 6, 2.9, 0.9, -3.6, 2.3, 0.9, -3.2, 1.3, 1, 62, 68);
      Clip c7 = hall(l, "6f_ceu", 5, -3, 1, 4);
      act(c7, 0.1, 5, 0, 0, 4);
      c7.cam = watch(c7, 5, -2.9, 0.8, -1.9, -2.4, 0.9, -1.3, 1.7, 0.9, 66, 64);
      Clip c8 = hall(l, "6f_cai", 6, -3.4, 1, 2.5);
      act(c8, 0, Titan.OPEN, 0, 0, 2.5);
      c8.cue(1.3, () -> swing(() -> boss.hurt(Director.me().damageSources().genericKill(), 1.0E9F)));
      c8.cam = watch(c8, 6, -2.6, 0.9, -2.0, -2.0, 1.0, -1.7, 1.2, 1, 60, 56);
      Clip c9 = hall(l, "6f_rugido", 4, -7, 1, 2);
      act(c9, 0.1, Titan.ROAR, 0, 0, 2);
      c9.cam = watch(c9, 4, 1.4, 0.6, -2.6, 1.0, 0.7, -2.2, 1.5, 1, 60, 56);
   }

   // ---- prova de animacao: cada golpe de cada chefe, de perto ----

   private static final int[][] LENGTHS = {{1, 46, 2, 52, 3, 66, 4, 60, 6, 44, 9, 90, 10, 44}, {1, 44, 2, 90, 3, 60, 4, 66, 5, 74, 9, 90, 10, 44}, {1, 52, 2, 96, 4, 84, 5, 48, 9, 90, 10, 44}, {1, 54, 2, 40, 3, 34, 4, 70, 5, 66, 6, 90, 9, 90, 10, 44}};

   private static void tests(List<Clip> l) {
      for (int k = 0; k < 4; k++) {
         for (int i = 0; i < LENGTHS[k].length; i += 2) {
            int a = LENGTHS[k][i];
            double sec = LENGTHS[k][i + 1] / 20.0 + 0.6, z = k == 3 ? 3 : 4, y = k == 1 ? 5 : k == 2 ? 3 : 0;
            String n = "7" + "mnsr".charAt(k) + "_" + a;
            Clip c = k == 3 ? hall(l, n, sec, -3, 1, z) : arena(l, n, k, sec);
            if (k < 3) {
               Script.mage(c, 0, -6, t -> new double[]{0, 0});
               titan(c, k, 1, 0, y, z);
            }

            act(c, 0.1, a, 0, y, z);
            c.cam = k == 3 ? watch(c, sec, 4.4, 1.6, -1.2, 4.0, 1.6, -1.0, 1.3, 0.9, 52, 52) : k == 1 ? watch(c, sec, 9, 3, -8, 8, 3, -7, 0.6, 1, 66, 66) : watch(c, sec, 5.5, 2.0, -5.0, 5.0, 2.2, -4.6, k == 0 ? 2.6 : 1.4, 1, 60, 60);
         }
      }

      Clip s = giant(l, "7x_sentinela", "fortaleza", 7, 12800, 7);
      s.mortal = true;
      Script.mage(s, 0, -4, t -> new double[]{0, 0});
      foes(s, List.of(Things.SENTINELA.get()), new double[][]{{-0.3, 2.5}});
      lamps(s, 13, new double[]{-4, 6, 0}, new double[]{4, 6, 4}, new double[]{0, 6, -3});
      s.pre = 20;
      s.cam = Script.move(s, 7, 4.2, 1.7, -3.4, -0.4, 1.2, -1.6, 4.0, 1.7, -3.2, -0.4, 1.2, -1.6, 62, 62);
      Clip m = Script.field(l, "7x_margem", 6, 12600);
      m.mortal = true;
      Script.mage(m, 0, -5, t -> new double[]{0, 0});
      foes(m, List.of(Things.SCRIBE.get(), Things.BLOT.get(), Things.SCRIBE.get(), Things.CRANE.get(), Things.MOTH.get()), new double[][]{{0, 2}, {2, 1}, {-2, 2.5}, {3, 3}, {-3, 1}});
      m.pre = 16;
      m.cam = Script.move(m, 6, 3.4, 1.7, -2.6, -0.2, 1.3, 1.4, 3.0, 1.6, -2.2, -0.2, 1.3, 1.4, 56, 54);
      Clip g = Script.field(l, "7x_guardiao", 10, 12700);
      Script.boss(g);
      g.mortal = true;
      Script.mage(g, 0, -5, t -> new double[]{0, -10});
      g.cam = (t, q) -> {
         Script.set(g, q, 6, 3, -6, 0, 3, 3, 60);
         for (var e : Minecraft.getInstance().level.entitiesForRendering()) {
            if (e instanceof com.avisnetwork.glyphmagic.story.Guardian x) {
               Vec3 at = x.getPosition(Minecraft.getInstance().getFrameTime()).add(0, 1.9, 0), me = g.w(0, 2, -5).subtract(at).normalize();
               q.look = at;
               q.pos = at.add(me.scale(5.2)).add(me.z * 3, 0.6, -me.x * 3);
            }
         }
      };
   }

   // ---- o fim e a piada ----

   private static void coda(List<Clip> l) {
      Clip t = giant(l, "6z_titulo", "castelo", 10, 23100, 15);
      t.cam = fly(t, 10, 44, 14, 128, 0, 44, 0, 30, 16, 118, 0, 46, 0, 54, 52);

      Clip a = giant(l, "6z_joga", "nau", 4, 12400, 13);
      a.base = 11;
      Script.mage(a, 0, 26, x -> new double[]{0, 4});
      hold(a, Things.AMULET.get());
      a.cue(1.2, () -> {
         Minecraft.getInstance().player.swing(InteractionHand.MAIN_HAND);
         Director.server(() -> {
            ServerPlayer p = Director.me();
            p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            ItemEntity i = new ItemEntity(p.serverLevel(), p.getX(), p.getEyeY() - 0.2, p.getZ(), new ItemStack(Things.AMULET.get()));
            Vec3 d = p.getLookAngle().multiply(1, 0, 1).normalize();
            i.setDeltaMovement(d.x * 0.85, 0.42, d.z * 0.85);
            i.setPickUpDelay(400);
            p.serverLevel().addFreshEntity(i);
         });
      });
      a.cam = Script.move(a, 4, -2.2, 8.9, 22.8, 0.4, 9.2, 34, -1.8, 9.1, 23.2, 0.3, 8.8, 34, 60, 58);

      Clip b = giant(l, "6z_volta", "nau", 8, 12400, 13);
      b.base = 11;
      Script.mage(b, 0, 26, x -> new double[]{180, 2});
      loose(b);
      walk(b, 0.0, 2.9, 0.12, 180);
      b.cue(2.6, () -> Director.server(() -> {
         ServerLevel w = Director.me().serverLevel();
         Vec3 far = b.w(9, -9, 92);
         ItemStack s = new ItemStack(Things.AMULET.get());
         SealItem.own(s, Director.me());
         ItemEntity i = new ItemEntity(w, far.x, far.y, far.z, s);
         i.setNoGravity(true);
         SealItem.hot(i);
         w.addFreshEntity(i);
         new Fx(FxMsg.SHOCK, far).size(9).color(Regalia.GREEN, Regalia.PALE).life(16).send(w);
         new Fx(FxMsg.BURST, far).size(2.2).p(7).color(Regalia.GREEN, Regalia.PALE).life(24).send(w);
      }));
      for (double q = 2.7; q < 5.6; q += 0.0333) {
         b.cue(q, () -> {
            LocalPlayer p = Minecraft.getInstance().player;
            if (!knocked && p.getInventory().contains(new ItemStack(Things.AMULET.get())) | p.getInventory().items.stream().anyMatch(i -> i.is(Things.AMULET.get()))) {
               knocked = true;
               GlyphMagic.LOGGER.info("TRAILER o amuleto chegou em {}", Director.sec());
               Vec3 d = b.w(0, 0, -0.55).subtract(b.w(0, 0, 0));
               p.setDeltaMovement(d.x, 0.32, d.z);
            }
         });
      }

      b.cue(0, () -> knocked = false);
      Runnable open = b.land;
      b.land = () -> { // tira o gerador da frente da camera
         open.run();
         for (int x = -4; x <= 4; x++) {
            for (int z = 12; z <= 24; z++) {
               for (int y = -2; y < 5; y++) {
                  BlockPos q = BlockPos.containing(b.w(x, 8 + y, z));
                  if (Director.me().serverLevel().getBlockState(q).is(net.minecraft.world.level.block.Blocks.SPAWNER)) {
                     Director.me().serverLevel().setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                  }
               }
            }
         }
      };
      b.cam = Script.move(b, 8, 1.0, 8.5, 18.2, 0, 8.7, 28, 0.8, 8.5, 17.6, 0, 8.6, 26, 54, 52);

      Clip k = Script.field(l, "6e_cronicas", 5, 12700);
      Script.mage(k, 0, 0, x -> new double[]{0, 0});
      k.cam = (x, s) -> s.self = true;
      k.cue(0, () -> {
         ServerPlayer p = Director.me();
         Director.server(() -> {
            Mage g = Mage.of(p);
            g.chapter = 17;
            g.tale.putInt("titas", 7);
            g.sync(p);
         });
         TomeScreen.show(8, 0);
         Peek.lore(2);
         Minecraft.getInstance().setScreen(new TomeScreen());
      });
      k.cue(2.6, () -> Peek.lore(3));
   }

   private static boolean knocked;
}
