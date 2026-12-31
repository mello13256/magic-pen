package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.net.FxMsg;
import com.avisnetwork.glyphmagic.net.Net;
import com.avisnetwork.glyphmagic.story.Story;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A mesa por dentro. O cliente so conta que tecla foi apertada; quem confere e sorteia e o servidor. */
public final class EngraveMenu extends AbstractContainerMenu {
   public static final int IDLE = 0, PLAY = 1;
   public static final int START = 0, SEAL = 1, MISS = 2, KEY = 10;
   public final Container box = new SimpleContainer(4) {
      @Override
      public void setChanged() {
         super.setChanged();
         EngraveMenu.this.slotsChanged(this);
      }
   };
   private final ContainerLevelAccess where;
   private final Player player;
   private final DataSlot phase = DataSlot.standalone(), keys = DataSlot.standalone(), cracks = DataSlot.standalone(), step = DataSlot.standalone();
   private int[] order = new int[0];

   /** No cliente. */
   public EngraveMenu(int id, Inventory inv) {
      this(id, inv, ContainerLevelAccess.NULL);
   }

   public EngraveMenu(int id, Inventory inv, ContainerLevelAccess where) {
      super(Things.ENGRAVE.get(), id);
      this.where = where;
      this.player = inv.player;
      this.slot(0, 26, 24);
      this.slot(1, 26, 50);
      this.slot(2, 50, 24);
      this.slot(3, 50, 50);
      for (int y = 0; y < 3; y++) {
         for (int x = 0; x < 9; x++) {
            this.addSlot(new Locked(inv, 9 + y * 9 + x, 8 + x * 18, 108 + y * 18));
         }
      }

      for (int x = 0; x < 9; x++) {
         this.addSlot(new Locked(inv, x, 8 + x * 18, 166));
      }

      this.addDataSlot(this.phase);
      this.addDataSlot(this.keys);
      this.addDataSlot(this.cracks);
      this.addDataSlot(this.step);
   }

   /** Durante o minigame ninguem mexe em nada. */
   private class Locked extends Slot {
      Locked(Container c, int i, int x, int y) {
         super(c, i, x, y);
      }

      @Override
      public boolean mayPickup(Player p) {
         return EngraveMenu.this.phase() == IDLE && super.mayPickup(p);
      }

      @Override
      public boolean mayPlace(ItemStack s) {
         return EngraveMenu.this.phase() == IDLE && super.mayPlace(s);
      }
   }

   private void slot(int i, int x, int y) {
      this.addSlot(new Locked(this.box, i, x, y) {
         @Override
         public boolean mayPlace(ItemStack s) {
            return super.mayPlace(s) && accepts(i, s);
         }

         @Override
         public int getMaxStackSize() {
            return i == 0 ? 1 : 64;
         }
      });
   }

   static boolean accepts(int i, ItemStack s) {
      return switch (i) {
         case 0 -> Engrave.fits(s);
         case 1 -> s.is(Things.ORB.get()) && OrbItem.formula(s) != null;
         case 2 -> Engrave.material(s) >= 0.0;
         default -> s.is(Things.SEAL.get());
      };
   }

   public int phase() {
      return this.phase.get();
   }

   public int keys() {
      return this.keys.get();
   }

   public int cracks() {
      return this.cracks.get();
   }

   public int step() {
      return this.step.get();
   }

   public ItemStack item() {
      return this.box.getItem(0);
   }

   public Formula formula() {
      return this.box.getItem(1).isEmpty() ? null : OrbItem.formula(this.box.getItem(1));
   }

   public boolean unstable() {
      return this.box.getItem(2).is(Things.UNSTABLE.get());
   }

   public boolean sealed() {
      return !this.box.getItem(3).isEmpty();
   }

