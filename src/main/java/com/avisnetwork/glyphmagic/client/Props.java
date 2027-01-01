package com.avisnetwork.glyphmagic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Os objetos gigantes das Obras, montados com blocos esticados. A frente e +z, o chao e y = 0. Os numeros batem com magic/Obras. */
final class Props {
   private static final int GLOW = 0xF000F0;
   private static PoseStack pose;
   private static MultiBufferSource src;
   private static int light;

   private Props() {
   }

   private static double ease(double v) {
      double k = Math.max(0, Math.min(1, v));
      return 1 - Math.pow(1 - k, 3);
   }

   /** Caixa: centro e tamanho de cada lado. */
   private static void b(Block s, double x, double y, double z, double w, double h, double d) {
      b(s, x, y, z, w, h, d, light);
   }

   private static void b(Block s, double x, double y, double z, double w, double h, double d, int lit) {
      pose.pushPose();
      pose.translate(x - w / 2, y - h / 2, z - d / 2);
      pose.scale((float)w, (float)h, (float)d);
      BlockState st = s.defaultBlockState();
      Minecraft.getInstance().getBlockRenderer().renderSingleBlock(st, pose, src, lit, OverlayTexture.NO_OVERLAY);
      pose.popPose();
   }

   private static void push(double x, double y, double z) {
      pose.pushPose();
      pose.translate(x, y, z);
   }

   private static void rx(double a) {
      pose.mulPose(Axis.XP.rotationDegrees((float)a));
   }

   private static void ry(double a) {
      pose.mulPose(Axis.YP.rotationDegrees((float)a));
   }

   private static void rz(double a) {
      pose.mulPose(Axis.ZP.rotationDegrees((float)a));
   }

   static void draw(int what, PoseStack p, MultiBufferSource s, double age, double left, int lit, double seed) {
      pose = p;
      src = s;
      light = lit;
      if (what > 20) {
         die(what - 20, age, left);
      } else if (what >= 10) {
         piece((what - 10) % 5, what >= 15, age, left);
      } else {
         switch (what) {
            case 0 -> anvil(age, left);
            case 1 -> jaws(age, left);
            case 2 -> tree(age, left);
            case 3 -> anchor(age, left);
            case 4 -> scythe(age, left);
            case 5 -> ship(age, left);
            case 6 -> bell(age, left);
            case 7 -> mammoth(age, left, seed);
            case 8 -> bumper(age, left, seed);
            default -> board(age, left);
         }
      }

      pose = null;
      src = null;
   }

   /** Cai do ceu e encosta no chao na idade dada. */
   private static double fall(double age, double at, double from) {
      double q = Math.min(1, age / at);
      return from * (1 - q * q);
   }

   private static void shrink(double left, double ticks) {
      float k = (float)Math.max(0.001, Math.min(1, left / ticks));
      pose.scale(k, k, k);
   }

   private static void anvil(double age, double left) {
      shrink(left, 8);
      boolean hot = age > 30 && age < 48 || age > 66;
      Block steel = Blocks.NETHERITE_BLOCK, iron = Blocks.POLISHED_DEEPSLATE;
      push(0, fall(age, 8, 20), 0);
      b(iron, 0, 0.35, 0, 3.4, 0.7, 2.6);
      b(steel, 0, 0.9, 0, 2.6, 0.5, 1.9);
      b(iron, 0, 1.5, 0, 1.5, 0.9, 1.2);
      b(steel, 0, 2.15, 0, 2.6, 0.5, 1.7);
      b(iron, 0, 2.75, 0, 4.4, 0.8, 2.0);
      b(iron, 2.75, 2.85, 0, 1.3, 0.55, 1.3);
      b(iron, 3.6, 2.95, 0, 0.8, 0.34, 0.7);
      b(Blocks.GOLD_BLOCK, 0, 2.42, 0, 4.0, 0.12, 2.06);
      if (age > 8) { // a peca em brasa (ou gelada) em cima
         b(hot ? Blocks.MAGMA_BLOCK : age > 48 ? Blocks.BLUE_ICE : Blocks.IRON_BLOCK, -0.2, 3.3, 0, 1.9, 0.3, 0.5, hot ? GLOW : light);
      }

      pose.popPose();
      if (age < 12) {
         return;
      }

      // o martelo: sobe devagar, desce de uma vez em 30, 48 e 66
      double hit = age < 30 ? 30 : age < 48 ? 48 : 66, t = hit - age;
      double a = age > 66 ? -Math.min(70, (age - 66) * 6) : t < 3 ? -78 * (t / 3) : -78 * Math.min(1, (18 - t) / 11);
      double in = ease((age - 12) / 10);
      push(0, 4.0 + (1 - in) * 9, 5.4);
      rx(-a);
      b(Blocks.DARK_OAK_PLANKS, 0, 0, -2.5, 0.42, 0.42, 6.2);
      b(Blocks.GOLD_BLOCK, 0, 0, 0.5, 0.56, 0.56, 0.4);
      b(Blocks.GOLD_BLOCK, 0, 0, -4.5, 0.6, 0.6, 0.3);
      b(iron, 0, 0.1, -5.4, 1.7, 2.6, 1.7);
      b(steel, 0, -0.95, -5.4, 1.95, 0.5, 1.95);
      b(steel, 0, 1.2, -5.4, 1.95, 0.5, 1.95);
      b(Blocks.AMETHYST_BLOCK, 0, 0.1, -5.4, 1.8, 0.5, 1.8, GLOW);
      pose.popPose();
   }

