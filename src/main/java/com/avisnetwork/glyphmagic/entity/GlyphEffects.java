package com.avisnetwork.glyphmagic.entity;

import com.avisnetwork.glyphmagic.recognizer.GlyphRegistry;
import com.avisnetwork.glyphmagic.registry.ModEntities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ponto único que decide o que cada glifo faz. Para adicionar uma magia nova:
 * 1. Registrar o template em GlyphRegistry
 * 2. Adicionar um case aqui em triggerRealEffect
 */
public final class GlyphEffects {

    /** Chamado pelo projétil ao "resolver": inicia a fase de manifestação visual (1s). */
    public static void spawnManifestation(Level level, Vec3 pos, Vec3 velocity, String glyphId,
                                           float speedFactor, LivingEntity caster) {
        Vec3 facing = velocity.lengthSqr() > 0.0001 ? velocity : new Vec3(0, -1, 0);
        GlyphManifestationEntity manifestation = GlyphManifestationEntity.create(
                level, pos, facing, glyphId, speedFactor, caster);
        level.addFreshEntity(manifestation);
    }

    /** Chamado pela manifestação ao terminar o 1s: aplica o efeito de jogo de verdade. */
    public static void triggerRealEffect(Level level, Vec3 pos, Vec3 facing, String glyphId,
                                          float speedFactor, LivingEntity caster) {
        switch (glyphId) {
            case GlyphRegistry.CIRCULO_BARREIRA -> spawnBarreira(level, pos, facing, speedFactor, caster);
            default -> {}
        }
    }

    private static void spawnBarreira(Level level, Vec3 pos, Vec3 facing, float speedFactor, LivingEntity caster) {
        // speedFactor > 1 (traço rápido) = barreira mais forte (mais HP/duração) mas com "chance de erro"
        // que já foi filtrada no client (glifo simplesmente não reconhece se muito impreciso).
        // speedFactor < 1 (traço devagar) = barreira mais fraca porém mais previsível/consistente.
        BarrierEntity barrier = BarrierEntity.create(level, pos, facing, speedFactor, caster);
        level.addFreshEntity(barrier);
    }

    private GlyphEffects() {}
}
