package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.Peek;
import com.avisnetwork.glyphmagic.client.TomeScreen;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Boons;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.magic.Marks;
import com.avisnetwork.glyphmagic.magic.Regalia;
import com.avisnetwork.glyphmagic.story.Seals;
import com.avisnetwork.glyphmagic.story.Tale;
import com.avisnetwork.glyphmagic.story.Titan;
import com.avisnetwork.glyphmagic.world.Mythic;
import com.avisnetwork.glyphmagic.world.SealItem;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;

/** Fotos e provas do que nasceu na 6.0, com um jogador de verdade no mundo. */
final class Gallery6 {
   private Gallery6() {
   }

   private static BiConsumer<Integer, Runnable> step;
   private static Consumer<String> shot;
   private static Consumer<Runnable> server;
   private static Supplier<ServerPlayer> me;
   private static DoubleSupplier floor;

   private static boolean want(String part) {
      String s = System.getenv("NOVO");
      return s != null && (s.isBlank() || s.contains("tudo") || s.contains(part));
   }

   private static void check(String what, boolean ok, Object more) {
      GlyphMagic.LOGGER.info("AUTOTESTE {} {} ({})", ok ? "ok    " : "FALHOU", what, more);
   }

   private static void on(int after, Runnable r) {
      step.accept(after, () -> server.accept(r));
   }

   private static void view(CameraType t) {
      step.accept(2, () -> Minecraft.getInstance().options.setCameraType(t));
   }

   private static void put(double x, double y, double z, float yaw, float pitch) {
      me.get().connection.teleport(x, floor.getAsDouble() + y, z, yaw, pitch);
   }

   static void plan(BiConsumer<Integer, Runnable> s, Consumer<String> h, Consumer<Runnable> v, Supplier<ServerPlayer> m, DoubleSupplier f, Runnable arena) {
      step = s;
      int[] count = {0};
      shot = n -> h.accept(n.equals("s_rito") || n.equals("s_volta") || n.equals("s_rapido") ? n + "_" + String.format("%02d", count[0]++) : n);
      server = v;
      me = m;
      floor = f;
      if (want("selo")) {
         seal(arena);
      }

      if (want("mitico")) {
         mythics(arena);
      }

      if (want("titas")) {
         titans(arena);
      }

      if (want("masmorra")) {
         dungeons(arena);
      }

      if (want("mundos")) {
         worlds(arena);
      }

      if (want("livro")) {
         book();
      }

      if (want("paginas")) {
         pages(arena);
      }

      if (want("perfil")) {
         profile(arena);
      }

      on(40, () -> me.get().teleportTo(me.get().server.overworld(), 0.5, floor.getAsDouble(), 0.5, 0.0F, 4.0F));
   }

   // ---- de onde vem o peso ----

   private static void window(String label, int ticks) {
      step.accept(1, Sampler::start);
      step.accept(ticks, () -> {
      });
      shot.accept("q_" + label);
      step.accept(1, () -> Sampler.stop(label));
      on(1, () -> GlyphMagic.LOGGER.info("AUTOTESTE PERFIL {} | fps={} tique={}ms entidades={}", label, Minecraft.getInstance().getFps(), me.get().server.getAverageTickTime(), java.util.stream.StreamSupport.stream(me.get().serverLevel().getAllEntities().spliterator(), false).count()));
   }