   private static void jaws(double age, double left) {
      double shut = age < 24 ? 0 : Math.min(1, (age - 24) / 3), up = ease(age / 12);
      shut -= age > 36 && age < 56 ? 0.2 * Math.pow(Math.abs(Math.sin((age - 38) * 0.39)), 2) : 0;
      shut = age > 57 ? Math.max(0, 1 - (age - 57) / 3) : shut;
      push(0, -1.6 * (1 - up) - (left < 12 ? (1 - left / 12) * 3.2 : 0), 0);
      for (int k = 0; k < 2; k++) { // as duas metades dobram para cima como armadilha de urso
         push(0, 0.1, 0);
         ry(k * 180);
         pose.translate(0, 0, 0.12);
         rx(-(3 + 84 * shut));
         for (int i = 0; i <= 8; i++) {
            double a = Math.PI * i / 8;
            push(Math.cos(a) * 4.0, 0, Math.sin(a) * 4.0);
            ry(-Math.toDegrees(a) + 90);
            b(i % 2 == 0 ? Blocks.BLACKSTONE : Blocks.DEEPSLATE, 0, -0.1, 0.1, 1.75, 1.1, 1.2);
            b(Blocks.NETHER_WART_BLOCK, 0, 0.5, -0.1, 1.55, 0.3, 0.9);
            double h = (i + k) % 2 == 0 ? 2.5 : 1.5;
            rx(-8);
            b(Blocks.BONE_BLOCK, 0, 0.5 + h * 0.3, -0.2, 0.8, h * 0.6, 0.62);
            b(Blocks.BONE_BLOCK, 0, 0.5 + h * 0.72, -0.2, 0.46, h * 0.5, 0.36);
            pose.popPose();
         }

         b(Blocks.NETHER_WART_BLOCK, 0, -0.25, 1.9, 6.6, 0.3, 3.7);
         b(Blocks.BLACKSTONE, 0, -0.75, 1.9, 7.3, 0.8, 4.2);
         b(Blocks.DEEPSLATE, 0, -1.4, 1.9, 5.4, 0.7, 3.4);
         b(Blocks.BLACKSTONE, 0, -1.95, 1.8, 3.2, 0.6, 2.3);
         for (int i = -1; i <= 1; i++) { // espinhos nas costas
            b(Blocks.CRYING_OBSIDIAN, i * 1.1, -2.5, 1.5 + (i == 0 ? 0.5 : 0), 0.5, 0.9, 0.5);
         }

         if (k == 0) {
            b(Blocks.CRIMSON_PLANKS, 0, 0.05, 2.0, 1.9, 0.4, 3.0);
         }

         for (int s = -1; s <= 1; s += 2) {
            b(Blocks.PEARLESCENT_FROGLIGHT, s * 2.3, -1.35, 3.1, 1.2, 0.95, 0.7, GLOW);
            b(Blocks.BLACK_CONCRETE, s * 2.3, -1.6, 3.15, 0.3, 0.6, 0.75);
         }

         pose.popPose();
      }

      pose.popPose();
   }

