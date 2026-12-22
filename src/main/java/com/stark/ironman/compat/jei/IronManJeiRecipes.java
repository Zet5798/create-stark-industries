package com.stark.ironman.compat.jei;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.HeavyAttachmentItem;
import com.stark.ironman.item.NanoAttachmentItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitUpgradeType;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Builds normalized recipe records displayed in custom Iron Man JEI categories so pressing
 * Recipe (R) or Uses (U) works seamlessly for all suit assemblies, modules, upgrades, and reactors.
 */
public final class IronManJeiRecipes {
    private IronManJeiRecipes() {
    }

    public record SuitAssemblyEntry(
            List<ItemStack> bases,
            List<ItemStack> cores,
            List<ItemStack> platings,
            List<ItemStack> techs,
            ItemStack blueprint,
            ItemStack output,
            @Nullable ItemStack defectOutput,
            String tierNameKey,
            int baseEnergyCost,
            int blueprintEnergyCost,
            float failureChance
    ) {
    }

    public record ArmorUpgradeEntry(
            List<ItemStack> armorInputs,
            ItemStack moduleOrCatalyst,
            List<ItemStack> armorOutputs,
            String headlineKey,
            String detailKey,
            boolean moduleInstall
    ) {
    }

    public record ReactorUpgradeEntry(
            List<ItemStack> targetInputs,
            List<ItemStack> installItems,
            List<ItemStack> upgradedOutputs,
            String headlineKey,
            String detailKey,
            boolean linkTargetToOutput
    ) {
    }

    public record ArcReactorSynthesisEntry(
            List<ItemStack> cores,
            List<ItemStack> catalysts,
            List<ItemStack> crystals,
            ItemStack output,
            int totalEnergyCost,
            String detailKey
    ) {
    }

    public static List<SuitAssemblyEntry> getSuitAssemblies() {
        return getSuitAssemblies(null);
    }

    public static List<SuitAssemblyEntry> getSuitAssemblies(@org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level) {
        List<SuitAssemblyEntry> out = new ArrayList<>();
        for (SuitAssemblyRecipes.AssemblyRecipe recipe : SuitAssemblyRecipes.getAll(level)) {
            ItemStack bp = recipe.blueprint() != null ? new ItemStack(recipe.blueprint().get()) : ItemStack.EMPTY;
            ItemStack defect = recipe.defectOutput() != null ? new ItemStack(recipe.defectOutput().get()) : null;
            out.add(new SuitAssemblyEntry(
                    toStacks(recipe.validBases()),
                    toStacks(recipe.validCores()),
                    toStacks(recipe.validPlatings()),
                    toStacks(recipe.validTechs()),
                    bp,
                    new ItemStack(recipe.output().get()),
                    defect,
                    "tier.ironman." + recipe.targetTier().getSerializedName(),
                    recipe.energyCost(),
                    recipe.effectiveEnergyCost(bp),
                    recipe.unassistedFailureChance()
            ));
        }
        return out;
    }

    public static List<ArmorUpgradeEntry> getArmorUpgrades() {
        List<ItemStack> modularInputs = new ArrayList<>();
        List<ItemStack> chestModularInputs = new ArrayList<>();
        List<ItemStack> legModularInputs = new ArrayList<>();
        List<ItemStack> customizableInputs = new ArrayList<>();
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            var pieces = ModItems.SUIT_SETS.get(tier);
            if (pieces == null) {
                continue;
            }
            for (var entry : pieces.entrySet()) {
                ItemStack stack = new ItemStack(entry.getValue().get());
                if (tier.getUpgradeSlots() > 0) {
                    modularInputs.add(stack);
                    if (entry.getKey() == ArmorItem.Type.CHESTPLATE) {
                        chestModularInputs.add(stack);
                    } else if (entry.getKey() == ArmorItem.Type.LEGGINGS) {
                        legModularInputs.add(stack);
                    }
                }
                if (tier.supportsColorPresets()) {
                    customizableInputs.add(stack);
                }
            }
        }

