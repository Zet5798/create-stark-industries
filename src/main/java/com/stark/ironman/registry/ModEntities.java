package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.RepulsorBlastEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom projectile and visual effect entities for Iron Man weaponry.
 */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, IronManMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<RepulsorBlastEntity>> REPULSOR_BLAST =
            ENTITIES.register(
                    "repulsor_blast",
                    () -> EntityType.Builder.<RepulsorBlastEntity>of(RepulsorBlastEntity::new, MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(64)
                            .updateInterval(2)
                            .build(IronManMod.id("repulsor_blast").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<com.stark.ironman.entity.NanoHookEntity>> NANO_HOOK =
            ENTITIES.register(
                    "nano_hook",
                    () -> EntityType.Builder.<com.stark.ironman.entity.NanoHookEntity>of(
                                    com.stark.ironman.entity.NanoHookEntity::new, MobCategory.MISC)
                            .sized(0.30F, 0.30F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .build(IronManMod.id("nano_hook").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<com.stark.ironman.entity.NanoCannonShellEntity>> NANO_CANNON_SHELL =
            ENTITIES.register(
                    "nano_cannon_shell",
                    () -> EntityType.Builder.<com.stark.ironman.entity.NanoCannonShellEntity>of(
                                    com.stark.ironman.entity.NanoCannonShellEntity::new, MobCategory.MISC)
                            .sized(0.45F, 0.45F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .build(IronManMod.id("nano_cannon_shell").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<com.stark.ironman.entity.HeavyMicroMissileEntity>> HEAVY_MICRO_MISSILE =
            ENTITIES.register(
                    "heavy_micro_missile",
                    () -> EntityType.Builder.<com.stark.ironman.entity.HeavyMicroMissileEntity>of(
                                    com.stark.ironman.entity.HeavyMicroMissileEntity::new, MobCategory.MISC)
                            .sized(0.35F, 0.35F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .build(IronManMod.id("heavy_micro_missile").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<com.stark.ironman.entity.VeronicaPodEntity>> VERONICA_POD =
            ENTITIES.register(
                    "veronica_pod",
                    () -> EntityType.Builder.<com.stark.ironman.entity.VeronicaPodEntity>of(
                                    com.stark.ironman.entity.VeronicaPodEntity::new, MobCategory.MISC)
                            .sized(1.15F, 1.85F)
                            .clientTrackingRange(96)
                            .updateInterval(1)
                            .build(IronManMod.id("veronica_pod").toString())
            );

    public static final DeferredHolder<EntityType<?>, EntityType<com.stark.ironman.entity.HousePartySentryEntity>> HOUSE_PARTY_SENTRY =
            ENTITIES.register(
                    "house_party_sentry",
                    () -> EntityType.Builder.<com.stark.ironman.entity.HousePartySentryEntity>of(
                                    com.stark.ironman.entity.HousePartySentryEntity::new, MobCategory.MISC)
                            .sized(0.75F, 1.9F)
                            .clientTrackingRange(96)
                            .updateInterval(2)
                            .build(IronManMod.id("house_party_sentry").toString())
            );

    private ModEntities() {
    }
}