   private static void tree(double age, double left) {
      double g = ease(age / 34);
      shrink(left, 16);
      for (int i = 0; i < 6; i++) { // raizes
         push(0, 0, 0);
         ry(i * 60 + 12);
         b(Blocks.STRIPPED_OAK_WOOD, 0, 0.28 * g, 1.3 * g, 0.6, 0.6, 2.2 * g);
         b(Blocks.OAK_WOOD, 0, 0.1, 2.7 * g, 0.42, 0.36, 1.4 * g);
         pose.popPose();
      }

      double sway = Math.sin(age * 0.05) * 1.6, y = 0;
      push(0, 0, 0);
      for (int i = 0; i < 6; i++) { // tronco que torce
         double w = (1.75 - i * 0.17) * g, h = 1.05 * g;
         ry(9);
         rz(sway * 0.25);
         b(i % 2 == 0 ? Blocks.OAK_WOOD : Blocks.STRIPPED_OAK_WOOD, 0, y + h / 2, 0, w, h * 1.04, w);
         y += h;
      }

      b(Blocks.PEARLESCENT_FROGLIGHT, 0, 2.3 * g, 0.72 * g, 0.5 * g, 0.9 * g, 0.5 * g, GLOW);
      double crown = ease((age - 14) / 30);
      if (crown > 0.02) {
         for (int i = 0; i < 5; i++) {
            push(0, y - 0.9, 0);
            ry(i * 72 + 20);
            rx(-52);
            b(Blocks.OAK_WOOD, 0, 0, 1.3 * crown, 0.45, 0.45, 2.6 * crown);
            pose.popPose();
         }

         double br = 1 + 0.02 * Math.sin(age * 0.09);
         for (int i = 0; i < 46; i++) {
            double h = 1 - 2 * (i + 0.5) / 46, a = i * 2.39996, r = Math.sqrt(1 - h * h), k = 3.1 * crown * br;
            Block leaf = i % 4 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : i % 4 == 2 ? Blocks.AZALEA_LEAVES : i % 7 == 1 ? Blocks.CHERRY_LEAVES : Blocks.MOSS_BLOCK;
            double z = (1.35 + 0.75 * ((i * 7) % 5) / 4.0) * crown;
            b(leaf, Math.cos(a) * r * k, y + 1.7 * crown + h * k * 0.74, Math.sin(a) * r * k, z, z * 0.85, z);
         }

         b(Blocks.MOSS_BLOCK, 0, y + 1.7 * crown, 0, 3.9 * crown, 3.1 * crown, 3.9 * crown);
         b(Blocks.MOSS_BLOCK, 0, y + 1.6 * crown, 0, 5.2 * crown, 1.5 * crown, 2.9 * crown);
         b(Blocks.MOSS_BLOCK, 0, y + 1.6 * crown, 0, 2.9 * crown, 1.5 * crown, 5.2 * crown);
         for (int i = 0; i < 9; i++) { // frutas de luz penduradas
            double a = i * 2.1 + 0.4, r = (1.3 + (i % 3) * 0.7) * crown, d = 0.75 + 0.35 * (i % 2) + 0.06 * Math.sin(age * 0.12 + i);
            b(Blocks.SHROOMLIGHT, Math.cos(a) * r, y + (0.05 - d) * crown, Math.sin(a) * r, 0.46 * crown, 0.5 * crown, 0.46 * crown, GLOW);
         }
      }

      pose.popPose();
   }

