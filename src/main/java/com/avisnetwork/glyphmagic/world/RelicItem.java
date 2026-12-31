package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.core.Rune;
import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** O que cada guardiao deixa: ate tres ligadas ao mesmo tempo, em qualquer lugar do inventario. */
public class RelicItem extends Item {
   public static final int MAX = 3;
   public final Rune rune;

   public RelicItem(Rune rune, Properties p) {
      super(p);
      this.rune = rune;
   }

   public static boolean on(ItemStack s) {
      return s.getItem() instanceof RelicItem && s.hasTag() && s.getTag().getBoolean("Ligada");
   }

   public static boolean has(Player p, Rune r) {
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         ItemStack s = p.getInventory().getItem(i);
         if (on(s) && ((RelicItem)s.getItem()).rune == r) {
            return true;
         }
      }

      return false;
   }

   public static double power(Player p, Formula f) {
      double k = 1.0;
      for (Rune r : Rune.ALL) {
         if (f.runes.contains(r) && has(p, r)) {
            k += 0.15;
         }
      }

      return k;
   }

   private static int count(Player p) {
      int n = 0;
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         n += on(p.getInventory().getItem(i)) ? 1 : 0;
      }

      return n;
   }

   private String perk() {
      return switch (this.rune) {
         case FOGO -> "O fogo não te machuca";
         case GELO -> "Quem te bate fica lento";
         case RAIO -> "Você corre mais";
         case VENTO -> "Você pula mais alto e não se machuca caindo";
         case TERRA -> "Você aguenta mais pancada";
         case LUZ -> "Você enxerga no escuro";
         case SOMBRA -> "Agachado, você fica invisível";
         case ARCANO -> "+30 de mana máxima";
         case METAL -> "Itens caídos voam até você";
         case SANGUE -> "Seus golpes curam";
      };
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
      ItemStack s = p.getItemInHand(hand);
      if (p instanceof ServerPlayer sp) {
         boolean now = !on(s);
         if (now && has(p, this.rune)) {
            Casting.say(sp, "§7Outra igual já está ligada");
         } else if (now && count(p) >= MAX) {
            Casting.say(sp, "§7Só " + MAX + " relíquias ligadas por vez: desligue uma");
         } else {
            s.getOrCreateTag().putBoolean("Ligada", now);
            Casting.say(sp, now ? "§d" + s.getHoverName().getString() + " ligada" : "§7" + s.getHoverName().getString() + " desligada");
            Fx.sound(sp.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2, now ? 1.5 : 0.7);
            if (now) {
               new Fx(FxMsg.CIRCLE, p).size(1.5).p(6).color(this.rune.c1, this.rune.c2).life(24).send(sp.serverLevel());
            }
         }
      }

      return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
   }

   private static void give(Player p, MobEffect e, int level, int ticks) {
      p.addEffect(new MobEffectInstance(e, ticks, level, true, false, false));
   }

   @Override
   public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean held) {
      if (l.isClientSide || !(e instanceof Player p) || !on(s)) {
         return;
      }

      if (p.tickCount % 20 == 0 && count(p) > MAX) { // guardou ligada num bau e ligou outras: nao vale
         s.getTag().putBoolean("Ligada", false);
         return;
      }

      if (this.rune == Rune.METAL) {
         if (p.tickCount % 2 == 0 && !p.isShiftKeyDown()) {
            for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6.0), i -> !i.hasPickUpDelay())) {
               i.setDeltaMovement(i.getDeltaMovement().scale(0.6).add(p.position().add(0.0, 0.6, 0.0).subtract(i.position()).normalize().scale(0.18)));
               i.hurtMarked = true;
            }
         }

         return;
      }

      if (p.tickCount % 20 != 0 && this.rune != Rune.SOMBRA) {
         return;
      }

      switch (this.rune) {
         case FOGO -> give(p, MobEffects.FIRE_RESISTANCE, 0, 60);
         case RAIO -> give(p, MobEffects.MOVEMENT_SPEED, 0, 60);
         case VENTO -> give(p, MobEffects.JUMP, 1, 60);
         case TERRA -> give(p, MobEffects.DAMAGE_RESISTANCE, 0, 60);
         case LUZ -> give(p, MobEffects.NIGHT_VISION, 0, 320);
         case SOMBRA -> {
            if (p.isShiftKeyDown() && p.tickCount % 5 == 0) {
               give(p, MobEffects.INVISIBILITY, 0, 12);
            }
         }
         default -> {
         }
      }
   }

   @Override
   public boolean isFoil(ItemStack s) {
      return on(s);
   }

   @Override
   public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
      t.add(Component.literal("§7" + this.perk()));
      t.add(Component.literal("§7Magias com " + this.rune.title + " ficam 15% mais fortes"));
      t.add(Component.literal(on(s) ? "§dLigada" : "§8Desligada (botão direito liga, até " + MAX + ")"));
   }
}
