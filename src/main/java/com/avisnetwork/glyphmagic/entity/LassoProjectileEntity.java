package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.registry.ModEntities;
import com.avisnetwork.glyphmagic.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Projétil do glifo Laço (linha horizontal esquerda->direita). Voa rápido e
 * reto por até ~20 blocos; ao acertar uma entidade viva, prende ela via
 * BoundEntities. Invisível (renderer é NoopRenderer) - só as partículas
 * mostram o trajeto.
 */
public class LassoProjectileEntity extends ThrowableItemProjectile {

    private static final int BIND_DURATION_TICKS = 100; // 5 segundos
    private static final int MAX_LIFE_TICKS = 14;        // ~20 blocos com velocity 2.0

    private int ticksAlive = 0;
    private boolean resolved = false;

    public LassoProjectileEntity(EntityType<? extends LassoProjectileEntity> type, Level level) {
        super(type, level);
    }

    public LassoProjectileEntity(Level level, LivingEntity shooter) {
        super(ModEntities.LASSO_PROJECTILE.get(), shooter, level);
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        // Não é exibido (NoopRenderer) - só precisa satisfazer a superclasse.
        return ModItems.GLYPH_SHARD.get();
    }

    @Override
    public void tick() {
        super.tick();
        ticksAlive++;

        if (level().isClientSide) {
            level().addParticle(net.minecraft.core.particles.ParticleTypes.CRIT,
                    getX(), getY(), getZ(), 0, 0, 0);
        }

        if (!resolved && ticksAlive >= MAX_LIFE_TICKS) {
            resolved = true;
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide || resolved) return;
        resolved = true;

        if (result.getEntity() instanceof LivingEntity living) {
            SpellEffects.applyLasso(living);
        }
        this.discard();
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide || resolved) return;
        resolved = true;
        this.discard();
    }
}
