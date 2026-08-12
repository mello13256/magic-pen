package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/**
 * Área de 3 blocos de raio com "cortes aleatórios" por 5 segundos (efeito do
 * combo Corte-Barreira). Dano de 6/s + Lentidão em quem estiver dentro.
 * Contorno marcado com partículas de redstone no chão. Entidade invisível
 * (NoopRenderer) - tudo é partícula, sem geometria renderizada.
 *
 * Cuidado com performance: os contadores de partícula aqui são propositalmente
 * baixos (poucos pontos por tick) pra não pesar em multiplayer.
 */
public class CutDomainEntity extends Entity {

    private static final int DURATION_TICKS = 100; // 5 segundos
    private static final double RADIUS = 5.5; // era 3.0 - +5 blocos de diâmetro
    private static final float DAMAGE_PER_SECOND = 6.0f;

    private int age = 0;
    private LivingEntity caster;

    public CutDomainEntity(EntityType<? extends CutDomainEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static CutDomainEntity create(Level level, net.minecraft.world.phys.Vec3 pos, LivingEntity caster) {
        CutDomainEntity e = new CutDomainEntity(ModEntities.CUT_DOMAIN.get(), level);
        e.setPos(pos.x, pos.y, pos.z);
        e.caster = caster;
        return e;
    }

    @Override
    protected void defineSynchedData() {
        // Sem dados sincronizados - raio e duração são constantes, não precisam ir pro client.
    }

    @Override
    public void tick() {
        super.tick();
        age++;

        if (level().isClientSide) {
            spawnVisuals();
        } else if (age % 20 == 0) {
            applyAreaEffect();
        }

        if (age >= DURATION_TICKS) {
            this.discard();
        }
    }

    private void spawnVisuals() {
        // Contorno da área em partículas de redstone (vermelho) - só o chão, poucos pontos.
        if (age % 4 == 0) {
            int points = 16;
            for (int i = 0; i < points; i++) {
                double angle = 2 * Math.PI * i / points;
                double x = getX() + Math.cos(angle) * RADIUS;
                double z = getZ() + Math.sin(angle) * RADIUS;
                level().addParticle(new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 1.2f),
                        x, getY() + 0.05, z, 0, 0, 0);
            }
        }

        // Cortes aleatórios no chão, dentro do círculo - poucos por tick.
        if (age % 3 == 0) {
            for (int i = 0; i < 2; i++) {
                double rx = (this.random.nextDouble() * 2 - 1) * RADIUS;
                double rz = (this.random.nextDouble() * 2 - 1) * RADIUS;
                if (rx * rx + rz * rz > RADIUS * RADIUS) continue;
                level().addParticle(ParticleTypes.SWEEP_ATTACK, getX() + rx, getY() + 0.05, getZ() + rz, 0, 0, 0);
            }
        }
    }

    private void applyAreaEffect() {
        if (!(level() instanceof ServerLevel)) return;

        AABB region = new AABB(getX() - RADIUS, getY() - 1, getZ() - RADIUS,
                getX() + RADIUS, getY() + 2, getZ() + RADIUS);

        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, region)) {
            double dx = target.getX() - getX();
            double dz = target.getZ() - getZ();
            if (dx * dx + dz * dz > RADIUS * RADIUS) continue;

            if (caster instanceof Player casterPlayer) {
                target.hurt(level().damageSources().playerAttack(casterPlayer), DAMAGE_PER_SECOND);
            }
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false));
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        age = tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Age", age);
    }
}
