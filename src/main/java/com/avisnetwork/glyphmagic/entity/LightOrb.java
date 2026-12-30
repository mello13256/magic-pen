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
      this.f_19794_ = true;
      this.m_20242_(true);
   }

   public void setOwner(Player player) {
      this.owner = player.m_20148_();
   }

   public void setLifetime(int ticks) {
      this.lifetime = Math.max(1, ticks);
   }

   public void setFixed(boolean fixed) {
      this.fixed = fixed;
   }

   public boolean isOwnedBy(Player player) {
      return player.m_20148_().equals(this.owner);
   }

   protected void m_8097_() {
   }

   public void m_8119_() {
      super.m_8119_();
      Level level = Mc.level(this);
      if (Mc.isClientSide(level)) {
         if (this.f_19796_.m_188503_(4) == 0) {
            level.m_7106_(
               ParticleTypes.f_123810_,
               this.m_20185_() + (this.f_19796_.m_188500_() - 0.5) * 0.4,
               this.m_20186_() + 0.2 + (this.f_19796_.m_188500_() - 0.5) * 0.4,
               this.m_20189_() + (this.f_19796_.m_188500_() - 0.5) * 0.4,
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
         Player p = this.owner == null ? null : level.m_46003_(this.owner);
         if (p != null && p.m_6084_() && Mc.level(p) == level && ++this.life <= this.lifetime) {
            float yaw = p.m_146908_() * (float) (Math.PI / 180.0);
            Vec3 behind = new Vec3(Math.sin(yaw) * 0.7, 0.0, -Math.cos(yaw) * 0.7);
            Vec3 side = new Vec3(-Math.cos(yaw) * 0.6, 0.0, -Math.sin(yaw) * 0.6);
            Vec3 target = p.m_146892_().m_82549_(behind).m_82549_(side).m_82520_(0.0, 0.55 + Math.sin(this.f_19797_ * 0.12) * 0.08, 0.0);
            Vec3 pos = this.m_20182_().m_82520_(0.0, 0.2, 0.0);
            Vec3 next = pos.m_82549_(target.m_82546_(pos).m_82490_(0.25));
            if (target.m_82557_(pos) > 64.0) {
               next = target;
            }

            this.m_6034_(next.f_82479_, next.f_82480_ - 0.2, next.f_82481_);
            this.updateLightBlock();
         } else {
            this.expire();
         }
      }
   }

   private void updateLightBlock() {
      Level level = Mc.level(this);
      BlockPos here = Mc.pos(this.m_20185_(), this.m_20186_() + 0.2, this.m_20189_());
      if (!here.equals(this.lightPos)) {
         this.removeLightBlock();
         BlockState state = level.m_8055_(here);
         BlockState light = LightSource.state();
         if (state.m_60795_()) {
            level.m_7731_(here, light, 3);
            this.lightPos = here;
         } else if (state.m_60713_(Blocks.f_49990_) && state.m_60819_().m_76170_()) {
            level.m_7731_(here, LightSource.waterlogged(light), 3);
            this.lightPos = here;
         }
      }
   }

   private void removeLightBlock() {
      if (this.lightPos != null) {
         BlockState state = Mc.level(this).m_8055_(this.lightPos);
         if (LightSource.is(state)) {
            boolean water = LightSource.isWaterlogged(state);
            Mc.level(this).m_7731_(this.lightPos, water ? Fluids.f_76193_.m_76145_().m_76188_() : Blocks.f_50016_.m_49966_(), 3);
         }

         this.lightPos = null;
      }
   }

   public void expire() {
      if (!Mc.isClientSide(Mc.level(this))) {
         this.removeLightBlock();
         ((ServerLevel)Mc.level(this)).m_8767_(ParticleTypes.f_123810_, this.m_20185_(), this.m_20186_() + 0.2, this.m_20189_(), 12, 0.15, 0.15, 0.15, 0.04);
      }

      this.m_146870_();
   }

   protected void m_7378_(CompoundTag tag) {
      if (tag.m_128403_("Owner")) {
         this.owner = tag.m_128342_("Owner");
      }

      this.life = tag.m_128451_("Life");
      if (tag.m_128441_("LightPos")) {
         this.lightPos = NbtUtils.m_129239_(tag.m_128469_("LightPos"));
      }

      this.lifetime = tag.m_128441_("Lifetime") ? tag.m_128451_("Lifetime") : 2400;
      this.fixed = tag.m_128471_("Fixed");
   }

   protected void m_7380_(CompoundTag tag) {
      if (this.owner != null) {
         tag.m_128362_("Owner", this.owner);
      }

      tag.m_128405_("Life", this.life);
      if (this.lightPos != null) {
         tag.m_128365_("LightPos", NbtUtils.m_129224_(this.lightPos));
      }

      tag.m_128405_("Lifetime", this.lifetime);
      tag.m_128379_("Fixed", this.fixed);
   }

   public boolean m_6087_() {
      return false;
   }

   public boolean m_6097_() {
      return false;
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return new ClientboundAddEntityPacket(this);
   }
}
