package com.avisnetwork.glyphmagic.item;

import com.avisnetwork.glyphmagic.ClientBridge;
import com.avisnetwork.glyphmagic.compat.Mc;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public class SpellTomeItem extends Item {
   public SpellTomeItem(Properties props) {
      super(props);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (Mc.isClientSide(level)) {
         ClientBridge.openTome.run();
      }

      return InteractionResultHolder.sidedSuccess(stack, Mc.isClientSide(level));
   }

   public boolean isFoil(ItemStack stack) {
      return true;
   }
}
