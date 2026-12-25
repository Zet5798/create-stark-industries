package com.stark.ironman.compat.create.ponder;

import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.registry.ModItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Shared by the storyboards and server checks. Resolve registered items only after startup. */
public final class WorkshopExamples {
    public static final Press PLATING = new Press(ModItems.TITANIUM_INGOT, ModItems.ARMOR_PLATING);
    public static final Reactor MK_I = new Reactor(ModItems.ARC_REACTOR_COMPONENT, ModItems.MICROPROCESSOR,
            ModItems.ENERGY_CRYSTAL, ModItems.ARC_REACTOR);
    public static final Reactor MK_II = new Reactor(MK_I.output(), Items.NETHER_STAR,
            ModItems.HIGH_CAPACITY_ENERGY_CELL, ModItems.ADVANCED_ARC_REACTOR);

    private WorkshopExamples() {
    }

    public record Press(ItemLike input, ItemLike output) {
    }

    public record Reactor(ItemLike core, ItemLike catalyst, ItemLike crystal, ItemLike output) {
        public void load(ArcReactorStationBlockEntity station) {
            var slots = station.getInventory();
            slots.setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, core.asItem().getDefaultInstance());
            slots.setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, catalyst.asItem().getDefaultInstance());
            slots.setStackInSlot(ArcReactorStationBlockEntity.SLOT_CRYSTAL, crystal.asItem().getDefaultInstance());
        }
    }
}