   private static void anchor(double age, double left) {
      shrink(left, 8);
      push(0, fall(age, 9, 26) - 0.7, 0);
      rz(11);
      Block m = Blocks.OXIDIZED_COPPER, n = Blocks.IRON_BLOCK;
      b(n, 0, 3.3, 0, 0.8, 6.4, 0.8);
      b(Blocks.GOLD_BLOCK, 0, 5.3, 0, 1.0, 0.3, 1.0);
      b(m, 0, 5.75, 0, 4.4, 0.55, 0.6);
      b(Blocks.GOLD_BLOCK, -2.3, 5.75, 0, 0.5, 0.8, 0.8);
      b(Blocks.GOLD_BLOCK, 2.3, 5.75, 0, 0.5, 0.8, 0.8);
      for (int i = 0; i < 8; i++) { // argola
         push(0, 7.4, 0);
         rz(i * 45);
         b(m, 0, 0.85, 0, 0.78, 0.32, 0.42);
         pose.popPose();
      }

      for (int s = -1; s <= 1; s += 2) { // bracos em arco, com a pa na ponta
         for (int i = 0; i < 5; i++) {
            double a = Math.toRadians(i * 19);
            push(s * Math.sin(a) * 3.0, 3.2 - Math.cos(a) * 3.0, 0);
            rz(s * i * 19);
            b(i % 2 == 0 ? n : m, 0, 0, 0, 1.15, 0.85 - i * 0.07, 0.85);
            pose.popPose();
         }

         push(s * 3.1, 2.9, 0);
         rz(-s * 24);
         b(m, 0, 0, 0, 1.3, 1.5, 1.15);
         b(m, 0, 1.0, 0, 0.7, 0.8, 0.7);
         pose.popPose();
      }

      b(Blocks.REDSTONE_BLOCK, 0, 0.55, 0.3, 0.7, 0.7, 0.5, GLOW);
      b(Blocks.REDSTONE_BLOCK, 0, 0.55, -0.3, 0.7, 0.7, 0.5, GLOW);
      pose.popPose();
   }

   private static void scythe(double age, double left) {
      double a = Math.toDegrees(1.3 * Math.cos(age * 0.15)), in = ease(age / 10) * Math.min(1, left / 10);
      push(0, 11.2, 0);
      b(Blocks.GILDED_BLACKSTONE, 0, 0, 0, 1.3, 1.3, 1.3);
      // o balanco e no plano da frente (+z); o cabo desce
      rx(-a);
      pose.scale(1, (float)Math.max(0.01, in), 1);
      for (int i = 0; i < 9; i++) {
         b(i % 2 == 0 ? Blocks.POLISHED_BLACKSTONE : Blocks.DARK_OAK_PLANKS, 0, -0.9 - i * 0.95, 0, 0.44, 0.98, 0.44);
      }

      b(Blocks.GOLD_BLOCK, 0, -8.9, 0, 0.9, 0.5, 0.9);
      b(Blocks.REDSTONE_BLOCK, 0, -9.45, 0, 0.62, 0.62, 0.62, GLOW);
      for (int i = -4; i <= 4; i++) { // lamina em meia-lua
         double q = Math.toRadians(i * 15);
         push(0, -7.3 - Math.cos(q) * 3.2, Math.sin(q) * 3.2);
         rx(-i * 15);
         b(Blocks.NETHERITE_BLOCK, 0, 0.35, 0, 0.3, 0.7, 0.95);
         b(Blocks.IRON_BLOCK, 0, -0.2, 0, 0.16, 0.6, 0.95);
         b(Blocks.QUARTZ_BLOCK, 0, -0.52, 0, 0.07, 0.22, 0.95, GLOW);
         pose.popPose();
      }

      pose.popPose();
   }

