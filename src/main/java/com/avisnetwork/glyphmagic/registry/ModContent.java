package com.avisnetwork.glyphmagic.registry;

import com.avisnetwork.glyphmagic.entity.LightOrb;
import com.avisnetwork.glyphmagic.item.SpellTomeItem;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Rarity;

public final class ModContent {
   public static Supplier<Item> SPELL_TOME;
   public static Supplier<EntityType<LightOrb>> LIGHT_ORB;

   private ModContent() {
   }

   public static Item newSpellTome() {
      return new SpellTomeItem(new Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
   }

   public static EntityType<LightOrb> newLightOrb() {
      return Builder.<LightOrb>of(LightOrb::new, MobCategory.MISC).sized(0.4F, 0.4F).fireImmune().clientTrackingRange(8).updateInterval(1).build("light_orb");
   }
}
