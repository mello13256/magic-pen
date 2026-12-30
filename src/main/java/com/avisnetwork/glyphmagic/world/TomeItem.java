package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.client.ItemLook;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public class TomeItem extends Item {
   /** O cliente troca por quem abre a tela. */
   public static Runnable open = () -> {};

   public TomeItem(Properties p) {
      super(p);
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      if (level.isClientSide) {
         open.run();
      }

      return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
   }

   @Override
   public void appendHoverText(ItemStack s, Level level, List<Component> l, TooltipFlag f) {
      l.add(Component.literal("§7Ele fala. Às vezes até ajuda."));
   }

   @Override
   public void initializeClient(Consumer<IClientItemExtensions> c) {
      c.accept(ItemLook.INSTANCE);
   }
}
