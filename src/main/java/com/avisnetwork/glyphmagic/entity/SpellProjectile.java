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
      p.setOwner(owner);
      Mc.moveTo(p, pos.x, pos.y, pos.z, owner.getYRot(), owner.getXRot());
      p.setDeltaMovement(velocity);
      noPower(p);
      if (type == ModContent.METEOR.get()) {
         p.setItem(new ItemStack(Items.MAGMA_BLOCK));
      }

      return p;
   }

   private static void noPower(SpellProjectile p) {
      p.xPower = 0.0;
      p.yPower = 0.0;
      p.zPower = 0.0;
   }

   public boolean isMeteor() {
      return this.getType() == ModContent.METEOR.get();
   }

   public void tick() {
      super.tick();
      Level level = Mc.level(this);
      if (Mc.isClientSide(level)) {
         Vec3 c = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
         if (this.isMeteor()) {
            level.addParticle(ParticleTypes.LAVA, c.x, c.y, c.z, 0.0, 0.0, 0.0);
            level.addParticle(
               ParticleTypes.LARGE_SMOKE,
               c.x + (this.random.nextDouble() - 0.5) * 0.6,
               c.y + 0.4,
               c.z + (this.random.nextDouble() - 0.5) * 0.6,
               0.0,
               0.02,
               0.0
            );
            level.addParticle(
               ParticleTypes.FIREWORK,
               c.x,
               c.y,
               c.z,
               (this.random.nextDouble() - 0.5) * 0.1,
               0.05,
               (this.random.nextDouble() - 0.5) * 0.1
            );
         } else {
            for (int i = 0; i < 2; i++) {
               level.addParticle(
                  ParticleTypes.FLAME,
                  c.x + (this.random.nextDouble() - 0.5) * 0.5,
                  c.y + (this.random.nextDouble() - 0.5) * 0.5,
                  c.z + (this.random.nextDouble() - 0.5) * 0.5,
                  0.0,
                  0.0,
                  0.0
               );
            }

            level.addParticle(ParticleTypes.SMALL_FLAME, c.x, c.y, c.z, 0.0, 0.0, 0.0);
         }
      } else if (this.tickCount > 200) {
         this.discard();
      }
   }

   protected ParticleOptions getTrailParticle() {
      return this.isMeteor() ? ParticleTypes.LARGE_SMOKE : ParticleTypes.SMOKE;
   }

   protected float getInertia() {
      return 1.0F;
   }

   protected void onHitEntity(EntityHitResult hit) {
      super.onHitEntity(hit);
      if (!Mc.isClientSide(Mc.level(this))) {
         Entity target = hit.getEntity();
         Entity owner = this.getOwner();
         Mc.hurt(target, Mc.fireball(this, owner), this.isMeteor() ? 8.0F : 6.0F);
         Mc.setOnFire(target, 5);
      }
   }

   protected void onHit(HitResult hit) {
      super.onHit(hit);
      if (!Mc.isClientSide(Mc.level(this))) {
         boolean grief = GlyphConfig.griefing();
         float power = this.isMeteor() ? 1.6F : 2.0F;
         Mc.level(this)
            .explode(this, this.getX(), this.getY(), this.getZ(), power, grief, grief ? ExplosionInteraction.TNT : ExplosionInteraction.NONE);
         this.discard();
      }
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      Entity owner = this.getOwner();
      return new ClientboundAddEntityPacket(
         this.getId(),
         this.getUUID(),
         this.getX(),
         this.getY(),
         this.getZ(),
         this.getXRot(),
         this.getYRot(),
         this.getType(),
         owner == null ? 0 : owner.getId(),
         this.getDeltaMovement(),
         0.0
      );
   }

   public void recreateFromPacket(ClientboundAddEntityPacket packet) {
      super.recreateFromPacket(packet);
      noPower(this);
      this.setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
   }

   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      noPower(this);
   }
}
