package com.avisnetwork.glyphmagic.spell;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class Sounds {
   public static final SoundEvent PORTAL_TRIGGER = v(SoundEvents.f_12288_);
   public static final SoundEvent CHIME = v(SoundEvents.f_144243_);
   public static final SoundEvent RESONATE = v(SoundEvents.f_276532_);
   public static final SoundEvent AMETHYST_HIT = v(SoundEvents.f_144245_);
   public static final SoundEvent AMETHYST_CLUSTER_PLACE = v(SoundEvents.f_144053_);
   public static final SoundEvent POWDER_SNOW_BREAK = v(SoundEvents.f_144200_);
   public static final SoundEvent HURT_FREEZE = v(SoundEvents.f_144205_);
   public static final SoundEvent AZALEA_LEAVES_PLACE = v(SoundEvents.f_144057_);
   public static final SoundEvent TRIDENT_THUNDER = v(SoundEvents.f_12521_);
   public static final SoundEvent ARMOR_EQUIP_LEATHER = v(SoundEvents.f_11678_);
   public static final SoundEvent BOOK_PAGE_TURN = v(SoundEvents.f_11713_);
   public static final SoundEvent WOLF_HOWL = v(SoundEvents.f_12620_);

   private Sounds() {
   }

   public static SoundEvent v(Object sound) {
      return sound instanceof Holder ? (SoundEvent)((Holder)sound).m_203334_() : (SoundEvent)sound;
   }
}
