package com.avisnetwork.glyphmagic.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Efeitos das magias de cast direto (Laço, Corte) - disparadas na hora que o
 * glifo é reconhecido, sem passar pelo sistema de item.
 */
public final class SpellEffects {

    // ---- Laço ----

    public static void castLaco(ServerPlayer player, float speedFactor) {
        ServerLevel level = (ServerLevel) player.level();
        LassoProjectileEntity lasso = new LassoProjectileEntity(level, player);
        lasso.shootFromRotation(player, player.getXRot(), player.getYRot(), 0f, 2.0f, 0f);
        level.addFreshEntity(lasso);
    }

    /** Chamado pelo LassoProjectileEntity quando acerta uma entidade viva. */
    public static void applyLasso(LivingEntity target) {
        BoundEntities.bind(target, 100); // 5 segundos
        target.stopUsingItem();

        if (target.level() instanceof ServerLevel serverLevel) {
            // Anel de partículas em volta do alvo simulando uma corda prendendo.
            for (int i = 0; i < 24; i++) {
                double angle = 2 * Math.PI * i / 24;
                double ox = Math.cos(angle) * 0.6;
                double oz = Math.sin(angle) * 0.6;
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        target.getX() + ox, target.getY() + target.getBbHeight() * 0.5, target.getZ() + oz,
                        1, 0, 0, 0, 0);
            }
        }
    }

    // ---- Corte ----

    // Traço curto = corte estreito e longo (mais alcance). Traço longo = corte largo e curto (menos alcance).
    private static final double MIN_HALF_LENGTH = 1.5; // 3 blocos de largura mínima
    private static final double MAX_HALF_LENGTH = 6.0; // 12 blocos de largura máxima
    private static final double MIN_DEPTH = 5.0;
    private static final double MAX_DEPTH = 13.0;
    private static final float CUT_DAMAGE = 8.0f;

    /** @param lengthFactor 0.0 (traço curto) a 1.0 (traço longo) - controla o trade-off largura/alcance. */
    public static void castCorte(ServerPlayer player, float angleDegrees, float lengthFactor) {
        double t = Math.max(0, Math.min(1, lengthFactor));
        double cutHalfLength = MIN_HALF_LENGTH + (MAX_HALF_LENGTH - MIN_HALF_LENGTH) * t;
        double cutDepth = MAX_DEPTH - (MAX_DEPTH - MIN_DEPTH) * t;

        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        // Base ortonormal perpendicular à direção que o jogador olha.
        Vec3 worldUp = new Vec3(0, 1, 0);
        Vec3 right = look.cross(worldUp);
        if (right.lengthSqr() < 1.0E-4) right = new Vec3(1, 0, 0);
        right = right.normalize();
        Vec3 up = right.cross(look).normalize();

        double angleRad = Math.toRadians(angleDegrees);
        // Direção do corte dentro do plano perpendicular à visão - reproduz o ângulo desenhado.
        Vec3 slashDir = right.scale(Math.cos(angleRad)).add(up.scale(Math.sin(angleRad)));

        Set<BlockPos> destroyed = new HashSet<>();
        int samples = 32;

        for (int i = 0; i <= samples; i++) {
            double t2 = (i / (double) samples - 0.5) * 2 * cutHalfLength;
            Vec3 basePoint = eye.add(slashDir.scale(t2));

            for (double d = 1.0; d <= cutDepth; d += 0.5) {
                Vec3 p = basePoint.add(look.scale(d));
                BlockPos bp = BlockPos.containing(p.x, p.y, p.z);
                if (destroyed.add(bp)) {
                    BlockState state = level.getBlockState(bp);
                    if (!state.isAir() && state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) {
                        level.destroyBlock(bp, false);
                    }
                }
            }

            level.sendParticles(ParticleTypes.SWEEP_ATTACK, basePoint.x, basePoint.y, basePoint.z, 1, 0, 0, 0, 0);
        }

        AABB region = new AABB(eye, eye.add(look.scale(cutDepth))).inflate(cutHalfLength + 1);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, region)) {
            if (target == player) continue;
            target.hurt(level.damageSources().playerAttack(player), CUT_DAMAGE);
        }
    }

    // ---- Combo: Orbe Corte-Barreira ----

    /** Chamado pelo CutBarrierOrbEntity quando acerta bloco/entidade. */
    public static void triggerCutBarrierCombo(Level level, Vec3 pos, LivingEntity caster) {
        if (level instanceof ServerLevel serverLevel) {
            // Rajada única representando o "cubo de barreira cheio de cortes" quebrando -
            // não é uma entidade persistente, só um efeito instantâneo (evita gastar performance à toa).
            for (int i = 0; i < 20; i++) {
                double ox = (serverLevel.random.nextDouble() - 0.5) * 2.0;
                double oy = (serverLevel.random.nextDouble() - 0.5) * 2.0;
                double oz = (serverLevel.random.nextDouble() - 0.5) * 2.0;
                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        pos.x + ox, pos.y + oy, pos.z + oz, 1, 0, 0, 0, 0);
            }
        }

        CutDomainEntity domain = CutDomainEntity.create(level, pos, caster);
        level.addFreshEntity(domain);
    }

    private SpellEffects() {}
}