   private static void ship(double age, double left) {
      double k = Math.min(ease(age / 16), Math.min(1, left / 14));
      push(0, -3.4 * (1 - k), 0);
      rz(3.2 * Math.sin(age * 0.07));
      rx(2.2 * Math.sin(age * 0.05 + 1));
      Block hull = Blocks.WARPED_PLANKS, dark = Blocks.DARK_PRISMARINE, rib = Blocks.STRIPPED_WARPED_HYPHAE;
      double[][] cut = {{-6.2, 2.0, 2.2}, {-4.8, 2.9, 1.5}, {-3.2, 3.5, 1.2}, {-1.6, 3.8, 1.0}, {0, 3.9, 1.0}, {1.6, 3.8, 1.0}, {3.2, 3.4, 1.1}, {4.8, 2.6, 1.4}, {6.2, 1.5, 1.8}};
      for (int i = 0; i < cut.length; i++) { // casco em fatias
         double z = cut[i][0], w = cut[i][1], top = cut[i][2];
         b(i % 2 == 0 ? dark : hull, 0, -0.55, z, w * 0.55, 0.7, 1.62);
         b(hull, 0, 0.1, z, w * 0.85, 0.7, 1.62);
         for (int s = -1; s <= 1; s += 2) {
            b(i % 2 == 0 ? hull : dark, s * w * 0.5, 0.45 + top / 2, z, 0.34, top, 1.62);
            b(rib, s * w * 0.52, 0.5 + top, z, 0.44, 0.22, 1.64);
         }

         if (i > 0 && i < 8) {
            b(Blocks.WARPED_PLANKS, 0, 0.62, z, w * 0.92, 0.16, 1.62);
         }
      }

      for (int i = 0; i < 5; i++) { // canhoes
         for (int s = -1; s <= 1; s += 2) {
            b(Blocks.BLACK_CONCRETE, s * 2.15, 1.0, i * 2.0 - 4, 0.9, 0.42, 0.42);
            b(Blocks.SEA_LANTERN, s * 2.5, 1.0, i * 2.0 - 4, 0.28, 0.24, 0.24, GLOW);
         }
      }

      b(hull, 0, 2.6, -6.4, 2.7, 2.2, 1.5); // castelo de popa
      b(Blocks.SEA_LANTERN, 0, 2.7, -7.2, 1.5, 0.9, 0.2, GLOW);
      b(rib, 0, 3.8, -6.4, 3.0, 0.24, 1.8);
      b(Blocks.SEA_LANTERN, 0, 4.5, -6.9, 0.5, 0.7, 0.5, GLOW);
      push(0, 2.0, 7.0); // gurupes e carranca
      rx(-24);
      b(rib, 0, 0, 1.5, 0.3, 0.3, 3.4);
      pose.popPose();
      b(Blocks.BONE_BLOCK, 0, 1.5, 7.2, 0.9, 0.95, 0.9);
      b(Blocks.SEA_LANTERN, 0.24, 1.6, 7.62, 0.2, 0.2, 0.1, GLOW);
      b(Blocks.SEA_LANTERN, -0.24, 1.6, 7.62, 0.2, 0.2, 0.1, GLOW);
      double[][] mast = {{-3.6, 8.0}, {0.6, 9.6}, {4.0, 7.4}};
      for (int j = 0; j < 3; j++) {
         double z = mast[j][0], h = mast[j][1], puff = 0.35 + 0.16 * Math.sin(age * 0.11 + j * 2);
         b(rib, 0, 0.6 + h / 2, z, 0.34, h, 0.34);
         for (int q = 0; q < 2; q++) {
            double y = h * (q == 0 ? 0.42 : 0.78), w = (q == 0 ? 4.6 : 3.2) * (j == 1 ? 1.1 : 0.92), sh = h * 0.3;
            b(rib, 0, y + sh * 0.56, z, w + 0.5, 0.18, 0.24);
            for (int i = 0; i < 5; i++) { // pano inchado, rasgado embaixo
               double u = (i - 2) / 2.0, bag = puff * (1 - u * u) + 0.2, drop = ((i * 7 + j * 3 + q) % 4) * 0.2;
               b(i % 2 == 0 ? Blocks.LIGHT_BLUE_WOOL : Blocks.WHITE_WOOL, u * w * 0.4, y + drop / 2, z + bag, w * 0.2, sh - drop, 0.1, GLOW);
            }
         }
      }

      b(Blocks.BLACK_WOOL, 0, 10.5, 0.1 - 0.1 * Math.sin(age * 0.2), 0.08, 0.7, 1.2);
      pose.popPose();
   }

