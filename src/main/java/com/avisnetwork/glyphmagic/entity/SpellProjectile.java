package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.GlyphConfig;
import com.avisnetwork.glyphmagic.compat.Mc;
import com.avisnetwork.glyphmagic.registry.ModContent;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class SpellProjectile extends Fireball {
   private static final int MAX_LIFE = 200;

   public SpellProjectile(EntityType<? extends SpellProjectile> type, Level level) {
      super(type, level);
   }

   public static SpellProjectile create(EntityType<SpellProjectile> type, Level level, LivingEntity owner, Vec3 pos, Vec3 velocity) {
      SpellProjectile p = new SpellProjectile(type, level);
      p.m_5602_(owner);
      Mc.moveTo(p, pos.f_82479_, pos.f_82480_, pos.f_82481_, owner.m_146908_(), owner.m_146909_());
      p.m_20256_(velocity);
      noPower(p);
      if (type == ModContent.METEOR.get()) {
         p.m_37010_(new ItemStack(Items.f_42258_));
      }

      return p;
   }

   private static void noPower(SpellProjectile p) {
      p.f_36813_ = 0.0;
      p.f_36814_ = 0.0;
      p.f_36815_ = 0.0;
   }

   public boolean isMeteor() {
      return this.m_6095_() == ModContent.METEOR.get();
   }

   public void m_8119_() {
      super.m_8119_();
      Level level = Mc.level(this);
      if (Mc.isClientSide(level)) {
         Vec3 c = this.m_20182_().m_82520_(0.0, this.m_20206_() / 2.0F, 0.0);
         if (this.isMeteor()) {
            level.m_7106_(ParticleTypes.f_123756_, c.f_82479_, c.f_82480_, c.f_82481_, 0.0, 0.0, 0.0);
            level.m_7106_(
               ParticleTypes.f_123755_,
               c.f_82479_ + (this.f_19796_.m_188500_() - 0.5) * 0.6,
               c.f_82480_ + 0.4,
               c.f_82481_ + (this.f_19796_.m_188500_() - 0.5) * 0.6,
               0.0,
               0.02,
               0.0
            );
            level.m_7106_(
               ParticleTypes.f_123815_,
               c.f_82479_,
               c.f_82480_,
               c.f_82481_,
               (this.f_19796_.m_188500_() - 0.5) * 0.1,
               0.05,
               (this.f_19796_.m_188500_() - 0.5) * 0.1
            );
         } else {
            for (int i = 0; i < 2; i++) {
               level.m_7106_(
                  ParticleTypes.f_123744_,
                  c.f_82479_ + (this.f_19796_.m_188500_() - 0.5) * 0.5,
                  c.f_82480_ + (this.f_19796_.m_188500_() - 0.5) * 0.5,
                  c.f_82481_ + (this.f_19796_.m_188500_() - 0.5) * 0.5,
                  0.0,
                  0.0,
                  0.0
               );
            }

            level.m_7106_(ParticleTypes.f_175834_, c.f_82479_, c.f_82480_, c.f_82481_, 0.0, 0.0, 0.0);
         }
      } else if (this.f_19797_ > 200) {
         this.m_146870_();
      }
   }

   protected ParticleOptions m_5967_() {
      return this.isMeteor() ? ParticleTypes.f_123755_ : ParticleTypes.f_123762_;
   }

   protected float m_6884_() {
      return 1.0F;
   }

   protected void m_5790_(EntityHitResult hit) {
      super.m_5790_(hit);
      if (!Mc.isClientSide(Mc.level(this))) {
         Entity target = hit.m_82443_();
         Entity owner = this.m_19749_();
         Mc.hurt(target, Mc.fireball(this, owner), this.isMeteor() ? 8.0F : 6.0F);
         Mc.setOnFire(target, 5);
      }
   }

   protected void m_6532_(HitResult hit) {
      super.m_6532_(hit);
      if (!Mc.isClientSide(Mc.level(this))) {
         boolean grief = GlyphConfig.griefing();
         float power = this.isMeteor() ? 1.6F : 2.0F;
         Mc.level(this)
            .m_255391_(this, this.m_20185_(), this.m_20186_(), this.m_20189_(), power, grief, grief ? ExplosionInteraction.TNT : ExplosionInteraction.NONE);
         this.m_146870_();
      }
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      Entity owner = this.m_19749_();
      return new ClientboundAddEntityPacket(
         this.m_19879_(),
         this.m_20148_(),
         this.m_20185_(),
         this.m_20186_(),
         this.m_20189_(),
         this.m_146909_(),
         this.m_146908_(),
         this.m_6095_(),
         owner == null ? 0 : owner.m_19879_(),
         this.m_20184_(),
         0.0
      );
   }

   public void m_141965_(ClientboundAddEntityPacket packet) {
      super.m_141965_(packet);
      noPower(this);
      this.m_20334_(packet.m_131503_(), packet.m_131504_(), packet.m_131505_());
   }

   public void m_7378_(CompoundTag tag) {
      super.m_7378_(tag);
      noPower(this);
   }
}