   /** O que falta para comecar, ou null se esta tudo pronto. */
   public String missing() {
      Formula f = this.formula();
      if (this.item().isEmpty()) {
         return "Ponha uma arma, ferramenta ou armadura";
      }

      if (f == null) {
         return "Ponha uma esfera com a magia";
      }

      String no = Engrave.refuse(this.item(), f);
      if (no != null) {
         return no;
      }

      if (this.box.getItem(2).isEmpty()) {
         return "Ponha o material da composição";
      }

      int n = Engrave.amount(f);
      return this.box.getItem(2).getCount() < n ? "Essa magia pede " + n + " do material" : null;
   }

   public double[] odds(int more) {
      Formula f = this.formula();
      return f == null || this.item().isEmpty() || this.box.getItem(2).isEmpty() ? null
         : Engrave.odds(Engrave.item(this.item()), Engrave.material(this.box.getItem(2)), f.level(), this.keys() + more, this.cracks(), this.unstable(), this.sealed());
   }

   // ---- o jogo ----

   @Override
   public boolean clickMenuButton(Player p, int id) {
      if (!(p instanceof ServerPlayer sp)) {
         return true;
      }

      if (id == START && this.phase() == IDLE && this.missing() == null) {
         this.order = new int[Engrave.MOST + Engrave.CRACKS + 1];
         for (int i = 0; i < this.order.length; i++) {
            do {
               this.order[i] = sp.getRandom().nextInt(Engrave.KEYS.length());
            } while (i > 0 && this.order[i] == this.order[i - 1]);
         }

         this.keys.set(0);
         this.cracks.set(0);
         this.step.set(0);
         this.phase.set(PLAY);
         CompoundTag t = new CompoundTag();
         t.putIntArray("teclas", this.order);
         Net.toPlayer(sp, "gravar", t);
         this.at(sp, SoundEvents.BEACON_ACTIVATE, 0.7F, 1.7F);
         return true;
      }

      if (this.phase() != PLAY) {
         return false;
      }

      if (id == SEAL) {
         if (this.keys() >= Engrave.MIN) {
            this.finish(sp, false);
         }

         return true;
      }

      if (id == MISS || id >= KEY && id < KEY + Engrave.KEYS.length()) {
         boolean right = id != MISS && this.step() < this.order.length && this.order[this.step()] == id - KEY;
         this.step.set(this.step() + 1);
         if (right) {
            this.keys.set(this.keys() + 1);
            this.at(sp, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 0.7F + this.keys() * 0.045F);
            if (this.keys() >= Engrave.MOST) {
               this.finish(sp, false);
            }
         } else {
            this.cracks.set(this.cracks() + 1);
            this.at(sp, SoundEvents.GLASS_BREAK, 0.8F, 1.3F - this.cracks() * 0.2F);
            if (this.cracks() >= Engrave.CRACKS) {
               this.finish(sp, this.keys() < Engrave.MIN);
            }
         }

         return true;
      }

      return false;
   }

   private void at(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float v, float pitch) {
      p.level().playSound(null, p.blockPosition(), s, net.minecraft.sounds.SoundSource.BLOCKS, v, pitch);
   }

