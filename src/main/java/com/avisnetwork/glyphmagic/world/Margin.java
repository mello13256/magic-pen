package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.magic.Mage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** A Margem: ilhas de papel sobre um mar de tinta, onde vai parar tudo o que foi apagado do mundo. */
public final class Margin {
   public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, GlyphMagic.id("margem"));
   public static final int SEA = 40;

   private Margin() {
   }

   public static boolean is(Level l) {
      return l.dimension() == KEY;
   }

   /** Abre a passagem de ida ou de volta na frente do jogador. */
   public static boolean open(ServerPlayer p) {
      Mage m = Mage.of(p);
      if (is(p.level())) {
         m.tale.put("margem", PortalEntity.place("A Margem", KEY, p.position(), p.getYRot() + 180.0F)); // volta para onde parou
         net.minecraft.nbt.CompoundTag back = m.tale.getCompound("volta");
         ServerLevel over = p.server.overworld();
         Vec3 spawn = Vec3.atBottomCenterOf(p.getRespawnPosition() != null && p.getRespawnDimension() == Level.OVERWORLD ? p.getRespawnPosition() : over.getSharedSpawnPos());
         PortalEntity.open(p, back.isEmpty() ? PortalEntity.place("Mundo", Level.OVERWORLD, spawn, 0.0F) : back);
         return true;
      }

      ServerLevel l = p.server.getLevel(KEY);
      if (l == null) {
         com.avisnetwork.glyphmagic.magic.Casting.say(p, "§cA Margem não existe neste mundo");
         return false;
      }

      m.tale.put("volta", PortalEntity.place("De volta", p.level().dimension(), p.position(), p.getYRot() + 180.0F));
      net.minecraft.nbt.CompoundTag last = m.tale.getCompound("margem");
      Vec3 at = last.isEmpty() ? Vec3.atBottomCenterOf(guess(l, new BlockPos(p.getBlockX() / 4, 0, p.getBlockZ() / 4), 240)) : new Vec3(last.getDouble("x"), last.getDouble("y"), last.getDouble("z"));
      m.tale.put("margem", PortalEntity.place("A Margem", KEY, at, 0.0F));
      m.sync(p);
      net.minecraft.nbt.CompoundTag to = PortalEntity.place("A Margem", KEY, at, 0.0F);
      to.putBoolean("novo", last.isEmpty());
      PortalEntity.open(p, to);
      return true;
   }

   private interface Ground {
      int at(int x, int z);
   }

   /** So pela conta do relevo, sem gerar terreno nenhum: gerar para procurar travava o jogo por segundos. */
   private static BlockPos guess(ServerLevel l, BlockPos from, int range) {
      var g = l.getChunkSource().getGenerator();
      var r = l.getChunkSource().randomState();
      java.util.Map<Long, Integer> seen = new java.util.HashMap<>();
      BlockPos p = search((x, z) -> seen.computeIfAbsent(net.minecraft.world.level.ChunkPos.asLong(x, z), k -> g.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, l, r)), from, range, 12);
      return p != null ? p : new BlockPos(from.getX(), SEA + 25, from.getZ());
   }

   /** Com o terreno ja carregado, acerta o lugar previsto: sem arvore na cara nem degrau na saida. */
   static Vec3 settle(ServerLevel l, Vec3 at) {
      BlockPos p = BlockPos.containing(at);
      BlockPos q = search((x, z) -> l.getChunkSource().getChunkNow(x >> 4, z >> 4) == null ? -99 : l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), p, 24, 3);
      return Vec3.atBottomCenterOf(q != null ? q : land(l, p, 0));
   }

   /** Procura chao firme em espiral; se so tiver tinta, faz uma jangada de pedra. */
   public static BlockPos land(ServerLevel l, BlockPos from, int range) {
      BlockPos found = search((x, z) -> height(l, x, z), from, range, 12);
      if (found != null) {
         return found;
      }

      BlockState s = Things.SHALE.get().defaultBlockState();
      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            if (Math.hypot(x, z) < 4.5) {
               l.setBlockAndUpdate(new BlockPos(from.getX() + x, SEA + 24, from.getZ() + z), s);
               for (int y = 1; y < 5; y++) {
                  l.setBlockAndUpdate(new BlockPos(from.getX() + x, SEA + 24 + y, from.getZ() + z), Blocks.AIR.defaultBlockState());
               }
            }
         }
      }

      return new BlockPos(from.getX(), SEA + 25, from.getZ());
   }

   private static BlockPos search(Ground g, BlockPos from, int range, int step) {
      for (int r = 0; r <= range; r += step) {
         int n = r == 0 ? 1 : Math.max(6, r / 6);
         for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0 * i / n + r;
            int x = from.getX() + (int)(Math.cos(a) * r), z = from.getZ() + (int)(Math.sin(a) * r);
            int y = g.at(x, z);
            if (y > SEA + 8 && Math.abs(y - g.at(x + 3, z + 3)) < 4 && Math.abs(y - g.at(x - 3, z - 3)) < 4 && g.at(x, z + 1) == y && Math.abs(g.at(x, z + 2) - y) < 2 && g.at(x + 1, z) <= y + 1 && g.at(x - 1, z) <= y + 1 && ahead(g, x, z, y)) {
               return new BlockPos(x, y, z);
            }
         }
      }

      return null;
   }

   /** Quem atravessa chega andando: precisa de uns passos de chao pela frente. */
   private static boolean ahead(Ground g, int x, int z, int y) {
      for (int i = 3; i <= 8; i++) {
         if (Math.abs(g.at(x, z + i) - y) > 3) {
            return false;
         }
      }

      return true;
   }

   public static int height(ServerLevel l, int x, int z) {
      l.getChunk(x >> 4, z >> 4);
      return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
   }
}
