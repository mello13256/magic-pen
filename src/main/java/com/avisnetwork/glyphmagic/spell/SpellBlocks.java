package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.platform.Platform;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class SpellBlocks {
   private static final Map<String, SpellBlocks.Change> PENDING = new LinkedHashMap();
   private static int ticks;

   private SpellBlocks() {
   }

   private static String key(ServerLevel level, BlockPos pos) {
      return System.identityHashCode(level) + "/" + pos.asLong();
   }

   public static boolean mayChange(ServerLevel level, BlockPos pos, ServerPlayer player) {
      if (Mc.inWorldBounds(level, pos) && level.mayInteract(player, pos)) {
         BlockState state = level.getBlockState(pos);
         if (Mc.hasBlockEntity(state)) {
            return false;
         } else {
            return state.getDestroySpeed(level, pos) < 0.0F ? false : state.isAir() || Platform.get().mayBreak(level, pos, state, player);
         }
      } else {
         return false;
      }
   }

   public static boolean change(ServerLevel level, BlockPos pos, BlockState to, ServerPlayer player, boolean permanent, int revertTicks, int[] budget) {
      if (budget[0] <= 0) {
         return false;
      }

      BlockState from = level.getBlockState(pos);
      if (from == to) {
         return false;
      }

      if (!mayChange(level, pos, player)) {
         return false;
      }

      if (Mc.hasBlockEntity(to) && !permanent) {
         return false;
      }

      pos = pos.immutable();
      if (!level.setBlock(pos, to, 3)) {
         return false;
      }

      budget[0]--;
      String k = key(level, pos);
      SpellBlocks.Change old = (SpellBlocks.Change)PENDING.get(k);
      if (permanent) {
         if (old != null) {
            PENDING.remove(k);
         }

         return true;
      } else {
         long at = level.getGameTime() + Math.max(1, revertTicks);
         if (old != null) {
            old.placed = level.getBlockState(pos);
            old.revertAt = Math.max(old.revertAt, at);
         } else {
            PENDING.put(k, new SpellBlocks.Change(level, pos, from, level.getBlockState(pos), at));
         }

         return true;
      }
   }

   public static void tick() {
      if (!PENDING.isEmpty()) {
         Iterator<SpellBlocks.Change> it = PENDING.values().iterator();

         while (it.hasNext()) {
            SpellBlocks.Change c = (SpellBlocks.Change)it.next();
            if (!c.placed.isAir() && c.level.isLoaded(c.pos)) {
               BlockState now = c.level.getBlockState(c.pos);
               if (now.getBlock() != c.placed.getBlock()) {
                  it.remove();
                  sweepDrops(c.level, c.pos);
                  if (now.isAir()) {
                     try {
                        c.level.setBlock(c.pos, c.original, 3);
                     } catch (RuntimeException var4) {
                     }
                  }
               }
            }
         }

         if (!PENDING.isEmpty() && ++ticks % 10 == 0) {
            List<SpellBlocks.Change> due = new ArrayList();
            Iterator<SpellBlocks.Change> itx = PENDING.values().iterator();

            while (itx.hasNext()) {
               SpellBlocks.Change c = (SpellBlocks.Change)itx.next();
               if (c.level.getGameTime() >= c.revertAt) {
                  due.add(c);
                  itx.remove();
               }
            }

            for (SpellBlocks.Change c : due) {
               revert(c);
            }
         }
      }
   }

   private static void revert(SpellBlocks.Change c) {
      try {
         BlockState now = c.level.getBlockState(c.pos);
         if (now == c.placed || now.getBlock() == c.placed.getBlock() || c.placed.isAir() && now.getBlock() == Blocks.FIRE) {
            c.level.setBlock(c.pos, c.original, 3);
         }
      } catch (RuntimeException e) {
         GlyphMagic.LOGGER.warn("Could not put back a block changed by a spell at {}: {}", c.pos, e.toString());
      }
   }

   private static void sweepDrops(ServerLevel level, BlockPos pos) {
      AABB box = new AABB(
         pos.getX() - 0.75, pos.getY() - 0.75, pos.getZ() - 0.75, pos.getX() + 1.75, pos.getY() + 1.75, pos.getZ() + 1.75
      );

      for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box, e -> e.tickCount < 5)) {
         item.discard();
      }

      for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, box, e -> e.tickCount < 5)) {
         orb.discard();
      }
   }

   public static void revertAll() {
      List<SpellBlocks.Change> all = new ArrayList(PENDING.values());
      PENDING.clear();

      for (SpellBlocks.Change c : all) {
         revert(c);
      }
   }

   public static void clear() {
      PENDING.clear();
   }

   private static final class Change {
      final ServerLevel level;
      final BlockPos pos;
      final BlockState original;
      BlockState placed;
      long revertAt;

      Change(ServerLevel level, BlockPos pos, BlockState original, BlockState placed, long revertAt) {
         this.level = level;
         this.pos = pos;
         this.original = original;
         this.placed = placed;
         this.revertAt = revertAt;
      }
   }
}
