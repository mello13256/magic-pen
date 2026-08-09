package com.avisnetwork.glyphmagic.registry;

import com.avisnetwork.glyphmagic.entity.BarrierEntity;
import com.avisnetwork.glyphmagic.entity.CutBarrierOrbEntity;
import com.avisnetwork.glyphmagic.entity.CutDomainEntity;
import com.avisnetwork.glyphmagic.entity.GlyphManifestationEntity;
import com.avisnetwork.glyphmagic.entity.GlyphProjectileEntity;
import com.avisnetwork.glyphmagic.entity.LassoProjectileEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "glyphmagic");

    public static final RegistryObject<EntityType<GlyphProjectileEntity>> GLYPH_PROJECTILE = ENTITIES.register(
            "glyph_projectile",
            () -> EntityType.Builder.<GlyphProjectileEntity>of(GlyphProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(64)
                    .updateInterval(10)
                    .build("glyphmagic:glyph_projectile"));

    public static final RegistryObject<EntityType<GlyphManifestationEntity>> GLYPH_MANIFESTATION = ENTITIES.register(
            "glyph_manifestation",
            () -> EntityType.Builder.<GlyphManifestationEntity>of(GlyphManifestationEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(1)
                    .build("glyphmagic:glyph_manifestation"));

    public static final RegistryObject<EntityType<BarrierEntity>> BARRIER = ENTITIES.register(
            "barrier",
            () -> EntityType.Builder.<BarrierEntity>of(BarrierEntity::new, MobCategory.MISC)
                    .sized(2.0f, 2.2f)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("glyphmagic:barrier"));

    public static final RegistryObject<EntityType<LassoProjectileEntity>> LASSO_PROJECTILE = ENTITIES.register(
            "lasso_projectile",
            () -> EntityType.Builder.<LassoProjectileEntity>of(LassoProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(64)
                    .updateInterval(5)
                    .build("glyphmagic:lasso_projectile"));

    public static final RegistryObject<EntityType<CutBarrierOrbEntity>> CUT_BARRIER_ORB = ENTITIES.register(
            "cut_barrier_orb",
            () -> EntityType.Builder.<CutBarrierOrbEntity>of(CutBarrierOrbEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(64)
                    .updateInterval(10)
                    .build("glyphmagic:cut_barrier_orb"));

    public static final RegistryObject<EntityType<CutDomainEntity>> CUT_DOMAIN = ENTITIES.register(
            "cut_domain",
            () -> EntityType.Builder.<CutDomainEntity>of(CutDomainEntity::new, MobCategory.MISC)
                    .sized(0.1f, 0.1f)
                    .clientTrackingRange(64)
                    .updateInterval(20)
                    .build("glyphmagic:cut_domain"));

    private ModEntities() {}
}
