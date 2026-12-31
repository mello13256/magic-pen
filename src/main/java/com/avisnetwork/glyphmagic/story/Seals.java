package com.avisnetwork.glyphmagic.story;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Regalia;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import com.avisnetwork.glyphmagic.world.SealBlocks;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Os tres selos: portas nas masmorras, tres mundos pequenos com uma arena no meio, e o trono do Rei. */
public final class Seals {
   public static final String[] IDS = {"caldeira", "fundo", "zenite"}, NAMES = {"A Caldeira", "O Fundo", "O Zênite"};
   @SuppressWarnings("unchecked")
   public static final ResourceKey<Level>[] KEYS = new ResourceKey[]{key(0), key(1), key(2)};
   /** Altura do piso de cada arena, e onde a gente chega: a arena fica em 0,0. */
   public static final int[] FLOOR = {72, 64, 120};
   public static final int ARRIVE = 66, HALF = 30;
   private static final Map<UUID, Wait> WAITING = new HashMap<>();

   private record Wait(ServerPlayer who, ServerLevel from, int seal, long since) {
   }

   private Seals() {
   }

   private static ResourceKey<Level> key(int i) {
      return ResourceKey.create(Registries.DIMENSION, GlyphMagic.id(IDS[i]));
   }

   /** Que selo e este mundo, ou -1. */
   public static int of(Level l) {
      for (int i = 0; i < 3; i++) {
         if (l.dimension() == KEYS[i]) {
            return i;
         }
      }

      return -1;
   }

   private static Item keyItem(int i) {
      return (i == 0 ? Things.KEY_CALDEIRA : i == 1 ? Things.KEY_FUNDO : Things.KEY_ZENITE).get();
   }

   private static Item shard(int i) {
      return (i == 0 ? Things.PART_CALDEIRA : i == 1 ? Things.PART_FUNDO : Things.PART_ZENITE).get();
   }

   // ---- portas ----

   public static void knock(ServerPlayer p, BlockPos at, BlockState s) {
      ServerLevel l = p.serverLevel();
      int seal = s.getValue(SealBlocks.Door.SEAL), here = of(l);
      Mage m = Mage.of(p);
      if (here >= 0) { // do lado de dentro, a porta leva de volta
         CompoundTag back = m.tale.getCompound("selo_de_onde");
         ServerLevel over = p.server.overworld();
         PortalEntity.open(p, back.isEmpty() ? PortalEntity.place("Mundo", Level.OVERWORLD, Vec3.atBottomCenterOf(over.getSharedSpawnPos()), 0) : back);
         return;
      }

      if (!s.getValue(SealBlocks.Door.OPEN)) {
         ItemStack k = find(p, keyItem(seal));
         if (k == null && !p.isCreative()) {
            Casting.say(p, "§7A porta do selo está trancada. A chave está em algum baú desta masmorra");
            Fx.sound(l, Vec3.atCenterOf(at), SoundEvents.CHEST_LOCKED, 1.0, 0.7);
            return;
         }

         if (k != null && !p.isCreative()) {
            k.shrink(1);
         }

         unlock(l, at, s);
      }

      m.tale.put("selo_de_onde", PortalEntity.place("De volta", l.dimension(), p.position(), p.getYRot() + 180.0F));
      m.save(p);
      if (built(p.server.getLevel(KEYS[seal]))) {
         go(p, seal);
      } else {
         WAITING.put(p.getUUID(), new Wait(p, l, seal, p.server.overworld().getGameTime()));
         Casting.say(p, "§aO selo está se abrindo...");
      }
   }

   private static ItemStack find(ServerPlayer p, Item i) {
      for (int k = 0; k < p.getInventory().getContainerSize(); k++) {
         if (p.getInventory().getItem(k).is(i)) {
            return p.getInventory().getItem(k);
         }
      }

      return null;
   }

   /** Todos os blocos encostados viram porta aberta. */
   private static void unlock(ServerLevel l, BlockPos at, BlockState s) {
      List<BlockPos> todo = new ArrayList<>(List.of(at));
      BlockState open = s.setValue(SealBlocks.Door.OPEN, true);
      for (int i = 0; i < todo.size() && i < 200; i++) {
         BlockPos q = todo.get(i);
         if (l.getBlockState(q).is(Things.SEAL_DOOR.get()) && !l.getBlockState(q).getValue(SealBlocks.Door.OPEN)) {
            l.setBlock(q, open, 3);
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
               todo.add(q.relative(d));
            }
         }
      }

