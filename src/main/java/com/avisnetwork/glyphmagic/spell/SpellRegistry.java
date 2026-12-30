package com.avisnetwork.glyphmagic.spell;

import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.custom.OptionKind;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class SpellRegistry {
   public static final String DUST = "minecraft:dust";

   private SpellRegistry() {
   }

   static Registry<EntityType<?>> entityRegistry() {
      return BuiltInRegistries.f_256780_;
   }

   static Registry<MobEffect> effectRegistry() {
      return BuiltInRegistries.f_256974_;
   }

   static Registry<Block> blockRegistry() {
      return BuiltInRegistries.f_256975_;
   }

   static Registry<ParticleType<?>> particleRegistry() {
      return BuiltInRegistries.f_257034_;
   }

   static Registry<SoundEvent> soundRegistry() {
      return BuiltInRegistries.f_256894_;
   }

   static Registry<Item> itemRegistry() {
      return BuiltInRegistries.f_257033_;
   }

   public static ResourceLocation rl(String id) {
      if (id != null && !id.isEmpty()) {
         try {
            return ResourceLocation.m_135820_(id);
         } catch (RuntimeException e) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static <T> T get(Registry<T> r, String id) {
      ResourceLocation rl = rl(id);
      return (T)(rl != null && r.m_7804_(rl) ? r.m_7745_(rl) : null);
   }

   private static <T> String key(Registry<T> r, T value) {
      if (value == null) {
         return "";
      }

      ResourceLocation k = r.m_7981_(value);
      return k == null ? "" : k.toString();
   }

   private static <T> List<String> ids(Registry<T> r) {
      List<String> out = new ArrayList();

      for (ResourceLocation k : r.m_6566_()) {
         out.add(k.toString());
      }

      Collections.sort(out);
      return out;
   }

   public static EntityType<?> entity(String id) {
      return get(entityRegistry(), id);
   }

   public static MobEffect effect(String id) {
      return get(effectRegistry(), id);
   }

   public static Block block(String id) {
      return get(blockRegistry(), id);
   }

   public static ParticleType<?> particleType(String id) {
      return get(particleRegistry(), id);
   }

   public static SoundEvent sound(String id) {
      return get(soundRegistry(), id);
   }

   public static Item item(String id) {
      return get(itemRegistry(), id);
   }

   public static String id(EntityType<?> type) {
      return key(entityRegistry(), type);
   }

   public static String id(Block block) {
      return key(blockRegistry(), block);
   }

   public static String id(MobEffect effect) {
      return key(effectRegistry(), effect);
   }

   public static List<String> entityIds() {
      return ids(entityRegistry());
   }

   public static List<String> effectIds() {
      return ids(effectRegistry());
   }

   public static List<String> blockIds() {
      return ids(blockRegistry());
   }

   public static List<String> particleIds() {
      return ids(particleRegistry());
   }

   public static List<String> soundIds() {
      return ids(soundRegistry());
   }

   public static boolean usableParticle(String id) {
      return "minecraft:dust".equals(id) ? true : particleType(id) instanceof SimpleParticleType;
   }

   public static boolean exists(OptionKind kind, String id) {
      if (id != null && !id.isEmpty()) {
         switch (kind) {
            case PROJECTILE:
            case MOB:
               return entity(id) != null;
            case EFFECT:
               return effect(id) != null;
            case BLOCK:
               return block(id) != null;
            case PARTICLE:
               return usableParticle(id);
            case SOUND:
               return sound(id) != null;
            default:
               return false;
         }
      } else {
         return false;
      }
   }

   public static ParticleOptions particle(String id, int rgb, float dustSize) {
      if (id != null && !id.isEmpty() && !"minecraft:dust".equals(id)) {
         ParticleType<?> t = particleType(id);
         if (t instanceof SimpleParticleType) {
            return (SimpleParticleType)t;
         }
      }

      return Mc.dust(rgb, dustSize);
   }

   public static MobEffectInstance effectInstance(MobEffect effect, int ticks, int amplifier, boolean ambient, boolean visible) {
      return new MobEffectInstance(effect, ticks, amplifier, ambient, visible);
   }
}
