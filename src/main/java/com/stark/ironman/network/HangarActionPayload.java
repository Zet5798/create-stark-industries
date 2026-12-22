package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.item.SuitRemoteItem;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.HousePartyController;
import com.stark.ironman.suit.LinkedHangarComponent;
import com.stark.ironman.suit.SuitDispatchHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload managing multi-dock {@link SuitRemoteItem} hangar entries
 * (select, rename, remove, dispatch) and House Party Protocol deployment/recall.
 */
public record HangarActionPayload(int actionId, int dockIndex, String label, int remoteSlot) implements CustomPacketPayload {
    public static final int ACTION_SELECT = 0;
    public static final int ACTION_RENAME = 1;
    public static final int ACTION_REMOVE = 2;
    public static final int ACTION_DISPATCH = 3;
    public static final int ACTION_HOUSE_PARTY = 4;
    public static final int ACTION_RECALL_SENTRIES = 5;
    public static final int CURIOS_SLOT = -2;

    public static final Type<HangarActionPayload> TYPE = new Type<>(IronManMod.id("hangar_action"));

    public static final StreamCodec<ByteBuf, HangarActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HangarActionPayload::actionId,
            ByteBufCodecs.VAR_INT, HangarActionPayload::dockIndex,
            ByteBufCodecs.stringUtf8(LinkedHangarComponent.MAX_LABEL_LENGTH), HangarActionPayload::label,
            ByteBufCodecs.VAR_INT, HangarActionPayload::remoteSlot,
            HangarActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HangarActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)
                    || !player.isAlive()
                    || player.isSpectator()
                    || player.containerMenu != player.inventoryMenu) {
                return;
            }
            if (!player.getData(ModAttachments.SUIT_STATE).tryAcquireHangarCooldown(player.tickCount, 3)) {
                return;
            }
            if (payload.actionId() == ACTION_RECALL_SENTRIES) {
                if (!HousePartyController.hasActiveSentries(player.getUUID())
                        || !player.getData(ModAttachments.SUIT_STATE).tryAcquireSentryRecallCooldown(player.tickCount, 20)) {
                    return;
                }
                HousePartyController.recallAllForOwner(player);
                return;
            }

            int slot = payload.remoteSlot();
            if (slot == CURIOS_SLOT) {
                if (!IronManMod.isCuriosLoaded()) {
                    return;
                }
                ItemStack remote = com.stark.ironman.compat.curios.CuriosCompat.findAnyRemote(player);
                if (remote.isEmpty() || !(remote.getItem() instanceof SuitRemoteItem)) {
                    return;
                }
                handleRemoteAction(player, payload, remote, true);
                return;
            }

            Inventory inv = player.getInventory();
            if (slot < 0 || slot >= inv.getContainerSize()) {
                return;
            }
            ItemStack remote = inv.getItem(slot);
            if (!(remote.getItem() instanceof SuitRemoteItem)) {
                return;
            }
            handleRemoteAction(player, payload, remote, false);
        });
    }

    private static void handleRemoteAction(ServerPlayer player, HangarActionPayload payload, ItemStack remote, boolean isCurios) {
        LinkedHangarComponent hangar = SuitRemoteItem.getHangar(remote);
        switch (payload.actionId()) {
            case ACTION_SELECT -> {
                if (payload.dockIndex() >= 0 && payload.dockIndex() < hangar.docks().size()) {
                    updateRemote(player, remote, isCurios,
                            stack -> SuitRemoteItem.setHangar(stack, hangar.withActiveIndex(payload.dockIndex())));
                }
            }
            case ACTION_RENAME -> {
                if (payload.dockIndex() >= 0 && payload.dockIndex() < hangar.docks().size()) {
                    updateRemote(player, remote, isCurios,
                            stack -> SuitRemoteItem.setHangar(stack, hangar.withRenamed(payload.dockIndex(), payload.label())));
                }
            }
            case ACTION_REMOVE -> {
                if (payload.dockIndex() >= 0 && payload.dockIndex() < hangar.docks().size()) {
                    updateRemote(player, remote, isCurios,
                            stack -> SuitRemoteItem.setHangar(stack, hangar.withRemoved(payload.dockIndex())));
                }
            }
            case ACTION_DISPATCH -> {
                if (payload.dockIndex() >= 0 && payload.dockIndex() < hangar.docks().size()) {
                    LinkedHangarComponent updated = hangar.withActiveIndex(payload.dockIndex());
                    updateRemote(player, remote, isCurios, stack -> SuitRemoteItem.setHangar(stack, updated));
                    SuitDispatchHelper.dispatchFromRemote(player, remote, payload.dockIndex());
                }
            }
            case ACTION_HOUSE_PARTY -> HousePartyController.deployHouseParty(player, remote);
            default -> {
            }
        }
    }

    private static void updateRemote(ServerPlayer player, ItemStack remote, boolean isCurios, java.util.function.Consumer<ItemStack> mutator) {
        if (isCurios) {
            com.stark.ironman.compat.curios.CuriosCompat.mutateAnyRemote(player, mutator);
        } else {
            mutator.accept(remote);
            player.inventoryMenu.broadcastChanges();
        }
    }
}
