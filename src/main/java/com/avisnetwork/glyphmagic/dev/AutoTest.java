package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.blocks.Block;
import com.avisnetwork.glyphmagic.blocks.Program;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Lasso;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Teste automatico do servidor (gradle runServer -Pautoteste=servidor). Nao vai para o .jar. */
@Mod.EventBusSubscriber(modid = "glyphmagic")
public final class AutoTest {
   private static final boolean ON = "servidor".equals(System.getProperty("glyphmagic.autoteste"));
   private static final List<Step> STEPS = new ArrayList<>();
   private static ServerLevel level;
   private static ServerPlayer caster;
   private static double floor;
   private static int wait, fails;
   private static final Vec3 LOOK = new Vec3(0.0, -0.12, 1.0).normalize();
   private static final List<Mob> MOBS = new ArrayList<>();

   private record Step(int after, Runnable run) {
   }

   private AutoTest() {
   }

   @SubscribeEvent
   public static void started(ServerStartedEvent e) {
      if ("mundo".equals(System.getProperty("glyphmagic.autoteste"))) {
         e.getServer().halt(false);
      }

      if ("geracao".equals(System.getProperty("glyphmagic.autoteste"))) {
         generation(e.getServer());
         e.getServer().halt(false);
      }

      if (!ON) {
         return;
      }

      level = e.getServer().overworld();
      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            level.setChunkForced(x, z, true);
         }
      }

      level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, e.getServer());
      floor = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
      caster = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("teste".getBytes()), "Teste"));
      caster.setGameMode(GameType.CREATIVE);
      plan();
      wait = 40;
   }

   /** Num mundo normal: cada estrutura nasce sozinha, inteira e em cima do chao? */
   private static void generation(net.minecraft.server.MinecraftServer srv) {
      ServerLevel l = srv.overworld();
      int bad = 0;
      for (String n : List.of("fogo", "gelo", "raio", "vento", "terra", "luz", "sombra", "arcano", "torre", "cidadela", "metal", "sangue")) {
         long t = System.currentTimeMillis();
         net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.locate(l, l.getSharedSpawnPos(), n, 60);
         String s = "nao achei";
         boolean ok = false;
         if (at != null) {
            net.minecraft.core.BlockPos altar = null;
            int near = 999, far = -999;
            for (int x = -3; x <= 3; x++) {
               for (int z = -3; z <= 3; z++) {
                  l.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
               }
            }

            for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(at.getX() - 3, 40, at.getZ() - 3, at.getX() + 3, 250, at.getZ() + 3)) {
               if (l.getBlockState(q).is(n.equals("torre") ? net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE : com.avisnetwork.glyphmagic.world.Things.ALTAR.get())) {
                  altar = q.immutable();
               }
            }

            if (altar != null) {
               for (int k = 0; k < 8; k++) {
                  int d = n.equals("cidadela") ? 32 : n.equals("torre") ? 14 : 18;
                  int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, altar.getX() + (int)(Math.cos(k * 0.785) * d), altar.getZ() + (int)(Math.sin(k * 0.785) * d)) - 1;
                  near = Math.min(near, y);
                  far = Math.max(far, y);
               }

               int floor = altar.getY() - (n.equals("torre") ? 20 : 3);
               s = "altar=" + altar.toShortString() + " piso=" + floor + " terreno em volta " + near + ".." + far + " deslocamento=" + (altar.getX() - at.getX()) + "," + (altar.getZ() - at.getZ());
               ok = floor >= near - 6 && floor <= far + 6 && (n.equals("torre") || Math.abs(altar.getY() - at.getY()) < 25);
            } else {
               s = "sem altar perto de " + at.toShortString();
            }
         }

         bad += ok ? 0 : 1;
         GlyphMagic.LOGGER.info("AUTOTESTE {} gera {}: {} ({} ms)", ok ? "ok    " : "FALHOU", n, s, System.currentTimeMillis() - t);
      }

      for (String n : com.avisnetwork.glyphmagic.world.InkItems.Chart.PLACES) {
         long t = System.currentTimeMillis();
         net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.locate(l, l.getSharedSpawnPos(), n, 24);
         String s = "nao achei";
         boolean ok = false;
         if (at != null) {
            int r = 4, doors = 0, chests = 0, throne = 0, cages = 0;
            long g = System.currentTimeMillis();
            for (int x = -r; x <= r; x++) {
               for (int z = -r; z <= r; z++) {
                  l.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
               }
            }

            g = System.currentTimeMillis() - g;
            for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(at.getX() - 56, at.getY() - 10, at.getZ() - 56, at.getX() + 56, Math.min(318, at.getY() + 90), at.getZ() + 56)) {
               var b = l.getBlockState(q);
               doors += b.is(com.avisnetwork.glyphmagic.world.Things.SEAL_DOOR.get()) ? 1 : 0;
               throne += b.is(com.avisnetwork.glyphmagic.world.Things.THRONE.get()) ? 1 : 0;
               chests += b.is(net.minecraft.world.level.block.Blocks.CHEST) ? 1 : 0;
               cages += b.is(net.minecraft.world.level.block.Blocks.SPAWNER) ? 1 : 0;
            }

            s = at.toShortString() + " a " + (int)Math.sqrt(at.distSqr(l.getSharedSpawnPos())) + " blocos, portas=" + doors + " tronos=" + throne + " baus=" + chests + " gaiolas=" + cages + " gerar=" + g + " ms";
            ok = chests >= 6 && cages >= 4 && (n.equals("castelo") ? throne == 1 : n.equals("catedral") || doors >= 9);
         }

         bad += ok ? 0 : 1;
         GlyphMagic.LOGGER.info("AUTOTESTE {} masmorra {}: {} ({} ms)", ok ? "ok    " : "FALHOU", n, s, System.currentTimeMillis() - t);
      }

      for (int i = 0; i < 3; i++) {
         ServerLevel w = srv.getLevel(com.avisnetwork.glyphmagic.story.Seals.KEYS[i]);
         long t = System.currentTimeMillis();
         boolean ok = w != null;
         if (ok) {
            for (int x = -3; x <= 3; x++) {
               for (int z = -3; z <= 5; z++) {
                  w.getChunk(x, z);
               }
            }

            ok = com.avisnetwork.glyphmagic.story.Seals.raise(w) && w.getBlockState(new net.minecraft.core.BlockPos(0, com.avisnetwork.glyphmagic.story.Seals.FLOOR[i] + 1, 0)).is(com.avisnetwork.glyphmagic.world.Things.THRONE.get())
               && w.isEmptyBlock(new net.minecraft.core.BlockPos(0, com.avisnetwork.glyphmagic.story.Seals.FLOOR[i] + 1, com.avisnetwork.glyphmagic.story.Seals.ARRIVE)) && !w.isEmptyBlock(new net.minecraft.core.BlockPos(0, com.avisnetwork.glyphmagic.story.Seals.FLOOR[i], com.avisnetwork.glyphmagic.story.Seals.ARRIVE));
         }

         bad += ok ? 0 : 1;
         GlyphMagic.LOGGER.info("AUTOTESTE {} selo {} ({} ms)", ok ? "ok    " : "FALHOU", com.avisnetwork.glyphmagic.story.Seals.IDS[i], System.currentTimeMillis() - t);
      }

      bad += places(srv);
      GlyphMagic.LOGGER.info("AUTOTESTE GERACAO FIM falhas={}", bad);
   }

   /** Lugares sem altar, a Margem, os minerios e os biomas novos. */
   private static int places(net.minecraft.server.MinecraftServer srv) {
      int bad = 0;
      ServerLevel m = srv.getLevel(com.avisnetwork.glyphmagic.world.Margin.KEY);
      if (m == null) {
         GlyphMagic.LOGGER.info("AUTOTESTE FALHOU a Margem nao existe");
         return 1;
      }

      java.util.Map<String, net.minecraft.world.level.block.Block> mark = new java.util.LinkedHashMap<>();
      mark.put("aldeia", com.avisnetwork.glyphmagic.world.Things.EMBER.get());
      mark.put("cripta", com.avisnetwork.glyphmagic.world.Things.PEDESTAL.get());
      mark.put("observatorio", net.minecraft.world.level.block.Blocks.CARTOGRAPHY_TABLE);
      mark.put("ferraria", com.avisnetwork.glyphmagic.world.Things.TABLE.get());
      mark.put("farol", com.avisnetwork.glyphmagic.world.Things.ANCHOR.get());
      mark.put("cela", com.avisnetwork.glyphmagic.world.Things.ALTAR.get());
      mark.put("escritorio", com.avisnetwork.glyphmagic.world.Things.ALTAR.get());
      mark.put("biblioteca", com.avisnetwork.glyphmagic.world.Things.ALTAR.get());
      mark.put("ruina", net.minecraft.world.level.block.Blocks.CHEST);
      mark.put("ninho", net.minecraft.world.level.block.Blocks.SPAWNER);
      int k = 0;
      for (var en : mark.entrySet()) {
         ServerLevel l = k++ < 4 ? srv.overworld() : m;
         long t = System.currentTimeMillis();
         net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.locate(l, l == m ? net.minecraft.core.BlockPos.ZERO : l.getSharedSpawnPos(), en.getKey(), 60);
         int n = 0, y = 0;
         if (at != null) {
            for (int x = -2; x <= 2; x++) {
               for (int z = -2; z <= 2; z++) {
                  l.getChunk((at.getX() >> 4) + x, (at.getZ() >> 4) + z);
               }
            }

            for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(at.offset(-20, -20, -20), at.offset(20, 24, 20))) {
               if (l.getBlockState(q).is(en.getValue())) {
                  n++;
                  y = q.getY();
               }
            }
         }

         boolean ok = n > 0;
         bad += ok ? 0 : 1;
         GlyphMagic.LOGGER.info("AUTOTESTE {} gera {} em {}: {} marcas, y={} ({} ms)", ok ? "ok    " : "FALHOU", en.getKey(), at == null ? "nada" : at.toShortString(), n, y, System.currentTimeMillis() - t);
      }

      java.util.Map<String, Integer> found = new java.util.TreeMap<>();
      int land = 0, ink = 0, top = 0, low = 999;
      java.util.TreeSet<String> biomes = new java.util.TreeSet<>();
      for (int cx = -9; cx < 9; cx++) {
         for (int cz = -9; cz < 9; cz++) {
            var c = m.getChunk(cx * 3, cz * 3);
            int bx = c.getPos().getMinBlockX(), bz = c.getPos().getMinBlockZ(), h = m.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx + 8, bz + 8);
            biomes.add(m.getBiome(new net.minecraft.core.BlockPos(bx + 8, 90, bz + 8)).unwrapKey().map(x -> x.location().getPath()).orElse("?"));
            if (h > 48) {
               land++;
               top = Math.max(top, h);
               low = Math.min(low, h);
            } else {
               ink++;
            }

            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  for (int y = 1; y < 170; y++) {
                     var s = c.getBlockState(new net.minecraft.core.BlockPos(bx + x, y, bz + z));
                     if (s.is(net.minecraftforge.common.Tags.Blocks.ORES) || s.is(com.avisnetwork.glyphmagic.world.Things.LOG.get()) || s.is(com.avisnetwork.glyphmagic.world.Things.SCRIBBLE.get()) || s.is(com.avisnetwork.glyphmagic.world.Things.DRAFT_GRASS.get()) || s.is(com.avisnetwork.glyphmagic.world.Things.INK_GRASS.get()) || s.is(com.avisnetwork.glyphmagic.world.Things.BLANK_DUST.get())) {
                        found.merge(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(s.getBlock()).getPath(), 1, Integer::sum);
                     }
                  }
               }
            }
         }
      }

      GlyphMagic.LOGGER.info("AUTOTESTE Margem em 324 chunks: terra {} tinta {} altura {}..{} biomas {} blocos {}", land, ink, low, top, biomes, found);
      boolean ok = land > 90 && ink > 20 && biomes.size() >= 4 && found.getOrDefault("estelita_minerio", 0) > 324 && found.getOrDefault("nulita_minerio", 0) > 40 && found.getOrDefault("tronco_tinta", 0) > 50;
      GlyphMagic.LOGGER.info("AUTOTESTE {} Margem tem ilhas, tinta, 4 biomas e minerios", ok ? "ok    " : "FALHOU");
      bad += ok ? 0 : 1;
      int run = 0;
      for (int cx = 0; cx < 8; cx++) {
         for (int cz = 0; cz < 8; cz++) {
            var c = srv.overworld().getChunk(cx + 40, cz + 40);
            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  for (int y = -63; y < 70; y++) {
                     var s = c.getBlockState(new net.minecraft.core.BlockPos(c.getPos().getMinBlockX() + x, y, c.getPos().getMinBlockZ() + z));
                     run += s.is(com.avisnetwork.glyphmagic.world.Things.RUNITA_ORE.get()) || s.is(com.avisnetwork.glyphmagic.world.Things.DEEP_RUNITA_ORE.get()) ? 1 : 0;
                  }
               }
            }
         }
      }

      ok = run > 64 * 8;
      GlyphMagic.LOGGER.info("AUTOTESTE {} Runita no mundo normal: {} por chunk", ok ? "ok    " : "FALHOU", run / 64.0);
      return bad + (ok ? 0 : 1);
   }

   private static void step(int after, Runnable r) {
      STEPS.add(new Step(after, r));
   }

   private static void check(String name, BooleanSupplier ok) {
      step(0, () -> {
         boolean good = ok.getAsBoolean();
         if (!good) {
            fails++;
         }

         GlyphMagic.LOGGER.info("AUTOTESTE {} {}", good ? "ok    " : "FALHOU", name);
      });
   }

   private static void clean() {
      Magic.clear();
      List<Entity> all = new ArrayList<>();
      level.getAllEntities().forEach(all::add);
      all.stream().filter(e -> !(e instanceof Player)).forEach(Entity::discard);
      MOBS.clear();
      caster.setHealth(20.0F);
      caster.setPos(0.5, floor, 0.5);
      caster.setYRot(0.0F);
      caster.setXRot(7.0F);
      caster.setYHeadRot(0.0F);
   }

   private static void mobs() {
      clean();
      for (int i = 0; i < 3; i++) {
         Mob m = EntityType.HUSK.create(level);
         m.moveTo(-1.6 + i * 2.1, floor, 8.5 + i % 2, 180.0F, 0.0F);
         m.setPersistenceRequired();
         m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400.0);
         m.setHealth(400.0F);
         level.addFreshEntity(m);
         MOBS.add(m);
      }
   }

   private static Cast cast(String id) {
      Cast c = new Cast(caster, Formula.of(id), LOOK, 1.0);
      c.strokes = List.<Vec3[]>of(new Vec3[]{new Vec3(-0.3, 0.2, 1), new Vec3(0.3, -0.2, 1)});
      Magic.cast(c);
      return c;
   }

   private static final java.util.Set<String> TRIED = new java.util.HashSet<>();

   private static float hurt() {
      float s = 0;
      for (Mob m : MOBS) {
         s += 400.0F - Math.max(0, m.getHealth());
      }

      return s;
   }

   private static void plan() {
      List<String> peace = List.of("A", "GL", "VL", "VS", "VA", "RA", "TL", "SSS", "SS", "RL", "L", "LL", "MM", "VH", "AH", "HH", "T", "S", "FH", "GV", "RH", "TM", "RVA", "FVA", "GVL", "TLH", "AMH");
      int[] n = {0};
      for (Formula f : Formula.all()) {
         if (!Magic.has(f.form)) {
            step(0, () -> {
               fails++;
               GlyphMagic.LOGGER.info("AUTOTESTE FALHOU sem comportamento: {}", f.id);
            });
         }

         if (f.infusion == null && !f.form.equals("VA")) {
            boolean slow = List.of("FFF", "GGG", "RRR", "AAA", "SSS", "TL", "SA", "AA", "FV", "GS", "VT", "MMM", "HHH", "LM", "RM", "TH", "SH", "SM", "AM", "VM", "VLA", "LSA", "SAH", "FTM", "FGM", "FSA", "FAM", "GVH", "GTH", "GLS", "RLA", "RAM", "VSH", "TLS", "TSA", "TMH", "LMH", "SMH").contains(f.form);
            step(3, AutoTest::mobs);
            step(slow ? 150 : 75, () -> {
               if (List.of("VT", "VM", "RT").contains(f.form)) {
                  MOBS.forEach(m -> m.setNoAi(true)); // linha fina ou tiro atrasado: o alvo nao pode passear
               }

               Cast c = cast(f.id);
               if (c.failed != null && !List.of("SS", "RA").contains(f.form)) {
                  GlyphMagic.LOGGER.info("AUTOTESTE aviso {}: {}", f.id, c.failed);
               }
            });
            step(0, () -> {
               boolean ok = peace.contains(f.form) || hurt() > 2.0F;
               if (!ok) {
                  fails++;
               }

               GlyphMagic.LOGGER.info("AUTOTESTE {} {} {} dano={}", ok ? "ok    " : "FALHOU", f.id, f.name, Math.round(hurt()));
            });
         }
      }

      // Todas com carga: so procura erro, uma em cima da outra.
      for (Formula f : Formula.all()) {
         if (f.infusion != null) {
            step(5, () -> {
               if (n[0]++ % 6 == 0) {
                  mobs();
               }

               cast(f.id);
            });
         }
      }

      step(160, () -> {
      });
      // a trama: rastro, reacao, carga, armadilha em corrente, fenix, muralha
      step(3, AutoTest::mobs);
      step(12, () -> com.avisnetwork.glyphmagic.magic.Weave.trap((ServerPlayer)caster, new Cast(caster, Formula.of("F"), new Vec3(0, -0.5, 1), 1)));
      step(30, () -> com.avisnetwork.glyphmagic.magic.Weave.trap((ServerPlayer)caster, new Cast(caster, Formula.of("G"), new Vec3(0.3, -0.35, 1), 1)));
      check("duas armadilhas armadas", () -> com.avisnetwork.glyphmagic.magic.Weave.traps(caster) == 2);
      step(40, () -> {
         Entity m = MOBS.get(0);
         Vec3 at = caster.getEyePosition().add(new Vec3(0, -0.5, 1).normalize().scale(1.7 / 0.447));
         m.moveTo(at.x, floor, at.z, 0, 0);
      });
      check("pisar solta as duas em corrente", () -> com.avisnetwork.glyphmagic.magic.Weave.traps(caster) == 0 && hurt() > 2);
      check("portal nao cabe em armadilha", () -> com.avisnetwork.glyphmagic.magic.Weave.trap((ServerPlayer)caster, new Cast(caster, Formula.of("VA"), LOOK, 1)) != null);
      step(3, () -> {
         mobs();
         Magic.clear();
         com.avisnetwork.glyphmagic.magic.Mage.of((ServerPlayer)caster).found.clear();
      });
      step(20, () -> Magic.cast(new Cast(caster, Formula.of("V"), new Vec3(0, -0.3, 1), 1)));
      step(30, () -> Magic.cast(new Cast(caster, Formula.of("F"), new Vec3(0, -0.3, 1), 1)));
      check("vento no chao mais fogo vira tornado", () -> com.avisnetwork.glyphmagic.magic.Mage.of((ServerPlayer)caster).found.contains("FV"));
      step(4, () -> cast("FH"));
      check("fenix segura a morte uma vez", () -> com.avisnetwork.glyphmagic.magic.Works.reborn(caster) && !com.avisnetwork.glyphmagic.magic.Works.reborn(caster));
      step(3, Magic::clear);
      // o elemento extra precisa agir de verdade na Fenix e no Coracao
      for (String id : List.of("FGH", "FRH", "FVH", "FAH")) {
         step(3, AutoTest::mobs);
         step(4, () -> {
            com.avisnetwork.glyphmagic.magic.Probing.forget(id);
            cast(id);
         });
         check("a " + Formula.of(id).name + " renasce", () -> com.avisnetwork.glyphmagic.magic.Works.reborn(caster));
         step(80, () -> {
         });
         check("elemento extra age: " + Formula.of(id).name, () -> com.avisnetwork.glyphmagic.magic.Probing.spiced(id));
         step(2, Magic::clear);
      }

      for (String id : List.of("RVH", "RTH", "RLH", "RAH")) {
         step(3, AutoTest::mobs);
         step(3, () -> cast(id));
         check("elemento extra passa para a magia dobrada: " + Formula.of(id).name, () -> com.avisnetwork.glyphmagic.magic.Probing.spice(caster, "F") == Formula.of(id).infusion);
         step(2, Magic::clear);
      }

      for (String id : List.of("FVA", "GVL", "TLH")) {
         step(3, AutoTest::mobs);
         step(150, () -> cast(id));
         step(0, () -> GlyphMagic.LOGGER.info("AUTOTESTE medida {} dano={}", id, Math.round(hurt())));
         step(3, Magic::clear);
      }

      step(0, () -> GlyphMagic.LOGGER.info("AUTOTESTE carga sem agir na primeira rodada: {}", com.avisnetwork.glyphmagic.magic.Probing.silent()));
      for (int i = 0; i < 76; i++) {
         step(3, () -> {
            Magic.clear();
            if (!com.avisnetwork.glyphmagic.magic.Probing.silent().isEmpty()) {
               mobs();
            }
         });
         step(64, () -> {
            for (String id : com.avisnetwork.glyphmagic.magic.Probing.silent()) {
               if (TRIED.add(id)) {
                  cast(id);
                  break;
               }
            }
         });
      }

      check("o elemento extra age nas 185 combinacoes", () -> com.avisnetwork.glyphmagic.magic.Probing.silent().isEmpty());
      step(0, () -> GlyphMagic.LOGGER.info("AUTOTESTE carga sem agir nesta rodada: {}", com.avisnetwork.glyphmagic.magic.Probing.silent()));
      check("285 combinacoes, 185 com carga", () -> n[0] == 185 && Formula.all().size() == 285);
      step(3, AutoTest::mobs);
      step(6, () -> cast("A"));
      check("laco pega a criatura", () -> Lasso.holding(caster) && MOBS.stream().anyMatch(Lasso::held));
      step(25, () -> caster.setXRot(-50.0F));
      check("laco levanta", () -> MOBS.stream().anyMatch(m -> m.getY() > floor + 2.0));
      step(20, () -> {
         caster.setXRot(35.0F);
         Lasso.hurl(caster);
      });
      check("arremesso machuca", () -> hurt() > 3.0F && !Lasso.holding(caster));
      step(3, AutoTest::mobs);
      step(10, () -> cast("AA"));
      step(4, () -> Magic.dismiss(caster, true));
      check("desfazer apaga tudo", () -> Magic.alive() == 0);
      step(3, AutoTest::mobs);
      step(50, () -> {
         Program p = new Program();
         p.power = 0.5;
         Block ball = new Block(Block.Kind.PROJETIL), rep = new Block(Block.Kind.REPETIR), area = new Block(Block.Kind.AREA), hit = new Block(Block.Kind.DANO), boom = new Block(Block.Kind.EXPLODIR);
         rep.inside.add(ball);
         ball.inside.add(boom);
         ball.inside.add(area);
         area.inside.add(hit);
         for (Block.Kind k : Block.Kind.values()) {
            if (k != Block.Kind.TELEPORTAR && k != Block.Kind.PROJETIL) {
               area.inside.add(new Block(k));
            }
         }

         p.blocks.add(rep);
         Program back = Program.read(p.write());
         GlyphMagic.LOGGER.info("AUTOTESTE programa custa {}", back.cost());
         back.run(new Cast(caster, back.look(), LOOK, back.power));
      });
      check("magia de blocos funciona", () -> hurt() > 10.0F);
      step(3, AutoTest::clean);
      // o Nether nasce em segundo plano: numa maquina lenta o outro lado demora a "existir" para as buscas
      step(240, () -> PortalEntity.open(caster, PortalEntity.place("Nether", Level.NETHER, new Vec3(20.5, 70, 20.5), 0.0F)));
      step(1, () -> {
         Mob m = EntityType.PIG.create(level);
         m.moveTo(0.5, floor, 3.4, 0.0F, 0.0F); // a um passo do plano, do lado de ca
         m.setNoAi(false);
         level.addFreshEntity(m);
         MOBS.add(m);
      });
      check("encostar no portal nao puxa mais", () -> !MOBS.get(0).isRemoved() && level.getEntities(com.avisnetwork.glyphmagic.world.Things.PORTAL.get(), e -> true).size() == 1);
      step(4, () -> {
         PortalEntity o = level.getEntities(com.avisnetwork.glyphmagic.world.Things.PORTAL.get(), e -> true).get(0);
         Vec3 out = PortalEntity.facing(o.face()), ahead = o.position().add(out.scale(0.2));
         MOBS.get(0).moveTo(ahead.x, ahead.y, ahead.z, 0.0F, 0.0F);
         MOBS.get(0).setDeltaMovement(out.scale(-0.9).add(0.0, 0.1, 0.0)); // agora sim, um empurrao para dentro
      });
      boolean[] came = {false};
      for (int i = 0; i < 12; i++) {
         step(3, () -> {
            ServerLevel nether = level.getServer().getLevel(Level.NETHER);
            Mob m = (Mob)MOBS.get(0);
            List<? extends Entity> pigs = nether.getEntities(EntityType.PIG, e -> true);
            came[0] |= !pigs.isEmpty();
            GlyphMagic.LOGGER.info("AUTOTESTE porco: ca={} {} saiu={} la={}", m.position(), m.getRemovalReason(), m.isRemoved(), pigs.stream().map(e -> e.position() + " vida " + ((Mob)e).getHealth() + " em " + nether.getBlockState(e.blockPosition())).toList());
         });
      }

      step(0, () -> {
         for (ServerLevel l : level.getServer().getAllLevels()) {
            for (Entity e : l.getAllEntities()) {
               if (e instanceof PortalEntity) {
                  GlyphMagic.LOGGER.info("AUTOTESTE boca em {} {} piso {}", l.dimension().location(), e.position(), l.getBlockState(e.blockPosition().below()));
               }
            }
         }
      });
      check("portal leva para o nether", () -> MOBS.get(0).isRemoved() && came[0]);
      step(5, () -> PortalEntity.dismiss(caster, true));
      check("portal fecha dos dois lados", () -> {
         int k = 0;
         for (ServerLevel l : level.getServer().getAllLevels()) {
            for (Entity e : l.getAllEntities()) {
               k += e instanceof PortalEntity ? 1 : 0;
            }
         }

         return k == 0;
      });
      step(3, AutoTest::clean);
      step(5, () -> {
         for (int i = 0; i <= com.avisnetwork.glyphmagic.story.Guardian.LAST; i++) {
            net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.build(level, new net.minecraft.core.BlockPos(-60 + i % 4 * 50, 0, 60 + i / 4 * 50), i, 0, 0);
            if (at == null || !level.getBlockState(at).is(com.avisnetwork.glyphmagic.world.Things.ALTAR.get())) {
               fails++;
               GlyphMagic.LOGGER.info("AUTOTESTE FALHOU santuario {}", i);
            }
         }
      });
      step(40, () -> {
         caster.setGameMode(GameType.SURVIVAL);
         Mage m = Mage.of(caster);
         net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
         t.putString("a", "comecar");
         com.avisnetwork.glyphmagic.story.Story.message(caster, t);
         com.avisnetwork.glyphmagic.story.Story.cast(caster, Formula.of("F"), false);
         com.avisnetwork.glyphmagic.story.Story.cast(caster, Formula.of("F"), false);
         com.avisnetwork.glyphmagic.story.Story.cast(caster, Formula.of("FF"), false);
         GlyphMagic.LOGGER.info("AUTOTESTE historia capitulo {} alvo {}", m.chapter, m.goal);
      });
      check("historia conta magias diferentes e as dez runas ja valem", () -> Mage.of(caster).chapter == 1 && Mage.of(caster).tale.getInt("n") == 2 && java.util.Arrays.stream(com.avisnetwork.glyphmagic.core.Rune.ALL).allMatch(r -> Mage.of(caster).knows(r)));
      Trials.plan(AutoTest::step, AutoTest::check, () -> caster, () -> floor, AutoTest::clean);
      step(2, () -> com.avisnetwork.glyphmagic.story.Story.altar(caster, new net.minecraft.core.BlockPos(0, (int)floor + 2, 6), 9));
      for (int i = 0; i < 285; i += 57) {
         int k = i;
         step(30, () -> level.getEntities(com.avisnetwork.glyphmagic.world.Things.GUARDIAN.get(), e -> true).forEach(g -> Formula.all().subList(k, k + 57).forEach(f -> Magic.cast(new Cast(g, f, LOOK, 0.4)))));
      }

      check("guardiao conjura as 285 sem erro", () -> Magic.errors() == 0);
      check("guardiao acorda", () -> level.getEntities(com.avisnetwork.glyphmagic.world.Things.GUARDIAN.get(), e -> true).size() == 1);
      step(20, () -> level.getEntities(com.avisnetwork.glyphmagic.world.Things.GUARDIAN.get(), e -> true).forEach(e -> e.hurt(level.damageSources().genericKill(), 1.0E9F)));
      step(5, () -> level.getEntities(com.avisnetwork.glyphmagic.world.Things.GUARDIAN.get(), e -> true).forEach(e -> e.kill()));
      check("mana e memoria do jogador", () -> Mage.of(caster).write().getDouble("mana") > 0);
      step(0, () -> {
         GlyphMagic.LOGGER.info("AUTOTESTE FIM falhas={} erros={}", fails, Magic.errors());
         level.getServer().halt(false);
      });
   }

   @SubscribeEvent
   public static void tick(TickEvent.ServerTickEvent e) {
      if (!ON || e.phase != TickEvent.Phase.END || level == null || wait-- > 0) {
         return;
      }

      while (!STEPS.isEmpty()) {
         Step s = STEPS.remove(0);
         try {
            s.run.run();
         } catch (Throwable x) {
            fails++;
            GlyphMagic.LOGGER.error("AUTOTESTE FALHOU com excecao", x);
         }

         if (s.after > 0) {
            wait = s.after;
            return;
         }
      }
   }
}
