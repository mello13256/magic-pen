package com.avisnetwork.glyphmagic.item;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.platform.Platform;
import com.avisnetwork.glyphmagic.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class TomeGift {
   private TomeGift() {
   }

   public static void onLogin(ServerPlayer player) {
      Platform platform = Platform.get();
      if (!platform.tomeGiven(player)) {
         platform.setTomeGiven(player);
         ItemStack tome = new ItemStack((ItemLike)ModContent.SPELL_TOME.get());
         if (!player.getInventory().add(tome)) {
            player.drop(tome, false);
         }

         Mc.sendSystemMessage(player, Mc.tr("message.glyphmagic.tome_gift").withStyle(ChatFormatting.LIGHT_PURPLE));
      }
   }
}
