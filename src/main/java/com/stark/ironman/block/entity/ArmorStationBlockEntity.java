package com.stark.ironman.block.entity;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.HeavyAttachmentItem;
import com.stark.ironman.item.NanoAttachmentItem;
import com.stark.ironman.item.SuitModuleItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.menu.ArmorStationMenu;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity holding the armor piece being customized and modular upgrade slots.
 */
public class ArmorStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_ARMOR = 0;
    public static final int SLOT_MODULE = 1;
    public static final int SLOT_COUNT = 2;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            if (StationBlockEntityHelper.isDroppingInventory()) {
                return;
            }
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_ARMOR -> stack.getItem() instanceof IronManArmorItem;
                case SLOT_MODULE -> stack.getItem() instanceof SuitModuleItem
                        || stack.getItem() instanceof NanoAttachmentItem
                        || stack.getItem() instanceof HeavyAttachmentItem;
                default -> false;
            };
        }
    };

    public ArmorStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARMOR_STATION.get(), pos, state);
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public boolean cycleColorPreset() {
        ItemStack armor = inventory.getStackInSlot(SLOT_ARMOR);
        if (!(armor.getItem() instanceof IronManArmorItem item) || !item.getSuitTier().supportsColorPresets()) {
            return false;
        }
        ItemStack copy = armor.copy();
        SuitColorPreset next = SuitCustomizationHelper.getColorPreset(copy).next();
        SuitCustomizationHelper.setColorPreset(copy, next);
        inventory.setStackInSlot(SLOT_ARMOR, copy);
        setChanged();
        return true;
    }

    public boolean cycleHelmetStyle() {
        ItemStack armor = inventory.getStackInSlot(SLOT_ARMOR);
        if (!(armor.getItem() instanceof IronManArmorItem item) || item.getType() != ArmorItem.Type.HELMET) {
            return false;
        }
        ItemStack copy = armor.copy();
        HelmetStyle next = SuitCustomizationHelper.getHelmetStyle(copy).next();
        SuitCustomizationHelper.setHelmetStyle(copy, next);
        inventory.setStackInSlot(SLOT_ARMOR, copy);
        setChanged();
        return true;
    }

    public boolean toggleCompactHud() {
        ItemStack armor = inventory.getStackInSlot(SLOT_ARMOR);
        if (!(armor.getItem() instanceof IronManArmorItem item) || item.getType() != ArmorItem.Type.HELMET) {
            return false;
        }
        ItemStack copy = armor.copy();
        SuitCustomizationHelper.setCompactHud(copy, !SuitCustomizationHelper.isCompactHud(copy));
        inventory.setStackInSlot(SLOT_ARMOR, copy);
        setChanged();
        return true;
    }

    public boolean installSlottedModule() {
        ItemStack armor = inventory.getStackInSlot(SLOT_ARMOR);
        ItemStack module = inventory.getStackInSlot(SLOT_MODULE);
        if (!(armor.getItem() instanceof IronManArmorItem)) {
            return false;
        }
        ItemStack copy = armor.copy();
        if (module.getItem() instanceof SuitModuleItem moduleItem) {
            if (!SuitCustomizationHelper.installUpgrade(copy, moduleItem.getUpgradeType())) {
                return false;
            }
        } else if (module.getItem() instanceof NanoAttachmentItem nanoItem) {
            if (!NanoAttachmentItem.tryUnlockOnArmor(copy, nanoItem.getAttachmentType())) {
                return false;
            }
        } else if (module.getItem() instanceof HeavyAttachmentItem heavyItem) {
            if (!HeavyAttachmentItem.tryInstallOnArmor(copy, heavyItem.getAttachmentType())) {
                return false;
            }
        } else {
            return false;
        }
        ItemStack remainingModule = module.copy();
        remainingModule.shrink(1);
        SuitEnergyHelper.setEnergy(copy, SuitEnergyHelper.getEnergy(copy));
        inventory.setStackInSlot(SLOT_MODULE, remainingModule.isEmpty() ? ItemStack.EMPTY : remainingModule);
        inventory.setStackInSlot(SLOT_ARMOR, copy);
        setChanged();
        return true;
    }

    public void dropInventory(Level level, BlockPos pos) {
        StationBlockEntityHelper.dropInventory(inventory, level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ironman.armor_station");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ArmorStationMenu(containerId, playerInventory, this);
    }
}
