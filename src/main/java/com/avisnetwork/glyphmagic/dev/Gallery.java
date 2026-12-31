package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.client.Peek;
import com.avisnetwork.glyphmagic.client.TomeScreen;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.story.Guardian;
import com.avisnetwork.glyphmagic.story.Story;
import com.avisnetwork.glyphmagic.world.Engrave;
import com.avisnetwork.glyphmagic.world.EngraveMenu;
import com.avisnetwork.glyphmagic.world.Gear;
import com.avisnetwork.glyphmagic.world.Margin;
import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Fotos do que nasceu na 5.0. */
final class Gallery {
   private Gallery() {
   }

   private static boolean want(String part) {
      String s = System.getenv("NOVO");
      return s != null && (s.isBlank() || s.contains("tudo") || s.contains(part));
   }

   static void plan(BiConsumer<Integer, Runnable> step, Consumer<String> shot, Consumer<Runnable> server, Supplier<ServerPlayer> me, DoubleSupplier floor, Runnable arena, Shots.Scene scene) {
      Minecraft mc = Minecraft.getInstance();
      if (want("magias")) {
         Object[][] l = {{"M", 9}, {"H", 5}, {"MM", 40}, {"HH", 14}, {"MH", 9, 34}, {"MMM", 22, 48}, {"HHH", 70}, {"FM", 26}, {"GM", 19, 26}, {"RM", 40}, {"VM", 11}, {"TM", 14, 18}, {"LM", 50}, {"SM", 30}, {"AM", 33}, {"FH", 30}, {"GH", 41}, {"RH", 14}, {"VH", 14}, {"TH", 50}, {"LH", 12}, {"SH", 28}, {"AH", 20}, {"FMH", 34}, {"LAM", 50}};
         for (Object[] o : l) {
            int[] t = new int[o.length - 1];
            for (int i = 1; i < o.length; i++) {
               t[i - 1] = (int)o[i];
            }

            scene.at((String)o[0], t);
         }
      }

      if (want("mesa")) {
         step.accept(10, arena);
         step.accept(20, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            p.getInventory().clearContent();
            int i = 0;
            for (Gear g : Gear.values()) {
               for (var it : Things.KIT.get(g)) {
                  p.getInventory().setItem(9 + i++, new ItemStack(it.get()));
               }
            }

            ItemStack s = new ItemStack(Things.KIT.get(Gear.ESTELITA).get(0).get());
            Engrave.write(s, Formula.of("SH"), 17);
            p.getInventory().setItem(0, s);
            int k = 1;
            for (Rune r : List.of(Rune.FOGO, Rune.METAL, Rune.SANGUE)) {
               p.getInventory().setItem(k++, new ItemStack(Things.RELICS.get(r).get()));
            }

            p.getInventory().setItem(4, new ItemStack(Things.QUILL.get()));
            p.getInventory().setItem(5, new ItemStack(Things.SEAL.get()));
            p.getInventory().setItem(6, new ItemStack(Things.FLASK.get()));
            p.getInventory().setItem(7, new ItemStack(Things.UNSTABLE.get()));
            p.getInventory().setItem(8, new ItemStack(Things.SCRAP.get()));
         }));
         step.accept(14, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            BlockPos at = new BlockPos(1, (int)floor.getAsDouble(), 3);
            p.serverLevel().setBlockAndUpdate(at, Things.TABLE.get().defaultBlockState());
            p.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, who) -> {
               EngraveMenu m = new EngraveMenu(id, inv, net.minecraft.world.inventory.ContainerLevelAccess.create(p.level(), at));
               m.box.setItem(0, new ItemStack(Things.KIT.get(Gear.RUNITA).get(0).get()));
               m.box.setItem(1, OrbItem.of("FF"));
               m.box.setItem(2, new ItemStack(Things.ESTELITA.get(), 5));
               return m;
            }, net.minecraft.network.chat.Component.literal("Mesa")));
         }));
         shot.accept("g_mesa_pronta");
         step.accept(38, () -> mc.gameMode.handleInventoryButtonClick(mc.player.containerMenu.containerId, EngraveMenu.START));
         shot.accept("g_mesa_inicio");
         for (int i = 0; i < 9; i++) {
            step.accept(5, () -> Peek.engrave(true));
         }

         step.accept(2, () -> Peek.engrave(false));
         shot.accept("g_mesa_erro");
         for (int i = 0; i < 5; i++) {
            step.accept(4, () -> Peek.engrave(true));
         }

         shot.accept("g_mesa_jogando");
         step.accept(12, () -> mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE, 0, 0));
         shot.accept("g_mesa_resultado");
         step.accept(3, () -> mc.player.closeContainer());
         step.accept(16, () -> server.accept(() -> me.get().setGameMode(net.minecraft.world.level.GameType.SURVIVAL)));
         step.accept(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
         shot.accept("g_inventario");
         step.accept(4, () -> mc.setScreen(null));
         step.accept(8, () -> server.accept(() -> me.get().setGameMode(net.minecraft.world.level.GameType.CREATIVE)));
         step.accept(12, () -> server.accept(() -> stands(me.get(), floor.getAsDouble())));
         shot.accept("g_armaduras");
         step.accept(12, () -> server.accept(() -> wall(me.get(), floor.getAsDouble())));
         step.accept(16, () -> server.accept(() -> me.get().connection.teleport(0.5, floor.getAsDouble() + 0.6, 53.6, 0.0F, 4.0F)));
         shot.accept("g_blocos");
      }

      if (want("telas")) {
         int[][] p = {{0, 5}, {0, 6}, {1, 0}, {2, 0}, {3, 0}, {6, 0}, {5, 0}};
         for (int[] a : p) {
            step.accept(26, () -> {
               TomeScreen.show(a[0], a[1]);
               mc.setScreen(new TomeScreen());
            });
            shot.accept("h_tomo_" + a[0] + a[1]);
         }

         int k = 0;
         for (var topic : com.avisnetwork.glyphmagic.core.Guide.ALL) {
            int n = k++;
            for (int i = 0; i < topic.pages().size(); i++) {
               int q = i;
               step.accept(24, () -> {
                  TomeScreen.guide(n, q);
                  mc.setScreen(new TomeScreen());
               });
               shot.accept(String.format("i_guia_%02d_%d", n, q));
            }
         }

         for (int c : new int[]{1, 6, 8, 9, 13}) {
            step.accept(10, () -> server.accept(() -> {
               Mage m = Mage.of(me.get());
               m.story = true;
               m.chapter = c;
               m.tale.putInt("n", c == 6 ? 2 : 0);
               m.tale.putInt("reliquias", c > 5 ? 0b1000100101 : 0);
               if (c > 5) {
                  CompoundTag t = new CompoundTag();
                  t.putInt("t", 0);
                  t.putInt("r", 9);
                  t.putInt("q", 11);
                  t.putInt("n", 4);
                  t.putString("nome", "Conjure 11 vezes com Sangue");
                  m.tale.put("contrato", t);
               }

               m.sync(me.get());
            }));
            step.accept(26, () -> {
               TomeScreen.show(5, 0);
               mc.setScreen(new TomeScreen());
            });
            shot.accept("h_historia_" + c);
         }

         step.accept(40, () -> Peek.choice(false));
         shot.accept("h_nulo_1");
         step.accept(60, () -> Peek.choice(true));
         shot.accept("h_nulo_2");
         step.accept(4, () -> mc.setScreen(null));
         step.accept(6, () -> {
            CompoundTag a = new CompoundTag();
            a.putString("t", "Redoma! Quebre com Sangue");
            a.putInt("c", Rune.SANGUE.c1);
            Peek.hud("aviso", a);
            CompoundTag b = new CompoundTag();
            b.putInt("r", 0b10010);
            Peek.hud("rasura", b);
            server.accept(() -> Story.say(me.get(), "Uma obra. Não deixa cair no pé."));
         });
         step.accept(1, () -> {
         });
         shot.accept("h_avisos");
         step.accept(2, () -> Peek.hud("rasura", new CompoundTag()));
         step.accept(2, () -> server.accept(() -> {
            Mage m = Mage.of(me.get());
            m.story = false;
            m.chapter = 0;
            m.tale = new CompoundTag();
            m.sync(me.get());
         }));
      }

      if (want("lugares")) {
         String[] l = {"metal", "sangue", "aldeia", "cripta", "observatorio", "ferraria"};
         for (int i = 0; i < l.length; i++) {
            String n = l[i];
            int k = i;
            step.accept(6, arena);
            step.accept(70, () -> server.accept(() -> place(me.get(), n, new BlockPos(90 + 60 * (k % 3), 0, 90 + 60 * (k / 3)))));
            shot.accept("l_" + n);
         }

         String[] m = {"farol", "cela", "escritorio", "biblioteca", "ruina", "ninho"};
         for (int i = 0; i < m.length; i++) {
            String n = m[i];
            int k = i;
            step.accept(130, () -> server.accept(() -> {
               ServerPlayer p = me.get();
               ServerLevel w = p.server.getLevel(Margin.KEY);
               BlockPos a = Margin.land(w, new BlockPos(130 * k, 0, 200), 200);
               p.getAbilities().flying = true;
               p.onUpdateAbilities();
               p.teleportTo(w, a.getX(), a.getY() + 6, a.getZ(), 0.0F, 0.0F);
               place(p, n, a);
            }));
            shot.accept("l_" + n);
         }
      }

      if (want("margem")) {
         for (String b : List.of("campos_rascunho", "floresta_tinta", "ermo_apagado", "mar_tinta")) {
            step.accept(190, () -> server.accept(() -> {
               ServerPlayer p = me.get();
               ServerLevel w = p.server.getLevel(Margin.KEY);
               var f = w.findClosestBiome3d(h -> h.is(GlyphMagic.id(b)), new BlockPos(0, 90, 0), 3000, 32, 64);
               BlockPos a = Margin.land(w, f == null ? BlockPos.ZERO : f.getFirst(), 90);
               p.getAbilities().flying = true;
               p.onUpdateAbilities();
               p.teleportTo(w, a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5, 30.0F, 0.0F);
               GlyphMagic.LOGGER.info("AUTOTESTE bioma {} em {}", b, a);
            }));
            shot.accept("m_" + b);
            step.accept(30, () -> server.accept(() -> me.get().connection.teleport(me.get().getX(), me.get().getY() + 16, me.get().getZ(), 200.0F, 24.0F)));
            shot.accept("m_" + b + "_alto");
         }

         step.accept(40, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            ServerLevel w = p.server.getLevel(Margin.KEY);
            BlockPos a = Margin.land(w, new BlockPos(0, 0, 0), 200);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(w, a.getX() + 0.5, a.getY() + 30, a.getZ() + 0.5, -40.0F, -38.0F);
         }));
         shot.accept("m_ceu");
      }

      if (want("bichos")) {
         step.accept(8, arena);
         step.accept(30, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            ServerLevel w = p.serverLevel();
            p.connection.teleport(0.5, floor.getAsDouble(), 0.5, 0.0F, 6.0F);
            List<EntityType<? extends Mob>> l = List.of(Things.BLOT.get(), Things.SCRIBE.get(), Things.MOTH.get(), Things.CRANE.get());
            for (int i = 0; i < l.size(); i++) {
               Mob m = l.get(i).create(w);
               m.setNoAi(true);
               m.moveTo(2.9 - i * 1.6, floor.getAsDouble() + (i > 1 ? 0.8 : 0.0), 4.2, 160.0F + i * 14, 0.0F);
               m.yBodyRot = m.yHeadRot = m.getYRot();
               m.setPersistenceRequired();
               w.addFreshEntity(m);
            }
         }));
         shot.accept("b_criaturas");
         for (int r : new int[]{9, 10, 11, 12}) {
            step.accept(6, arena);
            step.accept(34, () -> server.accept(() -> {
               ServerPlayer p = me.get();
               Story.altar(p, new BlockPos(0, (int)floor.getAsDouble() + 1, 8), r);
               p.connection.teleport(4.6, floor.getAsDouble() + 1.5, 3.0, 42.0F, -12.0F);
            }));
            step.accept(4, com.avisnetwork.glyphmagic.client.Fxs::clear);
            shot.accept("b_chefe_" + r);
         }

         // luta de verdade com o Revisor
         step.accept(6, arena);
         step.accept(60, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(600.0);
            p.setHealth(600.0F);
            Mage.of(p).last = "FF";
            p.connection.teleport(0.5, floor.getAsDouble(), -4.5, 0.0F, -6.0F);
            Story.altar(p, new BlockPos(0, (int)floor.getAsDouble() + 1, 8), Guardian.EDITOR);
         }));
         for (int i = 0; i < 9; i++) {
            int k = i;
            step.accept(40, () -> server.accept(() -> {
               face(me.get());
               if (k == 4) {
                  me.get().serverLevel().getEntities(Things.GUARDIAN.get(), g -> true).forEach(g -> g.setHealth(g.getMaxHealth() * 0.6F));
               }
            }));
            shot.accept("b_luta_" + i);
         }

         step.accept(6, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            GlyphMagic.LOGGER.info("AUTOTESTE {} revisor machuca: {} de 600", p.getHealth() < 598.0F ? "ok    " : "FALHOU", p.getHealth());
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20.0);
            p.setHealth(20.0F);
            p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
         }));
      }

      if (want("cerco")) {
         step.accept(6, arena);
         step.accept(90, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(400.0);
            p.setHealth(400.0F);
            for (int i = 14; i < 30; i++) {
               p.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY); // lugar para o premio
            }

            com.avisnetwork.glyphmagic.story.Siege.rift(p, 2);
         }));
         shot.accept("c_rasgo_1");
         step.accept(20, () -> server.accept(com.avisnetwork.glyphmagic.story.Siege::sweep));
         step.accept(60, () -> server.accept(com.avisnetwork.glyphmagic.story.Siege::sweep));
         step.accept(100, () -> server.accept(com.avisnetwork.glyphmagic.story.Siege::sweep));
         step.accept(100, () -> server.accept(com.avisnetwork.glyphmagic.story.Siege::sweep));
         step.accept(4, () -> server.accept(() -> GlyphMagic.LOGGER.info("AUTOTESTE {} rasgo fecha e paga: {} runitas, {} cercos", com.avisnetwork.glyphmagic.story.Siege.running() == 0 && me.get().getInventory().countItem(Things.RUNITA.get()) > 0 ? "ok    " : "FALHOU", me.get().getInventory().countItem(Things.RUNITA.get()), com.avisnetwork.glyphmagic.story.Siege.running())));
         step.accept(170, () -> server.accept(() -> {
            ServerPlayer p = me.get();
            BlockPos at = new BlockPos(3, (int)floor.getAsDouble(), 6);
            p.serverLevel().setBlockAndUpdate(at, Things.EMBER.get().defaultBlockState());
            com.avisnetwork.glyphmagic.story.Siege.ember(p, at, 0);
         }));
         shot.accept("c_brasa");
         for (int i = 0; i < 5; i++) {
            step.accept(90, () -> server.accept(com.avisnetwork.glyphmagic.story.Siege::sweep));
         }

         step.accept(4, () -> server.accept(() -> {
            var s = me.get().serverLevel().getBlockState(new BlockPos(3, (int)floor.getAsDouble(), 6));
            boolean ok = s.is(Things.EMBER.get()) && s.getValue(com.avisnetwork.glyphmagic.world.MagicBlocks.Ember.STATE) == 2;
            GlyphMagic.LOGGER.info("AUTOTESTE {} brasa defendida por quatro ondas ({})", ok ? "ok    " : "FALHOU", s);
            me.get().setGameMode(net.minecraft.world.level.GameType.CREATIVE);
         }));
         // ida e volta pela pena
         step.accept(12, arena);
         step.accept(240, () -> server.accept(() -> Margin.open(me.get())));
         shot.accept("c_portal_margem");
         step.accept(60, () -> server.accept(() -> me.get().serverLevel().getEntities(Things.PORTAL.get(), e -> true).stream().findFirst().ifPresent(e -> me.get().connection.teleport(e.getX(), e.getY(), e.getZ() - 0.1, 0.0F, 0.0F))));
         step.accept(60, () -> {
         });
         step.accept(4, () -> server.accept(() -> GlyphMagic.LOGGER.info("AUTOTESTE {} atravessou para a Margem ({} em {})", Margin.is(me.get().level()) ? "ok    " : "FALHOU", me.get().level().dimension().location(), me.get().blockPosition())));
         shot.accept("c_chegada");
         step.accept(120, () -> server.accept(() -> Margin.open(me.get())));
         step.accept(60, () -> server.accept(() -> me.get().serverLevel().getEntities(Things.PORTAL.get(), e -> true).stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(me.get()))).ifPresent(e -> me.get().connection.teleport(e.getX(), e.getY(), e.getZ() - 0.1, 0.0F, 0.0F))));
         step.accept(40, () -> {
         });
         step.accept(4, () -> server.accept(() -> GlyphMagic.LOGGER.info("AUTOTESTE {} voltou para casa ({})", Margin.is(me.get().level()) ? "FALHOU" : "ok    ", me.get().level().dimension().location())));
      }

      step.accept(40, () -> server.accept(() -> {
         ServerPlayer p = me.get();
         p.teleportTo(p.server.overworld(), 0.5, floor.getAsDouble(), 0.5, 0.0F, 4.0F);
      }));
   }

   private static void place(ServerPlayer p, String n, BlockPos from) {
      BlockPos at = Story.build(p.serverLevel(), from, n, 0, 0);
      var t = p.serverLevel().getStructureManager().getOrCreate(GlyphMagic.id(n)).getSize();
      double d = Math.max(9.0, t.getX() * 0.62) + 5.0;
      p.getAbilities().flying = true;
      p.onUpdateAbilities();
      p.connection.teleport(at.getX() + d * 0.74, at.getY() + t.getY() * 0.36 + 2.0, at.getZ() - d * 0.74, 45.0F, 17.0F);
   }

   private static void stands(ServerPlayer p, double floor) {
      int i = 0;
      for (Gear g : Gear.values()) {
         ArmorStand s = EntityType.ARMOR_STAND.create(p.serverLevel());
         s.moveTo(2.2 - i * 1.7, floor, 3.4, 180.0F, 0.0F);
         var k = Things.KIT.get(g);
         s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(k.get(5).get()));
         s.setItemSlot(EquipmentSlot.CHEST, new ItemStack(k.get(6).get()));
         s.setItemSlot(EquipmentSlot.LEGS, new ItemStack(k.get(7).get()));
         s.setItemSlot(EquipmentSlot.FEET, new ItemStack(k.get(8).get()));
         p.serverLevel().addFreshEntity(s);
         i++;
      }

      p.connection.teleport(0.5, floor, 0.2, 0.0F, 4.0F);
   }

   private static void wall(ServerPlayer p, double floor) {
      List<Block> l = List.of(Things.RUNITA_ORE.get(), Things.DEEP_RUNITA_ORE.get(), Things.ESTELITA_ORE.get(), Things.NULITA_ORE.get(), Things.RUNITA_BLOCK.get(), Things.ESTELITA_BLOCK.get(), Things.NULITA_BLOCK.get(), Things.SHALE.get(), Things.SHALE_BRICKS.get(), Things.SHALE_CARVED.get(), Things.INK_STONE.get(), Things.INK_BRICKS.get(),
         Things.DRAFT_GRASS.get(), Things.INK_GRASS.get(), Things.BLANK_DUST.get(), Things.LOG.get(), Things.PLANKS.get(), Things.LEAVES.get(), Things.LAMP.get(), Things.TABLE.get(), Things.EMBER.get(), Things.PEDESTAL.get(), Things.ANCHOR.get(), Things.SHALE_WALL.get());
      for (int i = 0; i < l.size(); i++) {
         BlockPos q = new BlockPos(4 - i % 8, (int)floor + i / 8, 60);
         p.serverLevel().setBlockAndUpdate(q.above(0), l.get(i).defaultBlockState());
      }

      for (int i = 0; i < 3; i++) {
         p.serverLevel().setBlockAndUpdate(new BlockPos(3 - i * 2, (int)floor - 1, 58), Things.DRAFT_GRASS.get().defaultBlockState());
         p.serverLevel().setBlockAndUpdate(new BlockPos(3 - i * 2, (int)floor, 58), List.of(Things.SCRIBBLE.get(), Things.COMMA.get(), Things.SAPLING.get()).get(i).defaultBlockState());
      }

      p.serverLevel().setBlockAndUpdate(new BlockPos(5, (int)floor + 3, 58), Blocks.GLOWSTONE.defaultBlockState());
   }

   private static void face(ServerPlayer p) {
      p.serverLevel().getEntities(Things.GUARDIAN.get(), e -> true).stream().findFirst().ifPresent(g -> {
         Vec3 d = g.position().add(0, 1.6, 0).subtract(p.getEyePosition());
         p.connection.teleport(p.getX(), p.getY(), p.getZ(), (float)Math.toDegrees(Math.atan2(-d.x, d.z)), (float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
      });
   }
}
