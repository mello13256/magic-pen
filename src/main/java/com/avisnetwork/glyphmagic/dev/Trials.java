package com.avisnetwork.glyphmagic.dev;

import com.avisnetwork.glyphmagic.GlyphMagic;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Boons;
import com.avisnetwork.glyphmagic.magic.Cast;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.magic.Magic;
import com.avisnetwork.glyphmagic.story.Guardian;
import com.avisnetwork.glyphmagic.story.Siege;
import com.avisnetwork.glyphmagic.story.Story;
import com.avisnetwork.glyphmagic.story.Tale;
import com.avisnetwork.glyphmagic.world.Engrave;
import com.avisnetwork.glyphmagic.world.EngraveMenu;
import com.avisnetwork.glyphmagic.world.Gear;
import com.avisnetwork.glyphmagic.world.MagicBlocks;
import com.avisnetwork.glyphmagic.world.Margin;
import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.Things;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Testes do que nasceu na 5.0: gravacao, cercos, pedestais, chefes, historia. Nao vai para o .jar. */
final class Trials {
   interface Step {
      void at(int after, Runnable r);
   }

   private Trials() {
   }

   private static EngraveMenu menu;
   private static Mob dummy;
   private static double before;

   private static EngraveMenu table(ServerPlayer p, ItemStack item, String magic, ItemStack mat, boolean seal) {
      EngraveMenu m = new EngraveMenu(1, p.getInventory());
      m.box.setItem(0, item);
      m.box.setItem(1, OrbItem.of(magic));
      m.box.setItem(2, mat);
      if (seal) {
         m.box.setItem(3, new ItemStack(Things.SEAL.get()));
      }

      return m;
   }

   /** Joga o minigame acertando n teclas e sela. */
   private static void play(ServerPlayer p, EngraveMenu m, int n, int wrong) {
      m.clickMenuButton(p, EngraveMenu.START);
      int[] order;
      try {
         var f = EngraveMenu.class.getDeclaredField("order");
         f.setAccessible(true);
         order = (int[])f.get(m);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }

      for (int i = 0; i < wrong; i++) {
         m.clickMenuButton(p, EngraveMenu.MISS);
      }

      for (int i = 0; i < n; i++) {
         m.clickMenuButton(p, EngraveMenu.KEY + order[wrong + i]);
      }

      m.clickMenuButton(p, EngraveMenu.SEAL);
   }

   private static void mob(ServerPlayer p, double floor) {
      dummy = EntityType.HUSK.create(p.serverLevel());
      dummy.moveTo(0.5, floor, 3.0, 180.0F, 0.0F);
      dummy.setNoAi(true);
      dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
      dummy.setHealth(400.0F);
      p.serverLevel().addFreshEntity(dummy);
   }

