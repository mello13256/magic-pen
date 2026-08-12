package com.avisnetwork.glyphmagic.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Barreira: efeito do glifo Círculo. É uma entidade sólida que participa da colisão
 * física do mundo (canBeCollidedWith = true, igual barcos/shulkers) - bloqueia
 * movimento de entidades e projéteis, e dá suporte pra ficar em pé se orientada
 * na horizontal (conjurada olhando pra baixo).
 *
 * LIMITAÇÃO CONHECIDA: bounding boxes de entidade no Minecraft são sempre
 * axis-aligned (não rotacionam livremente com yaw). Por isso a barreira escolhe
 * entre duas formas fixas (parede vertical alta, ou plataforma horizontal fina)
 * em vez de acompanhar o ângulo exato do lançamento. Suficiente pro protótipo;
 * uma versão futura poderia compor a barreira de múltiplas hitboxes menores pra
 * aproximar melhor ângulos diagonais.
 */
public class BarrierEntity extends Entity {

    private static final EntityDataAccessor<Boolean> HORIZONTAL =
            SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> HEALTH =
            SynchedEntityData.defineId(BarrierEntity.class, EntityDataSerializers.FLOAT);

    private static final float BASE_HEALTH = 20f;
    private static final int BASE_DURATION_TICKS = 200; // 10s

    private int durationTicks = BASE_DURATION_TICKS;
    private int age = 0;

    public BarrierEntity(EntityType<? extends BarrierEntity> type, Level level) {
        super(type, level);
    }

    public static BarrierEntity create(Level level, Vec3 pos, Vec3 facing, float speedFactor, LivingEntity caster) {
        BarrierEntity barrier = new BarrierEntity(com.avisnetwork.glyphmagic.registry.ModEntities.BARRIER.get(), level);

        // Se a componente vertical do facing é dominante e negativa -> conjurado pra baixo -> plataforma.
        boolean horizontal = facing.y < -0.6;
        barrier.entityData.set(HORIZONTAL, horizontal);

        // speedFactor > 1 (rápido) = mais forte porém mais curta; < 1 (devagar) = mais fraca porém mais longa.
        // Isso cria a mesma decisão tática do desenho aplicada ao uso da magia.
        barrier.entityData.set(HEALTH, BASE_HEALTH * speedFactor);
        barrier.durationTicks = (int) (BASE_DURATION_TICKS / speedFactor);

        // O glifo se manifesta no ar (mais ou menos na altura dos olhos de quem lançou) -
        // pra parede não ficar flutuando, desce até encostar no chão de verdade.
        Vec3 spawnPos = horizontal ? pos.add(0, -0.3, 0) : snapToGround(level, pos);
        barrier.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        return barrier;
    }

    /** Desce a posição até o primeiro bloco sólido embaixo (até 10 blocos) - evita a barreira flutuar no ar. */
    private static Vec3 snapToGround(Level level, Vec3 pos) {
        net.minecraft.core.BlockPos.MutableBlockPos cursor =
                net.minecraft.core.BlockPos.containing(pos.x, pos.y, pos.z).mutable();
        for (int i = 0; i < 10; i++) {
            if (!level.getBlockState(cursor.below()).isAir()) {
                return new Vec3(pos.x, cursor.getY(), pos.z);
            }
            cursor.move(0, -1, 0);
        }
        return pos.subtract(0, 1.5, 0); // não achou chão perto - desce um valor fixo mesmo assim
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HORIZONTAL, false);
        this.entityData.define(HEALTH, BASE_HEALTH);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        boolean horizontal = this.entityData.get(HORIZONTAL);
        return horizontal
                ? EntityDimensions.scalable(2.0f, 0.2f)   // plataforma fina
                : EntityDimensions.scalable(0.5f, 2.2f);  // parede fina (não mais um "cubo")
    }

    /** Faz a barreira participar da colisão física do mundo, como boats/shulkers. */
    @Override
    public boolean canBeCollidedWith() {
        return this.isAlive();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        age++;

        if (this.level().isClientSide && age % 3 == 0) {
            spawnOutlineParticles();
        }

        if (age >= durationTicks || this.entityData.get(HEALTH) <= 0) {
            this.discard();
        }
    }

    /**
     * Desenha o contorno completo (12 arestas) da bounding box real da barreira.
     * Mais denso e preciso que partículas aleatórias - o jogador vê exatamente
     * o volume que está sendo bloqueado.
     */
    private void spawnOutlineParticles() {
        net.minecraft.world.phys.AABB box = getBoundingBox();
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        int steps = 5;

        for (double y : ys) for (double z : zs) emitEdge(new Vec3(xs[0], y, z), new Vec3(xs[1], y, z), steps);
        for (double x : xs) for (double z : zs) emitEdge(new Vec3(x, ys[0], z), new Vec3(x, ys[1], z), steps);
        for (double x : xs) for (double y : ys) emitEdge(new Vec3(x, y, zs[0]), new Vec3(x, y, zs[1]), steps);
    }

    private void emitEdge(Vec3 a, Vec3 b, int steps) {
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            Vec3 p = a.add(b.subtract(a).scale(t));
            this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 0, 0, 0);
        }
    }

    /** Chamado externamente (ex: dano de um ataque) para reduzir a resistência da barreira. */
    public void damage(float amount) {
        float current = this.entityData.get(HEALTH);
        this.entityData.set(HEALTH, Math.max(0, current - amount));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(HORIZONTAL, tag.getBoolean("Horizontal"));
        entityData.set(HEALTH, tag.getFloat("Health"));
        durationTicks = tag.getInt("Duration");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Horizontal", entityData.get(HORIZONTAL));
        tag.putFloat("Health", entityData.get(HEALTH));
        tag.putInt("Duration", durationTicks);
    }
}
