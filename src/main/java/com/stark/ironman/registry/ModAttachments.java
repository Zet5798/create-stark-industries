package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.combatmode.CombatModeAttachment;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
import com.stark.ironman.suit.nano.NanoStateAttachment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Registers NeoForge data attachments for per-player suit flight, weapon cooldowns, and HUD state.
 */
public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, IronManMod.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SuitStateAttachment>> SUIT_STATE =
            ATTACHMENTS.register(
                    "suit_state",
                    () -> AttachmentType.builder(SuitStateAttachment::new)
                            .serialize(SuitStateAttachment.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<NanoStateAttachment>> NANO_STATE =
            ATTACHMENTS.register(
                    "nano_state",
                    () -> AttachmentType.builder(NanoStateAttachment::new)
                            .serialize(NanoStateAttachment.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HeavyStateAttachment>> HEAVY_STATE =
            ATTACHMENTS.register(
                    "heavy_state",
                    () -> AttachmentType.builder(() -> new HeavyStateAttachment())
                            .serialize(HeavyStateAttachment.CODEC)
                            .copyOnDeath()
                            .build()
            );

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatModeAttachment>> COMBAT_MODE =
            ATTACHMENTS.register(
                    "combat_mode",
                    () -> AttachmentType.builder(() -> new CombatModeAttachment())
                            .serialize(CombatModeAttachment.CODEC)
                            .copyOnDeath()
                            .build()
            );

    private ModAttachments() {
    }
}