   private void finish(ServerPlayer p, boolean lost) {
      Formula f = this.formula();
      double[] o = this.odds(0);
      this.phase.set(IDLE);
      if (f == null || o == null) {
         return;
      }

      double roll = p.getRandom().nextDouble();
      int out = !lost && roll < o[0] ? 0 : roll < o[0] + o[1] || o[2] <= 0.0 ? 1 : 2;
      int strength = Engrave.strength(this.keys(), this.unstable());
      // O selo so gasta quando a sorte teria quebrado o item.
      if (out == 1 && this.sealed()) {
         double[] bare = Engrave.odds(Engrave.item(this.item()), Engrave.material(this.box.getItem(2)), f.level(), this.keys(), this.cracks(), this.unstable(), false);
         if (roll >= bare[0] + bare[1] && bare[2] > 0.0) {
            this.box.removeItem(3, 1);
         }
      }

      this.box.removeItem(1, 1);
      this.box.removeItem(2, Engrave.amount(f));
      ItemStack s = this.item();
      String name = s.getHoverName().getString();
      Vec3[] mid = {p.position().add(p.getLookAngle().scale(1.5)).add(0.0, 1.0, 0.0)};
      this.where.execute((l, b) -> mid[0] = Vec3.atCenterOf(b).add(0.0, 0.8, 0.0));
      ServerLevel l = p.serverLevel();
      if (out == 0) {
         Engrave.write(s, f, strength);
         this.box.setItem(0, s);
         new Fx(FxMsg.CIRCLE, mid[0]).size(1.6).p(8).color(f.c1(), f.c2()).life(40).send(l);
         new Fx(FxMsg.BURST, mid[0]).size(1.6).p(f.main().style).color(f.c1(), f.c2()).life(30).send(l);
         new Fx(FxMsg.PILLAR, mid[0].add(0.0, -0.6, 0.0)).size(0.7).p(7).color(f.c1(), f.c2()).life(24).send(l);
         this.at(p, SoundEvents.ENCHANTMENT_TABLE_USE, 1.4F, 1.0F);
         this.at(p, SoundEvents.PLAYER_LEVELUP, 0.6F, 1.4F);
         p.giveExperiencePoints(4 + strength * f.level());
      } else if (out == 1) {
         if (s.hurt(s.getMaxDamage() / 12, p.getRandom(), p)) {
            s.setDamageValue(s.getMaxDamage() - 1);
         }

         this.box.setItem(0, s);
         Fx.sound(l, mid[0], SoundEvents.FIRE_EXTINGUISH, 0.9, 0.8);
         new Fx(FxMsg.CLOUD, mid[0]).size(0.6).color(0x8A8073, 0xCFC6B8).life(24).send(l);
      } else {
         this.box.setItem(0, ItemStack.EMPTY);
         ItemStack bits = new ItemStack(Things.UNSTABLE.get(), 1 + (int)(Engrave.item(s) * 2.5));
         if (!p.getInventory().add(bits)) {
            p.drop(bits, false);
         }

         new Fx(FxMsg.SHOCK, mid[0]).size(5.0).color(f.c1(), 0xFFFFFF).life(16).send(l);
         new Fx(FxMsg.BURST, mid[0]).size(2.2).p(10).color(f.c1(), 0xFFFFFF).life(34).send(l);
         new Fx(FxMsg.SHAKE, mid[0]).size(0.7).life(12).send(l);
         this.at(p, SoundEvents.ITEM_BREAK, 1.4F, 0.6F);
         this.at(p, SoundEvents.GENERIC_EXPLODE, 0.6F, 1.5F);
      }

      CompoundTag t = new CompoundTag();
      t.putInt("r", out);
      t.putInt("f", strength);
      t.putString("id", f.id);
      t.putString("item", name);
      Net.toPlayer(p, "gravou", t);
      Story.engraved(p, out, strength);
      this.broadcastChanges();
   }

   // ---- chatices de menu ----

   @Override
   public ItemStack quickMoveStack(Player p, int i) {
      Slot from = this.slots.get(i);
      if (this.phase() != IDLE || !from.hasItem()) {
         return ItemStack.EMPTY;
      }

      ItemStack s = from.getItem(), old = s.copy();
      if (i < 4) {
         if (!this.moveItemStackTo(s, 4, 40, true)) {
            return ItemStack.EMPTY;
         }
      } else {
         boolean moved = false;
         for (int k = 0; k < 4 && !moved; k++) {
            moved = accepts(k, s) && this.moveItemStackTo(s, k, k + 1, false);
         }

         if (!moved) {
            return ItemStack.EMPTY;
         }
      }

      if (s.isEmpty()) {
         from.set(ItemStack.EMPTY);
      } else {
         from.setChanged();
      }

      return old;
   }

   @Override
   public boolean stillValid(Player p) {
      return stillValid(this.where, p, Things.TABLE.get());
   }

   @Override
   public void removed(Player p) {
      if (p instanceof ServerPlayer sp && this.phase() == PLAY) {
         this.finish(sp, true); // largou no meio: falha
      }

      super.removed(p);
      this.clearContainer(p, this.box);
   }

   public BlockPos spot() {
      return this.where.evaluate((l, b) -> b).orElse(this.player.blockPosition());
   }
}
