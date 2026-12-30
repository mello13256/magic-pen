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
      return System.identityHashCode(level) + "/" + pos.m_121878_();
   }

   public static boolean mayChange(ServerLevel level, BlockPos pos, ServerPlayer player) {
      if (Mc.inWorldBounds(level, pos) && level.m_7966_(player, pos)) {
         BlockState state = level.m_8055_(pos);
         if (Mc.hasBlockEntity(state)) {
            return false;
         } else {
            return state.m_60800_(level, pos) < 0.0F ? false : state.m_60795_() || Platform.get().mayBreak(level, pos, state, player);
         }
      } else {
         return false;
      }
   }

   public static boolean change(ServerLevel level, BlockPos pos, BlockState to, ServerPlayer player, boolean permanent, int revertTicks, int[] budget) {
      if (budget[0] <= 0) {
         return false;
      }

      BlockState from = level.m_8055_(pos);
      if (from == to) {
         return false;
      }

      if (!mayChange(level, pos, player)) {
         return false;
      }

      if (Mc.hasBlockEntity(to) && !permanent) {
         return false;
      }

      pos = pos.m_7949_();
      if (!level.m_7731_(pos, to, 3)) {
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
         long at = level.m_46467_() + Math.max(1, revertTicks);
         if (old != null) {
            old.placed = level.m_8055_(pos);
            old.revertAt = Math.max(old.revertAt, at);
         } else {
            PENDING.put(k, new SpellBlocks.Change(level, pos, from, level.m_8055_(pos), at));
         }

         return true;
      }
   }

   public static void tick() {
      if (!PENDING.isEmpty()) {
         Iterator<SpellBlocks.Change> it = PENDING.values().iterator();

         while (it.hasNext()) {
            SpellBlocks.Change c = (SpellBlocks.Change)it.next();
            if (!c.placed.m_60795_() && c.level.m_46749_(c.pos)) {
               BlockState now = c.level.m_8055_(c.pos);
               if (now.m_60734_() != c.placed.m_60734_()) {
                  it.remove();
                  sweepDrops(c.level, c.pos);
                  if (now.m_60795_()) {
                     try {
                        c.level.m_7731_(c.pos, c.original, 3);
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
               if (c.level.m_46467_() >= c.revertAt) {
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
         BlockState now = c.level.m_8055_(c.pos);
         if (now == c.placed || now.m_60734_() == c.placed.m_60734_() || c.placed.m_60795_() && now.m_60734_() == Blocks.f_50083_) {
            c.level.m_7731_(c.pos, c.original, 3);
         }
      } catch (RuntimeException e) {
         GlyphMagic.LOGGER.warn("Could not put back a block changed by a spell at {}: {}", c.pos, e.toString());
      }
   }

   private static void sweepDrops(ServerLevel level, BlockPos pos) {
      AABB box = new AABB(
         pos.m_123341_() - 0.75, pos.m_123342_() - 0.75, pos.m_123343_() - 0.75, pos.m_123341_() + 1.75, pos.m_123342_() + 1.75, pos.m_123343_() + 1.75
      );

      for (ItemEntity item : level.m_6443_(ItemEntity.class, box, e -> e.f_19797_ < 5)) {
         item.m_146870_();
      }

      for (ExperienceOrb orb : level.m_6443_(ExperienceOrb.class, box, e -> e.f_19797_ < 5)) {
         orb.m_146870_();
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
