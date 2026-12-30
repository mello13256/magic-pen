package com.avisnetwork.glyphmagic.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class Mc {
   public static final int LEVEL_EVENT_PLANT_GROWTH = 1505;

   private Mc() {
   }

   public static MutableComponent tr(String key, Object... args) {
      return Component.translatable(key, args);
   }

   public static MutableComponent lit(String text) {
      return Component.literal(text);
   }

   public static void sendSystemMessage(ServerPlayer player, Component message) {
      player.sendSystemMessage(message);
   }

   public static void actionBar(Player player, Component message) {
      player.displayClientMessage(message, true);
   }

   public static Level level(Entity e) {
      return e.level();
   }

   public static ServerLevel serverLevel(ServerPlayer p) {
      return p.serverLevel();
   }

   public static MinecraftServer server(ServerPlayer p) {
      return serverLevel(p).getServer();
   }

   public static boolean isClientSide(Level level) {
      return level.isClientSide();
   }

   public static boolean onGround(Entity e) {
      return e.onGround();
   }

   public static void resetFallDistance(Entity e) {
      e.resetFallDistance();
   }

   public static <T extends Entity> T create(EntityType<T> type, Level level) {
      return (T)type.create(level);
   }

   public static void moveTo(Entity e, double x, double y, double z, float yRot, float xRot) {
      e.moveTo(x, y, z, yRot, xRot);
   }

   public static void moveTo(Entity e, double x, double y, double z) {
      e.moveTo(x, y, z);
   }

   public static void setCollarColor(Wolf wolf, DyeColor color) {
      wolf.setCollarColor(color);
   }

   public static void addEffect(LivingEntity e, MobEffectInstance effect, Entity source) {
      e.addEffect(effect, source);
   }

   public static void knockback(LivingEntity e, double strength, double x, double z) {
      e.knockback(strength, x, z);
   }

   public static void setOnFire(Entity e, int seconds) {
      e.setSecondsOnFire(seconds);
   }

   public static boolean hurt(Entity target, DamageSource source, float amount) {
      return target.hurt(source, amount);
   }

   public static DamageSource indirectMagic(Entity source, Entity owner) {
      return source.damageSources().indirectMagic(source, owner);
   }

   public static DamageSource playerAttack(Player player) {
      return player.damageSources().playerAttack(player);
   }

   public static DamageSource fireball(Fireball fireball, Entity owner) {
      return fireball.damageSources().fireball(fireball, owner);
   }

   public static boolean isProjectile(DamageSource source) {
      return source.is(DamageTypeTags.IS_PROJECTILE);
   }

   public static BlockPos pos(double x, double y, double z) {
      return BlockPos.containing(x, y, z);
   }

   public static BlockPos pos(Vec3 v) {
      return pos(v.x, v.y, v.z);
   }

   public static int minBuildHeight(Level level) {
      return level.getMinBuildHeight();
   }

   public static boolean inWorldBounds(Level level, BlockPos pos) {
      return level.isInWorldBounds(pos);
   }

   public static boolean canBeReplaced(BlockState state) {
      return state.canBeReplaced();
   }

   public static boolean hasBlockEntity(BlockState state) {
      return state.hasBlockEntity();
   }

   public static DustParticleOptions dust(int rgb, float size) {
      float r = (rgb >> 16 & 0xFF) / 255.0F;
      float g = (rgb >> 8 & 0xFF) / 255.0F;
      float b = (rgb & 0xFF) / 255.0F;
      return new DustParticleOptions(new Vector3f(r, g, b), size);
   }

   public static double horizontalDistanceSqr(Vec3 v) {
      return v.x * v.x + v.z * v.z;
   }

   public static double horizontalDistance(Vec3 v) {
      return Math.sqrt(v.x * v.x + v.z * v.z);
   }
}
