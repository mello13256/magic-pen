package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.magic.Regalia;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/** O amuleto do Selo de Verdete. Amaldicoado: tem dono, e volta para ele. */
public class SealItem extends Item {
   public SealItem(Properties p) {
      super(p);
   }

   public static UUID owner(ItemStack s) {
      return s.hasTag() && s.getTag().hasUUID("Dono") ? s.getTag().getUUID("Dono") : null;
   }

   public static void own(ItemStack s, Player p) {
      s.getOrCreateTag().putUUID("Dono", p.getUUID());
      s.getTag().putString("Nome", p.getGameProfile().getName());
   }

   /** Reaparece ja voando, sem esperar o instante de quem acabou de cair. */
   public static void hot(ItemEntity e) {
      e.getItem().getOrCreateTag().putBoolean("Quente", true);
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand hand) {
      ItemStack s = p.getItemInHand(hand);
      if (p instanceof ServerPlayer sp) {
         return Regalia.wear(sp, s) ? InteractionResultHolder.consume(s) : InteractionResultHolder.pass(s);
      }

      return InteractionResultHolder.consume(s);
   }

   /** Quem carrega e o dono: se outra pessoa roubou, agora e dela. */
   @Override
   public void inventoryTick(ItemStack s, Level l, Entity e, int slot, boolean held) {
      if (s.hasTag() && s.getTag().contains("Quente")) {
         s.getTag().remove("Quente");
      }

      if (!l.isClientSide && e instanceof Player p && !p.getUUID().equals(owner(s))) {
         boolean stolen = owner(s) != null;
         own(s, p);
         if (stolen && p instanceof ServerPlayer sp) {
            com.avisnetwork.glyphmagic.magic.Casting.say(sp, "§aO Selo mudou de dono: agora ele volta para você");
         }
      }
   }

   /** Verdadeiro: o voo e nosso e o jogo nao mexe no item. O cliente sabe pelo "sem gravidade", que vem do servidor. */
   @Override
   public boolean onEntityItemUpdate(ItemStack s, ItemEntity e) {
      return e.level().isClientSide ? e.isNoGravity() : Regalia.fly(e);
   }

   @Override
   public int getEntityLifespan(ItemStack s, Level l) {
      return Integer.MAX_VALUE;
   }

   @Override
   public boolean canBeHurtBy(DamageSource d) {
      return false;
   }

   @Override
   public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
      t.add(Component.literal("§2§oMítico"));
      t.add(Component.literal("§7Botão direito: a armadura se monta em você"));
      t.add(Component.literal("§a+40% de força nas magias, +35% de mana"));
      t.add(Component.literal("§aSuas magias ficam verdes"));
      t.add(Component.literal("§8Amaldiçoado: se cair, volta voando para o dono"));
      if (s.hasTag() && s.getTag().contains("Nome")) {
         t.add(Component.literal("§8Dono: " + s.getTag().getString("Nome")));
      }
   }

   @Override
   public void initializeClient(Consumer<IClientItemExtensions> c) {
      c.accept(com.avisnetwork.glyphmagic.client.ItemLook.INSTANCE);
   }
}
