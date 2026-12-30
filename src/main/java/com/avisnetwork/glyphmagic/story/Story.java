package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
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
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/** Modo historia no servidor: capitulos, santuarios, guardioes e falas. */
public final class Story {
   private static final String[] NAMES = {"fogo", "gelo", "raio", "vento", "terra", "luz", "sombra", "arcano", "cidadela"};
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

   private static void chapter(ServerPlayer p, int c) {
      Mage m = Mage.of(p);
      m.chapter = c;
      m.goal = null;
      say(p, Tale.start(c));
      if (Tale.rune(c) != null || c == Tale.LAST) {
         m.goal = seek(p, c == Tale.LAST ? 8 : Tale.rune(c).ordinal());
      }

      m.sync(p);
      Fx.sound(p.serverLevel(), p.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6, 1.2);
   }

   public static void message(ServerPlayer p, CompoundTag d) {
      Mage m = Mage.of(p);
      switch (d.getString("a")) {
         case "comecar" -> {
            m.story = true;
            if (m.chapter == 0 || m.chapter >= Tale.END) {
               m.runes = 1 << Rune.FOGO.ordinal();
               m.mana = m.max();
               chapter(p, 1);
            } else {
               say(p, "Onde a gente parou mesmo? Ah, sim.");
               m.sync(p);
            }
         }
         case "livre" -> {
            m.story = false;
            m.sync(p);
            say(p, "Férias? Tá bom. As oito runas são suas. Eu espero aqui.");
         }
         case "caminho" -> {
            if (m.story && m.goal == null && (Tale.rune(m.chapter) != null || m.chapter == Tale.LAST)) {
               m.goal = seek(p, m.chapter == Tale.LAST ? 8 : Tale.rune(m.chapter).ordinal());
               m.sync(p);
            }

            say(p, "Me segura na mão e segue o fio de luz.");
         }
         default -> {
         }
      }
   }

   /** Chamado toda vez que o jogador conjura. */
   public static void cast(ServerPlayer p, Formula f) {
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

      if (m.found.size() >= 50) {
         award(p, "cinquenta");
      }

      if (m.found.size() >= 164) {
         award(p, "todas");
      }

      if (m.story && (m.chapter == 1 && f.id.equals("F") || m.chapter == 2 && f.id.equals("FF"))) {
         chapter(p, m.chapter + 1);
      }
   }

   public static void tick(MinecraftServer s) {
      if (++clock % 12 != 0) {
         return;
      }

      for (ServerPlayer p : s.getPlayerList().getPlayers()) {
         Mage m = Mage.of(p);
         if (m.story && m.goal != null && (p.getMainHandItem().is(Things.TOME.get()) || p.getOffhandItem().is(Things.TOME.get())) && m.goal.getString("dim").equals(p.level().dimension().location().toString())) {
            Vec3 to = new Vec3(m.goal.getDouble("x"), p.getY() + 1.0, m.goal.getDouble("z"));
            Vec3 d = to.subtract(p.position());
            if (d.horizontalDistance() > 18.0) {
               Vec3 a = p.getEyePosition().add(0.0, -0.7, 0.0).add(d.multiply(1.0, 0.0, 1.0).normalize().scale(1.6));
               new Fx(FxMsg.THREAD, a).to(a.add(d.multiply(1.0, 0.0, 1.0).normalize().scale(7.0))).size(0.09).color(0xFFCB4F, 0xFFF8DC).life(15).send(p.serverLevel());
            }
         }
      }
   }

   // ---- lugares ----

   /** Centro da estrutura mais proxima (ela pode nascer girada, entao vale a caixa dela), ou null. */
   public static BlockPos locate(ServerLevel l, BlockPos from, String name, int range) {
      try {
         var reg = l.registryAccess().registryOrThrow(Registries.STRUCTURE);
         Holder<Structure> h = reg.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, GlyphMagic.id(name)));
         Pair<BlockPos, Holder<Structure>> r = l.getChunkSource().getGenerator().findNearestMapStructure(l, HolderSet.direct(h), from, range, false);
         if (r == null) {
            return null;
         }

         var chunk = l.getChunk(r.getFirst().getX() >> 4, r.getFirst().getZ() >> 4, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_STARTS);
         var start = chunk.getStartForStructure(h.value());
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

   /** Procura o santuario mais proximo no mundo; se estiver longe demais, ergue um por perto. */
   static CompoundTag seek(ServerPlayer p, int rune) {
      ServerLevel l = p.server.overworld();
      BlockPos from = p.level() == l ? p.blockPosition() : l.getSharedSpawnPos();
      BlockPos near = locate(l, from, NAMES[rune], 26);
      if (near != null && Math.hypot(near.getX() - from.getX(), near.getZ() - from.getZ()) < 560.0) {
         return PortalEntity.place(NAMES[rune], l.dimension(), Vec3.atBottomCenterOf(near), 0.0F);
      }

      BlockPos at = build(l, from, rune, 150, 230);
      return at == null ? null : PortalEntity.place(NAMES[rune], l.dimension(), Vec3.atBottomCenterOf(at), 0.0F);
   }

