package com.stark.ironman.registry;

import com.mojang.serialization.Codec;
import com.stark.ironman.IronManMod;
import com.stark.ironman.suit.BriefcaseSuitComponent;
import com.stark.ironman.suit.LinkedDockComponent;
import com.stark.ironman.suit.LinkedHangarComponent;
import com.stark.ironman.suit.SuitUpgradesComponent;
import com.stark.ironman.suit.combatmode.ManifestedWeaponComponent;
import com.stark.ironman.suit.heavy.HeavyAttachmentsComponent;
import com.stark.ironman.suit.nano.NanoAttachmentsComponent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom item {@link DataComponentType}s for suit state, energy, reactors, and customization.
 */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, IronManMod.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY =
            DATA_COMPONENTS.registerComponentType("energy", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ARC_REACTOR_TIER =
            DATA_COMPONENTS.registerComponentType("arc_reactor_tier", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAPACITY_UPGRADES =
            DATA_COMPONENTS.registerComponentType("capacity_upgrades", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> OUTPUT_UPGRADES =
            DATA_COMPONENTS.registerComponentType("output_upgrades", builder -> builder
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HELMET_OPEN =
            DATA_COMPONENTS.registerComponentType("helmet_open", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> NIGHT_VISION_ENABLED =
            DATA_COMPONENTS.registerComponentType("night_vision_enabled", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> SUIT_COLOR =
            DATA_COMPONENTS.registerComponentType("suit_color", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> HELMET_STYLE =
            DATA_COMPONENTS.registerComponentType("helmet_style", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HUD_COMPACT =
            DATA_COMPONENTS.registerComponentType("hud_compact", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SuitUpgradesComponent>> SUIT_UPGRADES =
            DATA_COMPONENTS.registerComponentType("suit_upgrades", builder -> builder
                    .persistent(SuitUpgradesComponent.CODEC)
                    .networkSynchronized(SuitUpgradesComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<NanoAttachmentsComponent>> NANO_ATTACHMENTS =
            DATA_COMPONENTS.registerComponentType("nano_attachments", builder -> builder
                    .persistent(NanoAttachmentsComponent.CODEC)
                    .networkSynchronized(NanoAttachmentsComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<HeavyAttachmentsComponent>> HEAVY_ATTACHMENTS =
            DATA_COMPONENTS.registerComponentType("heavy_attachments", builder -> builder
                    .persistent(HeavyAttachmentsComponent.CODEC)
                    .networkSynchronized(HeavyAttachmentsComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ManifestedWeaponComponent>> MANIFESTED_ATTACHMENT =
            DATA_COMPONENTS.registerComponentType("manifested_attachment", builder -> builder
                    .persistent(ManifestedWeaponComponent.CODEC)
                    .networkSynchronized(ManifestedWeaponComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BriefcaseSuitComponent>> BRIEFCASE_SUIT =
            DATA_COMPONENTS.registerComponentType("briefcase_suit", builder -> builder
                    .persistent(BriefcaseSuitComponent.CODEC)
                    .networkSynchronized(BriefcaseSuitComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LinkedDockComponent>> LINKED_DOCK =
            DATA_COMPONENTS.registerComponentType("linked_dock", builder -> builder
                    .persistent(LinkedDockComponent.CODEC)
                    .networkSynchronized(LinkedDockComponent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LinkedHangarComponent>> LINKED_HANGAR =
            DATA_COMPONENTS.registerComponentType("linked_hangar", builder -> builder
                    .persistent(LinkedHangarComponent.CODEC)
                    .networkSynchronized(LinkedHangarComponent.STREAM_CODEC));

    private ModDataComponents() {
    }
}
