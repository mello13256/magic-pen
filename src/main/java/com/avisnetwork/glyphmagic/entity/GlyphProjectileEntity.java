package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.recognizer.GlyphRegistry;
import com.avisnetwork.glyphmagic.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * Projétil lançado pelo GlyphItem. Viaja ~1-2 blocos (baixa velocidade, sem gravidade
 * significativa) e ao colidir ou expirar seu tempo de voo, "resolve": chama
 * GlyphEffects.spawnManifestation, que cria a exibição do desenho no ar por 1s antes
 * do efeito real acontecer.
 */
public class GlyphProjectileEntity extends ThrowableItemProjectile {

    private String glyphId = GlyphRegistry.CIRCULO_BARREIRA;
    private float speedFactor = 1.0f;
    private int ticksAlive = 0;
    private static final int MAX_FLIGHT_TICKS = 6; // ~0.3s = viaja pouco, cai perto (1-2 blocos)

    public GlyphProjectileEntity(EntityType<? extends GlyphProjectileEntity> type, Level level) {
        super(type, level);
    }

    public GlyphProjectileEntity(Level level, net.minecraft.world.entity.LivingEntity shooter, String glyphId, float speedFactor) {
        super(ModEntities.GLYPH_PROJECTILE.get(), shooter, level);
        this.glyphId = glyphId;
        this.speedFactor = speedFactor;
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return com.avisnetwork.glyphmagic.registry.ModItems.GLYPH_SHARD.get();
    }

    @Override
    public void tick() {
        super.tick();
        ticksAlive++;
        if (!level().isClientSide && ticksAlive >= MAX_FLIGHT_TICKS) {
            resolve();
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            resolve();
        }
    }

    private boolean resolved = false;

    private void resolve() {
        if (resolved) return;
        resolved = true;
        GlyphEffects.spawnManifestation(level(), position(), getDeltaMovement(), glyphId, speedFactor,
                getOwner() instanceof net.minecraft.world.entity.LivingEntity le ? le : null);
        this.discard();
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        glyphId = tag.getString("GlyphId");
        speedFactor = tag.getFloat("SpeedFactor");
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("GlyphId", glyphId);
        tag.putFloat("SpeedFactor", speedFactor);
    }
}