   private static void bell(double age, double left) {
      double in = ease(age / 14);
      double last = age >= 110 ? 110 : age >= 80 ? 80 : age >= 50 ? 50 : age >= 20 ? 20 : -99, t = age - last;
      double swing = last < 0 ? -18 * ease((age - 8) / 12) : 26 * Math.cos(t * 0.21) * Math.exp(-t * 0.035);
      shrink(left, 8);
      for (int s = -1; s <= 1; s += 2) { // portico
         b(Blocks.POLISHED_BLACKSTONE, s * 3.3, 4.4 * in, 0, 0.8, 8.8 * in, 0.8);
         b(Blocks.GILDED_BLACKSTONE, s * 3.3, 0.4, 0, 1.4, 0.8, 1.4);
         push(s * 2.6, 7.9 * in, 0);
         rz(s * 45);
         b(Blocks.POLISHED_BLACKSTONE, 0, 0, 0, 0.5, 2.0, 0.5);
         pose.popPose();
      }

      b(Blocks.POLISHED_BLACKSTONE, 0, 9.0 * in, 0, 8.6, 0.8, 1.0);
      b(Blocks.GOLD_BLOCK, 0, 9.5 * in, 0, 7.4, 0.2, 0.7);
      push(0, 8.5 * in, 0);
      rx(swing);
      b(Blocks.GILDED_BLACKSTONE, 0, -0.35, 0, 0.5, 0.9, 0.5);
      double[][] ring = {{-1.0, 1.5}, {-1.6, 2.1}, {-2.3, 2.4}, {-3.0, 2.6}, {-3.7, 2.9}, {-4.3, 3.5}};
      for (int i = 0; i < ring.length; i++) {
         double w = ring[i][1];
         Block g = i == 2 || i == 5 ? Blocks.RAW_GOLD_BLOCK : Blocks.GOLD_BLOCK;
         b(g, 0, ring[i][0], 0, w, 0.72, w * 0.72);
         b(g, 0, ring[i][0], 0, w * 0.72, 0.72, w);
      }

      b(Blocks.REDSTONE_BLOCK, 0, -2.65, 0, 2.52, 0.16, 1.9, GLOW);
      b(Blocks.REDSTONE_BLOCK, 0, -2.65, 0, 1.9, 0.16, 2.52, GLOW);
      push(0, -3.6, 0);
      rx(-swing * 1.5);
      b(Blocks.NETHERITE_BLOCK, 0, -1.0, 0, 0.3, 1.2, 0.3);
      b(Blocks.NETHERITE_BLOCK, 0, -1.7, 0, 0.9, 0.8, 0.9);
      pose.popPose();
      pose.popPose();
   }

   private static void mammoth(double age, double left, double seed) {
      double k = Math.min(ease(age / 8), Math.min(1, left / 8)), t = age * 0.62 + seed;
      pose.scale((float)Math.max(0.001, k), (float)Math.max(0.001, k), (float)Math.max(0.001, k));
      push(0, 0.22 * Math.abs(Math.sin(t)), 0);
      rx(4 * Math.sin(t));
      Block fur = Blocks.PACKED_ICE, deep = Blocks.BLUE_ICE, snow = Blocks.SNOW_BLOCK;
      b(fur, 0, 2.45, -0.5, 2.2, 2.0, 3.4);
      b(deep, 0, 1.35, -0.5, 1.9, 0.6, 3.0);
      b(snow, 0, 3.6, -0.1, 1.9, 0.6, 2.4);
      b(snow, 0, 3.95, 0.5, 1.4, 0.5, 1.2);
      for (int i = 0; i < 4; i++) { // patas
         int s = i % 2 == 0 ? 1 : -1;
         push(s * 0.68, 1.5, i < 2 ? 0.75 : -1.7);
         rx(32 * Math.sin(t + (i == 0 || i == 3 ? 0 : Math.PI)));
         b(deep, 0, -0.65, 0, 0.72, 1.5, 0.78);
         b(snow, 0, -1.35, 0, 0.84, 0.3, 0.9);
         pose.popPose();
      }

      push(0, 3.1, 1.5); // cabeca
      rx(7 * Math.sin(t + 0.7));
      b(fur, 0, 0.1, 0.5, 1.6, 1.7, 1.4);
      b(snow, 0, 1.05, 0.4, 1.2, 0.5, 1.1);
      for (int s = -1; s <= 1; s += 2) {
         b(Blocks.REDSTONE_BLOCK, s * 0.72, 0.25, 1.1, 0.24, 0.2, 0.24, GLOW);
         push(s * 0.95, 0.4, 0.2);
         ry(s * (24 + 12 * Math.sin(t)));
         b(deep, 0, -0.2, 0, 0.2, 1.1, 0.9);
         pose.popPose();
         push(s * 0.55, -0.6, 1.1); // presas que sobem
         rx(28);
         ry(s * 10);
         b(Blocks.BONE_BLOCK, 0, 0, 0.6, 0.3, 0.3, 1.5);
         pose.translate(0, 0, 1.25);
         rx(-52);
         b(Blocks.BONE_BLOCK, 0, 0.05, 0.5, 0.25, 0.25, 1.3);
         pose.popPose();
      }

      push(0, -0.3, 1.25); // tromba
      for (int i = 0; i < 4; i++) {
         rx(-10 + 9 * Math.sin(t * 0.5 + i));
         b(i % 2 == 0 ? fur : deep, 0, -0.32, 0, 0.55 - i * 0.07, 0.72, 0.55 - i * 0.07);
         pose.translate(0, -0.6, 0);
      }

      pose.popPose();
      pose.popPose();
      pose.popPose();
   }