      Vec3 c = Vec3.atCenterOf(at);
      new Fx(FxMsg.SHOCK, c).size(9).color(Regalia.GREEN, Regalia.PALE).life(24).send(l);
      new Fx(FxMsg.BURST, c).size(2.4).p(7).color(Regalia.GREEN, Regalia.PALE).life(30).send(l);
      Fx.sound(l, c, SoundEvents.END_PORTAL_SPAWN, 1.0, 0.8);
      Fx.sound(l, c, SoundEvents.CHAIN_BREAK, 2.0, 0.6);
   }

   private static void go(ServerPlayer p, int seal) {
      PortalEntity.open(p, PortalEntity.place(NAMES[seal], KEYS[seal], new Vec3(0.5, FLOOR[seal] + 1, ARRIVE + 0.5), 180.0F));
   }

   // ---- a arena ----

   private static boolean built(ServerLevel l) {
      return l != null && l.getChunkSource().getChunkNow(0, 0) != null && l.getBlockState(new BlockPos(0, FLOOR[of(l)] + 1, 0)).is(Things.THRONE.get());
   }

   private static boolean loaded(ServerLevel l) {
      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 5; z++) {
            if (l.getChunkSource().getChunkNow(x, z) == null) {
               return false;
            }
         }
      }

      return true;
   }

   private static void ticket(ServerLevel l) {
      for (int z : new int[]{0, 3}) {
         ChunkPos c = new ChunkPos(0, z);
         l.getChunkSource().addRegionTicket(TicketType.PORTAL, c, 5, c.getWorldPosition());
      }
   }

   /** Assenta a arena no meio do selo, em cima do relevo que tiver. */
   public static boolean raise(ServerLevel l) {
      int i = of(l);
      if (built(l)) {
         return true;
      }

      StructureTemplate t = l.getStructureManager().getOrCreate(GlyphMagic.id("arena_" + IDS[i]));
      if (t.getSize().getX() == 0) {
         GlyphMagic.LOGGER.error("Arena {} nao existe", IDS[i]);
         return false;
      }

      BlockPos corner = new BlockPos(-HALF, FLOOR[i] - 12, -HALF);
      t.placeInWorld(l, corner, corner, new StructurePlaceSettings().setKnownShape(true), l.random, 2 | 16);
      return true;
   }

   /** No Zenite nao tem chao: quem cai e devolvido a chegada, com um susto. */
   private static void rescue(MinecraftServer s) {
      ServerLevel l = s.getLevel(KEYS[2]);
      if (l == null || s.getTickCount() % 5 != 0) {
         return;
      }

      for (ServerPlayer p : new ArrayList<>(l.players())) {
         if (p.getY() < 46 && !p.isSpectator() && built(l)) {
            p.teleportTo(l, 0.5, FLOOR[2] + 1, ARRIVE - 2.5, 180, 0);
            p.fallDistance = 0;
            p.hurt(l.damageSources().fall(), 5);
            Casting.say(p, "§dO vidro do céu te segurou. Doeu, mas segurou");
            Fx.sound(l, p.position(), SoundEvents.GLASS_BREAK, 1.4, 0.8);
         }
      }
   }

   static void tick(MinecraftServer s) {
      rescue(s);
      if (WAITING.isEmpty()) {
         return;
      }

      long now = s.overworld().getGameTime();
      for (Wait w : new ArrayList<>(WAITING.values())) {
         ServerPlayer p = w.who;
         ServerLevel l = s.getLevel(KEYS[w.seal]);
         if (p.isRemoved() || !p.isAlive() || p.level() != w.from || l == null || now - w.since > 2400L) {
            WAITING.remove(p.getUUID());
            continue;
         }

         if ((now - w.since) % 100L == 0L) {
            ticket(l);
         }

         if (now % 8L == 0L) {
            new Fx(FxMsg.BURST, p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(3)).add(0, 1.6, 0)).size(0.3).p(7).color(Regalia.GREEN, Regalia.PALE).life(14).send(p.serverLevel());
         }

         if (loaded(l) && raise(l)) {
            WAITING.remove(p.getUUID());
            go(p, w.seal);
         }
      }
   }

   static void clear() {
      WAITING.clear();
   }

   // ---- os chefes ----

   private static final String[][] CALL = {
      {"A fornalha acende sozinha. Morvane se levanta!"},
      {"Alguma coisa enorme nada onde não tem água."},
      {"Os cacos se juntam. Serafel abre as asas."},
      {"A armadura vazia vira o rosto para você.", "\"Então são vocês que leram até aqui.\""}
   };

   public static void wake(ServerPlayer p, BlockPos at, int boss) {
      ServerLevel l = p.serverLevel();
      if (!l.getEntitiesOfClass(Titan.class, new AABB(at).inflate(70.0), Titan::isAlive).isEmpty()) {
         return;
      }

      if (l.getDifficulty() == Difficulty.PEACEFUL) {
         Story.say(p, "No modo pacífico ninguém acorda. Nem eu, se pudesse.");
         return;
      }

      if (boss == Titan.REI && !p.isCreative()) {
         List<ItemStack> parts = new ArrayList<>();
         for (int i = 0; i < 3; i++) {
            ItemStack s = find(p, shard(i));
            if (s != null) {
               parts.add(s);
            }
         }

         if (parts.size() < 3) {
            Story.say(p, "O trono tem três encaixes, e a gente trouxe " + (parts.isEmpty() ? "nenhum pedaço" : parts.size() == 1 ? "um só" : "dois") + ". Cada chefe de selo guarda um.");
            return;
         }

         parts.forEach(s -> s.shrink(1));
      }

      summon(l, at, boss);
      for (ServerPlayer o : l.players()) {
         if (o.distanceToSqr(Vec3.atCenterOf(at)) < 6400.0) {
            Story.say(o, CALL[boss]);
         }
      }
   }

   public static Titan summon(ServerLevel l, BlockPos at, int boss) {
      Titan t = (boss == 0 ? Things.MORVANE : boss == 1 ? Things.NACAR : boss == 2 ? Things.SERAFEL : Things.REI).get().create(l);
      Vec3 c = Vec3.atBottomCenterOf(at);
      double up = boss == 1 ? 7 : boss == 2 ? 6 : 1;
      t.moveTo(c.x, c.y + up, c.z - (boss == 3 ? 0 : 5), 0, 0);
      t.setup(at);
      l.addFreshEntity(t);
      new Fx(FxMsg.PILLAR, c).size(3).p(30).color(t.c1(), t.c2()).life(50).send(l);
      new Fx(FxMsg.SHAKE, c).size(1.2).life(20).send(l);
      Fx.sound(l, c, SoundEvents.WITHER_SPAWN, 1.0, 0.7);
      return t;
   }

   static void fell(Titan t, ServerLevel l, BlockPos home) {
      int k = t.kind();
      t.spawnAtLocation(new ItemStack(k == 0 ? Things.SLAG_CORE.get() : k == 1 ? Things.PEARL.get() : k == 2 ? Things.PRISM.get() : Things.VERDETE.get(), k == 3 ? 6 : 8));
      t.spawnAtLocation(new ItemStack(Things.SCRAP.get(), k == 3 ? 8 : 4));
      for (int i = 0; i < (k == 3 ? 6 : 3); i++) {
         t.spawnAtLocation(Siege.orb(l.random, 3));
      }

      for (ServerPlayer p : l.players()) {
         if (p.distanceToSqr(t) > 8100.0) {
            continue;
         }

         Mage m = Mage.of(p);
         m.gain(999.0);
         int had = m.tale.getInt("titas");
         boolean first = (had >> k & 1) == 0;
         m.tale.putInt("titas", had | 1 << k);
         if (k < 3) {
            Siege.give(p, new ItemStack(shard(k)));
            if (first) {
               Siege.give(p, new ItemStack((k == 0 ? Things.HAMMER : k == 1 ? Things.HARPOON : Things.BOW).get()));
            } else {
               Siege.give(p, new ItemStack(Things.SEAL.get(), 2));
            }
         } else if (m.seal == null && find(p, Things.AMULET.get()) == null && Regalia.flying() == 0) {
            Siege.give(p, new ItemStack(Things.AMULET.get()));
         } else {
            Siege.give(p, new ItemStack(Items.NETHERITE_INGOT, 2));
         }

         Story.award(p, new String[]{"morvane", "nacar", "serafel", "rei"}[k]);
         Story.say(p, Tale.fallen(k));
         Story.sealed(p, k);
      }
   }
}
