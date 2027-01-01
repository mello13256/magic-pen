package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.Engrave;
import com.avisnetwork.glyphmagic.world.Gear;
import com.avisnetwork.glyphmagic.world.Margin;
import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.avisnetwork.glyphmagic.world.Things;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Modo historia no servidor: capitulos, objetivos, contratos, chefes e falas. */
public final class Story {
   /** Estrutura de cada altar, na ordem dos numeros deles. */
   public static final String[] NAMES = {"fogo", "gelo", "raio", "vento", "terra", "luz", "sombra", "arcano", "cidadela", "metal", "sangue", "escritorio", "biblioteca"};
   private static int clock;

   private Story() {
   }

   public static void award(ServerPlayer p, String id) {
      if (p instanceof net.minecraftforge.common.util.FakePlayer) {
         return;
      }

      net.minecraft.advancements.Advancement a = p.server.getAdvancements().getAdvancement(GlyphMagic.id(id));
      if (a != null && !p.getAdvancements().getOrStartProgress(a).isDone()) {
         p.getAdvancements().award(a, "feito");
      }
   }

   // ---- falas ----

   public static void say(ServerPlayer p, String... lines) {
      CompoundTag t = new CompoundTag();
      ListTag l = new ListTag();
      for (String s : lines) {
         l.add(StringTag.valueOf(s));
      }

      t.put("l", l);
      Net.toPlayer(p, "fala", t);
   }

   /** Aviso grande e rapido no meio da tela. */
   public static void hint(ServerPlayer p, String s, int color) {
      CompoundTag t = new CompoundTag();
      t.putString("t", s);
      t.putInt("c", color);
      Net.toPlayer(p, "aviso", t);
   }

   // ---- capitulos ----

   private static void chapter(ServerPlayer p, int c) {
      Mage m = Mage.of(p);
      int before = m.chapter;
      m.chapter = c;
      m.goal = null;
      m.tale.putInt("n", 0);
      m.tale.remove("magias");
      if (before > 0 && before < c) {
         for (ItemStack s : prize(p.getRandom(), before)) {
            Siege.give(p, s);
         }

         hint(p, "Capítulo " + before + " concluído", 0xFFCB4F);
      }

      say(p, Tale.start(c));
      if (c == Tale.RIFT) {
         m.tale.putInt("espera", 170);
      }

      if (c == Tale.CRYPT) {
         award(p, "selos");
      } else if (c == Tale.FORT) {
         award(p, "fim");
      }

      // quem ja venceu o chefe por conta propria (ou ja vestiu o Selo) nao repete
      if (c >= Tale.FORT && c <= Tale.KING && (m.tale.getInt("titas") >> c - Tale.FORT & 1) == 1 || c == Tale.WEAR && m.seal != null) {
         chapter(p, c + 1);
         return;
      }

      aim(p, m);
      m.sync(p);
      Fx.sound(p.serverLevel(), p.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6, 1.2);
   }

   /** Um chefe de selo caiu perto deste jogador. */
   static void sealed(ServerPlayer p, int boss) {
      if (!progress(p, Tale.FORT + boss, 1)) {
         Mage.of(p).sync(p);
      }
   }

   public static void worn(ServerPlayer p) {
      award(p, "selo");
      progress(p, Tale.WEAR, 1);
   }

   private static void aim(ServerPlayer p, Mage m) {
      String place = Tale.place(m.chapter);
      m.goal = place == null ? null : seek(p, m, place);
   }

