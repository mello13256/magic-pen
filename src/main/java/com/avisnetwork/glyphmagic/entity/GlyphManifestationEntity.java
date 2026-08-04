package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Entidade efêmera que representa o glifo "materializando" no ar antes do efeito
 * real disparar. Vive por MANIFEST_TICKS (1s), cresce do zero até tamanho final
 * nos primeiros ticks (efeito "expandir"), emite partículas ao longo do seu formato,
 * e ao expirar dispara o efeito de verdade (delegado a GlyphEffects.triggerRealEffect).
 *
 * Nota de design: o desenho 2D do jogador (pontos normalizados 0-1 guardados na NBT
 * do item de origem) é reconstruído aqui como um anel de partículas num plano
 * perpendicular à direção de lançamento - suficiente pro efeito visual "seu desenho
 * apareceu no mundo" sem precisar de geometria de render customizada complexa.
 */
public class GlyphManifestationEntity extends Entity {

    private static final int MANIFEST_TICKS = 20; // 1 segundo
    private static final int EXPAND_TICKS = 6;    // cresce do ponto até o tamanho final

    private static final EntityDataAccessor<String> GLYPH_ID =
            SynchedEntityData.defineId(GlyphManifestationEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Float> SPEED_FACTOR =
            SynchedEntityData.defineId(GlyphManifestationEntity.class, EntityDataSerializers.FLOAT);
    // Guardado como 3 floats sincronizados - um Vec3 em campo Java comum NÃO sincroniza pro client.
    private static final EntityDataAccessor<Float> FACING_X =
            SynchedEntityData.defineId(GlyphManifestationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FACING_Y =
            SynchedEntityData.defineId(GlyphManifestationEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FACING_Z =
            SynchedEntityData.defineId(GlyphManifestationEntity.class, EntityDataSerializers.FLOAT);

    private Vec3 facing = new Vec3(0, 0, 1);
    private net.minecraft.world.entity.LivingEntity caster;
    private int age = 0;

    public GlyphManifestationEntity(EntityType<? extends GlyphManifestationEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static GlyphManifestationEntity create(Level level, Vec3 pos, Vec3 facing, String glyphId,
                                                    float speedFactor, net.minecraft.world.entity.LivingEntity caster) {
        GlyphManifestationEntity e = new GlyphManifestationEntity(ModEntities.GLYPH_MANIFESTATION.get(), level);
        e.setPos(pos.x, pos.y, pos.z);
        e.facing = facing.lengthSqr() > 0.0001 ? facing.normalize() : new Vec3(0, 0, 1);
        e.entityData.set(FACING_X, (float) e.facing.x);
        e.entityData.set(FACING_Y, (float) e.facing.y);
        e.entityData.set(FACING_Z, (float) e.facing.z);
        e.entityData.set(GLYPH_ID, glyphId);
        e.entityData.set(SPEED_FACTOR, speedFactor);
        e.caster = caster;
        return e;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(GLYPH_ID, "circulo_barreira");
        this.entityData.define(SPEED_FACTOR, 1.0f);
        this.entityData.define(FACING_X, 0f);
        this.entityData.define(FACING_Y, 0f);
        this.entityData.define(FACING_Z, 1f);
    }

    /** Reconstrói o vetor de direção a partir dos floats sincronizados - funciona igual em client e server. */
    private Vec3 getFacing() {
        return new Vec3(entityData.get(FACING_X), entityData.get(FACING_Y), entityData.get(FACING_Z));
    }

    @Override
    public void tick() {
        super.tick();
        age++;

        float progress = Math.min(1f, age / (float) EXPAND_TICKS);
        double radius = 0.9 * easeOutBack(progress);

        if (level().isClientSide) {
            spawnRingParticles(radius);
        }

        if (age >= MANIFEST_TICKS) {
            if (!level().isClientSide) {
                GlyphEffects.triggerRealEffect(level(), position(), getFacing(),
                        entityData.get(GLYPH_ID), entityData.get(SPEED_FACTOR), caster);
            }
            this.discard();
        }
    }

    private void spawnRingParticles(double radius) {
        Vec3 facingVec = getFacing();
        // Constrói uma base ortonormal perpendicular a "facing" para desenhar o anel no plano correto.
        Vec3 up = Math.abs(facingVec.y) < 0.99 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0);
        Vec3 right = facingVec.cross(up).normalize();
        Vec3 realUp = right.cross(facingVec).normalize();

        int points = 24;
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            double ox = Math.cos(angle) * radius;
            double oy = Math.sin(angle) * radius;
            Vec3 p = position().add(right.scale(ox)).add(realUp.scale(oy));
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 0, 0, 0);
        }
    }

    /** easeOutBack simples: dá aquele "estica e assenta" no crescimento do glifo. */
    private static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1;
        float x = t - 1;
        return 1 + c3 * x * x * x + c1 * x * x;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(GLYPH_ID, tag.getString("GlyphId"));
        entityData.set(SPEED_FACTOR, tag.getFloat("SpeedFactor"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putString("GlyphId", entityData.get(GLYPH_ID));
        tag.putFloat("SpeedFactor", entityData.get(SPEED_FACTOR));
    }
}