        List<ArmorUpgradeEntry> out = new ArrayList<>();
        out.add(buildModuleEntry(
                chestModularInputs,
                ModItems.UPGRADE_ENERGY_CAPACITY.get(),
                SuitUpgradeType.ENERGY_CAPACITY,
                "jei.ironman.module.energy_capacity.title",
                "jei.ironman.module.energy_capacity.detail"
        ));
        out.add(buildModuleEntry(
                modularInputs,
                ModItems.UPGRADE_FLIGHT_EFFICIENCY.get(),
                SuitUpgradeType.FLIGHT_EFFICIENCY,
                "jei.ironman.module.flight_efficiency.title",
                "jei.ironman.module.flight_efficiency.detail"
        ));
        out.add(buildModuleEntry(
                modularInputs,
                ModItems.UPGRADE_WEAPON_DAMAGE.get(),
                SuitUpgradeType.WEAPON_DAMAGE,
                "jei.ironman.module.weapon_damage.title",
                "jei.ironman.module.weapon_damage.detail"
        ));
        out.add(buildModuleEntry(
                legModularInputs,
                ModItems.UPGRADE_MOVEMENT_SERVO.get(),
                SuitUpgradeType.MOVEMENT_SERVO,
                "jei.ironman.module.movement_servo.title",
                "jei.ironman.module.movement_servo.detail"
        ));

        // Aesthetic customization preview (color finishes, helmet visor patterns, compact HUD)
        List<ItemStack> customizedOutputs = new ArrayList<>(customizableInputs.size());
        for (ItemStack base : customizableInputs) {
            ItemStack copy = base.copy();
            SuitCustomizationHelper.setColorPreset(copy, SuitColorPreset.SILVER_CENTURION);
            if (copy.getItem() instanceof IronManArmorItem armor && armor.getType() == ArmorItem.Type.HELMET) {
                SuitCustomizationHelper.setHelmetStyle(copy, HelmetStyle.TACTICAL);
                SuitCustomizationHelper.setCompactHud(copy, true);
            }
            customizedOutputs.add(copy);
        }
        out.add(new ArmorUpgradeEntry(
                customizableInputs,
                new ItemStack(ModItems.ARMOR_STATION.get()),
                customizedOutputs,
                "jei.ironman.customize.title",
                "jei.ironman.customize.detail",
                false
        ));

        // Mark L Nanotech exclusive unlockable attachments
        List<ItemStack> nanoChestInput = List.of(new ItemStack(ModItems.NANOTECH_CHESTPLATE.get()));
        for (NanoAttachmentType type : NanoAttachmentType.values()) {
            ItemStack unlockedChest = new ItemStack(ModItems.NANOTECH_CHESTPLATE.get());
            NanoAttachmentItem.tryUnlockOnArmor(unlockedChest, type);
            out.add(new ArmorUpgradeEntry(
                    nanoChestInput,
                    new ItemStack(ModItems.getNanoAttachmentItem(type).get()),
                    List.of(unlockedChest),
                    "jei.ironman.nano_attach." + type.getId() + ".title",
                    "jei.ironman.nano_attach." + type.getId() + ".detail",
                    true
            ));
        }

        // War Machine & Hulkbuster permanent workstation attachments
        List<ItemStack> wmChestInput = List.of(new ItemStack(ModItems.WAR_MACHINE_CHESTPLATE.get()));
        List<ItemStack> hbChestInput = List.of(new ItemStack(ModItems.HULKBUSTER_CHESTPLATE.get()));
        for (HeavyAttachmentType type : HeavyAttachmentType.values()) {
            ItemStack baseChest = new ItemStack(
                    type.getRequiredTier() == IronManSuitTier.HULKBUSTER
                            ? ModItems.HULKBUSTER_CHESTPLATE.get()
                            : ModItems.WAR_MACHINE_CHESTPLATE.get()
            );
            ItemStack upgradedChest = baseChest.copy();
            HeavyAttachmentItem.tryInstallOnArmor(upgradedChest, type);
            out.add(new ArmorUpgradeEntry(
                    type.getRequiredTier() == IronManSuitTier.HULKBUSTER ? hbChestInput : wmChestInput,
                    new ItemStack(ModItems.getHeavyAttachmentItem(type).get()),
                    List.of(upgradedChest),
                    "jei.ironman.heavy_attach." + type.getId() + ".title",
                    "jei.ironman.heavy_attach." + type.getId() + ".detail",
                    true
            ));
        }

