package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.item.ArcReactorItem;
import com.stark.ironman.item.HeavyAttachmentItem;
import com.stark.ironman.item.ManifestedShieldItem;
import com.stark.ironman.item.ManifestedWeaponItem;
import com.stark.ironman.item.NanoAttachmentItem;
import com.stark.ironman.item.ReactorUpgradeItem;
import com.stark.ironman.item.SuitBlueprintItem;
import com.stark.ironman.item.SuitBriefcaseItem;
import com.stark.ironman.item.SuitModuleItem;
import com.stark.ironman.item.SuitRemoteItem;
import com.stark.ironman.item.SuitScrapItem;
import com.stark.ironman.item.TonysWrenchItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.SuitUpgradeType;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/**
 * Registers all items, materials, components, and Iron Man armor pieces.
 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(IronManMod.MODID);

    // Block items
    public static final DeferredItem<BlockItem> TITANIUM_ORE = ITEMS.registerSimpleBlockItem("titanium_ore", ModBlocks.TITANIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TITANIUM_ORE = ITEMS.registerSimpleBlockItem("deepslate_titanium_ore", ModBlocks.DEEPSLATE_TITANIUM_ORE);
    public static final DeferredItem<BlockItem> TITANIUM_BLOCK = ITEMS.registerSimpleBlockItem("titanium_block", ModBlocks.TITANIUM_BLOCK);
    public static final DeferredItem<BlockItem> RAW_TITANIUM_BLOCK = ITEMS.registerSimpleBlockItem("raw_titanium_block", ModBlocks.RAW_TITANIUM_BLOCK);
    public static final DeferredItem<BlockItem> TITANIUM_ALLOY_BLOCK = ITEMS.registerSimpleBlockItem("titanium_alloy_block", ModBlocks.TITANIUM_ALLOY_BLOCK);
    public static final DeferredItem<BlockItem> GOLD_TITANIUM_CASING = ITEMS.registerSimpleBlockItem("gold_titanium_casing", ModBlocks.GOLD_TITANIUM_CASING);
    public static final DeferredItem<BlockItem> ENERGY_CRYSTAL_ORE = ITEMS.registerSimpleBlockItem("energy_crystal_ore", ModBlocks.ENERGY_CRYSTAL_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_ENERGY_CRYSTAL_ORE = ITEMS.registerSimpleBlockItem("deepslate_energy_crystal_ore", ModBlocks.DEEPSLATE_ENERGY_CRYSTAL_ORE);
    public static final DeferredItem<BlockItem> ENERGY_CRYSTAL_BLOCK = ITEMS.registerSimpleBlockItem("energy_crystal_block", ModBlocks.ENERGY_CRYSTAL_BLOCK);
    public static final DeferredItem<BlockItem> CHARGING_STATION = ITEMS.registerSimpleBlockItem("charging_station", ModBlocks.CHARGING_STATION);
    public static final DeferredItem<BlockItem> ARMOR_STATION = ITEMS.registerSimpleBlockItem("armor_station", ModBlocks.ARMOR_STATION);
    public static final DeferredItem<BlockItem> ARC_REACTOR_STATION = ITEMS.registerSimpleBlockItem("arc_reactor_station", ModBlocks.ARC_REACTOR_STATION);
    public static final DeferredItem<BlockItem> ENERGY_STORAGE_BLOCK = ITEMS.registerSimpleBlockItem("energy_storage_block", ModBlocks.ENERGY_STORAGE_BLOCK);
    public static final DeferredItem<BlockItem> COBALT_ORE = ITEMS.registerSimpleBlockItem("cobalt_ore", ModBlocks.COBALT_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_COBALT_ORE = ITEMS.registerSimpleBlockItem("deepslate_cobalt_ore", ModBlocks.DEEPSLATE_COBALT_ORE);
    public static final DeferredItem<BlockItem> LITHIUM_ORE = ITEMS.registerSimpleBlockItem("lithium_ore", ModBlocks.LITHIUM_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_LITHIUM_ORE = ITEMS.registerSimpleBlockItem("deepslate_lithium_ore", ModBlocks.DEEPSLATE_LITHIUM_ORE);
    public static final DeferredItem<BlockItem> TUNGSTEN_ORE = ITEMS.registerSimpleBlockItem("tungsten_ore", ModBlocks.TUNGSTEN_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_TUNGSTEN_ORE = ITEMS.registerSimpleBlockItem("deepslate_tungsten_ore", ModBlocks.DEEPSLATE_TUNGSTEN_ORE);
    public static final DeferredItem<BlockItem> TUNGSTEN_BLOCK = ITEMS.registerSimpleBlockItem("tungsten_block", ModBlocks.TUNGSTEN_BLOCK);
    public static final DeferredItem<BlockItem> SUIT_ASSEMBLY_STATION = ITEMS.registerSimpleBlockItem("suit_assembly_station", ModBlocks.SUIT_ASSEMBLY_STATION);
    public static final DeferredItem<BlockItem> HOLO_TABLE = ITEMS.registerSimpleBlockItem("holo_table", ModBlocks.HOLO_TABLE);
    public static final DeferredItem<BlockItem> SUIT_GANTRY_PLATFORM = ITEMS.registerSimpleBlockItem("suit_gantry_platform", ModBlocks.SUIT_GANTRY_PLATFORM);

    // Raw & refined metals / minerals
    public static final DeferredItem<Item> RAW_TITANIUM = ITEMS.registerSimpleItem("raw_titanium");
    public static final DeferredItem<Item> TITANIUM_INGOT = ITEMS.registerSimpleItem("titanium_ingot");
    public static final DeferredItem<Item> TITANIUM_NUGGET = ITEMS.registerSimpleItem("titanium_nugget");
    public static final DeferredItem<Item> TITANIUM_ALLOY_INGOT = ITEMS.registerSimpleItem("titanium_alloy_ingot");
    public static final DeferredItem<Item> TITANIUM_ROD = ITEMS.registerSimpleItem("titanium_rod");
    public static final DeferredItem<Item> ENERGY_CRYSTAL = ITEMS.registerSimpleItem("energy_crystal", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RAW_COBALT = ITEMS.registerSimpleItem("raw_cobalt");
    public static final DeferredItem<Item> COBALT_INGOT = ITEMS.registerSimpleItem("cobalt_ingot");
    public static final DeferredItem<Item> LITHIUM_DUST = ITEMS.registerSimpleItem("lithium_dust");
    public static final DeferredItem<Item> RAW_TUNGSTEN = ITEMS.registerSimpleItem("raw_tungsten");
    public static final DeferredItem<Item> TUNGSTEN_INGOT = ITEMS.registerSimpleItem("tungsten_ingot", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SILICON_WAFER = ITEMS.registerSimpleItem("silicon_wafer");
    public static final DeferredItem<Item> HEAVY_ALLOY_INGOT = ITEMS.registerSimpleItem("heavy_alloy_ingot", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> PROGRAMMABLE_NANOMATERIAL = ITEMS.registerSimpleItem("programmable_nanomaterial", new Item.Properties().rarity(Rarity.EPIC));

    // Technological progression components
    public static final DeferredItem<Item> ARMOR_PLATING = ITEMS.registerSimpleItem("armor_plating");
    public static final DeferredItem<Item> ADVANCED_ARMOR_PLATING = ITEMS.registerSimpleItem("advanced_armor_plating", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> HEAVY_ARMOR_PLATING = ITEMS.registerSimpleItem("heavy_armor_plating", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> PRECISION_GEAR = ITEMS.registerSimpleItem("precision_gear");
    public static final DeferredItem<Item> ADVANCED_CIRCUITRY = ITEMS.registerSimpleItem("advanced_circuitry");
    public static final DeferredItem<Item> MICROPROCESSOR = ITEMS.registerSimpleItem("microprocessor");
    public static final DeferredItem<Item> TARGETING_PROCESSOR = ITEMS.registerSimpleItem("targeting_processor", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> MOLECULAR_PROCESSOR = ITEMS.registerSimpleItem("molecular_processor", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> NANOBOT_CONTROLLER = ITEMS.registerSimpleItem("nanobot_controller", new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Item> ENERGY_CELL = ITEMS.registerSimpleItem("energy_cell");
    public static final DeferredItem<Item> HIGH_CAPACITY_ENERGY_CELL = ITEMS.registerSimpleItem("high_capacity_energy_cell", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> COMPACT_ENERGY_CELL = ITEMS.registerSimpleItem("compact_energy_cell", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> FOLDING_MECHANISM = ITEMS.registerSimpleItem("folding_mechanism", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BALLISTIC_MODULE = ITEMS.registerSimpleItem("ballistic_module", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> AMMUNITION_SYSTEM = ITEMS.registerSimpleItem("ammunition_system", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> HYDRAULIC_ACTUATOR = ITEMS.registerSimpleItem("hydraulic_actuator", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> REINFORCED_JOINT = ITEMS.registerSimpleItem("reinforced_joint", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> REPULSOR_COMPONENT = ITEMS.registerSimpleItem("repulsor_component", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> FOCUSING_LENS = ITEMS.registerSimpleItem("focusing_lens", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> UNIBEAM_CORE = ITEMS.registerSimpleItem("unibeam_core", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> MAGNETIC_STABILIZER = ITEMS.registerSimpleItem("magnetic_stabilizer", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ARC_REACTOR_COMPONENT = ITEMS.registerSimpleItem("arc_reactor_component", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> INCOMPLETE_ARC_REACTOR = ITEMS.registerSimpleItem("incomplete_arc_reactor");

    // Recoverable defective byproducts (selective manufacturing failure)
    public static final DeferredItem<SuitScrapItem> SCORCHED_SLAG = ITEMS.register(
            "scorched_slag",
            () -> new SuitScrapItem("tooltip.ironman.recovery.slag", new Item.Properties())
    );
    public static final DeferredItem<SuitScrapItem> DAMAGED_PROCESSOR = ITEMS.register(
            "damaged_processor",
            () -> new SuitScrapItem("tooltip.ironman.recovery.processor", new Item.Properties())
    );
    public static final DeferredItem<SuitScrapItem> DEFECTIVE_NANOMATERIAL = ITEMS.register(
            "defective_nanomaterial",
            () -> new SuitScrapItem("tooltip.ironman.recovery.nanomaterial", new Item.Properties().rarity(Rarity.UNCOMMON))
    );

    // Reusable Suit Schematics (Discovery + Engineering Routes)
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_MARK_II = ITEMS.register(
            "blueprint_mark_ii",
            () -> new SuitBlueprintItem(IronManSuitTier.MARK_II, "tooltip.ironman.discovery.mark_ii", new Item.Properties().rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_MARK_III = ITEMS.register(
            "blueprint_mark_iii",
            () -> new SuitBlueprintItem(IronManSuitTier.POWERED, "tooltip.ironman.discovery.mark_iii", new Item.Properties().rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_MARK_V = ITEMS.register(
            "blueprint_mark_v",
            () -> new SuitBlueprintItem(IronManSuitTier.MARK_V, "tooltip.ironman.discovery.mark_v", new Item.Properties().rarity(Rarity.RARE))
    );
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_ADVANCED = ITEMS.register(
            "blueprint_advanced",
            () -> new SuitBlueprintItem(IronManSuitTier.ADVANCED, "tooltip.ironman.discovery.advanced", new Item.Properties().rarity(Rarity.RARE))
    );
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_WAR_MACHINE = ITEMS.register(
            "blueprint_war_machine",
            () -> new SuitBlueprintItem(IronManSuitTier.WAR_MACHINE, "tooltip.ironman.discovery.war_machine", new Item.Properties().rarity(Rarity.RARE))
    );
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_HULKBUSTER = ITEMS.register(
            "blueprint_hulkbuster",
            () -> new SuitBlueprintItem(IronManSuitTier.HULKBUSTER, "tooltip.ironman.discovery.hulkbuster", new Item.Properties().rarity(Rarity.EPIC))
    );
    public static final DeferredItem<SuitBlueprintItem> BLUEPRINT_NANOTECH = ITEMS.register(
            "blueprint_nanotech",
            () -> new SuitBlueprintItem(IronManSuitTier.NANOTECH, "tooltip.ironman.discovery.nanotech", new Item.Properties().rarity(Rarity.EPIC))
    );

    // Arc Reactors & Reactor Upgrades
    public static final DeferredItem<ArcReactorItem> ARC_REACTOR = ITEMS.register(
            "arc_reactor",
            () -> new ArcReactorItem(1, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<ArcReactorItem> ADVANCED_ARC_REACTOR = ITEMS.register(
            "advanced_arc_reactor",
            () -> new ArcReactorItem(2, new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );
    public static final DeferredItem<ReactorUpgradeItem> REACTOR_CAPACITY_UPGRADE = ITEMS.register(
            "reactor_capacity_upgrade",
            () -> new ReactorUpgradeItem(ReactorUpgradeItem.UpgradeKind.CAPACITY, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<ReactorUpgradeItem> REACTOR_OUTPUT_UPGRADE = ITEMS.register(
            "reactor_output_upgrade",
            () -> new ReactorUpgradeItem(ReactorUpgradeItem.UpgradeKind.OUTPUT, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );

    // Stark Workshop Tools (extends Create WrenchItem when Create is loaded for 1:1 flex parity)
    public static final DeferredItem<Item> TONYS_WRENCH = ITEMS.register(
            "tonys_wrench",
            () -> {
                Item.Properties props = new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON);
                return IronManMod.isCreateLoaded()
                        ? CreateCompat.createTonysWrench(props)
                        : new TonysWrenchItem(props);
            }
    );
    public static final DeferredItem<SuitBriefcaseItem> MARK_V_BRIEFCASE = ITEMS.register(
            "mark_v_briefcase",
            () -> new SuitBriefcaseItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<SuitRemoteItem> SUIT_REMOTE = ITEMS.register(
            "suit_remote",
            () -> new SuitRemoteItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))
    );
    public static final DeferredItem<Item> TAB_SPACER = ITEMS.registerSimpleItem(
            "creative_tab_spacer",
            new Item.Properties().stacksTo(1)
    );

    // Modular Suit Upgrades
    public static final DeferredItem<SuitModuleItem> UPGRADE_ENERGY_CAPACITY = ITEMS.register(
            "upgrade_energy_capacity",
            () -> new SuitModuleItem(SuitUpgradeType.ENERGY_CAPACITY, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<SuitModuleItem> UPGRADE_FLIGHT_EFFICIENCY = ITEMS.register(
            "upgrade_flight_efficiency",
            () -> new SuitModuleItem(SuitUpgradeType.FLIGHT_EFFICIENCY, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );
    public static final DeferredItem<SuitModuleItem> UPGRADE_WEAPON_DAMAGE = ITEMS.register(
            "upgrade_weapon_damage",
            () -> new SuitModuleItem(SuitUpgradeType.WEAPON_DAMAGE, new Item.Properties().stacksTo(16).rarity(Rarity.RARE))
    );
    public static final DeferredItem<SuitModuleItem> UPGRADE_MOVEMENT_SERVO = ITEMS.register(
            "upgrade_movement_servo",
            () -> new SuitModuleItem(SuitUpgradeType.MOVEMENT_SERVO, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))
    );

    // Mark L Nanotech-Exclusive Unlockable Attachments
    public static final Map<NanoAttachmentType, DeferredItem<NanoAttachmentItem>> NANO_ATTACHMENTS =
            buildNanoAttachments();

    public static DeferredItem<NanoAttachmentItem> getNanoAttachmentItem(NanoAttachmentType type) {
        return NANO_ATTACHMENTS.get(type);
    }

    // War Machine & Hulkbuster Permanent Workstation Attachments
    public static final Map<HeavyAttachmentType, DeferredItem<HeavyAttachmentItem>> HEAVY_ATTACHMENTS =
            buildHeavyAttachments();

    public static DeferredItem<HeavyAttachmentItem> getHeavyAttachmentItem(HeavyAttachmentType type) {
        return HEAVY_ATTACHMENTS.get(type);
    }

    // Suit Combat Mode Manifested Hand/Offhand Weapons & Shields (never crafted directly)
    public static final Map<ManifestedForm, DeferredItem<Item>> MANIFESTED_WEAPONS =
            buildManifestedWeapons();

    public static DeferredItem<Item> getManifestedWeaponItem(ManifestedForm form) {
        return MANIFESTED_WEAPONS.get(form);
    }

    // Stage 1: Prototype Armor
    public static final DeferredItem<IronManArmorItem> PROTOTYPE_HELMET = registerArmorPiece(IronManSuitTier.PROTOTYPE, ArmorItem.Type.HELMET, 22, Rarity.COMMON);
    public static final DeferredItem<IronManArmorItem> PROTOTYPE_CHESTPLATE = registerArmorPiece(IronManSuitTier.PROTOTYPE, ArmorItem.Type.CHESTPLATE, 22, Rarity.COMMON);
    public static final DeferredItem<IronManArmorItem> PROTOTYPE_LEGGINGS = registerArmorPiece(IronManSuitTier.PROTOTYPE, ArmorItem.Type.LEGGINGS, 22, Rarity.COMMON);
    public static final DeferredItem<IronManArmorItem> PROTOTYPE_BOOTS = registerArmorPiece(IronManSuitTier.PROTOTYPE, ArmorItem.Type.BOOTS, 22, Rarity.COMMON);

    // Stage 2: Mark II Flight Prototype
    public static final DeferredItem<IronManArmorItem> MARK_II_HELMET = registerArmorPiece(IronManSuitTier.MARK_II, ArmorItem.Type.HELMET, 34, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> MARK_II_CHESTPLATE = registerArmorPiece(IronManSuitTier.MARK_II, ArmorItem.Type.CHESTPLATE, 34, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> MARK_II_LEGGINGS = registerArmorPiece(IronManSuitTier.MARK_II, ArmorItem.Type.LEGGINGS, 34, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> MARK_II_BOOTS = registerArmorPiece(IronManSuitTier.MARK_II, ArmorItem.Type.BOOTS, 34, Rarity.UNCOMMON);

    // Stage 2: Powered Armor (Mark III)
    public static final DeferredItem<IronManArmorItem> POWERED_HELMET = registerArmorPiece(IronManSuitTier.POWERED, ArmorItem.Type.HELMET, 42, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> POWERED_CHESTPLATE = registerArmorPiece(IronManSuitTier.POWERED, ArmorItem.Type.CHESTPLATE, 42, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> POWERED_LEGGINGS = registerArmorPiece(IronManSuitTier.POWERED, ArmorItem.Type.LEGGINGS, 42, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> POWERED_BOOTS = registerArmorPiece(IronManSuitTier.POWERED, ArmorItem.Type.BOOTS, 42, Rarity.UNCOMMON);

    // Stage 2: Mark V Suitcase Armor
    public static final DeferredItem<IronManArmorItem> MARK_V_HELMET = registerArmorPiece(IronManSuitTier.MARK_V, ArmorItem.Type.HELMET, 38, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> MARK_V_CHESTPLATE = registerArmorPiece(IronManSuitTier.MARK_V, ArmorItem.Type.CHESTPLATE, 38, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> MARK_V_LEGGINGS = registerArmorPiece(IronManSuitTier.MARK_V, ArmorItem.Type.LEGGINGS, 38, Rarity.UNCOMMON);
    public static final DeferredItem<IronManArmorItem> MARK_V_BOOTS = registerArmorPiece(IronManSuitTier.MARK_V, ArmorItem.Type.BOOTS, 38, Rarity.UNCOMMON);

    // Stage 3: Advanced Armor
    public static final DeferredItem<IronManArmorItem> ADVANCED_HELMET = registerArmorPiece(IronManSuitTier.ADVANCED, ArmorItem.Type.HELMET, 65, Rarity.RARE);
    public static final DeferredItem<IronManArmorItem> ADVANCED_CHESTPLATE = registerArmorPiece(IronManSuitTier.ADVANCED, ArmorItem.Type.CHESTPLATE, 65, Rarity.RARE);
    public static final DeferredItem<IronManArmorItem> ADVANCED_LEGGINGS = registerArmorPiece(IronManSuitTier.ADVANCED, ArmorItem.Type.LEGGINGS, 65, Rarity.RARE);
    public static final DeferredItem<IronManArmorItem> ADVANCED_BOOTS = registerArmorPiece(IronManSuitTier.ADVANCED, ArmorItem.Type.BOOTS, 65, Rarity.RARE);

    // Stage 3: War Machine (Heavy Ordnance)
    public static final DeferredItem<IronManArmorItem> WAR_MACHINE_HELMET = registerArmorPiece(IronManSuitTier.WAR_MACHINE, ArmorItem.Type.HELMET, 72, Rarity.RARE);
    public static final DeferredItem<IronManArmorItem> WAR_MACHINE_CHESTPLATE = registerArmorPiece(IronManSuitTier.WAR_MACHINE, ArmorItem.Type.CHESTPLATE, 72, Rarity.RARE);
    public static final DeferredItem<IronManArmorItem> WAR_MACHINE_LEGGINGS = registerArmorPiece(IronManSuitTier.WAR_MACHINE, ArmorItem.Type.LEGGINGS, 72, Rarity.RARE);
    public static final DeferredItem<IronManArmorItem> WAR_MACHINE_BOOTS = registerArmorPiece(IronManSuitTier.WAR_MACHINE, ArmorItem.Type.BOOTS, 72, Rarity.RARE);

    // Stage 3: Hulkbuster (Heavy Siege)
    public static final DeferredItem<IronManArmorItem> HULKBUSTER_HELMET = registerArmorPiece(IronManSuitTier.HULKBUSTER, ArmorItem.Type.HELMET, 85, Rarity.EPIC);
    public static final DeferredItem<IronManArmorItem> HULKBUSTER_CHESTPLATE = registerArmorPiece(IronManSuitTier.HULKBUSTER, ArmorItem.Type.CHESTPLATE, 85, Rarity.EPIC);
    public static final DeferredItem<IronManArmorItem> HULKBUSTER_LEGGINGS = registerArmorPiece(IronManSuitTier.HULKBUSTER, ArmorItem.Type.LEGGINGS, 85, Rarity.EPIC);
    public static final DeferredItem<IronManArmorItem> HULKBUSTER_BOOTS = registerArmorPiece(IronManSuitTier.HULKBUSTER, ArmorItem.Type.BOOTS, 85, Rarity.EPIC);

    // Stage 4: Nanotech (Apex Exoskeleton)
    public static final DeferredItem<IronManArmorItem> NANOTECH_HELMET = registerArmorPiece(IronManSuitTier.NANOTECH, ArmorItem.Type.HELMET, 95, Rarity.EPIC);
    public static final DeferredItem<IronManArmorItem> NANOTECH_CHESTPLATE = registerArmorPiece(IronManSuitTier.NANOTECH, ArmorItem.Type.CHESTPLATE, 95, Rarity.EPIC);
    public static final DeferredItem<IronManArmorItem> NANOTECH_LEGGINGS = registerArmorPiece(IronManSuitTier.NANOTECH, ArmorItem.Type.LEGGINGS, 95, Rarity.EPIC);
    public static final DeferredItem<IronManArmorItem> NANOTECH_BOOTS = registerArmorPiece(IronManSuitTier.NANOTECH, ArmorItem.Type.BOOTS, 95, Rarity.EPIC);

    public static final Map<IronManSuitTier, Map<ArmorItem.Type, DeferredItem<IronManArmorItem>>> SUIT_SETS = buildSuitMap();

    private ModItems() {
    }

    private static DeferredItem<IronManArmorItem> registerArmorPiece(
            IronManSuitTier tier,
            ArmorItem.Type type,
            int durabilityMultiplier,
            Rarity rarity
    ) {
        String name = tier.getSerializedName() + "_" + type.getSerializedName();
        return ITEMS.register(name, () -> new IronManArmorItem(
                tier,
                type,
                new Item.Properties()
                        .durability(type.getDurability(durabilityMultiplier))
                        .rarity(rarity)
                        .stacksTo(1)
        ));
    }

    private static Map<IronManSuitTier, Map<ArmorItem.Type, DeferredItem<IronManArmorItem>>> buildSuitMap() {
        Map<IronManSuitTier, Map<ArmorItem.Type, DeferredItem<IronManArmorItem>>> map = new EnumMap<>(IronManSuitTier.class);

        addSuitSet(map, IronManSuitTier.PROTOTYPE, PROTOTYPE_HELMET, PROTOTYPE_CHESTPLATE, PROTOTYPE_LEGGINGS, PROTOTYPE_BOOTS);
        addSuitSet(map, IronManSuitTier.MARK_II, MARK_II_HELMET, MARK_II_CHESTPLATE, MARK_II_LEGGINGS, MARK_II_BOOTS);
        addSuitSet(map, IronManSuitTier.POWERED, POWERED_HELMET, POWERED_CHESTPLATE, POWERED_LEGGINGS, POWERED_BOOTS);
        addSuitSet(map, IronManSuitTier.MARK_V, MARK_V_HELMET, MARK_V_CHESTPLATE, MARK_V_LEGGINGS, MARK_V_BOOTS);
        addSuitSet(map, IronManSuitTier.ADVANCED, ADVANCED_HELMET, ADVANCED_CHESTPLATE, ADVANCED_LEGGINGS, ADVANCED_BOOTS);
        addSuitSet(map, IronManSuitTier.WAR_MACHINE, WAR_MACHINE_HELMET, WAR_MACHINE_CHESTPLATE, WAR_MACHINE_LEGGINGS, WAR_MACHINE_BOOTS);
        addSuitSet(map, IronManSuitTier.HULKBUSTER, HULKBUSTER_HELMET, HULKBUSTER_CHESTPLATE, HULKBUSTER_LEGGINGS, HULKBUSTER_BOOTS);
        addSuitSet(map, IronManSuitTier.NANOTECH, NANOTECH_HELMET, NANOTECH_CHESTPLATE, NANOTECH_LEGGINGS, NANOTECH_BOOTS);

        return map;
    }

    private static void addSuitSet(
            Map<IronManSuitTier, Map<ArmorItem.Type, DeferredItem<IronManArmorItem>>> map,
            IronManSuitTier tier,
            DeferredItem<IronManArmorItem> helmet,
            DeferredItem<IronManArmorItem> chest,
            DeferredItem<IronManArmorItem> legs,
            DeferredItem<IronManArmorItem> boots
    ) {
        Map<ArmorItem.Type, DeferredItem<IronManArmorItem>> slotMap = new EnumMap<>(ArmorItem.Type.class);
        slotMap.put(ArmorItem.Type.HELMET, helmet);
        slotMap.put(ArmorItem.Type.CHESTPLATE, chest);
        slotMap.put(ArmorItem.Type.LEGGINGS, legs);
        slotMap.put(ArmorItem.Type.BOOTS, boots);
        map.put(tier, slotMap);
    }

    private static Map<NanoAttachmentType, DeferredItem<NanoAttachmentItem>> buildNanoAttachments() {
        Map<NanoAttachmentType, DeferredItem<NanoAttachmentItem>> map = new EnumMap<>(NanoAttachmentType.class);
        for (NanoAttachmentType type : NanoAttachmentType.values()) {
            map.put(
                    type,
                    ITEMS.register(
                            "nano_attachment_" + type.getId(),
                            () -> new NanoAttachmentItem(type, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))
                    )
            );
        }
        return map;
    }

    private static Map<HeavyAttachmentType, DeferredItem<HeavyAttachmentItem>> buildHeavyAttachments() {
        Map<HeavyAttachmentType, DeferredItem<HeavyAttachmentItem>> map = new EnumMap<>(HeavyAttachmentType.class);
        for (HeavyAttachmentType type : HeavyAttachmentType.values()) {
            Rarity rarity = type.getRequiredTier() == IronManSuitTier.HULKBUSTER ? Rarity.EPIC : Rarity.RARE;
            map.put(
                    type,
                    ITEMS.register(
                            "heavy_attachment_" + type.getId(),
                            () -> new HeavyAttachmentItem(type, new Item.Properties().stacksTo(1).rarity(rarity))
                    )
            );
        }
        return map;
    }

    private static Map<ManifestedForm, DeferredItem<Item>> buildManifestedWeapons() {
        Map<ManifestedForm, DeferredItem<Item>> map = new EnumMap<>(ManifestedForm.class);
        for (ManifestedForm form : ManifestedForm.values()) {
            String regName = "manifested_" + form.getId();
            if (form.isOffHandShield()) {
                map.put(form, ITEMS.register(regName,
                        () -> new ManifestedShieldItem(form, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
            } else {
                map.put(form, ITEMS.register(regName,
                        () -> new ManifestedWeaponItem(form, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
            }
        }
        return map;
    }
}