   static void plan(Step step, BiConsumer<String, BooleanSupplier> check, Supplier<ServerPlayer> me, DoubleSupplier floor, Runnable clean) {
      // ---- gravacao ----
      step.at(1, () -> {
         int[] out = new int[3];
         ServerPlayer p = me.get();
         for (int i = 0; i < 300; i++) {
            EngraveMenu m = table(p, new ItemStack(Items.IRON_SWORD), "F", new ItemStack(Things.RUNITA.get(), 4), false);
            play(p, m, 14, 0);
            ItemStack s = m.box.getItem(0);
            out[s.isEmpty() ? 2 : Engrave.formula(s) != null ? 0 : 1]++;
            p.getInventory().clearContent();
         }

         double[] o = Engrave.odds(Engrave.item(new ItemStack(Items.IRON_SWORD)), Engrave.material(new ItemStack(Things.RUNITA.get())), 1, 14, 0, false, false);
         GlyphMagic.LOGGER.info("AUTOTESTE gravacao 300x ferro+runita 14 teclas: {} {} {} esperado {} {} {}", out[0], out[1], out[2], Math.round(o[0] * 300), Math.round(o[1] * 300), Math.round(o[2] * 300));
         before = Math.abs(out[0] / 300.0 - o[0]) + Math.abs(out[2] / 300.0 - o[2]);
      });
      check.accept("a sorte da gravacao bate com o que a tela mostra", () -> before < 0.16);
      check.accept("material e item melhores aumentam a chance", () -> {
         double a = Engrave.odds(0.08, 0.1, 1, 12, 0, false, false)[0], b = Engrave.odds(0.36, 0.36, 1, 12, 0, false, false)[0], c = Engrave.odds(1, 1, 1, 12, 0, false, false)[0];
         GlyphMagic.LOGGER.info("AUTOTESTE chance com 12 teclas: madeira {} ferro {} nulita {}", a, b, c);
         return a < b && b < c;
      });
      check.accept("mais teclas: mais forte e mais arriscado", () -> Engrave.odds(0.5, 0.5, 1, 20, 0, false, false)[2] > Engrave.odds(0.5, 0.5, 1, 8, 0, false, false)[2] && Engrave.power(20) > Engrave.power(8));
      step.at(1, () -> {
         ServerPlayer p = me.get();
         int broke = 0;
         for (int i = 0; i < 80; i++) {
            EngraveMenu m = table(p, new ItemStack(Items.WOODEN_SWORD), "FFF", new ItemStack(Items.AMETHYST_SHARD, 4), true);
            play(p, m, 20, 0);
            broke += m.box.getItem(0).isEmpty() ? 1 : 0;
            p.getInventory().clearContent();
         }

         before = broke;
         menu = table(p, new ItemStack(Things.KIT.get(Gear.NULITA).get(0).get()), "F", new ItemStack(Things.NULITA.get(), 3), false);
         p.getInventory().clearContent();
      });
      check.accept("lacre nunca deixa quebrar", () -> before == 0);
      step.at(1, () -> {
         ServerPlayer p = me.get();
         EngraveMenu m = table(p, new ItemStack(Items.IRON_SWORD), "F", new ItemStack(Things.RUNITA.get(), 4), false);
         m.clickMenuButton(p, EngraveMenu.START);
         for (int i = 0; i < 3; i++) {
            m.clickMenuButton(p, EngraveMenu.MISS);
         }

         before = m.phase() == EngraveMenu.IDLE && (m.box.getItem(0).isEmpty() || Engrave.formula(m.box.getItem(0)) == null) ? 1 : 0;
         EngraveMenu q = table(p, new ItemStack(Items.IRON_CHESTPLATE), "A", new ItemStack(Things.RUNITA.get(), 4), false);
         before += q.missing() != null ? 1 : 0;
         EngraveMenu z = table(p, new ItemStack(Items.IRON_SWORD), "FFF", new ItemStack(Things.RUNITA.get(), 2), false);
         before += z.missing() != null ? 1 : 0;
         p.getInventory().clearContent();
      });
      check.accept("tres erros encerram, laco nao entra em armadura, tripla pede tres materiais", () -> before == 3);
      // ---- item gravado em uso ----
      step.at(3, clean);
      step.at(2, () -> {
         ServerPlayer p = me.get();
         p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
         mob(p, floor.getAsDouble());
         ItemStack s = new ItemStack(Items.IRON_SWORD);
         Engrave.write(s, Formula.of("F"), 20);
         p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
      });
      step.at(25, () -> dummy.hurt(me.get().damageSources().playerAttack(me.get()), 1.0F));
      check.accept("espada gravada dispara a magia no golpe", () -> 400.0F - dummy.getHealth() > 6.0F);
      step.at(3, () -> {
         ServerPlayer p = me.get();
         p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
         ItemStack s = new ItemStack(Items.IRON_CHESTPLATE);
         Engrave.write(s, Formula.of("R"), 18);
         p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, s);
         dummy.setHealth(400.0F);
         p.setHealth(20.0F);
         net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingDamageEvent(p, p.damageSources().mobAttack(dummy), 2.0F));
      });
      step.at(12, () -> {
      });
      check.accept("armadura gravada revida", () -> 400.0F - dummy.getHealth() > 3.0F);
      step.at(20, () -> {
         ServerPlayer p = me.get();
         p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
         dummy.setHealth(400.0F);
         ItemStack s = new ItemStack(Items.BOW);
         Engrave.write(s, Formula.of("G"), 20);
         p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, s);
         var a = new net.minecraft.world.entity.projectile.Arrow(p.level(), p);
         a.shoot(0.0, -0.02, 1.0, 2.0F, 0.0F);
         p.level().addFreshEntity(a);
      });
      check.accept("flecha leva a magia do arco", () -> 400.0F - dummy.getHealth() > 9.0F);
      // ---- estados ----
      step.at(4, () -> {
         ServerPlayer p = me.get();
         clean.run();
         p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
         before = Boons.power(p, Formula.of("F"));
         Magic.cast(new Cast(p, Formula.of("HH"), p.getLookAngle(), 1.0));
      });
      check.accept("pacto de sangue aumenta a forca", () -> Boons.power(me.get(), Formula.of("F")) > before * 1.4);
      step.at(2, () -> {
         ItemStack s = new ItemStack(Things.RELICS.get(Rune.FOGO).get());
         s.getOrCreateTag().putBoolean("Ligada", true);
         Magic.clear();
         me.get().getInventory().add(s);
      });
      check.accept("reliquia do fogo fortalece so o fogo", () -> Boons.power(me.get(), Formula.of("F")) > Boons.power(me.get(), Formula.of("G")) * 1.1);
      step.at(1, () -> me.get().getInventory().clearContent());
      // ---- cercos ----
      BlockPos[] at = {null};
      for (int kind = 0; kind < 3; kind++) {
         int k = kind;
         step.at(3, clean);
         step.at(130, () -> {
            ServerPlayer p = me.get();
            ServerLevel l = p.serverLevel();
            at[0] = new BlockPos(6, (int)floor.getAsDouble(), 6);
            if (k == 0) {
               l.setBlockAndUpdate(at[0], Things.EMBER.get().defaultBlockState());
               Siege.ember(p, at[0], 0);
            } else if (k == 1) {
               l.setBlockAndUpdate(at[0], Things.ANCHOR.get().defaultBlockState());
               Siege.anchor(p, at[0]);
            } else {
               Siege.rift(p, 2);
            }
         });
         check.accept("cerco " + k + " comecou", () -> {
            // o jogador falso nao entra na lista do mundo: o cerco espera alguem de verdade
            int n = Siege.running();
            GlyphMagic.LOGGER.info("AUTOTESTE cerco {} ativos {}", k, n);
            return n == 1;
         });
         step.at(2, Siege::clear);
      }

      // ---- pedestais ----
      step.at(3, clean);
      step.at(1, () -> {
         ServerPlayer p = me.get();
         int[][] q = {{-4, 8, 0}, {0, 9, 5}, {4, 8, 6}};
         for (int[] r : q) {
            p.serverLevel().setBlockAndUpdate(new BlockPos(r[0], (int)floor.getAsDouble(), r[1]), Things.PEDESTAL.get().defaultBlockState().setValue(MagicBlocks.Pedestal.RUNE, r[2]));
         }

         look(p, new Vec3(0.5, floor.getAsDouble() + 0.5, 9.5));
         Story.cast(p, Formula.of("LS"), false);
         before = lit(p, floor.getAsDouble());
         look(p, new Vec3(-3.5, floor.getAsDouble() + 0.5, 8.5));
         Story.cast(p, Formula.of("G"), false);
         before += 10 * lit(p, floor.getAsDouble());
         Story.cast(p, Formula.of("F"), false);
         before += 100 * lit(p, floor.getAsDouble());
      });
      check.accept("pedestais: fusao acende dois, runa errada nada, completar apaga e premia", () -> {
         GlyphMagic.LOGGER.info("AUTOTESTE pedestais {}", before);
         return before == 22 && me.get().getInventory().countItem(Things.RUNITA.get()) >= 5;
      });
      // ---- chefes ----
      for (int r = 0; r <= Guardian.LAST; r++) {
         int k = r;
         step.at(3, clean);
         step.at(1, () -> Mage.of(me.get()).story = false);
         step.at(1, () -> Story.altar(me.get(), new BlockPos(0, (int)floor.getAsDouble() + 2, 6), k));
         check.accept("chefe " + k + " acorda e a redoma so quebra com a runa certa", () -> {
            List<? extends Guardian> l = me.get().serverLevel().getEntities(Things.GUARDIAN.get(), e -> true);
            if (l.size() != 1) {
               return false;
            }

            Guardian g = l.get(0);
            try {
               var ward = Guardian.class.getDeclaredField("WARD");
               ward.setAccessible(true);
               @SuppressWarnings("unchecked")
               var key = (net.minecraft.network.syncher.EntityDataAccessor<Integer>)ward.get(null);
               g.getEntityData().set(key, 100);
            } catch (ReflectiveOperationException e) {
               throw new IllegalStateException(e);
            }

            Rune right = g.key(), wrong = Rune.ALL[(right.ordinal() + 1) % Rune.ALL.length];
            g.tickCount += 20;
            g.touched(Formula.of(String.valueOf(wrong.letter)), true);
            boolean same = g.ward() == 100;
            for (int i = 0; i < 4; i++) {
               g.tickCount += 20;
               g.touched(Formula.of(String.valueOf(right.letter)), true);
            }

            return same && g.ward() == 0 && g.dazed() && g.getMaxHealth() >= 200.0F;
         });
      }

      // ---- a historia inteira, capitulo por capitulo ----
      step.at(3, clean);
      step.at(1, () -> {
         ServerPlayer p = me.get();
         p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
         p.getInventory().clearContent();
         Mage.of(p).story = true;
         for (String s : List.of("G", "R", "V")) {
            Story.cast(p, Formula.of(s), false);
         }
      });
      check.accept("cap 1 -> 2", () -> chapter(me) == Tale.RIFT);
      step.at(1, () -> call("siege", me.get(), Siege.RIFT));
      check.accept("cap 2 -> 3", () -> chapter(me) == Tale.MINE);
      step.at(1, () -> call("progress", me.get(), Tale.MINE, 4));
      check.accept("cap 3 -> 4 com kit de gravacao", () -> chapter(me) == Tale.ENGRAVE && me.get().getInventory().countItem(Things.SEAL.get()) == 1);
      step.at(1, () -> Story.engraved(me.get(), 2, 9));
      check.accept("quebrou: continua no 4 e ganha outra chance", () -> chapter(me) == Tale.ENGRAVE);
      step.at(1, () -> Story.engraved(me.get(), 0, 9));
      check.accept("cap 4 -> 5 com caminho para a aldeia", () -> chapter(me) == Tale.VILLAGE && Mage.of(me.get()).goal != null);
      step.at(1, () -> call("siege", me.get(), Siege.EMBER));
      check.accept("cap 5 -> 6 com caminho para um santuario", () -> chapter(me) == Tale.SEALS && Mage.of(me.get()).goal != null);
      step.at(1, () -> {
         for (int i = 0; i < 3; i++) {
            call("progress", me.get(), Tale.SEALS, 1);
         }
      });
      check.accept("cap 6 -> 7 com caminho para a cripta", () -> chapter(me) == Tale.CRYPT && Mage.of(me.get()).goal != null);
      step.at(1, () -> call("puzzle", me.get(), BlockPos.ZERO));
      check.accept("cap 7 -> 8", () -> chapter(me) == Tale.CROSS);
      step.at(1, () -> call("progress", me.get(), Tale.CROSS, 1));
      check.accept("cap 8 -> 9 com farol na Margem", () -> chapter(me) == Tale.ANCHORS && Mage.of(me.get()).goal != null && Mage.of(me.get()).goal.getString("dim").equals("glyphmagic:margem"));
      step.at(1, () -> {
         for (int i = 0; i < 3; i++) {
            call("siege", me.get(), Siege.ANCHOR);
         }
      });
      check.accept("cap 9 -> 10 com a cela", () -> chapter(me) == Tale.PRISON && Mage.of(me.get()).goal != null);
      step.at(1, () -> call("progress", me.get(), Tale.PRISON, 1));
      check.accept("cap 10 -> 11 com o escritorio", () -> chapter(me) == Tale.SCRIBE && Mage.of(me.get()).goal != null);
      step.at(1, () -> call("progress", me.get(), Tale.SCRIBE, 1));
      check.accept("cap 11 -> 12 com a biblioteca", () -> chapter(me) == Tale.EDITOR && Mage.of(me.get()).goal != null);
      step.at(1, () -> call("progress", me.get(), Tale.EDITOR, 1));
      check.accept("fim do primeiro ato com a caneta do Revisor", () -> chapter(me) == Tale.FORT && me.get().getInventory().hasAnyMatching(s -> Engrave.strength(s) == 30));
      check.accept("a historia sobrevive a salvar e carregar", () -> {
         CompoundTag t = Mage.of(me.get()).write();
         return t.getCompound("conto").getInt("capitulo") == Tale.FORT;
      });
      // ---- contrato ----
      step.at(1, () -> {
         ServerPlayer p = me.get();
         CompoundTag c = new CompoundTag();
         c.putInt("t", 0);
         c.putInt("r", Rune.SANGUE.ordinal());
         c.putInt("q", 2);
         c.putString("nome", "teste");
         Mage.of(p).tale.put("contrato", c);
         Story.cast(p, Formula.of("F"), false);
         Story.cast(p, Formula.of("H"), false);
         Story.cast(p, Formula.of("SH"), false);
      });
      check.accept("contrato conta a runa certa e paga", () -> !Mage.of(me.get()).tale.contains("contrato") && Mage.of(me.get()).tale.getInt("contratos") == 1);
      // ---- a Margem ----
      step.at(1, () -> {
         ServerLevel l = me.get().server.getLevel(Margin.KEY);
         BlockPos p = Margin.land(l, new BlockPos(0, 0, 0), 240);
         GlyphMagic.LOGGER.info("AUTOTESTE chegada na Margem em {}", p.toShortString());
         before = l.getBlockState(p.below()).blocksMotion() && p.getY() > Margin.SEA + 5 ? 1 : 0;
      });
      check.accept("a Margem tem onde pisar", () -> before == 1);
      check.accept("degrau na saida do portal: sai em cima, nao dentro", () -> {
         ServerLevel l = me.get().serverLevel();
         BlockPos q = me.get().blockPosition().offset(6, 0, 6);
         Vec3 door = Vec3.atBottomCenterOf(q), ahead = new Vec3(0.0, 0.0, 1.0);
         for (int y = 0; y < 6; y++) {
            l.setBlockAndUpdate(q.south().above(y), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
         }

         double flat = com.avisnetwork.glyphmagic.world.PortalEntity.exit(l, door, ahead, 2).y;
         l.setBlockAndUpdate(q.south(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
         double step1 = com.avisnetwork.glyphmagic.world.PortalEntity.exit(l, door, ahead, 2).y;
         l.setBlockAndUpdate(q.south(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
         return Math.abs(flat - q.getY()) < 0.1 && Math.abs(step1 - q.getY() - 1.0) < 0.1;
      });
      check.accept("a conta do portal: ida e volta da no mesmo ponto, dos dois lados", () -> {
         ServerLevel l = me.get().serverLevel();
         boolean ok = true;
         for (float[] w : new float[][]{{0, 0}, {90, 180}, {195, 270}, {330, 90}}) {
            var a = Things.PORTAL.get().create(l);
            var b = Things.PORTAL.get().create(l);
            a.testing(new Vec3(10.0, 64.0, 5.0), w[0], new Vec3(-200.5, 80.0, 33.5), w[1]);
            b.testing(new Vec3(-200.5, 80.0, 33.5), w[1], new Vec3(10.0, 64.0, 5.0), w[0]);
            for (double d : new double[]{0.4, -0.4, 0.01}) {
               Vec3 n = com.avisnetwork.glyphmagic.world.PortalEntity.facing(w[0]), x = a.position().add(n.scale(d)).add(n.z * 0.7, 0.5, -n.x * 0.7);
               ok &= b.map(a.map(x)).distanceTo(x) < 1.0E-4 && Math.abs(b.side(a.map(x)) + d) < 1.0E-4 && a.within(x, 0.0) && b.within(a.map(x), 0.0);
            }
         }

         return ok;
      });
      step.at(1, () -> {
         ServerPlayer p = me.get();
         p.getInventory().clearContent();
         CompoundTag t = new CompoundTag();
         t.putString("a", "livre");
         Story.message(p, t);
      });
      // ---- receitas e saques ----
      check.accept("receitas da 5.0 carregadas", () -> {
         long n = me.get().server.getRecipeManager().getRecipes().stream().filter(r -> r.getId().getNamespace().equals(GlyphMagic.MODID)).count();
         GlyphMagic.LOGGER.info("AUTOTESTE receitas {}", n);
         return n >= 55;
      });
      check.accept("o guia so cita receitas, itens e criaturas que existem", () -> {
         int bad = 0;
         var guide = com.avisnetwork.glyphmagic.core.Guide.ALL;
         for (var topic : guide) {
            List<String> l = new java.util.ArrayList<>(List.of("i:" + topic.icon()));
            topic.pages().forEach(x -> l.add(x.art()));
            for (String a : l) {
               for (String s : a.length() < 3 ? new String[0] : a.substring(2).split(",")) {
                  net.minecraft.resources.ResourceLocation id = s.contains(":") ? new net.minecraft.resources.ResourceLocation(s) : GlyphMagic.id(s);
                  boolean ok = switch (a.charAt(0)) {
                     case 'r' -> me.get().server.getRecipeManager().byKey(id).isPresent();
                     case 'i' -> net.minecraftforge.registries.ForgeRegistries.ITEMS.containsKey(id);
                     default -> net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.containsKey(id);
                  };
                  if (!ok) {
                     GlyphMagic.LOGGER.info("AUTOTESTE guia cita o que nao existe: {}", a.charAt(0) + ":" + s);
                     bad++;
                  }
               }
            }
         }

         return bad == 0 && guide.get(com.avisnetwork.glyphmagic.core.Guide.QUILL).icon().equals("pena_margem") && guide.get(com.avisnetwork.glyphmagic.core.Guide.NULITA).icon().equals("nulita_lingote") && guide.get(12).name().equals("Equipamentos");
      });
      check.accept("tabelas de saque e conquistas existem", () -> {
         var d = me.get().server.getLootData();
         int bad = 0;
         for (String s : List.of("chests/aldeia", "chests/ferraria", "chests/cripta", "chests/observatorio", "chests/margem", "chests/biblioteca", "blocks/runita_minerio", "blocks/mesa_gravacao", "entities/borrao", "entities/copista", "chests/masmorra", "chests/galeao", "chests/despensa", "chests/chave_caldeira", "chests/chave_fundo", "chests/chave_zenite", "chests/catedral", "chests/castelo", "blocks/escoria_veio", "blocks/nacar_veio", "blocks/alabastro_veio", "entities/sentinela", "entities/fagulha")) {
            if (d.getLootTable(GlyphMagic.id(s)) == net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
               GlyphMagic.LOGGER.info("AUTOTESTE saque vazio {}", s);
               bad++;
            }
         }

         for (String s : List.of("gravura", "feroz", "quebrou", "brasa", "cripta", "selos", "dez_reliquias", "margem", "ancora", "soltar", "tomar", "escriba", "revisor", "fim", "contratos", "morvane", "nacar", "serafel", "rei", "selo", "frase")) {
            if (me.get().server.getAdvancements().getAdvancement(GlyphMagic.id(s)) == null) {
               GlyphMagic.LOGGER.info("AUTOTESTE conquista ausente {}", s);
               bad++;
            }
         }

         return bad == 0;
      });
      check.accept("cronicas: doze, com texto, e abrem na ordem", () -> {
         var l = com.avisnetwork.glyphmagic.core.Lore.ALL;
         return l.size() == 12 && l.stream().allMatch(t -> !t.pages().isEmpty() && t.pages().stream().allMatch(s -> s.length() > 60)) && l.stream().allMatch(t -> com.avisnetwork.glyphmagic.core.Lore.open(t, Tale.END, 15)) && l.stream().filter(t -> com.avisnetwork.glyphmagic.core.Lore.open(t, 0, 0)).count() == 2;
      });
      step.at(4, () -> {
         Mage m = Mage.of(me.get());
         m.story = true;
         m.chapter = Tale.EDITOR;
         m.tale.remove("titas");
         call("chapter", me.get(), Tale.FORT);
      });
      check.accept("depois do Revisor a historia continua", () -> chapter(me) == Tale.FORT);
      step.at(2, () -> {
         Mage.of(me.get()).tale.putInt("titas", 0b0110);
         call("sealed", me.get(), 0);
      });
      check.accept("chefe ja vencido nao se repete", () -> chapter(me) == Tale.KING);
      step.at(2, () -> call("sealed", me.get(), 3));
      check.accept("falta vestir o Selo", () -> chapter(me) == Tale.WEAR);
      step.at(2, () -> Story.worn(me.get()));
      check.accept("historia termina", () -> chapter(me) == Tale.END && Tale.goal(Tale.END).equals("História concluída"));
      check.accept("arenas e masmorras existem inteiras", () -> {
         int bad = 0;
         for (String s : List.of("fortaleza", "galeao", "nau", "catedral", "castelo", "arena_caldeira", "arena_fundo", "arena_zenite")) {
            var t = me.get().serverLevel().getStructureManager().getOrCreate(GlyphMagic.id(s));
            boolean ok = t.getSize().getX() > 30 && t.filterBlocks(BlockPos.ZERO, new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings(), net.minecraft.world.level.block.Blocks.CAVE_AIR).isEmpty();
            GlyphMagic.LOGGER.info("AUTOTESTE molde {} {}", s, t.getSize());
            bad += ok ? 0 : 1;
         }

         return bad == 0;
      });
      step.at(3, clean);
   }

   private static int chapter(Supplier<ServerPlayer> me) {
      return Mage.of(me.get()).chapter;
   }

   private static void call(String name, Object... args) {
      try {
         for (var m : Story.class.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
               m.setAccessible(true);
               m.invoke(null, args);
               return;
            }
         }

         throw new IllegalStateException(name);
      } catch (ReflectiveOperationException e) {
         throw new IllegalStateException(e);
      }
   }

   private static void look(ServerPlayer p, Vec3 at) {
      Vec3 d = at.subtract(p.getEyePosition());
      p.setYRot((float)Math.toDegrees(Math.atan2(-d.x, d.z)));
      p.setYHeadRot(p.getYRot());
      p.setXRot((float)-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
   }

   private static int lit(ServerPlayer p, double floor) {
      int n = 0;
      for (BlockPos q : BlockPos.betweenClosed(new BlockPos(-6, (int)floor, 5), new BlockPos(6, (int)floor, 12))) {
         var s = p.serverLevel().getBlockState(q);
         n += s.is(Things.PEDESTAL.get()) && s.getValue(MagicBlocks.Pedestal.LIT) ? 1 : 0;
      }

      return n;
   }
}
