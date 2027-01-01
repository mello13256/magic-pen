package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.client.ItemLook;
import com.avisnetwork.glyphmagic.core.Formula;
import com.avisnetwork.glyphmagic.magic.Casting;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** Uma magia guardada numa esfera de luz: usar solta na hora, sem desenhar e sem mana. */
public class OrbItem extends Item {
   public OrbItem(Properties p) {
      super(p);
   }

   public static ItemStack of(String formula) {
      ItemStack s = new ItemStack(Things.ORB.get());
      s.getOrCreateTag().putString("Magia", formula);
      return s;
   }

   public static ItemStack program(CompoundTag program) {
      ItemStack s = new ItemStack(Things.ORB.get());
      s.getOrCreateTag().put("Programa", program.copy());
      return s;
   }

   public static Formula formula(ItemStack s) {
      CompoundTag t = s.getTag();
      return t == null ? null : Formula.of(t.getString("Magia"));
   }

   public static int[] colors(ItemStack s) {
      Formula f = formula(s);
      if (f != null) {
         return new int[]{f.c1(), f.c2(), f.main().style, f.level()};
      }

      CompoundTag t = s.getTagElement("Programa");
      return t == null ? new int[]{0xBBBBCC, 0xFFFFFF, 5, 1} : new int[]{t.getInt("cor"), 0xFFFFFF, 4, 3};
   }

   @Override
   public Component getName(ItemStack s) {
      Formula f = formula(s);
      CompoundTag t = s.getTagElement("Programa");
      return Component.literal(f != null ? "Esfera: " + f.name : t != null ? "Esfera: " + t.getString("nome") : "Esfera Vazia");
   }

   @Override
   public void appendHoverText(ItemStack s, Level level, List<Component> l, TooltipFlag flag) {
      Formula f = formula(s);
      if (f != null) {
         StringBuilder b = new StringBuilder("§7");
         if (!Pages.known.test(f)) {
            b.append("Você ainda não sabe como desenhar esta");
         } else f.runes.forEach(r -> b.append(b.length() > 2 ? " + " : "").append(r.title));
         l.add(Component.literal(b.toString()));
      }

      l.add(Component.literal("§8Botão direito: solta na hora, sem gastar mana"));
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack s = player.getItemInHand(hand);
      if (player instanceof ServerPlayer p) {
         if (!Casting.orb(p, s)) {
            return InteractionResultHolder.fail(s);
         }

         if (!p.isCreative()) {
            s.shrink(1);
         }

         p.getCooldowns().addCooldown(this, 8);
      }

      return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
   }

   @Override
   public void initializeClient(Consumer<IClientItemExtensions> c) {
      c.accept(ItemLook.INSTANCE);
   }
}
