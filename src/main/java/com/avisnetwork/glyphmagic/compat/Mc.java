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
      return Component.m_237110_(key, args);
   }

   public static MutableComponent lit(String text) {
      return Component.m_237113_(text);
   }

   public static void sendSystemMessage(ServerPlayer player, Component message) {
      player.m_213846_(message);
   }

   public static void actionBar(Player player, Component message) {
      player.m_5661_(message, true);
   }

   public static Level level(Entity e) {
      return e.m_9236_();
   }

   public static ServerLevel serverLevel(ServerPlayer p) {
      return p.m_284548_();
   }

   public static MinecraftServer server(ServerPlayer p) {
      return serverLevel(p).m_7654_();
   }

   public static boolean isClientSide(Level level) {
      return level.m_5776_();
   }

   public static boolean onGround(Entity e) {
      return e.m_20096_();
   }

   public static void resetFallDistance(Entity e) {
      e.m_183634_();
   }

   public static <T extends Entity> T create(EntityType<T> type, Level level) {
      return (T)type.m_20615_(level);
   }

   public static void moveTo(Entity e, double x, double y, double z, float yRot, float xRot) {
      e.m_7678_(x, y, z, yRot, xRot);
   }

   public static void moveTo(Entity e, double x, double y, double z) {
      e.m_6027_(x, y, z);
   }

   public static void setCollarColor(Wolf wolf, DyeColor color) {
      wolf.m_30397_(color);
   }

   public static void addEffect(LivingEntity e, MobEffectInstance effect, Entity source) {
      e.m_147207_(effect, source);
   }

   public static void knockback(LivingEntity e, double strength, double x, double z) {
      e.m_147240_(strength, x, z);
   }

   public static void setOnFire(Entity e, int seconds) {
      e.m_20254_(seconds);
   }

   public static boolean hurt(Entity target, DamageSource source, float amount) {
      return target.m_6469_(source, amount);
   }

   public static DamageSource indirectMagic(Entity source, Entity owner) {
      return source.m_269291_().m_269104_(source, owner);
   }

   public static DamageSource playerAttack(Player player) {
      return player.m_269291_().m_269075_(player);
   }

   public static DamageSource fireball(Fireball fireball, Entity owner) {
      return fireball.m_269291_().m_269453_(fireball, owner);
   }

   public static boolean isProjectile(DamageSource source) {
      return source.m_269533_(DamageTypeTags.f_268524_);
   }

   public static BlockPos pos(double x, double y, double z) {
      return BlockPos.m_274561_(x, y, z);
   }

   public static BlockPos pos(Vec3 v) {
      return pos(v.f_82479_, v.f_82480_, v.f_82481_);
   }

   public static int minBuildHeight(Level level) {
      return level.m_141937_();
   }

   public static boolean inWorldBounds(Level level, BlockPos pos) {
      return level.m_46739_(pos);
   }

   public static boolean canBeReplaced(BlockState state) {
      return state.m_247087_();
   }

   public static boolean hasBlockEntity(BlockState state) {
      return state.m_155947_();
   }

   public static DustParticleOptions dust(int rgb, float size) {
      float r = (rgb >> 16 & 0xFF) / 255.0F;
      float g = (rgb >> 8 & 0xFF) / 255.0F;
      float b = (rgb & 0xFF) / 255.0F;
      return new DustParticleOptions(new Vector3f(r, g, b), size);
   }

   public static double horizontalDistanceSqr(Vec3 v) {
      return v.f_82479_ * v.f_82479_ + v.f_82481_ * v.f_82481_;
   }

   public static double horizontalDistance(Vec3 v) {
      return Math.sqrt(v.f_82479_ * v.f_82479_ + v.f_82481_ * v.f_82481_);
   }
}
