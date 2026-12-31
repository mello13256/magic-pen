package com.avisnetwork.glyphmagic.world;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** Os tres materiais da 5.0: ferramentas, armaduras e o que cada conjunto faz pela magia. */
public enum Gear implements Tier, ArmorMaterial {
   RUNITA("runita", 3, 900, 7.0F, 2.5F, 22, new int[]{3, 6, 7, 3}, 24, 1.0F, 0.0F, () -> Things.RUNITA.get(), 6),
   ESTELITA("estelita", 4, 1750, 9.0F, 3.5F, 20, new int[]{3, 6, 8, 3}, 36, 2.5F, 0.0F, () -> Things.ESTELITA.get(), 10),
   NULITA("nulita", 4, 2700, 11.0F, 5.0F, 25, new int[]{4, 7, 9, 4}, 44, 4.0F, 0.12F, () -> Things.NULITA.get(), 15);

   public final String id;
   private final int level, uses, value, sturdy;
   private final float speed, damage, tough, knock;
   private final int[] defense;
   private final Supplier<Item> fix;
   /** Mana maxima extra por peca vestida. */
   public final int mana;

   Gear(String id, int level, int uses, float speed, float damage, int value, int[] defense, int sturdy, float tough, float knock, Supplier<Item> fix, int mana) {
      this.id = id;
      this.level = level;
      this.uses = uses;
      this.speed = speed;
      this.damage = damage;
      this.value = value;
      this.defense = defense;
      this.sturdy = sturdy;
      this.tough = tough;
      this.knock = knock;
      this.fix = fix;
      this.mana = mana;
   }

   private static int pieces(Player p, Gear g) {
      int n = 0;
      for (EquipmentSlot s : EquipmentSlot.values()) {
         if (s.getType() == EquipmentSlot.Type.ARMOR && p.getItemBySlot(s).getItem() instanceof ArmorItem a && a.getMaterial() == g) {
            n++;
         }
      }

      return n;
   }

   public static int mana(Player p) {
      int n = 0;
      for (Gear g : values()) {
         n += pieces(p, g) * g.mana;
      }

      return n;
   }

   /** Conjunto completo de Runita: a mana volta mais rapido. */
   public static double regen(Player p) {
      return pieces(p, RUNITA) == 4 ? 1.4 : 1.0;
   }

   /** Conjunto completo de Estelita: magia mais barata. */
   public static double cost(Player p) {
      return pieces(p, ESTELITA) == 4 ? 0.8 : 1.0;
   }

   /** Conjunto completo de Nulita: magia mais forte. */
   public static double power(Player p) {
      return pieces(p, NULITA) == 4 ? 1.2 : 1.0;
   }

   public String bonus() {
      return switch (this) {
         case RUNITA -> "Conjunto completo: a mana volta 40% mais rápido";
         case ESTELITA -> "Conjunto completo: magias custam 20% menos";
         case NULITA -> "Conjunto completo: magias 20% mais fortes";
      };
   }

   public static final class Armor extends ArmorItem {
      private final Gear gear;

      public Armor(Gear g, Type t, Item.Properties p) {
         super(g, t, p);
         this.gear = g;
      }

      @Override
      public void appendHoverText(ItemStack s, net.minecraft.world.level.Level l, java.util.List<net.minecraft.network.chat.Component> t, net.minecraft.world.item.TooltipFlag f) {
         t.add(net.minecraft.network.chat.Component.literal("§b+" + this.gear.mana + " de mana máxima"));
         t.add(net.minecraft.network.chat.Component.literal("§7" + this.gear.bonus()));
      }
   }

   @Override
   public int getUses() {
      return this.uses;
   }

   @Override
   public float getSpeed() {
      return this.speed;
   }

   @Override
   public float getAttackDamageBonus() {
      return this.damage;
   }

   @Override
   public int getLevel() {
      return this.level;
   }

   @Override
   public int getEnchantmentValue() {
      return this.value;
   }

   @Override
   public Ingredient getRepairIngredient() {
      return Ingredient.of(this.fix.get());
   }

   @Override
   public int getDurabilityForType(ArmorItem.Type t) {
      return new int[]{11, 16, 15, 13}[t.ordinal()] * this.sturdy;
   }

   @Override
   public int getDefenseForType(ArmorItem.Type t) { // capacete, peitoral, calca, bota
      return new int[]{this.defense[0], this.defense[2], this.defense[1], this.defense[3]}[t.ordinal()];
   }

   @Override
   public SoundEvent getEquipSound() {
      return this == NULITA ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_DIAMOND;
   }

   @Override
   public String getName() {
      return "glyphmagic:" + this.id;
   }

   @Override
   public float getToughness() {
      return this.tough;
   }

   @Override
   public float getKnockbackResistance() {
      return this.knock;
   }
}