   private static final Block[] LAMPS = {Blocks.PEARLESCENT_FROGLIGHT, Blocks.SHROOMLIGHT, Blocks.SEA_LANTERN, Blocks.VERDANT_FROGLIGHT, Blocks.GLOWSTONE, Blocks.OCHRE_FROGLIGHT};

   private static void bumper(double age, double left, double seed) {
      double in = ease((age - seed % 6) / 8) * Math.min(1, left / 8), beat = 1 + 0.07 * Math.max(0, Math.sin(age * 0.5 + seed * 3));
      push(0, -2.4 * (1 - in), 0);
      b(Blocks.POLISHED_BLACKSTONE, 0, 0.25, 0, 1.9, 0.5, 1.9);
      b(Blocks.IRON_BLOCK, 0, 0.8, 0, 1.1, 0.8, 1.1);
      ry(age * 2.4);
      Block l = LAMPS[(int)(seed * 7) % 6];
      b(l, 0, 1.45, 0, 2.1 * beat, 0.55, 1.5 * beat, GLOW);
      b(l, 0, 1.45, 0, 1.5 * beat, 0.55, 2.1 * beat, GLOW);
      b(Blocks.GOLD_BLOCK, 0, 1.85, 0, 1.5, 0.26, 1.5);
      b(Blocks.REDSTONE_BLOCK, 0, 2.1, 0, 0.7, 0.3, 0.7, GLOW);
      pose.popPose();
   }

   private static void board(double age, double left) {
      for (int i = 0; i < 8; i++) {
         for (int j = 0; j < 8; j++) {
            double d = Math.hypot(i - 3.5, j - 3.5), k = ease((age - d * 1.8) / 8) * Math.min(1, left / 10);
            if (k > 0.01) {
               b((i + j) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.POLISHED_BLACKSTONE, i - 3.5, 0.04 + 0.5 * (1 - k), j - 3.5, 0.97 * k, 0.05, 0.97 * k);
            }
         }
      }

      for (int s = -1; s <= 1; s += 2) {
         double k = ease((age - 8) / 10) * Math.min(1, left / 10);
         b(Blocks.GOLD_BLOCK, s * 4.1, 0.06, 0, 0.14, 0.12, 8.3 * k);
         b(Blocks.GOLD_BLOCK, 0, 0.06, s * 4.1, 8.3 * k, 0.12, 0.14);
      }
   }

