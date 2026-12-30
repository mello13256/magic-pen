package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.compat.Mc;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public class LightOrb extends Entity {
   public static final int LIFETIME = 2400;
   private UUID owner;
   private int life;
   private int lifetime = 2400;
   private boolean fixed;
   private BlockPos lightPos;

   public LightOrb(EntityType<? extends LightOrb> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   public void setOwner(Player player) {
      this.owner = player.getUUID();
   }

   public void setLifetime(int ticks) {
      this.lifetime = Math.max(1, ticks);
   }

   public void setFixed(boolean fixed) {
      this.fixed = fixed;
   }

   public boolean isOwnedBy(Player player) {
      return player.getUUID().equals(this.owner);
   }

   protected void defineSynchedData() {
   }

   public void tick() {
      super.tick();
      Level level = Mc.level(this);
      if (Mc.isClientSide(level)) {
         if (this.random.nextInt(4) == 0) {
            level.addParticle(
               ParticleTypes.END_ROD,
               this.getX() + (this.random.nextDouble() - 0.5) * 0.4,
               this.getY() + 0.2 + (this.random.nextDouble() - 0.5) * 0.4,
               this.getZ() + (this.random.nextDouble() - 0.5) * 0.4,
               0.0,
               -0.01,
               0.0
            );
         }
      } else if (this.fixed) {
         if (++this.life > this.lifetime) {
            this.expire();
         } else {
            this.updateLightBlock();
         }
      } else {
         Player p = this.owner == null ? null : level.getPlayerByUUID(this.owner);
         if (p != null && p.isAlive() && Mc.level(p) == level && ++this.life <= this.lifetime) {
            float yaw = p.getYRot() * (float) (Math.PI / 180.0);
            Vec3 behind = new Vec3(Math.sin(yaw) * 0.7, 0.0, -Math.cos(yaw) * 0.7);
            Vec3 side = new Vec3(-Math.cos(yaw) * 0.6, 0.0, -Math.sin(yaw) * 0.6);
            Vec3 target = p.getEyePosition().add(behind).add(side).add(0.0, 0.55 + Math.sin(this.tickCount * 0.12) * 0.08, 0.0);
            Vec3 pos = this.position().add(0.0, 0.2, 0.0);
            Vec3 next = pos.add(target.subtract(pos).scale(0.25));
            if (target.distanceToSqr(pos) > 64.0) {
               next = target;
            }

            this.setPos(next.x, next.y - 0.2, next.z);
            this.updateLightBlock();
         } else {
            this.expire();
         }
      }
   }

   private void updateLightBlock() {
      Level level = Mc.level(this);
      BlockPos here = Mc.pos(this.getX(), this.getY() + 0.2, this.getZ());
      if (!here.equals(this.lightPos)) {
         this.removeLightBlock();
         BlockState state = level.getBlockState(here);
         BlockState light = LightSource.state();
         if (state.isAir()) {
            level.setBlock(here, light, 3);
            this.lightPos = here;
         } else if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
            level.setBlock(here, LightSource.waterlogged(light), 3);
            this.lightPos = here;
         }
      }
   }

   private void removeLightBlock() {
      if (this.lightPos != null) {
         BlockState state = Mc.level(this).getBlockState(this.lightPos);
         if (LightSource.is(state)) {
            boolean water = LightSource.isWaterlogged(state);
            Mc.level(this).setBlock(this.lightPos, water ? Fluids.WATER.defaultFluidState().createLegacyBlock() : Blocks.AIR.defaultBlockState(), 3);
         }

         this.lightPos = null;
      }
   }

   public void expire() {
      if (!Mc.isClientSide(Mc.level(this))) {
         this.removeLightBlock();
         ((ServerLevel)Mc.level(this)).sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.2, this.getZ(), 12, 0.15, 0.15, 0.15, 0.04);
      }

      this.discard();
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      if (tag.hasUUID("Owner")) {
         this.owner = tag.getUUID("Owner");
      }

      this.life = tag.getInt("Life");
      if (tag.contains("LightPos")) {
         this.lightPos = NbtUtils.readBlockPos(tag.getCompound("LightPos"));
      }

      this.lifetime = tag.contains("Lifetime") ? tag.getInt("Lifetime") : 2400;
      this.fixed = tag.getBoolean("Fixed");
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      if (this.owner != null) {
         tag.putUUID("Owner", this.owner);
      }

      tag.putInt("Life", this.life);
      if (this.lightPos != null) {
         tag.put("LightPos", NbtUtils.writeBlockPos(this.lightPos));
      }

      tag.putInt("Lifetime", this.lifetime);
      tag.putBoolean("Fixed", this.fixed);
   }

   public boolean isPickable() {
      return false;
   }

   public boolean isAttackable() {
      return false;
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this);
   }
}