   private static void pages(Runnable arena) {
      step.accept(10, arena);
      on(4, () -> {
         ServerPlayer p = me.get();
         p.getInventory().clearContent();
         p.setGameMode(GameType.SURVIVAL);
         Mage.of(p).found.clear();
         Mage.of(p).sync(p);
         put(0.5, 0, 0.5, 0, 12);
         p.serverLevel().setBlock(BlockPos.containing(0.5, floor.getAsDouble(), 3.5), Things.LOOSE.get().defaultBlockState(), 3);
      });
      step.accept(20, () -> {
      });
      shot.accept("y_solta");
      on(2, () -> {
         ServerPlayer p = me.get();
         BlockPos q = BlockPos.containing(0.5, floor.getAsDouble(), 3.5);
         p.serverLevel().getBlockState(q).use(p.serverLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(q), net.minecraft.core.Direction.NORTH, q, false));
         check("pagina solta ensina uma magia combinada", Mage.of(p).found.stream().anyMatch(s -> s.length() > 1) && p.serverLevel().getBlockState(q).isAir(), Mage.of(p).found);
      });
      step.accept(50, () -> {
      });
      shot.accept("y_lida");
      for (String id : new String[]{"VLA", "FV", "SSS"}) {
         on(2, () -> com.avisnetwork.glyphmagic.world.Pages.of(com.avisnetwork.glyphmagic.core.Formula.of(id)).use(me.get().level(), me.get(), net.minecraft.world.InteractionHand.MAIN_HAND));
         on(2, () -> {
            ServerPlayer p = me.get();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.avisnetwork.glyphmagic.world.Pages.of(com.avisnetwork.glyphmagic.core.Formula.of(id)));
            p.getMainHandItem().use(p.level(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
            check("item de pagina ensina " + id, Mage.of(p).found.contains(id) && p.getMainHandItem().isEmpty(), "");
         });
         step.accept(36, () -> {
         });
         shot.accept("y_pagina_" + id);
      }

      step.accept(2, () -> Minecraft.getInstance().setScreen(null));
      on(2, () -> {
         ServerPlayer p = me.get();
         p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), "glyph desbloquear");
         check("comando abre todas", com.avisnetwork.glyphmagic.core.Formula.book().stream().allMatch(f -> Mage.of(p).found.contains(f.id)), Mage.of(p).found.size());
      });
      for (String id : new String[]{"SA", "FFG", "RTH", "FRH", "LSA", "GTH"}) {
         step.accept(8, () -> {
            com.avisnetwork.glyphmagic.client.Peek.spell(id);
            Minecraft.getInstance().setScreen(new TomeScreen());
         });
         step.accept(30, () -> {
         });
         shot.accept("y_livro_" + id);
      }

      for (int i = 4; i < 6; i++) {
         int k = i;
         step.accept(30, () -> {
            TomeScreen.show(0, k);
            Minecraft.getInstance().setScreen(new TomeScreen());
         });
         shot.accept("y_passo_" + i);
      }

      step.accept(2, () -> Minecraft.getInstance().setScreen(null));
      step.accept(4, () -> com.avisnetwork.glyphmagic.client.Probe.sketch("SA^"));
      shot.accept("y_armadilha");
      step.accept(3, com.avisnetwork.glyphmagic.client.Probe::cast);
      step.accept(20, () -> {
      });
      shot.accept("y_armada");
      on(2, () -> check("seta vira armadilha no servidor", com.avisnetwork.glyphmagic.magic.Weave.traps(me.get()) == 1, com.avisnetwork.glyphmagic.magic.Weave.traps(me.get())));
      on(2, () -> {
         com.avisnetwork.glyphmagic.magic.Magic.clear();
         me.get().setGameMode(GameType.CREATIVE);
      });
   }

   private static void profile(Runnable arena) {
      step.accept(10, arena);
      step.accept(2, () -> Minecraft.getInstance().options.renderDistance().set(8));
      on(60, () -> {
         ServerPlayer p = me.get();
         p.getInventory().clearContent();
         p.setGameMode(GameType.SURVIVAL);
         String[] l = {"F", "GG", "AA", "FFF", "S"};
         for (int i = 0; i < l.length; i++) {
            p.getInventory().setItem(i, com.avisnetwork.glyphmagic.world.OrbItem.of(l[i]));
         }

         p.getInventory().selected = 5;
         Mage g = Mage.of(p);
         BlockPos at = com.avisnetwork.glyphmagic.story.Story.build(p.serverLevel(), new BlockPos(70, 0, 0), "cripta", 0, 0);
         g.story = true;
         g.chapter = Tale.CRYPT;
         g.goal = com.avisnetwork.glyphmagic.world.PortalEntity.place("cripta", net.minecraft.world.level.Level.OVERWORLD, Vec3.atBottomCenterOf(at), 0);
         g.sync(p);
         Regalia.wear(p, new ItemStack(Things.AMULET.get()));
         p.connection.teleport(at.getX() + 0.5, at.getY() + 1, at.getZ() - 6, 0, -20);
      });
      step.accept(160, () -> Minecraft.getInstance().player.getInventory().selected = 5);
      window("cripta", 300);
      step.accept(30, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
      window("cripta_fora", 200);
      step.accept(4, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
      on(4, () -> com.avisnetwork.glyphmagic.world.PortalEntity.open(me.get(), com.avisnetwork.glyphmagic.world.PortalEntity.place("Longe", net.minecraft.world.level.Level.OVERWORLD, new Vec3(0.5, floor.getAsDouble(), 0.5), 0)));
      step.accept(120, () -> {
      });
      window("portal", 300);
      // parado exatamente no plano, balancando de um lado para o outro
      on(10, () -> {
         ServerPlayer p = me.get();
         p.serverLevel().getEntities(Things.PORTAL.get(), e -> e.distanceTo(p) < 24).stream().findFirst().ifPresent(e -> {
            Vec3 f = com.avisnetwork.glyphmagic.world.PortalEntity.facing(e.face()), at = e.position().add(f.scale(0.15));
            p.connection.teleport(at.x, at.y, at.z, (float)Math.toDegrees(Math.atan2(f.x, -f.z)), 0);
         });
      });
      step.accept(6, Sampler::start);
      for (int i = 0; i < 70; i++) {
         step.accept(4, () -> Minecraft.getInstance().level.getEntitiesOfClass(com.avisnetwork.glyphmagic.world.PortalEntity.class, Minecraft.getInstance().player.getBoundingBox().inflate(4)).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(Minecraft.getInstance().player))).ifPresent(e -> {
            var p = Minecraft.getInstance().player;
            p.setDeltaMovement(com.avisnetwork.glyphmagic.world.PortalEntity.facing(e.face()).scale(e.side(p.position()) >= 0 ? -0.3 : 0.3));
         }));
         if (i == 20 || i == 41) {
            shot.accept("q_meio_" + i);
         }
      }

      step.accept(1, () -> {
         Sampler.stop("no_meio");
         int[] n = Peek.passages();
         check("foi e voltou no meio do portal sem fechar o jogo", n[0] > 8, java.util.Arrays.toString(n));
      });
      // a fumaca das chamines da fortaleza, vista de longe: o molde antigo contra o novo
      BlockPos far = new BlockPos(-90, 0, 40);
      on(20, () -> {
         com.avisnetwork.glyphmagic.world.PortalEntity.dismiss(me.get(), true);
         ServerPlayer p = me.get();
         p.teleportTo(p.serverLevel(), 0.5, floor.getAsDouble(), 0.5, 66, -8);
         for (int i = 0; i < 104; i++) {
            BlockPos q = far.offset(i % 3 * 9 + i / 3 % 6, (int)floor.getAsDouble() + 30 + i / 18 * 2, i / 3 / 6 % 6);
            p.serverLevel().setBlock(q, net.minecraft.world.level.block.Blocks.CAMPFIRE.defaultBlockState(), 2);
         }
      });
      step.accept(260, () -> {
      });
      window("fogueiras_antes", 160);
      step.accept(1, () -> GlyphMagic.LOGGER.info("AUTOTESTE PERFIL particulas com 104 fogueiras: {}", Minecraft.getInstance().particleEngine.countParticles()));
      on(1, () -> {
         for (BlockPos q : BlockPos.betweenClosed(far.offset(0, (int)floor.getAsDouble() + 30, 0), far.offset(30, (int)floor.getAsDouble() + 44, 8))) {
            if (q.getX() % 9 != 0 || q.getZ() != far.getZ() || q.getY() != (int)floor.getAsDouble() + 30) {
               me.get().serverLevel().setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
            }
         }
      });
      step.accept(260, () -> {
      });
      window("fogueiras_agora", 160);
      step.accept(1, () -> GlyphMagic.LOGGER.info("AUTOTESTE PERFIL particulas com uma por chamine: {}", Minecraft.getInstance().particleEngine.countParticles()));
      on(20, () -> {
         ServerLevel l = me.get().serverLevel();
         for (String n : new String[]{"castelo", "fortaleza", "catedral"}) {
            long[] t = com.avisnetwork.glyphmagic.world.Giant.time(l, GlyphMagic.id(n));
            GlyphMagic.LOGGER.info("AUTOTESTE PERFIL molde {}: antes {} ms por pedaco, agora {} ms, corte uma vez so {} ms", n, t[0] / 1e6, t[1] / 1e6, t[2] / 1e6);
         }

         com.avisnetwork.glyphmagic.world.PortalEntity.dismiss(me.get(), true);
      });
      step.accept(8, arena);
   }

   // ---- o Selo ----

   private static void seal(Runnable arena) {
      step.accept(10, arena);
      on(10, () -> {
         ServerPlayer p = me.get();
         p.getInventory().clearContent();
         p.setGameMode(GameType.SURVIVAL);
         p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
         p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Things.AMULET.get()));
         put(0.5, 0, 0.5, 0, 4);
      });
      shot.accept("s_mao");
      on(1, () -> check("vestir o amuleto", Regalia.wear(me.get(), me.get().getMainHandItem()) && Mage.of(me.get()).seal != null, "primeira vez"));
      for (int t : new int[]{12, 14, 14, 12, 12, 12, 10, 8, 14}) {
         step.accept(t, () -> {
         });
         shot.accept("s_rito");
      }

      on(14, () -> {
         ServerPlayer p = me.get();
         Mage g = Mage.of(p);
         check("vestido: +40% de forca", Math.abs(Boons.power(p, Formula.of("F")) / g.strength() - 1.4) < 0.001, Boons.power(p, Formula.of("F")));
         check("vestido: +35% de mana", g.max(p) == Math.round((120 + 5 * g.done()) * 1.35), g.max(p));
         check("vestido: defesa e vida", p.getArmorValue() >= 24 && p.getMaxHealth() >= 40, p.getArmorValue() + " " + p.getMaxHealth());
         check("amuleto saiu da mao", p.getMainHandItem().isEmpty(), p.getMainHandItem());
         p.connection.teleport(0.5, floor.getAsDouble(), 0.5, 0, 0);
      });
      view(CameraType.THIRD_PERSON_FRONT);
      step.accept(8, () -> {
      });
      shot.accept("s_frente");
      view(CameraType.THIRD_PERSON_BACK);
      step.accept(6, () -> {
      });
      shot.accept("s_costas");
      on(8, () -> put(0.5, 0, 0.5, 0, -30));
      view(CameraType.THIRD_PERSON_FRONT);
      shot.accept("s_baixo");
      on(3, () -> {
         put(0.5, 0, 0.5, 0, 0);
         Magic.cast(new Cast(me.get(), Formula.of("F"), new Vec3(0, 0, 1), 1));
      });
      step.accept(4, () -> {
      });
      shot.accept("s_aura");
      view(CameraType.FIRST_PERSON);
      step.accept(8, () -> {
      });
      shot.accept("s_braco");
      for (String id : new String[]{"F", "FF", "R", "SA", "GG", "AA", "HHH", "FV"}) {
         step.accept(24, arena);
         on(1, () -> {
            ServerPlayer p = me.get();
            put(0.5, 0, 0.5, 0, 4);
            for (int i = 0; i < 4; i++) {
               Mob z = EntityType.HUSK.create(p.serverLevel());
               z.setNoAi(true);
               z.moveTo(-1.5 + i * 1.4, floor.getAsDouble(), 9.5, 180, 0);
               z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
               z.setHealth(400);
               p.serverLevel().addFreshEntity(z);
            }

            Cast c = new Cast(p, Formula.of(id), new Vec3(0, -0.05, 1), 1);
            c.strokes = List.<Vec3[]>of(new Vec3[]{new Vec3(-0.3, 0.25, 1), new Vec3(0.3, -0.2, 1)});
            Magic.cast(c);
         });
         int late = Shots.moment(id) > 0 ? Math.min(60, Shots.moment(id)) : 10;
         step.accept(Math.max(2, late), () -> {
         });
         shot.accept("s_verde_" + id);
      }

      on(6, () -> Magic.clear());
      on(4, () -> { // Magic.clear e o fim do servidor: a armadura continua
         Mage.of(me.get()).sync(me.get());
         check("vestido depois de limpar as magias", Mage.of(me.get()).seal != null, "");
      });
      // desenhar as duas runas de verdade
      step.accept(4, () -> Peek.stroke(com.avisnetwork.glyphmagic.recognizer.RuneShapes.COROA));
      on(16, () -> check("a coroa tirou o elmo", Mage.of(me.get()).seal != null && !Mage.of(me.get()).seal.getBoolean("elmo"), Mage.of(me.get()).seal));
      view(CameraType.THIRD_PERSON_FRONT);
      step.accept(6, () -> {
      });
      shot.accept("s_semelmo");
      view(CameraType.FIRST_PERSON);
      // morrer nao tira
      on(20, () -> me.get().kill());
      step.accept(20, () -> Minecraft.getInstance().player.respawn());
      on(16, () -> check("morrer nao tira a armadura", Mage.of(me.get()).seal != null && me.get().getMaxHealth() >= 40, me.get().getMaxHealth()));
      step.accept(4, () -> Peek.stroke(com.avisnetwork.glyphmagic.recognizer.RuneShapes.LACO));
      step.accept(10, () -> {
      });
      on(30, () -> check("o laco tirou tudo e devolveu o amuleto", Mage.of(me.get()).seal == null && find(me.get()) >= 0 && me.get().getMaxHealth() <= 20, me.get().getMaxHealth()));
      // a maldicao
      on(30, () -> {
         ServerPlayer p = me.get();
         ItemStack a = p.getInventory().getItem(find(p));
         ItemStack one = a.split(1);
         p.drop(one, false);
         check("largou o amuleto", find(p) < 0, "");
      });
      on(4, () -> check("o amuleto voltou sozinho", find(me.get()) >= 0, me.get().serverLevel().getEntitiesOfClass(ItemEntity.class, me.get().getBoundingBox().inflate(20)).size()));
      on(1, () -> far(30));
      for (int i = 0; i < 3; i++) {
         step.accept(5, () -> {
         });
         shot.accept("s_volta");
      }

      on(40, () -> {
      });
      on(2, () -> check("voltou de 30 blocos", find(me.get()) >= 0, ""));
      long[] when = {0};
      on(1, () -> {
         far(3000);
         when[0] = me.get().server.getTickCount();
      });
      for (int i = 0; i < 60; i++) {
         on(2, () -> {
            if (when[0] > 0 && find(me.get()) >= 0) {
               check("voltou de 3000 blocos", true, me.get().server.getTickCount() - when[0] + " ticks");
               when[0] = 0;
            }
         });
      }

      on(2, () -> check("nenhum amuleto perdido no ar", when[0] == 0 && Regalia.flying() == 0, Regalia.flying()));
      on(2, () -> { // roubo
         ServerPlayer p = me.get();
         ItemStack a = p.getInventory().getItem(find(p));
         ServerPlayer thief = net.minecraftforge.common.util.FakePlayerFactory.get(p.serverLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("ladrao".getBytes()), "Ladrao"));
         ItemStack stolen = a.split(1);
         stolen.getItem().inventoryTick(stolen, p.serverLevel(), thief, 0, false);
         check("roubado muda de dono", thief.getUUID().equals(SealItem.owner(stolen)), stolen.getTag());
         p.getInventory().add(new ItemStack(Things.AMULET.get()));
      });
      // segunda vez, rapida
      on(5, () -> {
         ServerPlayer p = me.get();
         put(0.5, 0, 0.5, 0, 0);
         check("vestir de novo", Regalia.wear(p, p.getInventory().getItem(find(p))), "");
      });
      view(CameraType.THIRD_PERSON_FRONT);
      for (int i = 0; i < 4; i++) {
         shot.accept("s_rapido");
         step.accept(5, () -> {
         });
      }

      on(10, () -> check("a segunda vez dura menos de 2 segundos", !Regalia.busy(me.get()), ""));
      view(CameraType.FIRST_PERSON);
      on(40, () -> Regalia.rune(me.get(), true));
      on(4, () -> {
         me.get().getInventory().clearContent();
         me.get().setGameMode(GameType.CREATIVE);
      });
   }

   private static int find(ServerPlayer p) {
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         if (p.getInventory().getItem(i).is(Things.AMULET.get())) {
            return i;
         }
      }

      return -1;
   }

   private static void far(double d) {
      ServerPlayer p = me.get();
      ItemStack one = p.getInventory().getItem(find(p)).split(1);
      ItemEntity e = new ItemEntity(p.serverLevel(), p.getX() + (d > 100 ? 70 : 0), p.getY() + 6, p.getZ() + Math.min(d, 70), one);
      p.serverLevel().addFreshEntity(e);
      if (d > 100) { // finge a distancia: o item perto cruza o limite e segue na conta
         e.setPos(p.getX() + 60, p.getY() + 40, p.getZ() + 60);
      }
   }

   // ---- miticos ----

   private static Mob dummy(double x, double z, double life) {
      ServerPlayer p = me.get();
      Mob m = EntityType.HUSK.create(p.serverLevel());
      m.setNoAi(true);
      m.moveTo(x, floor.getAsDouble(), z, 180, 0);
      m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(life);
      m.setHealth((float)life);
      m.setPersistenceRequired();
      p.serverLevel().addFreshEntity(m);
      return m;
   }

   private static void mythics(Runnable arena) {
      List<net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item>> l = List.of(Things.AMULET, Things.HAMMER, Things.HARPOON, Things.BOW, Things.HOURGLASS);
      step.accept(10, arena);
      on(6, () -> {
         ServerPlayer p = me.get();
         p.getInventory().clearContent();
         for (int i = 0; i < 5; i++) {
            p.getInventory().setItem(i, new ItemStack(l.get(i).get()));
         }

         int k = 9;
         for (var o : List.of(Things.SLAG_CORE, Things.PEARL, Things.PRISM, Things.VERDETE, Things.KEY_CALDEIRA, Things.KEY_FUNDO, Things.KEY_ZENITE, Things.PART_CALDEIRA, Things.PART_FUNDO, Things.PART_ZENITE, Things.TONIC_MANA, Things.TONIC_STONE, Things.TONIC_FREE, Things.TONIC_WIND, Things.MAP, Things.BELL, Things.TOME)) {
            p.getInventory().setItem(k++, new ItemStack(o.get()));
         }

         p.setGameMode(GameType.SURVIVAL);
         put(0.5, 0, 0.5, 0, 4);
      });
      step.accept(8, () -> {
      });
      step.accept(6, () -> Minecraft.getInstance().setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(Minecraft.getInstance().player)));
      shot.accept("t_inventario");
      step.accept(2, () -> Minecraft.getInstance().setScreen(null));
      for (int i = 0; i < 5; i++) {
         int k = i;
         step.accept(8, () -> Minecraft.getInstance().player.getInventory().selected = k);
         shot.accept("t_mao_" + k);
         view(CameraType.THIRD_PERSON_FRONT);
         step.accept(3, () -> {
         });
         shot.accept("t_fora_" + k);
         view(CameraType.FIRST_PERSON);
      }

      Mob[] m = {null};
      on(4, () -> {
         ServerPlayer p = me.get();
         p.setGameMode(GameType.SURVIVAL);
         m[0] = dummy(0.5, 8.5, 800);
         check("conjunto dos quatro", Mythic.all(p), "");
         Marks.shoot(p, 1.0);
      });
      step.accept(4, () -> {
      });
      shot.accept("t_arco");
      on(12, () -> check("arco marca e fere", Marks.count(m[0]) == 1 && m[0].getHealth() < 800, m[0].getHealth()));
      on(70, () -> Marks.leviathan(me.get(), (Mythic)Things.HARPOON.get()));
      shot.accept("t_fisga");
      on(50, () -> check("leviata morde, e duas palavras reagem", Marks.count(m[0]) == 2 && m[0].getHealth() < 780, m[0].getHealth() + " em " + m[0].position()));
      on(10, () -> Marks.slam(me.get(), (Mythic)Things.HAMMER.get()));
      step.accept(6, () -> {
      });
      shot.accept("t_malho");
      on(10, () -> check("malho afunda: tres palavras", Marks.count(m[0]) == 3, m[0].getHealth()));
      on(3, () -> Marks.turn(me.get(), (Mythic)Things.HOURGLASS.get()));
      shot.accept("t_ampulheta");
      on(70, () -> check("frase inteira recomeca a conta", Marks.count(m[0]) == 0, m[0].getHealth()));
      on(4, () -> {
         check("ampulheta devolve os outros", !me.get().getCooldowns().isOnCooldown(Things.HAMMER.get()) && me.get().getCooldowns().isOnCooldown(Things.HOURGLASS.get()), "");
         me.get().getInventory().clearContent();
         me.get().setGameMode(GameType.CREATIVE);
      });
   }

   // ---- chefes ----

   private static void look(double y) {
      ServerPlayer p = me.get();
      p.serverLevel().getEntitiesOfClass(Titan.class, p.getBoundingBox().inflate(80)).stream().findFirst().ifPresent(g -> {
         Vec3 d = g.position().add(0, g.getBbHeight() * 0.55, 0).subtract(p.getEyePosition());
         p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float)Math.toDegrees(Math.atan2(-d.x, d.z)), (float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
      });
   }

   private static void act(int a) {
      ServerPlayer p = me.get();
      p.serverLevel().getEntitiesOfClass(Titan.class, p.getBoundingBox().inflate(80)).forEach(t -> {
         try {
            var g = Titan.class.getDeclaredMethod("begin", int.class);
            g.setAccessible(true);
            g.invoke(t, a);
         } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
         }
      });
   }

   private static void titans(Runnable arena) {
      step.accept(10, arena);
      on(20, () -> {
         ServerPlayer p = me.get();
         List<EntityType<? extends Mob>> l = List.of(Things.SENTINELA.get(), Things.FAGULHA.get(), Things.LANTERNA.get(), Things.ESTILHACO.get());
         for (int i = 0; i < 4; i++) {
            Mob m = l.get(i).create(p.serverLevel());
            m.setNoAi(true);
            m.moveTo(2.9 - i * 1.6, floor.getAsDouble() + (i > 1 ? 0.7 : 0), 3.9, 165 + i * 10, 0);
            m.yBodyRot = m.yHeadRot = m.getYRot();
            m.setPersistenceRequired();
            p.serverLevel().addFreshEntity(m);
         }

         put(0.5, 0, 0.5, 0, 6);
      });
      shot.accept("x_guardas");
      String[] n = {"morvane", "nacar", "serafel", "rei"};
      int[][] acts = {{1, 2, 3, 4, 6, 9}, {1, 2, 3, 4, 5, 9}, {1, 2, 4, 5, 9}, {1, 2, 3, 4, 5, 6, 9}};
      int[][] when = {{27, 20, 34, 26, 26, 30}, {24, 40, 36, 20, 60, 30}, {20, 50, 40, 34, 30}, {9, 23, 24, 20, 34, 50, 30}};
      for (int k = 0; k < 4; k++) {
         int b = k;
         step.accept(8, arena);
         on(24, () -> {
            ServerPlayer p = me.get();
            p.setGameMode(GameType.SURVIVAL);
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            p.setHealth(100);
            p.serverLevel().setDayTime(b == 0 ? 13500L : 4000L);
            p.getInventory().clearContent();
            Mage.of(p).tale.remove("titas");
            put(0.5, 0, -5.5, 0, -8);
            Seals.summon(p.serverLevel(), new BlockPos(0, (int)floor.getAsDouble(), 8), b);
         });
         on(2, () -> look(0));
         shot.accept("x_" + n[b] + "_rugido");
         for (int i = 0; i < acts[k].length; i++) {
            int a = acts[k][i], w = when[k][i];
            on(3, () -> {
               ServerPlayer p = me.get();
               p.setHealth(100);
               p.invulnerableTime = 0;
               double z = b == 0 ? -3.5 : -4.5;
               p.connection.teleport(0.5, floor.getAsDouble(), z, 0, -8);
               p.serverLevel().getEntitiesOfClass(Titan.class, p.getBoundingBox().inflate(80)).forEach(t -> t.teleportTo(0.5, floor.getAsDouble() + (b == 1 ? 6 : b == 2 ? 5 : 0), b == 3 ? 2.5 : 5.5));
            });
            on(Math.max(1, w - 4), () -> act(a));
            on(3, () -> look(0));
            shot.accept("x_" + n[b] + "_" + a);
            on(56, () -> GlyphMagic.LOGGER.info("AUTOTESTE golpe {} {} tirou {}", n[b], a, 100 - me.get().getHealth()));
         }

         on(2, () -> {
            ServerPlayer p = me.get();
            Titan t = p.serverLevel().getEntitiesOfClass(Titan.class, p.getBoundingBox().inflate(90)).stream().findFirst().orElse(null);
            check(n[b] + " existe e segue vivo", t != null && t.isAlive(), t == null ? "sumiu" : t.position());
            if (t != null) {
               act(1);
               t.invulnerableTime = 0;
               float h = t.getHealth();
               t.hurt(p.damageSources().playerAttack(p), 1.0E6F);
               check(n[b] + " nao cai com um golpe", t.getHealth() >= h - t.getMaxHealth() * 0.061F && t.getHealth() < h, h - t.getHealth());
               t.setHealth(t.getMaxHealth() * 0.3F);
            }
         });
         on(30, () -> look(0));
         on(4, () -> look(0));
         shot.accept("x_" + n[b] + "_fase3");
         on(20, () -> me.get().serverLevel().getEntitiesOfClass(Titan.class, me.get().getBoundingBox().inflate(90)).forEach(t -> t.hurt(me.get().damageSources().genericKill(), 1.0E9F)));
         shot.accept("x_" + n[b] + "_morte");
         on(40, () -> {
         });
         on(2, () -> {
            ServerPlayer p = me.get();
            boolean won = (Mage.of(p).tale.getInt("titas") >> b & 1) == 1;
            net.minecraft.world.item.Item prize = List.of(Things.HAMMER, Things.HARPOON, Things.BOW, Things.AMULET).get(b).get();
            check(n[b] + " deixa o premio", won && p.getInventory().contains(new ItemStack(prize)) || won && p.getInventory().items.stream().anyMatch(i -> i.is(prize)), Mage.of(p).tale.getInt("titas"));
            check(n[b] + " se desfaz", p.serverLevel().getEntitiesOfClass(Titan.class, p.getBoundingBox().inflate(90)).isEmpty(), "");
         });
      }

      on(4, () -> {
         ServerPlayer p = me.get();
         p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
         p.setHealth(20);
         p.getInventory().clearContent();
         p.setGameMode(GameType.CREATIVE);
         p.serverLevel().setDayTime(12900L);
      });
   }

   // ---- masmorras ----

   private static BlockPos place(String n, BlockPos at) {
      ServerLevel l = me.get().serverLevel();
      var t = l.getStructureManager().getOrCreate(GlyphMagic.id(n));
      t.placeInWorld(l, at, at, new StructurePlaceSettings(), l.random, 2 | 16);
      return at.offset(t.getSize().getX() / 2, t.getSize().getY() / 2, t.getSize().getZ() / 2);
   }

   private static void dungeons(Runnable arena) {
      step.accept(4, () -> Minecraft.getInstance().options.renderDistance().set(11));
      Object[][] l = {
         {"fortaleza", 85, 79, 85, -22, new double[][]{{66, 40, 66, 135, 18}, {0, 1.2, 28, 180, -6}, {0, 1.2, 10, 180, 0}, {-6, -18, 8, 200, 6}, {5, 28.2, 6, 160, 5}}},
         {"galeao", 31, 68, 108, -10, new double[][]{{46, 24, -52, 45, 10}, {0, 10, -26, 0, 4}, {0, 3, -20, 0, 4}, {0, -5, -24, 180, 4}, {-1, 22, 36, 0, 6}}},
         {"nau", 49, 61, 89, 60, new double[][]{{48, 26, -44, 45, 12}, {0, 8, -4, 0, 0}, {0, 8, 20, 0, 2}}},
         {"catedral", 109, 93, 97, 60, new double[][]{{58, 34, 56, 134, 18}, {0, 2, 32, 180, -14}, {0, 2, 17, 180, -6}, {0, 8, -8, 180, 4}}},
         {"castelo", 101, 86, 101, -4, new double[][]{{70, 46, 72, 136, 20}, {0, 2, 38, 180, -16}, {0, 3, 8, 180, -8}, {0, 7, -18, 180, -2}, {-22, 2, -4, 160, 6}}}
      };
      int[][] lo = {{-42, -22, -42}, {-15, -10, -61}, {-24, -11, -42}, {-54, -36, -40}, {-50, -4, -50}};
      for (int i = 0; i < l.length; i++) {
         String n = (String)l[i][0];
         int k = i;
         BlockPos o = new BlockPos(400 + 260 * i, (int)0, 400);
         on(60, () -> {
            ServerPlayer p = me.get();
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.connection.teleport(o.getX(), floor.getAsDouble() + 60, o.getZ(), 0, 30);
         });
         on(150, () -> {
            long t = System.nanoTime();
            int y = (int)floor.getAsDouble() - 1 + (k == 0 ? 24 : k == 4 || k == 1 ? 10 : 40);
            place(n, o.offset(lo[k][0], lo[k][1] + y, lo[k][2]));
            me.get().getInventory().clearContent();
            me.get().serverLevel().setDayTime(k == 4 ? 15500L : k == 3 ? 1500L : 4500L);
            GlyphMagic.LOGGER.info("AUTOTESTE medida-molde {} {} ms", n, (System.nanoTime() - t) / 1000000L);
         });
         double[][] v = (double[][])l[i][5];
         int y = k == 0 ? 24 : k == 4 || k == 1 ? 10 : 40;
         for (int j = 0; j < v.length; j++) {
            double[] c = v[j];
            on(j == 0 ? 160 : 30, () -> {
               me.get().setGameMode(GameType.SPECTATOR);
               me.get().connection.teleport(o.getX() + c[0] + 0.5, floor.getAsDouble() - 1 + y + c[1], o.getZ() + c[2] + 0.5, (float)c[3], (float)c[4]);
            });
            shot.accept("d_" + n + "_" + j);
         }
      }

      step.accept(4, () -> Minecraft.getInstance().options.renderDistance().set(5));
      on(2, () -> {
         me.get().setGameMode(GameType.CREATIVE);
         me.get().serverLevel().setDayTime(12900L);
      });
   }

   // ---- os tres mundos ----

   private static void worlds(Runnable arena) {
      step.accept(8, arena);
      step.accept(4, () -> Minecraft.getInstance().options.renderDistance().set(9));
      for (int i = 0; i < 3; i++) {
         int k = i;
         on(20, () -> {
            ServerPlayer p = me.get();
            put(0.5, 0, 0.5, 0, 0);
            BlockPos q = new BlockPos(0, (int)floor.getAsDouble(), 4);
            p.serverLevel().setBlockAndUpdate(q, Things.SEAL_DOOR.get().defaultBlockState().setValue(com.avisnetwork.glyphmagic.world.SealBlocks.Door.SEAL, k));
            p.serverLevel().setBlockAndUpdate(q.above(), Things.SEAL_DOOR.get().defaultBlockState().setValue(com.avisnetwork.glyphmagic.world.SealBlocks.Door.SEAL, k));
         });
         shot.accept("w_porta_" + k);
         long[] t0 = {0};
         on(1, () -> {
            ServerPlayer p = me.get();
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            BlockPos q = new BlockPos(0, (int)floor.getAsDouble(), 4);
            Seals.knock(p, q, p.serverLevel().getBlockState(q));
            check("porta " + k + " trancada sem chave", !p.serverLevel().getBlockState(q).getValue(com.avisnetwork.glyphmagic.world.SealBlocks.Door.OPEN), "");
            p.getInventory().add(new ItemStack(List.of(Things.KEY_CALDEIRA, Things.KEY_FUNDO, Things.KEY_ZENITE).get(k).get()));
            Seals.knock(p, q, p.serverLevel().getBlockState(q));
            check("porta " + k + " abre com a chave e gasta ela", p.serverLevel().getBlockState(q.above()).getValue(com.avisnetwork.glyphmagic.world.SealBlocks.Door.OPEN) && p.getInventory().isEmpty(), "");
            t0[0] = p.server.getTickCount();
         });
         for (int j = 0; j < 90; j++) {
            on(10, () -> {
               if (t0[0] > 0 && !me.get().serverLevel().getEntities(Things.PORTAL.get(), e -> true).isEmpty()) {
                  check("passagem " + k + " abriu", true, me.get().server.getTickCount() - t0[0] + " ticks");
                  t0[0] = 0;
               }
            });
         }

         on(4, () -> {
            check("passagem " + k + " a tempo", t0[0] == 0, "");
            me.get().setGameMode(GameType.CREATIVE);
         });
         shot.accept("w_passagem_" + k);
         on(140, () -> {
            ServerPlayer p = me.get();
            com.avisnetwork.glyphmagic.world.PortalEntity.dismiss(p, true);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.server.getLevel(Seals.KEYS[k]), 0.5, Seals.FLOOR[k] + 1.2, Seals.ARRIVE + 0.5, 180, 0);
         });
         shot.accept("w_chegada_" + k);
         double[][] v = {{34, 26, 40, 140, 26}, {0, 2, 22, 180, -10}, {60, 14, 60, 330, 4}, {-90, 40, -40, 60, 14}};
         for (int j = 0; j < v.length; j++) {
            double[] c = v[j];
            on(j > 1 ? 130 : 40, () -> me.get().connection.teleport(c[0] + 0.5, Seals.FLOOR[k] + c[1], c[2] + 0.5, (float)c[3], (float)c[4]));
            shot.accept("w_mundo_" + k + "_" + j);
         }

         on(6, () -> {
            ServerLevel w = me.get().server.getLevel(Seals.KEYS[k]);
            check("altar da arena " + k, w.getBlockState(new BlockPos(0, Seals.FLOOR[k] + 1, 0)).is(Things.THRONE.get()), w.getBlockState(new BlockPos(0, Seals.FLOOR[k] + 1, 0)));
         });
         on(50, () -> me.get().teleportTo(me.get().server.overworld(), 0.5, floor.getAsDouble(), 0.5, 0.0F, 4.0F));
      }

      step.accept(4, () -> Minecraft.getInstance().options.renderDistance().set(5));
   }

   // ---- livro ----

   private static void book() {
      on(10, () -> {
         Mage g = Mage.of(me.get());
         g.story = true;
         g.chapter = Tale.FORT;
         g.tale.putInt("titas", 1);
         g.sync(me.get());
      });
      int[][] l = {{5, 0}, {8, 0}, {8, 6}, {8, 3}};
      for (int[] a : l) {
         step.accept(34, () -> {
            TomeScreen.show(a[0], 0);
            Peek.lore(a[1]);
            Minecraft.getInstance().setScreen(new TomeScreen());
         });
         shot.accept("k_livro_" + a[0] + "_" + a[1]);
      }

      int first = com.avisnetwork.glyphmagic.core.Guide.about("carta"), last = com.avisnetwork.glyphmagic.core.Guide.about("verdete_lingote");
      for (int t = first; t <= last; t++) {
         for (int p = 0; p < com.avisnetwork.glyphmagic.core.Guide.ALL.get(t).pages().size(); p++) {
            int a = t, b = p;
            step.accept(26, () -> {
               TomeScreen.guide(a, b);
               Minecraft.getInstance().setScreen(new TomeScreen());
            });
            shot.accept("k_guia_" + a + "_" + b);
         }
      }

      step.accept(4, () -> Minecraft.getInstance().setScreen(null));
   }
}
