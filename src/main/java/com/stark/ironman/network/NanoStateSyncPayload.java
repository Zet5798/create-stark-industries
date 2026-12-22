package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.nano.NanoStateAttachment;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client synchronization packet for Mark L Nanotech runtime states (wings, sentries,
 * Aegis barrier, shield guard, cooldowns, weapon flashes, stasis lock, and grapple tether).
 */
public record NanoStateSyncPayload(
        int entityId,
        boolean wingsDeployed,
        boolean sentriesDeployed,
        boolean aegisActive,
        boolean shieldBlocking,
        int attachmentCooldown,
        int maxAttachmentCooldown,
        int bladeSwingTicks,
        int cannonFlashTicks,
        int megaCannonTicks,
        int zeroStasisTicks,
        int zeroStasisTargetId,
        int hookEntityId
) implements CustomPacketPayload {
    public static final Type<NanoStateSyncPayload> TYPE = new Type<>(IronManMod.id("nano_state_sync"));

    public static final StreamCodec<FriendlyByteBuf, NanoStateSyncPayload> STREAM_CODEC =
            StreamCodec.of(NanoStateSyncPayload::encode, NanoStateSyncPayload::decode);

    public static NanoStateSyncPayload fromEntity(Entity entity, NanoStateAttachment state) {
        return new NanoStateSyncPayload(
                entity.getId(),
                state.isWingsDeployed(),
                state.isSentriesDeployed(),
                state.isAegisActive(),
                state.isShieldBlocking(),
                state.getAttachmentCooldown(),
                state.getMaxAttachmentCooldown(),
                state.getBladeSwingTicks(),
                state.getCannonFlashTicks(),
                state.getMegaCannonTicks(),
                state.getZeroStasisTicks(),
                state.getZeroStasisTargetId(),
                state.getHookEntityId()
        );
    }

    private static void encode(FriendlyByteBuf buf, NanoStateSyncPayload p) {
        buf.writeVarInt(p.entityId);
        int flags = (p.wingsDeployed ? 1 : 0)
                | (p.sentriesDeployed ? 2 : 0)
                | (p.aegisActive ? 4 : 0)
                | (p.shieldBlocking ? 8 : 0);
        buf.writeByte(flags);
        buf.writeVarInt(p.attachmentCooldown);
        buf.writeVarInt(p.maxAttachmentCooldown);
        buf.writeVarInt(p.bladeSwingTicks);
        buf.writeVarInt(p.cannonFlashTicks);
        buf.writeVarInt(p.megaCannonTicks);
        buf.writeVarInt(p.zeroStasisTicks);
        buf.writeInt(p.zeroStasisTargetId);
        buf.writeInt(p.hookEntityId);
    }

    private static NanoStateSyncPayload decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        int flags = buf.readUnsignedByte();
        return new NanoStateSyncPayload(
                entityId,
                (flags & 1) != 0,
                (flags & 2) != 0,
                (flags & 4) != 0,
                (flags & 8) != 0,
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readInt(),
                buf.readInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(NanoStateSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null || player.level() == null) {
                return;
            }
            Entity entity = player.level().getEntity(payload.entityId());
            if (entity != null) {
                NanoStateAttachment state = entity.getData(ModAttachments.NANO_STATE);
                state.applySync(
                        payload.wingsDeployed(),
                        payload.sentriesDeployed(),
                        payload.aegisActive(),
                        payload.shieldBlocking(),
                        payload.attachmentCooldown(),
                        payload.maxAttachmentCooldown(),
                        payload.bladeSwingTicks(),
                        payload.cannonFlashTicks(),
                        payload.megaCannonTicks(),
                        payload.zeroStasisTicks(),
                        payload.zeroStasisTargetId(),
                        payload.hookEntityId()
                );
            }
        });
    }
}
