package com.avisnetwork.glyphmagic.magic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Pedacos de bloco so de enfeite: a mao de pedra, os espinhos e o entulho do buraco negro. */
public final class Debris {
   /** Tudo com esta marca some ao recarregar o mundo. */
   public static final String TAG = "glyphmagic_fx";
   private static final float[][] FIST = {
      // x, y, z, tamanho — antebraco, palma, dedos dobrados e polegar
      {0, -0.6F, 0, 1.1F}, {0, 0.4F, 0, 1.1F},
      {-0.85F, 1.4F, -0.4F, 0.9F}, {0, 1.4F, -0.4F, 0.9F}, {0.85F, 1.4F, -0.4F, 0.9F},
      {-0.85F, 1.4F, 0.4F, 0.9F}, {0, 1.4F, 0.4F, 0.9F}, {0.85F, 1.4F, 0.4F, 0.9F},
      {-0.85F, 2.2F, -0.4F, 0.9F}, {0, 2.3F, -0.4F, 0.9F}, {0.85F, 2.2F, -0.4F, 0.9F},
      {-0.95F, 2.2F, 0.5F, 0.62F}, {-0.32F, 2.35F, 0.5F, 0.62F}, {0.32F, 2.35F, 0.5F, 0.62F}, {0.95F, 2.2F, 0.5F, 0.62F},
      {-0.95F, 1.7F, 0.95F, 0.58F}, {-0.32F, 1.8F, 0.95F, 0.58F}, {0.32F, 1.8F, 0.95F, 0.58F}, {0.95F, 1.7F, 0.95F, 0.58F},
      {1.35F, 1.5F, 0.7F, 0.6F}, {0.8F, 1.35F, 1.2F, 0.55F}
   };

   private Debris() {
   }

   private static ListTag floats(float... v) {
      ListTag l = new ListTag();
      for (float f : v) {
         l.add(FloatTag.valueOf(f));
      }

      return l;
   }

   private static CompoundTag shape(float x, float y, float z, float size) {
      CompoundTag t = new CompoundTag();
      t.put("translation", floats(x - size / 2.0F, y, z - size / 2.0F));
      t.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
      t.put("scale", floats(size, size, size));
      t.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
      return t;
   }

   private static Display.BlockDisplay spawn(ServerLevel level, Vec3 at, BlockState s, float yaw, CompoundTag shape) {
      Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(level);
      if (d == null) {
         return null;
      }

      CompoundTag t = d.saveWithoutId(new CompoundTag());
      t.put("block_state", NbtUtils.writeBlockState(s));
      t.put("transformation", shape);
      d.load(t);
      d.moveTo(at.x, at.y, at.z, yaw, 0.0F);
      d.addTag(TAG);
      level.addFreshEntity(d);
      return d;
   }

   private static void glide(Display.BlockDisplay d, CompoundTag shape, int ticks) {
      if (d != null && d.isAlive()) {
         CompoundTag t = d.saveWithoutId(new CompoundTag());
         t.put("transformation", shape);
         t.putInt("interpolation_duration", ticks);
         t.putInt("start_interpolation", 0);
         d.load(t);
      }
   }

   private static void dust(ServerLevel level, Vec3 at, BlockState s, int n, double spread) {
      level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), at.x, at.y + 0.2, at.z, n, spread, 0.2, spread, 0.2);
   }

   static void fist(ServerLevel level, Vec3 at, BlockState s, float yaw) {
      List<Display.BlockDisplay> parts = new ArrayList<>();
      for (float[] f : FIST) {
         parts.add(spawn(level, at, s, yaw, shape(f[0], f[1] - 4.0F, f[2], f[3])));
      }

      dust(level, at, s, 60, 1.0);
      MagicEngine.later(2, () -> move(parts, 0.3F, 4));
      MagicEngine.later(20, () -> move(parts, -4.0F, 12));
      MagicEngine.later(34, () -> parts.forEach(Debris::remove));
   }

   private static void move(List<Display.BlockDisplay> parts, float dy, int ticks) {
      for (int i = 0; i < parts.size(); i++) {
         float[] f = FIST[i];
         glide(parts.get(i), shape(f[0], f[1] + dy, f[2], f[3]), ticks);
      }
   }

   static void spike(ServerLevel level, Vec3 at, BlockState s) {
      float[][] steps = {{0.0F, 0.0F, 0.0F, 0.9F}, {0.05F, 0.8F, 0.05F, 0.62F}, {0.0F, 1.35F, 0.0F, 0.36F}};
      List<Display.BlockDisplay> parts = new ArrayList<>();
      for (float[] f : steps) {
         parts.add(spawn(level, at, s, level.random.nextFloat() * 360.0F, shape(f[0], f[1] - 2.0F, f[2], f[3])));
      }

      dust(level, at, s, 20, 0.4);
      MagicEngine.later(1, () -> {
         for (int i = 0; i < steps.length; i++) {
            glide(parts.get(i), shape(steps[i][0], steps[i][1], steps[i][2], steps[i][3]), 3);
         }
      });
      MagicEngine.later(26, () -> parts.forEach(Debris::remove));
   }

   /** Um bloco arrancado voa ate o centro e some la dentro. */
   static void fly(ServerLevel level, BlockPos from, BlockState s, Vec3 to) {
      Vec3 at = Vec3.atCenterOf(from);
      Display.BlockDisplay d = spawn(level, at, s, 0.0F, shape(0.0F, -0.45F, 0.0F, 0.9F));
      Vec3 way = to.subtract(at);
      MagicEngine.later(1, () -> glide(d, shape((float)way.x, (float)way.y, (float)way.z, 0.12F), 14));
      MagicEngine.later(16, () -> remove(d));
      dust(level, at, s, 6, 0.3);
   }

   private static void remove(Display.BlockDisplay d) {
      if (d != null) {
         d.discard();
      }
   }
}
