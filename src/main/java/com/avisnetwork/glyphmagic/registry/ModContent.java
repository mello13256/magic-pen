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
      return new SpellTomeItem(new Properties().m_41487_(1).m_41497_(Rarity.UNCOMMON));
   }

   public static Block newConjuredStone() {
      return new ConjuredStoneBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.m_60926_(Blocks.f_50069_).m_222994_().m_60953_(s -> 3));
   }

   public static MobEffect newHoverEffect() {
      return new HoverEffect();
   }

   public static EntityType<SpellProjectile> newSpellFireball() {
      return Builder.m_20704_(SpellProjectile::new, MobCategory.MISC).m_20699_(1.0F, 1.0F).m_20702_(8).m_20717_(2).m_20712_(entityKey("spell_fireball"));
   }

   public static EntityType<SpellProjectile> newMeteor() {
      return Builder.m_20704_(SpellProjectile::new, MobCategory.MISC).m_20699_(1.0F, 1.0F).m_20702_(10).m_20717_(2).m_20712_(entityKey("meteor"));
   }

   public static EntityType<LightOrb> newLightOrb() {
      return Builder.m_20704_(LightOrb::new, MobCategory.MISC).m_20699_(0.4F, 0.4F).m_20719_().m_20702_(8).m_20717_(1).m_20712_(entityKey("light_orb"));
   }

   private static String entityKey(String id) {
      return id;
   }
}
