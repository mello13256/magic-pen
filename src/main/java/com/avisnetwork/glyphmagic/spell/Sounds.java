package com.avisnetwork.glyphmagic.spell;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class Sounds {
   public static final SoundEvent PORTAL_TRIGGER = v(SoundEvents.PORTAL_TRIGGER);
   public static final SoundEvent CHIME = v(SoundEvents.AMETHYST_BLOCK_CHIME);
   public static final SoundEvent RESONATE = v(SoundEvents.AMETHYST_BLOCK_RESONATE);
   public static final SoundEvent AMETHYST_HIT = v(SoundEvents.AMETHYST_BLOCK_HIT);
   public static final SoundEvent AMETHYST_CLUSTER_PLACE = v(SoundEvents.AMETHYST_CLUSTER_PLACE);
   public static final SoundEvent POWDER_SNOW_BREAK = v(SoundEvents.POWDER_SNOW_BREAK);
   public static final SoundEvent HURT_FREEZE = v(SoundEvents.PLAYER_HURT_FREEZE);
   public static final SoundEvent AZALEA_LEAVES_PLACE = v(SoundEvents.AZALEA_LEAVES_PLACE);
   public static final SoundEvent TRIDENT_THUNDER = v(SoundEvents.TRIDENT_THUNDER);
   public static final SoundEvent ARMOR_EQUIP_LEATHER = v(SoundEvents.ARMOR_EQUIP_LEATHER);
   public static final SoundEvent BOOK_PAGE_TURN = v(SoundEvents.BOOK_PAGE_TURN);
   public static final SoundEvent WOLF_HOWL = v(SoundEvents.WOLF_HOWL);

   private Sounds() {
   }

   public static SoundEvent v(Object sound) {
      return sound instanceof Holder ? (SoundEvent)((Holder)sound).value() : (SoundEvent)sound;
   }
}
