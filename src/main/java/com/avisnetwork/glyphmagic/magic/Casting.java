package com.avisnetwork.glyphmagic.magic;

import com.avisnetwork.glyphmagic.blocks.Program;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.world.OrbItem;
import com.avisnetwork.glyphmagic.world.PortalEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Porta de entrada do servidor: confere os pedidos do jogador antes de virar magia. */
public final class Casting {
   private static final Map<UUID, Long> LAST = new HashMap<>();

   private Casting() {
   }

   public static void message(ServerPlayer p, String type, CompoundTag d) {
      switch (type) {
         case "conjurar" -> cast(p, d);
         case "laco" -> {
            switch (d.getInt("a")) {
               case 0 -> Lasso.scroll(p, d.getDouble("v"));
               case 1 -> Lasso.hurl(p);
               default -> Lasso.release(p);
            }
         }
         case "desfazer" -> {
            boolean all = d.getBoolean("todas");
            int n = PortalEntity.dismiss(p, all);
            if (n == 0 || all) {
               n += Magic.dismiss(p, all);
            }

            say(p, n == 0 ? "§7Nenhuma magia sua por aqui" : all ? "§dTodas as suas magias se desfizeram" : "§dMagia desfeita");
         }
         case "portal" -> PortalEntity.choose(p, d);
         case "selo" -> Regalia.rune(p, d.getBoolean("tudo"));
         case "historia" -> com.avisnetwork.glyphmagic.story.Story.message(p, d);
         default -> {
         }
      }
   }

   public static void say(ServerPlayer p, String s) {
      p.displayClientMessage(Component.literal(s), true);
   }

   private static void fail(ServerPlayer p, String why) {
      CompoundTag t = new CompoundTag();
      t.putString("t", why);
      Net.toPlayer(p, "falhou", t);
      Fx.sound(p.serverLevel(), p.position(), SoundEvents.FIRE_EXTINGUISH, 0.4, 1.8);
   }

   private static void cast(ServerPlayer p, CompoundTag d) {
      if (!p.isAlive() || p.isSpectator()) {
         return;
      }

      long now = p.level().getGameTime();
      Long last = LAST.get(p.getUUID());
      if (last != null && now - last < 4L && now >= last) {
         return;
      }

      if (Lasso.holding(p)) {
         fail(p, "Suas mãos estão no laço: só dá para usar esferas e itens");
         return;
      }

      if (Regalia.busy(p)) {
         return;
      }

      LAST.put(p.getUUID(), now);
      boolean store = d.getBoolean("guardar");
      Mage m = Mage.of(p);
      if (d.contains("programa")) {
         CompoundTag prog = d.getCompound("programa");
         Program pr = Program.read(prog);
         if (pr == null) {
            fail(p, "Essa magia está vazia");
         } else if (!pr.known(m)) {
            fail(p, "Essa magia usa uma runa que foi riscada");
         } else if (!m.spend(p, pr.cost())) {
            fail(p, "Falta mana");
         } else if (store) {
            give(p, OrbItem.program(pr.write()), pr.color);
         } else {
            pr.run(new Cast(p, pr.look(), p.getLookAngle(), pr.power * Regalia.power(p)));
         }

         return;
      }

      Formula f = Formula.of(d.getString("magia"));
      if (f == null) {
         return;
      }

      for (Rune r : f.runes) {
         if (!m.knows(r)) {
            fail(p, "A runa de " + r.title + " está riscada: use outra");
            return;
         }
      }

      int blood = f.infusion == null ? f.blood() : 0;
      if (blood > 0 && !p.isCreative()) {
         if (p.getHealth() <= blood + 0.5F) {
            fail(p, "Sangue de menos para " + f.name);
            return;
         }

         p.setHealth(p.getHealth() - blood);
         new Fx(FxMsg.BURST, Cast.center(p)).size(0.7).p(11).color(Rune.SANGUE.c1, Rune.SANGUE.c2).life(18).send(p.serverLevel());
      }

      if (!m.spend(p, f.cost())) {
         fail(p, "Falta mana para " + f.name);
         return;
      }

      Weave.learn(p, f);
      m.last = f.id;
      com.avisnetwork.glyphmagic.story.Story.cast(p, f, store);
      if (store) {
         give(p, OrbItem.of(f.id), f.c1());
         return;
      }

      Cast c = new Cast(p, f, p.getLookAngle(), Boons.power(p, f));
      List<Vec3[]> strokes = new ArrayList<>();
      ListTag l = d.getList("riscos", Tag.TAG_COMPOUND);
      for (int i = 0; i < Math.min(3, l.size()); i++) {
         CompoundTag s = l.getCompound(i);
         strokes.add(new Vec3[]{new Vec3(s.getDouble("ax"), s.getDouble("ay"), s.getDouble("az")), new Vec3(s.getDouble("bx"), s.getDouble("by"), s.getDouble("bz"))});
      }

      c.strokes = strokes;
      if (d.getBoolean("armadilha")) {
         String no = Weave.trap(p, c);
         if (no != null) {
            m.gain(f.cost());
            if (blood > 0 && !p.isCreative()) {
               p.heal(blood);
            }

            fail(p, no);
         }

         return;
      }

      boolean again = Works.charged(p);
      if (again) {
         Works.spice(c);
         m.gain(f.cost());
         c.delay(6, () -> {
            Cast two = new Cast(p, f, p.getLookAngle(), Boons.power(p, f) * 0.8);
            two.strokes = strokes;
            two.repeat = 1;
            Magic.cast(Works.spice(two));
         });
      }

      if (!Magic.cast(c)) {
         m.gain(f.cost());
         if (blood > 0 && !p.isCreative()) {
            p.heal(blood);
         }

         fail(p, c.failed == null ? "A magia escapou" : c.failed);
      }
   }

   private static void give(ServerPlayer p, ItemStack s, int color) {
      if (!p.getInventory().add(s)) {
         p.drop(s, false);
      }

      Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(1.4));
      new Fx(FxMsg.BURST, at).size(0.6).p(5).color(color, 0xFFFFFF).life(24).send(p.serverLevel());
      Fx.sound(p.serverLevel(), at, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6, 1.6);
      Fx.sound(p.serverLevel(), at, SoundEvents.BOTTLE_FILL_DRAGONBREATH, 0.8, 1.4);
   }

   /** Solta a magia de uma esfera: de graca e vale ate segurando o laco. */
   public static boolean orb(ServerPlayer p, ItemStack s) {
      Formula f = OrbItem.formula(s);
      if (f != null) {
         if (f.form.equals("A") && Lasso.holding(p)) {
            return false;
         }

         Cast c = new Cast(p, f, p.getLookAngle(), Boons.power(p, f));
         if (Magic.cast(c)) {
            return true;
         }

         fail(p, c.failed == null ? "A magia escapou" : c.failed);
         return false;
      }

      Program pr = Program.read(s.getTagElement("Programa"));
      if (pr != null) {
         pr.run(new Cast(p, pr.look(), p.getLookAngle(), pr.power * Regalia.power(p)));
         return true;
      }

      return false;
   }
}
