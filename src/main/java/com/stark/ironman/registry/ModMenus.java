package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.menu.ArcReactorStationMenu;
import com.stark.ironman.menu.ArmorStationMenu;
import com.stark.ironman.menu.ChargingStationMenu;
import com.stark.ironman.menu.SuitAssemblyStationMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers container menu types for Iron Man stations and customization screens.
 */
public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, IronManMod.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ChargingStationMenu>> CHARGING_STATION =
            MENUS.register("charging_station", () -> IMenuTypeExtension.create(ChargingStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ArmorStationMenu>> ARMOR_STATION =
            MENUS.register("armor_station", () -> IMenuTypeExtension.create(ArmorStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<ArcReactorStationMenu>> ARC_REACTOR_STATION =
            MENUS.register("arc_reactor_station", () -> IMenuTypeExtension.create(ArcReactorStationMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<SuitAssemblyStationMenu>> SUIT_ASSEMBLY_STATION =
            MENUS.register("suit_assembly_station", () -> IMenuTypeExtension.create(SuitAssemblyStationMenu::new));

    private ModMenus() {
    }
}
