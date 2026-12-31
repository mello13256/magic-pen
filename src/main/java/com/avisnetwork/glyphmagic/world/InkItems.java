package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.magic.Casting;
import com.avisnetwork.glyphmagic.magic.Fx;
import com.avisnetwork.glyphmagic.magic.Mage;
import com.avisnetwork.glyphmagic.net.FxMsg;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Frasco de tinta, Pena da Margem e itens com uma linha de explicacao. */
public final class InkItems {
   private InkItems() {
   }

   /** Item comum com texto de ajuda. */
   public static class Noted extends Item {
      private final String[] notes;

      public Noted(Properties p, String... notes) {
         super(p);
         this.notes = notes;
      }

      @Override
      public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
         for (String n : this.notes) {
            t.add(Component.literal("§7" + n));
         }
      }
   }

   /** Devolve mana. */
   public static final class Flask extends Noted {
      private final int mana;

      public Flask(int mana, Properties p) {
         super(p, "Devolve " + mana + " de mana");
         this.mana = mana;
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         return ItemUtils.startUsingInstantly(l, p, h);
      }

      @Override
      public UseAnim getUseAnimation(ItemStack s) {
         return UseAnim.DRINK;
      }

      @Override
      public int getUseDuration(ItemStack s) {
         return 20;
      }

      @Override
      public ItemStack finishUsingItem(ItemStack s, Level l, LivingEntity e) {
         if (e instanceof ServerPlayer p) {
            Mage.of(p).gain(this.mana);
            new Fx(FxMsg.AURA, p).p(4).color(0x8A5CFF, 0xE8D8FF).life(20).send(p.serverLevel());
            Fx.sound(p.serverLevel(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.2, 1.3);
         }

         if (e instanceof Player p && !p.getAbilities().instabuild) {
            s.shrink(1);
            if (s.isEmpty()) {
               return new ItemStack(Items.GLASS_BOTTLE);
            }

            if (!p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
               p.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
         }

         return s;
      }
   }

   /** Rasga a pagina: abre um portal para a Margem, ou de volta para onde voce estava. */
   public static final class Quill extends Noted {
      public Quill(Properties p) {
         super(p, "Abre uma passagem para a Margem", "Usada lá, traz você de volta");
      }

      @Override
      public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
         ItemStack s = p.getItemInHand(h);
         if (p instanceof ServerPlayer sp) {
            if (!Margin.open(sp)) {
               return InteractionResultHolder.fail(s);
            }

            p.getCooldowns().addCooldown(this, 100);
            s.hurtAndBreak(1, p, q -> q.broadcastBreakEvent(h));
            Casting.say(sp, "§d" + (Margin.is(l) ? "De volta" : "A página se abriu: atravesse"));
         }

         return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
      }

      @Override
      public boolean isFoil(ItemStack s) {
         return true;
      }
   }
}