   private static List<ItemStack> prize(RandomSource r, int done) {
      return switch (done) {
         case Tale.CASTS -> List.of(new ItemStack(Things.FLASK.get(), 2), Siege.orb(r, 2));
         case Tale.RIFT -> List.of(Siege.orb(r, 2), new ItemStack(Items.TORCH, 16));
         case Tale.MINE -> List.of(OrbItem.of("R"), new ItemStack(Things.SEAL.get()), new ItemStack(Things.RUNITA.get(), 2), new ItemStack(Items.OBSIDIAN, 2));
         case Tale.ENGRAVE -> List.of(new ItemStack(Things.RUNITA.get(), 4), Siege.orb(r, 2), new ItemStack(Things.FLASK.get(), 2));
         case Tale.VILLAGE -> List.of(new ItemStack(Things.SEAL.get(), 2), Siege.orb(r, 3), new ItemStack(Items.GOLDEN_APPLE, 2));
         case Tale.SEALS -> List.of(new ItemStack(Things.RUNITA.get(), 8), Siege.orb(r, 3), Siege.orb(r, 3));
         case Tale.CRYPT -> List.of(new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.AMETHYST_SHARD, 4), new ItemStack(Things.RUNITA.get(), 2));
         case Tale.CROSS -> List.of(new ItemStack(Items.COOKED_BEEF, 16), new ItemStack(Things.FLASK.get(), 4));
         case Tale.ANCHORS -> List.of(new ItemStack(Things.ESTELITA.get(), 6), new ItemStack(Things.SCRAP.get(), 2), Siege.orb(r, 3));
         case Tale.PRISON -> List.of(new ItemStack(Things.SEAL.get(), 2), new ItemStack(Things.FLASK.get(), 6));
         case Tale.SCRIBE -> List.of(new ItemStack(Things.NULITA.get(), 2), Siege.orb(r, 3), Siege.orb(r, 3));
         case Tale.EDITOR -> {
            ItemStack pen = new ItemStack(Things.KIT.get(Gear.NULITA).get(0).get());
            pen.setHoverName(Component.literal("Caneta do Revisor").withStyle(s -> s.withColor(0xFF5A6A).withItalic(false)));
            Engrave.write(pen, Formula.of("MMM"), 30);
            yield List.of(pen, new ItemStack(Things.NULITA.get(), 4), new ItemStack(Things.MAP.get()));
         }
         case Tale.FORT, Tale.SHIP -> List.of(new ItemStack(Things.TONIC_FREE.get(), 2), Siege.orb(r, 3), Siege.orb(r, 3));
         case Tale.SKY -> List.of(new ItemStack(Things.TONIC_STONE.get(), 2), new ItemStack(Things.TONIC_MANA.get(), 2), new ItemStack(Items.GOLDEN_APPLE, 4));
         case Tale.KING -> List.of(new ItemStack(Things.VERDETE.get(), 4), new ItemStack(Things.BELL.get()));
         default -> List.of();
      };
   }

   /** Mais um passo no objetivo, se for este o capitulo. */
   private static boolean progress(ServerPlayer p, int c, int add) {
      Mage m = Mage.of(p);
      if (!m.story || m.chapter != c) {
         return false;
      }

      int n = m.tale.getInt("n") + add;
      m.tale.putInt("n", n);
      if (n >= Tale.need(c)) {
         chapter(p, c + 1);
      } else {
         hint(p, n + " de " + Tale.need(c), 0xFFCB4F);
         m.sync(p);
      }

      return true;
   }

   public static void message(ServerPlayer p, CompoundTag d) {
      Mage m = Mage.of(p);
      switch (d.getString("a")) {
         case "comecar" -> {
            m.story = true;
            if (m.chapter == 0 || m.chapter >= Tale.END) {
               int nulo = m.tale.getInt("nulo");
               CompoundTag old = m.tale;
               m.tale = new CompoundTag();
               for (String k : List.of("reliquias", "volta", "margem", "contrato", "titas", "selo_visto", "selo_de_onde", "selo_volta")) {
                  if (old.contains(k)) {
                     m.tale.put(k, old.get(k));
                  }
               }

               m.tale.putInt("nulo", nulo == 2 ? 2 : 0);
               m.chapter = 0;
               m.gain(999.0);
               chapter(p, 1);
            } else {
               say(p, "Onde a gente parou mesmo? Ah, sim.", Tale.goal(m.chapter) + ".");
               m.sync(p);
            }
         }
         case "livre" -> {
            m.story = false;
            m.sync(p);
            say(p, "Férias? Tá bom. Eu fico aqui, marcando a página.");
         }
         case "caminho" -> path(p, m);
         case "escolher" -> choose(p, m, d.getInt("v"));
         case "contrato" -> contract(p, m, d.getBoolean("novo"));
         default -> {
         }
      }
   }

   private static void path(ServerPlayer p, Mage m) {
      if (!m.story) {
         return;
      }

      if (m.chapter == Tale.RIFT) {
         if (Siege.running() == 0) {
            m.tale.putInt("espera", 20);
         }

         say(p, "Está se abrindo aqui perto. Olha em volta!");
         return;
      }

      if (Tale.beyond(m.chapter) && !Margin.is(p.level())) {
         say(p, "É lá na Margem. Usa a Pena primeiro, depois me segura na mão.");
         return;
      }

      aim(p, m);
      m.sync(p);
      say(p, m.goal == null ? "Dessa vez não tem caminho: é " + Tale.goal(m.chapter).toLowerCase() + "." : "Me segura na mão e segue o fio de luz.");
   }

   // ---- o que o jogador faz ----

   /** Chamado toda vez que o jogador conjura. */
   public static void cast(ServerPlayer p, Formula f, boolean stored) {
      Mage m = Mage.of(p);
      award(p, "raiz");
      if (f.kind().startsWith("Evolução II") && f.infusion == null) {
         award(p, f.level() == 3 ? "evolucao3" : "evolucao2");
      } else if (f.level() > 1) {
         award(p, "fusao");
      }

      if (f.form.equals("SA")) {
         award(p, "buraco");
      }

      if (Formula.book().stream().filter(x -> m.found.contains(x.id)).count() >= 40) {
         award(p, "cinquenta");
      }

      if (Formula.book().stream().allMatch(x -> m.found.contains(x.id))) {
         award(p, "todas");
      }

      if (!stored) {
         Siege.glyphs(p, f);
      }

      if (m.story && m.chapter == Tale.CASTS) {
         ListTag l = m.tale.getList("magias", Tag.TAG_STRING);
         if (l.stream().noneMatch(t -> t.getAsString().equals(f.id))) {
            l.add(StringTag.valueOf(f.id));
            m.tale.put("magias", l);
            progress(p, Tale.CASTS, 1);
         }
      }

      work(p, 0, f, 1);
      if (f.level() > 1) {
         work(p, 2, f, 1);
      }
   }

   /** Uma magia deste jogador derrubou alguem. */
   public static void killed(ServerPlayer p, Formula f) {
      work(p, 1, f, 1);
   }

   public static void engraved(ServerPlayer p, int out, int strength) {
      p.server.execute(() -> say(p, Tale.engraving(out, p.getRandom().nextInt(99))));
      if (out == 0) {
         award(p, "gravura");
         if (strength >= 20) {
            award(p, "feroz");
         }

         progress(p, Tale.ENGRAVE, 1);
         work(p, 3, null, 1);
      } else {
         if (out == 2) {
            award(p, "quebrou");
         }

         Mage m = Mage.of(p);
         if (m.story && m.chapter == Tale.ENGRAVE) { // ninguem fica preso por azar
            Siege.give(p, Siege.orb(p.getRandom(), 1));
            Siege.give(p, new ItemStack(Things.RUNITA.get()));
         }
      }
   }

   static void siege(ServerPlayer p, int kind) {
      work(p, 4, null, 1);
      if (kind == Siege.RIFT) {
         progress(p, Tale.RIFT, 1);
      } else if (kind == Siege.EMBER) {
         award(p, "brasa");
         progress(p, Tale.VILLAGE, 1);
      } else {
         award(p, "ancora");
         Mage m = Mage.of(p);
         mark(m, p.blockPosition());
         if (progress(p, Tale.ANCHORS, 1) && m.chapter == Tale.ANCHORS) {
            aim(p, m);
            m.sync(p);
         }
      }
   }

   /** Pedestais resolvidos; devolve se este lugar ainda nao tinha pago premio a este jogador. */
   static boolean puzzle(ServerPlayer p, BlockPos at) {
      award(p, "cripta");
      Mage m = Mage.of(p);
      long day = p.server.overworld().getGameTime() / 24000L + 1L;
      boolean fresh = m.tale.getLong("enigma") != day;
      m.tale.putLong("enigma", day);
      if (!progress(p, Tale.CRYPT, 1)) {
         say(p, fresh ? "Todos acesos! Eu nem precisei ajudar." : "De novo? Exibido.");
      }

      return fresh;
   }

   private static void mark(Mage m, BlockPos at) {
      long[] old = m.tale.getLongArray("feitos");
      long[] now = java.util.Arrays.copyOf(old, old.length + 1);
      now[old.length] = at.asLong();
      m.tale.put("feitos", new LongArrayTag(now));
   }

   // ---- a cela de Nulo ----

   private static void choose(ServerPlayer p, Mage m, int v) {
      if (!m.story || m.chapter != Tale.PRISON || v != 1 && v != 2 || !Margin.is(p.level())) {
         return;
      }

      m.tale.putInt("nulo", v);
      Vec3 at = p.position().add(p.getLookAngle().scale(2.0)).add(0.0, 1.0, 0.0);
      new Fx(FxMsg.BURST, at).size(2.4).p(v == 1 ? 5 : 3).color(0xDADAF0, 0x8A4CFF).life(40).send(p.serverLevel());
      new Fx(FxMsg.SHOCK, at).size(8.0).color(0xDADAF0, 0x8A4CFF).life(22).send(p.serverLevel());
      Fx.sound(p.serverLevel(), at, v == 1 ? SoundEvents.CHAIN_BREAK : SoundEvents.WITHER_DEATH, 1.6, v == 1 ? 0.7 : 1.4);
      award(p, v == 1 ? "soltar" : "tomar");
      progress(p, Tale.PRISON, 1);
   }

   /** Nulo solto ajuda nas lutas contra o Escriba e o Revisor. */
   private static void ally(ServerPlayer p) {
      for (Guardian g : p.serverLevel().getEntitiesOfClass(Guardian.class, p.getBoundingBox().inflate(40.0), g -> g.rune() >= Guardian.SCRIBE && g.isAlive())) {
         Vec3 look = p.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
         Vec3 at = p.position().add(new Vec3(-look.z, 0.0, look.x).scale(clock % 240 < 120 ? 2.4 : -2.4));
         String[] pool = {"F", "R", "G", "SA", "FA", "RS", "GG", "RR", "FF"};
         Formula f = Formula.of(g.ward() > 0 ? String.valueOf(g.key().letter) : pool[p.getRandom().nextInt(pool.length)]);
         new Fx(FxMsg.GHOST, at).to(new Vec3(p.getYRot(), 0.0, 0.0)).size(1.9).p(1).color(0xDADAF0, 0x8A4CFF).life(50).send(p.serverLevel());
         Vec3 eye = at.add(0.0, 1.6, 0.0);
         Cast c = new Cast(p, f == null ? Formula.of("F") : f, Cast.center(g).subtract(eye), 0.6);
         c.eye = eye;
         c.repeat = 1;
         c.prey = g;
         Magic.cast(c);
         return;
      }
   }

   // ---- contratos ----

   private static final String[] WORK = {"Conjure %d vezes com ", "Derrote %d com magia", "Conjure %d fusões ou evoluções", "Grave %d item com sucesso", "Vença %d invasão, rasgo ou âncora"};

   private static void contract(ServerPlayer p, Mage m, boolean fresh) {
      if (m.tale.contains("contrato") && !fresh) {
         return;
      }

      RandomSource r = p.getRandom();
      CompoundTag t = new CompoundTag();
      int k = r.nextInt(12), kind = k < 4 ? 0 : k < 7 ? 1 : k < 9 ? 2 : k < 10 ? 3 : 4;
      Rune u = Rune.ALL[r.nextInt(Rune.ALL.length)];
      int need = kind == 0 ? 8 + r.nextInt(7) : kind == 1 ? 6 + r.nextInt(9) : kind == 2 ? 8 + r.nextInt(6) : 1;
      t.putInt("t", kind);
      t.putInt("r", u.ordinal());
      t.putInt("q", need);
      t.putString("nome", String.format(WORK[kind], need) + (kind == 0 ? u.title : ""));
      m.tale.put("contrato", t);
      m.sync(p);
      say(p, "Contrato assinado: " + t.getString("nome").toLowerCase() + ".");
   }

   private static void work(ServerPlayer p, int kind, Formula f, int add) {
      Mage m = Mage.of(p);
      if (!m.tale.contains("contrato")) {
         return;
      }

      CompoundTag t = m.tale.getCompound("contrato");
      if (t.getInt("t") != kind || kind == 0 && (f == null || !f.runes.contains(Rune.ALL[Math.floorMod(t.getInt("r"), Rune.ALL.length)]))) {
         return;
      }

      t.putInt("n", t.getInt("n") + add);
      if (t.getInt("n") < t.getInt("q")) {
         m.sync(p);
         return;
      }

      m.tale.remove("contrato");
      int done = m.tale.getInt("contratos") + 1;
      m.tale.putInt("contratos", done);
      RandomSource r = p.getRandom();
      Siege.give(p, new ItemStack(Things.RUNITA.get(), 2 + r.nextInt(3)));
      Siege.give(p, Siege.orb(r, r.nextInt(3) == 0 ? 3 : 2));
      if (done % 3 == 0) {
         Siege.give(p, new ItemStack(Things.SEAL.get()));
      }

      if (done % 5 == 0) {
         Siege.give(p, new ItemStack(m.chapter > Tale.CROSS ? Things.ESTELITA.get() : Items.DIAMOND, 2));
      }

      p.giveExperiencePoints(40);
      hint(p, "Contrato cumprido", 0x7FE8C0);
      say(p, "Contrato " + done + " cumprido. Olha o bolso. Aqui dentro tem outro, se quiser.");
      if (done >= 10) {
         award(p, "contratos");
      }

      m.sync(p);
   }

   // ---- a cada instante ----

   public static void tick(MinecraftServer s) {
      clock++;
      Seals.tick(s);
      for (ServerPlayer p : s.getPlayerList().getPlayers()) {
         Mage m = Mage.of(p);
         if (!m.story) {
            continue;
         }

         if (m.chapter == Tale.RIFT) {
            int left = m.tale.getInt("espera");
            if (left > 0) {
               m.tale.putInt("espera", left - 1);
               if (left == 1 && !Siege.rift(p, 2)) {
                  m.tale.putInt("espera", 100);
                  if (p.serverLevel().getDifficulty() == Difficulty.PEACEFUL && clock % 5 == 0) {
                     say(p, "No modo pacífico o rasgo não abre. Muda a dificuldade e eu te aviso.");
                  }
               }
            } else if (clock % 200 == 0 && Siege.running() == 0) {
               m.tale.putInt("espera", 60);
            }
         }

         if (clock % 20 == 7) {
            if (m.chapter == Tale.MINE) {
               int n = Math.min(Tale.need(Tale.MINE), p.getInventory().countItem(Things.RUNITA.get()));
               if (n > m.tale.getInt("n")) {
                  progress(p, Tale.MINE, n - m.tale.getInt("n"));
               }
            } else if (m.chapter == Tale.CROSS && Margin.is(p.level())) {
               award(p, "margem");
               progress(p, Tale.CROSS, 1);
            } else if (Tale.beyond(m.chapter) && m.goal == null && Margin.is(p.level())) {
               aim(p, m);
               m.sync(p);
            }
         }

         if (m.tale.getInt("nulo") == 1 && m.chapter > Tale.PRISON && clock % 75 == 0) {
            ally(p);
         }

         if (m.goal == null || !m.goal.getString("dim").equals(p.level().dimension().location().toString())) {
            continue;
         }

         Vec3 to = new Vec3(m.goal.getDouble("x"), m.goal.getDouble("y"), m.goal.getDouble("z"));
         if (m.chapter == Tale.PRISON && clock % 40 == 0 && p.position().distanceTo(to) < 48.0) {
            new Fx(FxMsg.GHOST, to.add(0.0, 0.9, 0.0)).to(new Vec3(p.getYRot() + 180.0F, 0.0, 0.0)).size(2.0).p(1).color(0xDADAF0, 0x8A4CFF).life(46).send(p.serverLevel());
         }

         if (clock % 12 == 0 && (p.getMainHandItem().is(Things.TOME.get()) || p.getOffhandItem().is(Things.TOME.get()))) {
            Vec3 d = to.subtract(p.position());
            if (d.horizontalDistance() > 14.0) {
               Vec3 dir = d.multiply(1.0, 0.0, 1.0).normalize();
               Vec3 a = p.getEyePosition().add(0.0, -0.7, 0.0).add(dir.scale(1.6));
               new Fx(FxMsg.THREAD, a).to(a.add(dir.scale(7.0))).size(0.09).color(0xFFCB4F, 0xFFF8DC).life(15).send(p.serverLevel());
            }
         }
      }
   }

   // ---- lugares ----

   private static ServerLevel world(MinecraftServer s, String name) {
      return switch (name) {
         case "farol", "cela", "escritorio", "biblioteca", "ruina", "ninho" -> s.getLevel(Margin.KEY);
         default -> s.overworld();
      };
   }

   /** Centro da estrutura mais proxima (ela pode nascer girada, entao vale a caixa dela), ou null. */
   public static BlockPos locate(ServerLevel l, BlockPos from, String name, int range) {
      return locate(l, from, List.of(name), range);
   }

   private static BlockPos locate(ServerLevel l, BlockPos from, List<String> names, int range) {
      try {
         var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
         List<Holder<Structure>> hs = new ArrayList<>();
         names.forEach(n -> hs.add(reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, GlyphMagic.id(n)))));
         Pair<BlockPos, Holder<Structure>> r = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(hs), from, range, false);
         if (r == null) {
            return null;
         }

         var chunk = l.getChunk(r.getFirst().getX() >> 4, r.getFirst().getZ() >> 4, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS);
         var start = chunk.getStartForStructure(r.getSecond().value());
         if (start == null || !start.isValid()) {
            return r.getFirst();
         }

         BlockPos c = start.getBoundingBox().getCenter();
         return new BlockPos(c.getX(), start.getBoundingBox().minY() + 7, c.getZ());
      } catch (RuntimeException e) {
         GlyphMagic.LOGGER.warn("Busca de estrutura falhou", e);
         return null;
      }
   }

   /** Procura o lugar mais proximo que ainda serve; se estiver longe demais, ergue um por perto. */
   public static CompoundTag seek(ServerPlayer p, Mage m, String place) {
      ServerLevel l = world(p.server, place);
      if (l == null) {
         return null;
      }

      CompoundTag last = m.tale.getCompound("margem");
      BlockPos from = p.level() == l ? p.blockPosition() : Margin.is(l) && !last.isEmpty() ? BlockPos.containing(last.getDouble("x"), 90.0, last.getDouble("z")) : l.getSharedSpawnPos();
      List<String> names = new ArrayList<>();
      if (place.equals("santuarios")) {
         int have = m.tale.getInt("selos");
         for (Rune r : Rune.ALL) {
            if ((have >> r.ordinal() & 1) == 0) {
               names.add(NAMES[Guardian.idOf(r)]);
            }
         }

         if (names.isEmpty()) {
            names.add("fogo");
         }
      } else {
         names.add(place);
      }

      boolean giant = List.of(com.avisnetwork.glyphmagic.world.InkItems.Chart.PLACES).contains(place);
      long[] used = m.tale.getLongArray("feitos");
      BlockPos best = null;
      for (int i = 0; i < (used.length > 0 && place.equals("farol") ? 7 : 1); i++) {
         BlockPos o = i == 0 ? from : from.offset((int)(Math.cos(i) * 420.0), 0, (int)(Math.sin(i) * 420.0));
         BlockPos q = locate(l, o, names, giant ? 26 : 3); // mais longe que isso seria recusado logo abaixo, e a busca trava o jogo
         if (q != null && java.util.Arrays.stream(used).noneMatch(u -> BlockPos.of(u).closerThan(q, 70.0)) && (best == null || flat(q, from) < flat(best, from))) {
            best = q;
         }
      }

      String name = names.get(p.getRandom().nextInt(names.size()));
      if (!giant && (best == null || flat(best, from) > 620.0)) {
         BlockPos at = build(l, from, name, Margin.is(l) ? 60 : 150, Margin.is(l) ? 190 : 230);
         best = at == null ? best : at;
      }

      return best == null ? null : PortalEntity.place(place, l.dimension(), Vec3.atBottomCenterOf(best), 0.0F);
   }

   private static double flat(BlockPos a, BlockPos b) {
      return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
   }

   /** Pelo numero do altar. */
   public static BlockPos build(ServerLevel l, BlockPos from, int rune, int near, int far) {
      return build(l, from, NAMES[rune], near, far);
   }

   /** Ergue uma estrutura num terreno bom e devolve onde ficou o centro (o altar, se tiver). */
   public static BlockPos build(ServerLevel l, BlockPos from, String name, int near, int far) {
      StructureTemplate t = l.getStructureManager().getOrCreate(GlyphMagic.id(name));
      if (t.getSize().getX() == 0) {
         GlyphMagic.LOGGER.error("Estrutura {} nao existe", name);
         return null;
      }

      int hx = t.getSize().getX() / 2, hz = t.getSize().getZ() / 2, half = Math.min(23, Math.max(hx, hz));
      boolean ink = Margin.is(l);
      BlockPos best = null;
      int flat = 9999;
      for (int i = 0; i < (ink ? 26 : 9) && flat > 4; i++) {
         double a = l.random.nextDouble() * Math.PI * 2.0, d = near + l.random.nextDouble() * Math.max(0, far - near);
         int x = from.getX() + (int)(Math.cos(a) * d), z = from.getZ() + (int)(Math.sin(a) * d);
         int lo = 999, hi = -999, mid = 0;
         boolean wet = false;
         for (int k = 0; k < 5; k++) {
            int qx = x + (k == 1 ? half : k == 2 ? -half : 0), qz = z + (k == 3 ? half : k == 4 ? -half : 0);
            l.getChunk(qx >> 4, qz >> 4);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, qx, qz);
            wet |= !l.getFluidState(new BlockPos(qx, y - 1, qz)).isEmpty();
            mid = k == 0 ? y : mid;
            lo = Math.min(lo, y);
            hi = Math.max(hi, y);
         }

         int score = hi - lo + (wet ? 40 : 0) + (ink && mid < Margin.SEA + 10 ? 200 : 0);
         if (score < flat) {
            flat = score;
            best = new BlockPos(x, ink ? Math.max(mid, Margin.SEA + 14) : (lo + hi) / 2, z);
         }
      }

      int floor = best.getY() - 1, top = floor + t.getSize().getY();
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      BlockState air = Blocks.AIR.defaultBlockState(), base = ink ? Things.SHALE.get().defaultBlockState() : Blocks.STONE.defaultBlockState();
      for (int x = -half; x <= half; x++) {
         for (int z = -half; z <= half; z++) {
            if (Math.hypot(x, z) <= half + 0.5) {
               for (int y = floor + 1; y < top; y++) {
                  q.set(best.getX() + x, y, best.getZ() + z);
                  if (!l.getBlockState(q).isAir()) {
                     l.setBlock(q, air, 2);
                  }
               }
            }
         }
      }

      BlockPos corner = new BlockPos(best.getX() - hx, floor - 4, best.getZ() - hz);
      t.placeInWorld(l, corner, corner, new StructurePlaceSettings(), l.random, 2);
      for (int x = -half; x <= half; x++) { // alicerce ate achar o chao
         for (int z = -half; z <= half; z++) {
            if (Math.hypot(x, z) <= half - 3) {
               for (int y = floor - 5; y > floor - (ink ? 9 : 16); y--) {
                  q.set(best.getX() + x, y, best.getZ() + z);
                  if (l.getBlockState(q).blocksMotion()) {
                     break;
                  }

                  l.setBlock(q, base, 2);
               }
            }
         }
      }

      return new BlockPos(best.getX(), floor + 3, best.getZ());
   }

   // ---- guardioes ----

   /** Alguem tocou o altar. */
   public static void altar(ServerPlayer p, BlockPos at, int rune) {
      ServerLevel l = p.serverLevel();
      if (!l.getEntitiesOfClass(Guardian.class, new AABB(at).inflate(48.0)).isEmpty()) {
         return;
      }

      Mage m = Mage.of(p);
      if (rune == Guardian.NULO && Margin.is(l)) { // a cela: aqui se conversa
         if (m.story && m.chapter == Tale.PRISON) {
            Net.toPlayer(p, "escolha", new CompoundTag());
         } else {
            say(p, m.story && m.chapter > Tale.PRISON ? "A cela está vazia. Faz um silêncio esquisito." : "Tem alguém aí dentro, mas ele não olha para nós. Ainda não é a hora.");
         }

         return;
      }

      if (m.story && rune == Guardian.EDITOR && m.chapter < Tale.EDITOR || m.story && rune == Guardian.SCRIBE && m.chapter < Tale.SCRIBE) {
         say(p, "Ainda não. A gente nem terminou o capítulo " + m.chapter + ".");
         return;
      }

      if (l.getDifficulty() == Difficulty.PEACEFUL) {
         say(p, "No modo pacífico os guardiões não acordam.");
         return;
      }

      if (p.isCreative()) {
         say(p, "No criativo ele só fica te olhando. Vai de sobrevivência se quiser briga.");
      }

      Guardian g = Things.GUARDIAN.get().create(l);
      Vec3 mid = Vec3.atBottomCenterOf(at);
      g.moveTo(mid.x, mid.y + 3.0, mid.z, 180.0F, 0.0F);
      g.setup(rune, at);
      l.addFreshEntity(g);
      int c1 = g.c1(), c2 = g.c2();
      new Fx(FxMsg.PILLAR, mid).size(2.0).p(22).color(c1, c2).life(40).send(l);
      new Fx(FxMsg.SHOCK, mid.add(0.0, 1.0, 0.0)).size(12.0).color(c1, c2).life(26).send(l);
      new Fx(FxMsg.SHAKE, mid).size(1.0).life(16).send(l);
      Fx.sound(l, mid, SoundEvents.WITHER_SPAWN, 0.6, Guardian.elemental(rune) ? 1.3 : 0.6);
      for (ServerPlayer o : l.players()) {
         if (o.distanceToSqr(mid) < 2500.0) {
            say(o, Tale.taunt(rune, false));
         }
      }
   }

   static void won(Guardian g, int rune) {
      ServerLevel l = (ServerLevel)g.level();
      Rune u = Guardian.runeOf(rune);
      boolean big = u == null;
      List<String> prizes = new ArrayList<>();
      for (Formula f : Formula.all()) {
         if (f.level() == 3 && (big || f.runes.contains(u))) {
            prizes.add(f.id);
         }
      }

      for (int i = 0; i < (big ? 6 : 2); i++) {
         g.spawnAtLocation(OrbItem.of(prizes.get(l.random.nextInt(prizes.size()))));
      }

      g.spawnAtLocation(new ItemStack(Things.RUNITA.get(), big ? 8 : 4));
      if (rune == Guardian.SCRIBE || rune == Guardian.EDITOR) {
         g.spawnAtLocation(new ItemStack(Things.SCRAP.get(), rune == Guardian.EDITOR ? 6 : 3));
         g.spawnAtLocation(new ItemStack(Things.ESTELITA.get(), 6));
      }

      for (ServerPlayer p : l.players()) {
         if (p.distanceToSqr(g) > 4900.0) {
            continue;
         }

         Mage m = Mage.of(p);
         m.unban(p);
         award(p, rune == Guardian.NULO ? "nulo" : rune == Guardian.SCRIBE ? "escriba" : rune == Guardian.EDITOR ? "revisor" : "guardiao");
         say(p, Tale.taunt(rune, true));
         m.gain(999.0);
         if (u != null) {
            int bit = 1 << u.ordinal();
            if ((m.tale.getInt("reliquias") & bit) == 0) {
               m.tale.putInt("reliquias", m.tale.getInt("reliquias") | bit);
               Siege.give(p, new ItemStack(Things.RELICS.get(u).get()));
               if (Integer.bitCount(m.tale.getInt("reliquias")) == Rune.ALL.length) {
                  award(p, "dez_reliquias");
               }
            } else {
               Siege.give(p, new ItemStack(Things.SEAL.get()));
            }

            if (m.story && (m.tale.getInt("selos") & bit) == 0) {
               m.tale.putInt("selos", m.tale.getInt("selos") | bit);
               if (progress(p, Tale.SEALS, 1) && m.chapter == Tale.SEALS) {
                  aim(p, m);
               }
            }
         } else if (rune == Guardian.SCRIBE) {
            progress(p, Tale.SCRIBE, 1);
         } else if (rune == Guardian.EDITOR) {
            progress(p, Tale.EDITOR, 1);
         }

         m.sync(p);
      }
   }

   static void warn(ServerPlayer p, String s) {
      Casting.say(p, s);
   }
}
