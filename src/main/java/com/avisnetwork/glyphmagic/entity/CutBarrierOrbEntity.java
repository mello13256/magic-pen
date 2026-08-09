package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.registry.ModEntities;
import com.avisnetwork.glyphmagic.registry.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * Projétil da Orbe Corte-Barreira. Física normal de projétil (com gravidade,
 * igual bola de neve) - ao acertar bloco ou entidade, quebra e dispara o
 * combo (ver SpellEffects.triggerCutBarrierCombo).
 */
public class CutBarrierOrbEntity extends ThrowableItemProjectile {

    private boolean resolved = false;

    public CutBarrierOrbEntity(EntityType<? extends CutBarrierOrbEntity> type, Level level) {
        super(type, level);
    }

    public CutBarrierOrbEntity(Level level, LivingEntity shooter) {
        super(ModEntities.CUT_BARRIER_ORB.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.CUT_BARRIER_ORB.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide || resolved) return;
        resolved = true;

        SpellEffects.triggerCutBarrierCombo(level(), position(),
                getOwner() instanceof LivingEntity le ? le : null);
        this.discard();
    }
}