   /** 0 peao, 1 torre, 2 cavalo, 3 bispo, 4 rei. */
   private static void piece(int k, boolean black, double age, double left) {
      Block m = black ? Blocks.POLISHED_BLACKSTONE : Blocks.SMOOTH_QUARTZ, n = black ? Blocks.BLACKSTONE : Blocks.QUARTZ_BRICKS, g = Blocks.GOLD_BLOCK;
      push(0, fall(age, 8, 18) + (left < 8 ? -(1 - left / 8) * 3.6 : 0), 0);
      b(m, 0, 0.18, 0, 1.4, 0.36, 1.4);
      b(g, 0, 0.42, 0, 1.15, 0.12, 1.15);
      b(n, 0, 0.62, 0, 0.95, 0.3, 0.95);
      double h = k == 0 ? 1.5 : k == 4 ? 2.6 : 2.0;
      b(m, 0, 0.75 + (h - 0.75) / 2, 0, 0.62, h - 0.75, 0.62);
      b(g, 0, h, 0, 0.95, 0.12, 0.95);
      switch (k) {
         case 0 -> b(m, 0, h + 0.42, 0, 0.78, 0.72, 0.78);
         case 1 -> {
            b(n, 0, h + 0.3, 0, 1.1, 0.5, 1.1);
            for (int i = 0; i < 4; i++) {
               b(m, i < 2 ? 0.38 : -0.38, h + 0.72, i % 2 == 0 ? 0.38 : -0.38, 0.34, 0.36, 0.34);
            }
         }
         case 2 -> {
            push(0, h + 0.1, -0.1);
            rx(-14);
            b(m, 0, 0.5, 0, 0.6, 1.1, 0.7);
            b(m, 0, 0.95, 0.5, 0.52, 0.5, 1.0);
            b(n, 0, 0.82, 1.05, 0.44, 0.4, 0.34);
            b(n, 0, 0.75, -0.42, 0.26, 1.0, 0.3);
            b(m, 0.17, 1.35, 0.05, 0.16, 0.34, 0.2);
            b(m, -0.17, 1.35, 0.05, 0.16, 0.34, 0.2);
            b(Blocks.SHROOMLIGHT, 0, 1.05, 0.62, 0.56, 0.13, 0.13, GLOW);
            pose.popPose();
         }
         case 3 -> {
            b(m, 0, h + 0.45, 0, 0.74, 0.8, 0.74);
            b(m, 0, h + 0.98, 0, 0.44, 0.36, 0.44);
            b(g, 0, h + 1.25, 0, 0.22, 0.22, 0.22);
         }
         default -> {
            b(n, 0, h + 0.4, 0, 1.0, 0.68, 1.0);
            b(g, 0, h + 0.8, 0, 1.16, 0.16, 1.16);
            b(g, 0, h + 1.35, 0, 0.2, 1.0, 0.2);
            b(g, 0, h + 1.45, 0, 0.66, 0.2, 0.2);
         }
      }

      pose.popPose();
   }

   private static final int[][] PIPS = {{4}, {0, 8}, {0, 4, 8}, {0, 2, 6, 8}, {0, 2, 4, 6, 8}, {0, 2, 3, 5, 6, 8}};

   /** Quica tres vezes e para com o numero para cima e para quem jogou. */
   private static void die(int n, double age, double left) {
      shrink(left, 8);
      double y = age < 12 ? 16 * (1 - Math.pow(age / 12, 2)) : age < 20 ? 3.2 * (1 - Math.pow((age - 16) / 4, 2)) : age < 26 ? 1.2 * (1 - Math.pow((age - 23) / 3, 2)) : 0, turn = Math.max(0, 1 - age / 26);
      push(0, 1.3 + Math.max(0, y), (1 - Math.min(1, age / 26)) * -6);
      rx(turn * 720);
      rz(turn * 450);
      Block face = Blocks.QUARTZ_BLOCK;
      b(face, 0, 0, 0, 2.5, 2.5, 2.5);
      for (int i = 0; i < 4; i++) { // arestas de ouro
         double a = (i < 2 ? 1 : -1) * 1.22, c = (i % 2 == 0 ? 1 : -1) * 1.22;
         b(Blocks.GOLD_BLOCK, a, c, 0, 0.2, 0.2, 2.62);
         b(Blocks.GOLD_BLOCK, a, 0, c, 0.2, 2.62, 0.2);
         b(Blocks.GOLD_BLOCK, 0, a, c, 2.62, 0.2, 0.2);
      }

      int[] side = {n, n, 1 + n % 6, 1 + (n + 1) % 6, 1 + (n + 2) % 6, 1 + (n + 3) % 6};
      for (int f = 0; f < 6; f++) {
         pose.pushPose();
         if (f == 1) {
            rx(-90); // a face virada para quem jogou mostra o mesmo numero
         } else if (f > 1) {
            if (f == 5) {
               rx(180);
            } else {
               rx(-90);
               rz((f - 1) * 90);
            }
         }

         for (int p : PIPS[side[f] - 1]) {
            b(Blocks.BLACK_CONCRETE, (p % 3 - 1) * 0.68, 1.26, (p / 3 - 1) * 0.68, 0.46, 0.1, 0.46);
         }

         pose.popPose();
      }

      pose.popPose();
   }
}
