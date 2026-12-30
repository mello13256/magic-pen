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
      for (String n : List.of("fogo", "gelo", "raio", "vento", "terra", "luz", "sombra", "arcano", "torre", "cidadela")) {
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

      GlyphMagic.LOGGER.info("AUTOTESTE GERACAO FIM falhas={}", bad);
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

   private static float hurt() {
      float s = 0;
      for (Mob m : MOBS) {
         s += 400.0F - Math.max(0, m.getHealth());
      }

      return s;
   }

   private static void plan() {
      List<String> peace = List.of("A", "GL", "VL", "VS", "VA", "RA", "TL", "SSS", "SS", "RL", "L", "LL");
      int[] n = {0};
      for (Formula f : Formula.all()) {
         if (!Magic.has(f.form)) {
            step(0, () -> {
               fails++;
               GlyphMagic.LOGGER.info("AUTOTESTE FALHOU sem comportamento: {}", f.id);
            });
         }

         if (f.infusion == null && !f.form.equals("VA")) {
            boolean slow = List.of("FFF", "GGG", "RRR", "AAA", "SSS", "TL", "SA", "AA", "FV", "GS", "VT").contains(f.form);
            step(3, AutoTest::mobs);
            step(slow ? 150 : 75, () -> {
               if (f.form.equals("VT")) {
                  MOBS.forEach(m -> m.setNoAi(true)); // as pedras saem na mira 6 s depois: o alvo nao pode passear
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

      // As 112 com carga: so procura erro, uma em cima da outra.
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
      check("164 magias, 112 com carga", () -> n[0] == 112 && Formula.all().size() == 164);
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
         m.moveTo(0.5, floor, 3.4, 0.0F, 0.0F); // dentro da boca do portal: nao depende de o porco resolver andar
         level.addFreshEntity(m);
         MOBS.add(m);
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
         for (int i = 0; i < 9; i++) {
            net.minecraft.core.BlockPos at = com.avisnetwork.glyphmagic.story.Story.build(level, new net.minecraft.core.BlockPos(i == 8 ? 0 : -40 + i % 4 * 28, 0, i == 8 ? 0 : 40 + i / 4 * 28), i, 0, 0);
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
         com.avisnetwork.glyphmagic.story.Story.cast(caster, Formula.of("F"));
         com.avisnetwork.glyphmagic.story.Story.cast(caster, Formula.of("FF"));
         GlyphMagic.LOGGER.info("AUTOTESTE historia capitulo {} alvo {}", m.chapter, m.goal);
      });
      check("historia chega ao capitulo 3 com alvo e so com fogo", () -> Mage.of(caster).chapter == 3 && Mage.of(caster).goal != null && Mage.of(caster).knows(com.avisnetwork.glyphmagic.core.Rune.FOGO) && !Mage.of(caster).knows(com.avisnetwork.glyphmagic.core.Rune.VENTO));
      step(2, () -> com.avisnetwork.glyphmagic.story.Story.altar(caster, new net.minecraft.core.BlockPos(0, (int)floor + 2, 6), 3));
      for (int i = 0; i < 164; i += 41) {
         int k = i;
         step(30, () -> level.getEntities(com.avisnetwork.glyphmagic.world.Things.GUARDIAN.get(), e -> true).forEach(g -> Formula.all().subList(k, k + 41).forEach(f -> Magic.cast(new Cast(g, f, LOOK, 0.4)))));
      }

      check("guardiao conjura as 164 sem erro", () -> Magic.errors() == 0);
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
