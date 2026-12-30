package com.avisnetwork.glyphmagic.registry;

import com.avisnetwork.glyphmagic.block.ConjuredStoneBlock;
import com.avisnetwork.glyphmagic.effect.HoverEffect;
import com.avisnetwork.glyphmagic.entity.LightOrb;
import com.avisnetwork.glyphmagic.entity.SpellProjectile;
import com.avisnetwork.glyphmagic.item.SpellTomeItem;
import java.util.function.Supplier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class ModContent {
   public static final String SPELL_TOME_ID = "spell_tome";
   public static final String CONJURED_STONE_ID = "conjured_stone";
   public static final String HOVERING_ID = "hovering";
   public static final String SPELL_FIREBALL_ID = "spell_fireball";
   public static final String METEOR_ID = "meteor";
   public static final String LIGHT_ORB_ID = "light_orb";
   public static Supplier<Item> SPELL_TOME;
   public static Supplier<Block> CONJURED_STONE;
   public static Supplier<MobEffect> HOVERING;
   public static Supplier<EntityType<SpellProjectile>> SPELL_FIREBALL;
   public static Supplier<EntityType<SpellProjectile>> METEOR;
   public static Supplier<EntityType<LightOrb>> LIGHT_ORB;

   private ModContent() {
   }

   public static Item newSpellTome() {
      return new SpellTomeItem(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public static Block newConjuredStone() {
      return new ConjuredStoneBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.copy(Blocks.STONE).noLootTable().lightLevel(s -> 3));
   }

   public static MobEffect newHoverEffect() {
      return new HoverEffect();
   }

   public static EntityType<SpellProjectile> newSpellFireball() {
      return Builder.of(SpellProjectile::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(2).build(entityKey("spell_fireball"));
   }

   public static EntityType<SpellProjectile> newMeteor() {
      return Builder.of(SpellProjectile::new, MobCategory.MISC).sized(1.0F, 1.0F).clientTrackingRange(10).updateInterval(2).build(entityKey("meteor"));
   }

   public static EntityType<LightOrb> newLightOrb() {
      return Builder.of(LightOrb::new, MobCategory.MISC).sized(0.4F, 0.4F).fireImmune().clientTrackingRange(8).updateInterval(1).build(entityKey("light_orb"));
   }

   private static String entityKey(String id) {
      return id;
   }
}
