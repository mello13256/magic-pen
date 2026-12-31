package com.avisnetwork.glyphmagic.world;

import com.avisnetwork.glyphmagic.magic.Marks;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeMod;

/** Malho, fisga, arco e ampulheta. Sozinhos sao bons; juntos escrevem a frase inteira. */
public class Mythic extends Item {
   public static final Set<String> MODELS = Set.of("selo", "malho", "fisga", "arco", "ampulheta");
   public static final List<Mythic> ITEMS = new ArrayList<>();
   private static final UUID REACH = UUID.fromString("0f6b41a2-3f5e-4a5e-9d53-1f2a87c1e001");
   public final int kind;
   private final double damage, speed;
   private final String[] notes;
   private Multimap<Attribute, AttributeModifier> attributes;

   public Mythic(int kind, double damage, double speed, Properties p, String... notes) {
      super(p);
      this.kind = kind;
      this.damage = damage;
      this.speed = speed;
      this.notes = notes;
      ITEMS.add(this);
   }

   /** Carrega os quatro? */
   public static boolean all(Player p) {
      int have = 0;
      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         if (p.getInventory().getItem(i).getItem() instanceof Mythic m) {
            have |= 1 << m.kind;
         }
      }

      return have == 15;
   }

   @Override
   public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot s) {
      if (s != EquipmentSlot.MAINHAND || this.damage <= 0) {
         return super.getDefaultAttributeModifiers(s);
      }

      if (this.attributes == null) {
         ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
         b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Arma", this.damage - 1, AttributeModifier.Operation.ADDITION));
         b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Arma", this.speed - 4, AttributeModifier.Operation.ADDITION));
         if (this.kind == Marks.MARE) {
            b.put(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH, "Fisga", 2, AttributeModifier.Operation.ADDITION));
         }

         this.attributes = b.build();
      }

      return this.attributes;
   }

   @Override
   public InteractionResultHolder<ItemStack> use(Level l, Player p, InteractionHand h) {
      ItemStack s = p.getItemInHand(h);
      if (this.kind == Marks.VIDRO) {
         p.startUsingItem(h);
         return InteractionResultHolder.consume(s);
      }

      if (p instanceof ServerPlayer sp) {
         switch (this.kind) {
            case Marks.BRASA -> Marks.slam(sp, this);
            case Marks.MARE -> Marks.hook(sp, this);
            default -> Marks.turn(sp, this);
         }
      }

      return InteractionResultHolder.sidedSuccess(s, l.isClientSide);
   }

   @Override
   public int getUseDuration(ItemStack s) {
      return this.kind == Marks.VIDRO ? 72000 : 0;
   }

   @Override
   public UseAnim getUseAnimation(ItemStack s) {
      return this.kind == Marks.VIDRO ? UseAnim.BOW : UseAnim.NONE;
   }

   @Override
   public void releaseUsing(ItemStack s, Level l, LivingEntity e, int left) {
      double pull = Math.min(1.0, (this.getUseDuration(s) - left) / 18.0);
      if (this.kind == Marks.VIDRO && pull > 0.2 && e instanceof ServerPlayer p) {
         Marks.shoot(p, pull);
      }
   }

   @Override
   public boolean hurtEnemy(ItemStack s, LivingEntity e, LivingEntity who) {
      if (who instanceof ServerPlayer p && this.damage > 0) {
         if (this.kind == Marks.BRASA) {
            e.setSecondsOnFire(4);
         }

         Marks.write(p, e, this.kind);
      }

      return true;
   }

   @Override
   public boolean canBeHurtBy(DamageSource d) {
      return false;
   }

   @Override
   public int getEnchantmentValue() {
      return 0;
   }

   @Override
   public void appendHoverText(ItemStack s, Level l, List<Component> t, TooltipFlag f) {
      t.add(Component.literal("§6§oMítico"));
      for (String n : this.notes) {
         t.add(Component.literal("§7" + n));
      }

      t.add(Component.literal("§8Escreve a palavra " + Marks.NAMES[this.kind] + ". Palavras diferentes no mesmo alvo explodem"));
   }

   @Override
   public void initializeClient(Consumer<IClientItemExtensions> c) {
      c.accept(com.avisnetwork.glyphmagic.client.ItemLook.INSTANCE);
   }
}