   /** Ergue um santuario num terreno bom e devolve onde ficou o altar. */
   public static BlockPos build(ServerLevel l, BlockPos from, int rune, int near, int far) {
      int half = rune == 8 ? 23 : 12;
      StructureTemplate t = l.getStructureManager().getOrCreate(GlyphMagic.id(NAMES[rune]));
      if (t.getSize().getX() == 0) {
         GlyphMagic.LOGGER.error("Estrutura {} nao existe", NAMES[rune]);
         return null;
      }

      BlockPos best = null;
      int flat = 999;
      for (int i = 0; i < 9 && flat > 4; i++) {
         double a = l.random.nextDouble() * Math.PI * 2.0, d = near + l.random.nextDouble() * Math.max(0, far - near);
         int x = from.getX() + (int)(Math.cos(a) * d), z = from.getZ() + (int)(Math.sin(a) * d);
         int lo = 999, hi = -999;
         boolean wet = false;
         for (int k = 0; k < 5; k++) {
            int qx = x + (k == 1 ? half : k == 2 ? -half : 0), qz = z + (k == 3 ? half : k == 4 ? -half : 0);
            l.getChunk(qx >> 4, qz >> 4);
            int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, qx, qz);
            wet |= !l.getFluidState(new BlockPos(qx, y - 1, qz)).isEmpty();
            lo = Math.min(lo, y);
            hi = Math.max(hi, y);
         }

         int score = hi - lo + (wet ? 40 : 0);
         if (score < flat) {
            flat = score;
            best = new BlockPos(x, (lo + hi) / 2, z);
         }
      }

      int floor = best.getY() - 1, top = floor + t.getSize().getY();
      BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
      BlockState air = Blocks.AIR.defaultBlockState();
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

      BlockPos corner = new BlockPos(best.getX() - half, floor - 4, best.getZ() - half);
      t.placeInWorld(l, corner, corner, new StructurePlaceSettings(), l.random, 2);
      for (int x = -half; x <= half; x++) { // alicerce ate achar o chao
         for (int z = -half; z <= half; z++) {
            if (Math.hypot(x, z) <= half - 3) {
               for (int y = floor - 5; y > floor - 16; y--) {
                  q.set(best.getX() + x, y, best.getZ() + z);
                  if (l.getBlockState(q).blocksMotion()) {
                     break;
                  }

                  l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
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
      if (!l.getEntitiesOfClass(Guardian.class, new net.minecraft.world.phys.AABB(at).inflate(48.0)).isEmpty()) {
         return;
      }

      Mage m = Mage.of(p);
      if (m.story && rune == 8 && m.chapter < Tale.LAST) {
         say(p, "Ainda não. Sem as oito runas ele nem levanta da cadeira.");
         return;
      }

      if (l.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
         say(p, "No modo pacífico os guardiões não acordam.");
         return;
      }

      if (p.isCreative()) {
         say(p, "No criativo ele só fica te olhando. Vai de sobrevivência se quiser briga.");
      }

      Guardian g = Things.GUARDIAN.get().create(l);
      Vec3 mid = Vec3.atBottomCenterOf(at);
      g.setup(rune, at);
      g.moveTo(mid.x, mid.y + 3.0, mid.z, 180.0F, 0.0F);
      l.addFreshEntity(g);
      int c1 = rune == 8 ? 0xE0E0F0 : Rune.ALL[rune].c1, c2 = rune == 8 ? 0x7A35D6 : Rune.ALL[rune].c2;
      new Fx(FxMsg.PILLAR, mid).size(2.0).p(22).color(c1, c2).life(40).send(l);
      new Fx(FxMsg.SHOCK, mid.add(0.0, 1.0, 0.0)).size(12.0).color(c1, c2).life(26).send(l);
      new Fx(FxMsg.SHAKE, mid).size(1.0).life(16).send(l);
      Fx.sound(l, mid, SoundEvents.WITHER_SPAWN, 0.6, rune == 8 ? 0.6 : 1.3);
      for (ServerPlayer o : l.players()) {
         if (o.distanceToSqr(mid) < 2500.0) {
            say(o, Tale.taunt(rune, false));
         }
      }
   }

   static void won(Guardian g, int rune) {
      ServerLevel l = (ServerLevel)g.level();
      List<String> prizes = new ArrayList<>();
      for (Formula f : Formula.all()) {
         if (f.level() == 3 && (rune == 8 || f.runes.contains(Rune.ALL[rune]))) {
            prizes.add(f.id);
         }
      }

      for (int i = 0; i < (rune == 8 ? 8 : 3); i++) {
         g.spawnAtLocation(OrbItem.of(prizes.get(l.random.nextInt(prizes.size()))));
      }

      for (ServerPlayer p : l.players()) {
         if (p.distanceToSqr(g) > 4900.0) {
            continue;
         }

         Mage m = Mage.of(p);
         award(p, rune == 8 ? "nulo" : "guardiao");
         say(p, Tale.taunt(rune, true));
         m.mana = m.max();
         if (!m.story) {
            continue;
         }

         if (rune == 8) {
            if (m.chapter == Tale.LAST) {
               chapter(p, Tale.END);
            }

            continue;
         }

         boolean fresh = !m.knows(Rune.ALL[rune]);
         m.runes |= 1 << rune;
         if (fresh) {
            CompoundTag t = new CompoundTag();
            t.putInt("r", rune);
            Net.toPlayer(p, "runa", t);
         }

         // Se ja tinha pego essa fora de ordem, pula o capitulo.
         int c = m.chapter;
         while (Tale.rune(c) != null && m.knows(Tale.rune(c))) {
            c++;
         }

         if (c != m.chapter) {
            chapter(p, c);
         } else {
            m.sync(p);
         }
      }
   }
}