        return out;
    }

    public static List<ReactorUpgradeEntry> getReactorUpgrades() {
        List<ReactorUpgradeEntry> out = new ArrayList<>();

        // 1. Install Mk I Arc Reactor into unpowered Prototype Chestplate
        List<ItemStack> mk1Targets = List.of(new ItemStack(ModItems.PROTOTYPE_CHESTPLATE.get()));
        ItemStack mk1Upgraded = new ItemStack(ModItems.PROTOTYPE_CHESTPLATE.get());
        SuitEnergyHelper.setReactorTier(mk1Upgraded, 1);
        out.add(new ReactorUpgradeEntry(
                mk1Targets,
                List.of(new ItemStack(ModItems.ARC_REACTOR.get())),
                List.of(mk1Upgraded),
                "jei.ironman.reactor.install_mk1.title",
                "jei.ironman.reactor.install_mk1.detail",
                true
        ));

        // 2. Install Mk II New Element Arc Reactor into tier 0/1 Chestplates
        List<ItemStack> mk2Targets = List.of(
                new ItemStack(ModItems.PROTOTYPE_CHESTPLATE.get()),
                new ItemStack(ModItems.MARK_II_CHESTPLATE.get()),
                new ItemStack(ModItems.POWERED_CHESTPLATE.get()),
                new ItemStack(ModItems.MARK_V_CHESTPLATE.get())
        );
        List<ItemStack> mk2Outputs = new ArrayList<>(mk2Targets.size());
        for (ItemStack t : mk2Targets) {
            ItemStack copy = t.copy();
            SuitEnergyHelper.setReactorTier(copy, 2);
            mk2Outputs.add(copy);
        }
        out.add(new ReactorUpgradeEntry(
                mk2Targets,
                List.of(new ItemStack(ModItems.ADVANCED_ARC_REACTOR.get())),
                mk2Outputs,
                "jei.ironman.reactor.install_mk2.title",
                "jei.ironman.reactor.install_mk2.detail",
                true
        ));

        // 3. Capacity Upgrade Module (up to 4/4) onto powered Chestplates & Arc Reactors
        List<ItemStack> chestAndReactors = collectPoweredChestsAndReactors();
        List<ItemStack> capOutputs = new ArrayList<>(chestAndReactors.size());
        for (ItemStack t : chestAndReactors) {
            ItemStack copy = t.copy();
            SuitEnergyHelper.addCapacityUpgrade(copy);
            capOutputs.add(copy);
        }
        out.add(new ReactorUpgradeEntry(
                chestAndReactors,
                List.of(new ItemStack(ModItems.REACTOR_CAPACITY_UPGRADE.get())),
                capOutputs,
                "jei.ironman.reactor.cap_upgrade.title",
                "jei.ironman.reactor.cap_upgrade.detail",
                true
        ));

        // 4. Output Overclock Upgrade Module (up to 4/4) onto powered Chestplates & Arc Reactors
        List<ItemStack> outOutputs = new ArrayList<>(chestAndReactors.size());
        for (ItemStack t : chestAndReactors) {
            ItemStack copy = t.copy();
            SuitEnergyHelper.addOutputUpgrade(copy);
            outOutputs.add(copy);
        }
        out.add(new ReactorUpgradeEntry(
                chestAndReactors,
                List.of(new ItemStack(ModItems.REACTOR_OUTPUT_UPGRADE.get())),
                outOutputs,
                "jei.ironman.reactor.out_upgrade.title",
                "jei.ironman.reactor.out_upgrade.detail",
                true
        ));

        // 5. Fueling & Charging Armor at the Charging Station
        List<ItemStack> allArmor = collectAllArmor();
        List<ItemStack> chargedArmor = new ArrayList<>(allArmor.size());
        for (ItemStack armor : allArmor) {
            ItemStack full = armor.copy();
            SuitEnergyHelper.setEnergy(full, SuitEnergyHelper.getMaxEnergy(full));
            chargedArmor.add(full);
        }
        out.add(new ReactorUpgradeEntry(
                allArmor,
                List.of(
                        new ItemStack(ModItems.HIGH_CAPACITY_ENERGY_CELL.get()),
                        new ItemStack(ModItems.ENERGY_CELL.get()),
                        new ItemStack(ModItems.ARC_REACTOR.get()),
                        new ItemStack(ModItems.ADVANCED_ARC_REACTOR.get()),
                        new ItemStack(Items.REDSTONE_BLOCK),
                        new ItemStack(Items.REDSTONE),
                        new ItemStack(Items.COAL),
                        new ItemStack(Items.CHARCOAL)
                ),
                chargedArmor,
                "jei.ironman.reactor.charge_fuel.title",
                "jei.ironman.reactor.charge_fuel.detail",
                true
        ));

        return out;
    }

    public static List<ArcReactorSynthesisEntry> getArcReactorSyntheses() {
        return List.of(
                new ArcReactorSynthesisEntry(
                        List.of(
                                new ItemStack(ModItems.ARC_REACTOR_COMPONENT.get()),
                                new ItemStack(ModItems.INCOMPLETE_ARC_REACTOR.get())
                        ),
                        List.of(
                                new ItemStack(ModItems.MICROPROCESSOR.get()),
                                new ItemStack(ModItems.MAGNETIC_STABILIZER.get()),
                                new ItemStack(Items.DIAMOND)
                        ),
                        List.of(
                                new ItemStack(ModItems.ENERGY_CRYSTAL.get()),
                                new ItemStack(ModItems.ENERGY_CELL.get())
                        ),
                        ModItems.ARC_REACTOR.get().getDefaultInstance(),
                        9_600,
                        "jei.ironman.arc_station.mk1"
                ),
                new ArcReactorSynthesisEntry(
                        List.of(new ItemStack(ModItems.ARC_REACTOR.get())),
                        List.of(new ItemStack(Items.NETHER_STAR)),
                        List.of(
                                new ItemStack(ModItems.HIGH_CAPACITY_ENERGY_CELL.get()),
                                new ItemStack(ModItems.ENERGY_CRYSTAL.get())
                        ),
                        ModItems.ADVANCED_ARC_REACTOR.get().getDefaultInstance(),
                        9_600,
                        "jei.ironman.arc_station.mk2"
                )
        );
    }

    private static ArmorUpgradeEntry buildModuleEntry(
            List<ItemStack> modularInputs,
            Item moduleItem,
            SuitUpgradeType upgradeType,
            String titleKey,
            String detailKey
    ) {
        List<ItemStack> upgradedOutputs = new ArrayList<>(modularInputs.size());
        for (ItemStack base : modularInputs) {
            ItemStack copy = base.copy();
            SuitCustomizationHelper.installUpgrade(copy, upgradeType);
            SuitEnergyHelper.setEnergy(copy, SuitEnergyHelper.getMaxEnergy(copy));
            upgradedOutputs.add(copy);
        }
        return new ArmorUpgradeEntry(
                modularInputs,
                new ItemStack(moduleItem),
                upgradedOutputs,
                titleKey,
                detailKey,
                true
        );
    }

    private static List<ItemStack> collectPoweredChestsAndReactors() {
        List<ItemStack> list = new ArrayList<>();
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            if (tier.getStage() >= 2) {
                var pieces = ModItems.SUIT_SETS.get(tier);
                if (pieces != null && pieces.containsKey(ArmorItem.Type.CHESTPLATE)) {
                    list.add(new ItemStack(pieces.get(ArmorItem.Type.CHESTPLATE).get()));
                }
            }
        }
        list.add(new ItemStack(ModItems.ARC_REACTOR.get()));
        list.add(new ItemStack(ModItems.ADVANCED_ARC_REACTOR.get()));
        return list;
    }

    private static List<ItemStack> collectAllArmor() {
        List<ItemStack> list = new ArrayList<>();
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            var pieces = ModItems.SUIT_SETS.get(tier);
            if (pieces != null) {
                pieces.values().forEach(holder -> list.add(new ItemStack(holder.get())));
            }
        }
        return list;
    }

    private static List<ItemStack> toStacks(Set<Item> items) {
        List<ItemStack> list = new ArrayList<>(items.size());
        for (Item item : items) {
            list.add(new ItemStack(item));
        }
        return list;
    }
}
