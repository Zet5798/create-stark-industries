package com.stark.ironman.suit;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.SuitBlueprintItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.recipe.SuitAssemblyRecipe;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.registry.ModRecipes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Registry of all structured engineering & blueprint-assisted suit assembly projects
 * across Mark II, Mark III, Mark V, Stage 3 Advanced, War Machine, Hulkbuster, and Nanotech.
 */
public final class SuitAssemblyRecipes {
    public record AssemblyRecipe(
            String id,
            IronManSuitTier targetTier,
            ArmorItem.Type slotType,
            Set<Item> validBases,
            Set<Item> validCores,
            Set<Item> validPlatings,
            Set<Item> validTechs,
            Supplier<? extends Item> blueprint,
            Supplier<? extends Item> output,
            int energyCost,
            float unassistedFailureChance,
            @Nullable Supplier<? extends Item> defectOutput
    ) {
        public boolean matchesInputs(ItemStack base, ItemStack core, ItemStack plating, ItemStack tech) {
            return !base.isEmpty() && validBases.contains(base.getItem())
                    && !core.isEmpty() && validCores.contains(core.getItem())
                    && !plating.isEmpty() && validPlatings.contains(plating.getItem())
                    && !tech.isEmpty() && validTechs.contains(tech.getItem());
        }

        public boolean hasBlueprint(ItemStack blueprintStack) {
            return !blueprintStack.isEmpty() && blueprint != null && blueprintStack.is(blueprint.get());
        }

        public int effectiveEnergyCost(ItemStack blueprintStack) {
            int scaled = com.stark.ironman.config.IronManConfig.scaleAssemblyEnergy(energyCost);
            return hasBlueprint(blueprintStack) ? Math.max(500, Math.round(scaled * 0.75F)) : scaled;
        }

        public float effectiveFailureChance(ItemStack blueprintStack) {
            return hasBlueprint(blueprintStack)
                    ? 0.0F
                    : com.stark.ironman.config.IronManConfig.scaleAssemblyFailureChance(unassistedFailureChance);
        }
    }

    private static volatile List<AssemblyRecipe> recipes;

    private SuitAssemblyRecipes() {
    }

    public static List<AssemblyRecipe> getAll() {
        return getAll(null);
    }

    private static final Map<RecipeManager, List<AssemblyRecipe>> LEVEL_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile int cacheEpoch = 0;

    public static void clearCache() {
        LEVEL_CACHE.clear();
        cacheEpoch++;
    }

    public static int getCacheEpoch() {
        return cacheEpoch;
    }

    /**
     * Loads live {@code ironman:suit_assembly} datapack/KubeJS recipes from {@code level}'s
     * {@link RecipeManager} with reload-invalidated caching, falling back to built-in defaults
     * when {@code level} is null or contains zero custom assembly recipes.
     */
    public static List<AssemblyRecipe> getAll(@Nullable Level level) {
        if (level != null) {
            RecipeManager rm = level.getRecipeManager();
            synchronized (LEVEL_CACHE) {
                List<AssemblyRecipe> cached = LEVEL_CACHE.get(rm);
                if (cached != null) {
                    return cached;
                }
            }
            List<RecipeHolder<SuitAssemblyRecipe>> loaded =
                    rm.getAllRecipesFor(ModRecipes.SUIT_ASSEMBLY_TYPE.get());
            if (!loaded.isEmpty()) {
                List<AssemblyRecipe> converted = new ArrayList<>(loaded.size());
                for (RecipeHolder<SuitAssemblyRecipe> holder : loaded) {
                    converted.add(holder.value().toAssemblyRecipe(holder.id()));
                }
                converted.sort(Comparator.comparingInt((AssemblyRecipe r) -> r.targetTier().ordinal())
                        .thenComparingInt(r -> r.slotType().ordinal())
                        .thenComparing(AssemblyRecipe::id));
                List<AssemblyRecipe> result = Collections.unmodifiableList(converted);
                synchronized (LEVEL_CACHE) {
                    LEVEL_CACHE.put(rm, result);
                }
                return result;
            }
        }
        List<AssemblyRecipe> fallback = recipes;
        if (fallback == null) {
            synchronized (LEVEL_CACHE) {
                fallback = recipes;
                if (fallback == null) {
                    fallback = Collections.unmodifiableList(buildRecipes());
                    recipes = fallback;
                }
            }
        }
        return fallback;
    }

    public static Optional<AssemblyRecipe> findMatch(ItemStack base, ItemStack core, ItemStack plating, ItemStack tech) {
        return findMatch(null, base, core, plating, tech);
    }

    public static Optional<AssemblyRecipe> findMatch(
            @Nullable Level level,
            ItemStack base,
            ItemStack core,
            ItemStack plating,
            ItemStack tech
    ) {
        if (base.isEmpty() || core.isEmpty() || plating.isEmpty() || tech.isEmpty()) {
            return Optional.empty();
        }
        for (AssemblyRecipe recipe : getAll(level)) {
            if (recipe.matchesInputs(base, core, plating, tech)) {
                return Optional.of(recipe);
            }
        }
        return Optional.empty();
    }

    /**
     * Checks whether an item belongs to any valid Suit Assembly Station slot role.
     */
    public static boolean isValidInputForSlot(int slot, ItemStack stack) {
        return isValidInputForSlot(null, slot, stack);
    }

    public static boolean isValidInputForSlot(@Nullable Level level, int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        if (slot == 4) {
            return item instanceof SuitBlueprintItem;
        }
        for (AssemblyRecipe recipe : getAll(level)) {
            boolean ok = switch (slot) {
                case 0 -> recipe.validBases().contains(item);
                case 1 -> recipe.validCores().contains(item);
                case 2 -> recipe.validPlatings().contains(item);
                case 3 -> recipe.validTechs().contains(item);
                default -> false;
            };
            if (ok) {
                return true;
            }
        }
        return false;
    }

    /**
     * Builds the upgraded armor piece preserving accumulated modular upgrades, reactor upgrades,
     * and visor/HUD preferences from {@code base}.
     */
    public static ItemStack createAssembledOutput(ItemStack base, AssemblyRecipe recipe) {
        ItemStack result = recipe.output().get().getDefaultInstance();

        SuitUpgradesComponent upg = base.get(ModDataComponents.SUIT_UPGRADES.get());
        if (upg != null && !upg.upgrades().isEmpty()) {
            result.set(ModDataComponents.SUIT_UPGRADES.get(), upg);
        }
        Integer capUp = base.get(ModDataComponents.CAPACITY_UPGRADES.get());
        if (capUp != null && capUp > 0) {
            result.set(ModDataComponents.CAPACITY_UPGRADES.get(), capUp);
        }
        Integer outUp = base.get(ModDataComponents.OUTPUT_UPGRADES.get());
        if (outUp != null && outUp > 0) {
            result.set(ModDataComponents.OUTPUT_UPGRADES.get(), outUp);
        }
        var enchants = base.get(DataComponents.ENCHANTMENTS);
        if (enchants != null && !enchants.isEmpty()) {
            result.set(DataComponents.ENCHANTMENTS, enchants);
        }
        var customName = base.get(DataComponents.CUSTOM_NAME);
        if (customName != null) {
            result.set(DataComponents.CUSTOM_NAME, customName);
        }
        Integer repairCost = base.get(DataComponents.REPAIR_COST);
        if (repairCost != null && repairCost > 0) {
            result.set(DataComponents.REPAIR_COST, repairCost);
        }
        if (recipe.targetTier().supportsColorPresets() && base.has(ModDataComponents.SUIT_COLOR.get())) {
            result.set(ModDataComponents.SUIT_COLOR.get(), base.get(ModDataComponents.SUIT_COLOR.get()));
        }
        if (recipe.slotType() == ArmorItem.Type.HELMET) {
            result.set(ModDataComponents.HELMET_OPEN.get(), IronManArmorItem.isHelmetOpen(base));
            result.set(ModDataComponents.NIGHT_VISION_ENABLED.get(), IronManArmorItem.isNightVisionEnabled(base));
            result.set(ModDataComponents.HUD_COMPACT.get(), SuitCustomizationHelper.isCompactHud(base));
            result.set(ModDataComponents.HELMET_STYLE.get(), SuitCustomizationHelper.getHelmetStyle(base).getId());
        }
        if (recipe.slotType() == ArmorItem.Type.CHESTPLATE) {
            int carriedTier = SuitEnergyHelper.getReactorTier(base);
            int minTier = recipe.targetTier().getStage() >= 3 ? 2 : 1;
            SuitEnergyHelper.setReactorTier(result, Math.max(carriedTier, minTier));
        }
        SuitEnergyHelper.setEnergy(result, SuitEnergyHelper.getMaxEnergy(result));
        return result;
    }

    private static List<AssemblyRecipe> buildRecipes() {
        List<AssemblyRecipe> list = new ArrayList<>();

        // 1. Mark II (Upgrades Mark I Prototype)
        addGenerationSet(
                list,
                IronManSuitTier.MARK_II,
                slot -> Set.of(ModItems.SUIT_SETS.get(IronManSuitTier.PROTOTYPE).get(slot).get()),
                slot -> slot == ArmorItem.Type.CHESTPLATE
                        ? Set.of(ModItems.ARC_REACTOR.get())
                        : Set.of(ModItems.ENERGY_CELL.get()),
                () -> Set.of(ModItems.ARMOR_PLATING.get()),
                slot -> switch (slot) {
                    case HELMET -> Set.of(ModItems.ADVANCED_CIRCUITRY.get());
                    case LEGGINGS -> Set.of(ModItems.PRECISION_GEAR.get());
                    default -> Set.of(ModItems.MAGNETIC_STABILIZER.get());
                },
                ModItems.BLUEPRINT_MARK_II,
                4_000,
                0.0F,
                null
        );

        // 2. Mark III Powered (Upgrades Mark II)
        addGenerationSet(
                list,
                IronManSuitTier.POWERED,
                slot -> Set.of(ModItems.SUIT_SETS.get(IronManSuitTier.MARK_II).get(slot).get()),
                slot -> slot == ArmorItem.Type.CHESTPLATE
                        ? Set.of(ModItems.ARC_REACTOR.get(), ModItems.HIGH_CAPACITY_ENERGY_CELL.get())
                        : Set.of(ModItems.HIGH_CAPACITY_ENERGY_CELL.get()),
                () -> Set.of(ModItems.ADVANCED_ARMOR_PLATING.get()),
                slot -> (slot == ArmorItem.Type.CHESTPLATE || slot == ArmorItem.Type.BOOTS)
                        ? Set.of(ModItems.REPULSOR_COMPONENT.get())
                        : Set.of(ModItems.MICROPROCESSOR.get()),
                ModItems.BLUEPRINT_MARK_III,
                6_000,
                0.0F,
                null
        );

        // 3. Mark V Briefcase Armor (Upgrades Mark II or Mark III)
        addGenerationSet(
                list,
                IronManSuitTier.MARK_V,
                slot -> Set.of(
                        ModItems.SUIT_SETS.get(IronManSuitTier.MARK_II).get(slot).get(),
                        ModItems.SUIT_SETS.get(IronManSuitTier.POWERED).get(slot).get()
                ),
                slot -> Set.of(ModItems.COMPACT_ENERGY_CELL.get()),
                () -> Set.of(ModItems.ADVANCED_ARMOR_PLATING.get()),
                slot -> slot == ArmorItem.Type.HELMET
                        ? Set.of(ModItems.MICROPROCESSOR.get())
                        : Set.of(ModItems.FOLDING_MECHANISM.get()),
                ModItems.BLUEPRINT_MARK_V,
                6_500,
                0.0F,
                null
        );

        // 4. Stage 3 Advanced (Upgrades Mark III Powered)
        addGenerationSet(
                list,
                IronManSuitTier.ADVANCED,
                slot -> Set.of(ModItems.SUIT_SETS.get(IronManSuitTier.POWERED).get(slot).get()),
                slot -> slot == ArmorItem.Type.CHESTPLATE
                        ? Set.of(ModItems.ADVANCED_ARC_REACTOR.get(), ModItems.UNIBEAM_CORE.get())
                        : Set.of(ModItems.HIGH_CAPACITY_ENERGY_CELL.get()),
                () -> Set.of(ModItems.ADVANCED_ARMOR_PLATING.get()),
                slot -> switch (slot) {
                    case HELMET, CHESTPLATE -> Set.of(ModItems.TARGETING_PROCESSOR.get());
                    case LEGGINGS -> Set.of(ModItems.MICROPROCESSOR.get());
                    default -> Set.of(ModItems.MAGNETIC_STABILIZER.get());
                },
                ModItems.BLUEPRINT_ADVANCED,
                12_000,
                0.15F,
                ModItems.DAMAGED_PROCESSOR
        );

        // 5. War Machine Heavy Ordnance (Upgrades Mark III or Stage 3 Advanced)
        addGenerationSet(
                list,
                IronManSuitTier.WAR_MACHINE,
                slot -> Set.of(
                        ModItems.SUIT_SETS.get(IronManSuitTier.POWERED).get(slot).get(),
                        ModItems.SUIT_SETS.get(IronManSuitTier.ADVANCED).get(slot).get()
                ),
                slot -> slot == ArmorItem.Type.CHESTPLATE
                        ? Set.of(ModItems.AMMUNITION_SYSTEM.get())
                        : Set.of(ModItems.HIGH_CAPACITY_ENERGY_CELL.get(), ModItems.AMMUNITION_SYSTEM.get()),
                () -> Set.of(ModItems.HEAVY_ARMOR_PLATING.get()),
                slot -> switch (slot) {
                    case HELMET -> Set.of(ModItems.TARGETING_PROCESSOR.get());
                    case BOOTS -> Set.of(ModItems.REINFORCED_JOINT.get());
                    default -> Set.of(ModItems.BALLISTIC_MODULE.get());
                },
                ModItems.BLUEPRINT_WAR_MACHINE,
                14_000,
                0.15F,
                ModItems.DAMAGED_PROCESSOR
        );

        // 6. Hulkbuster Siege Exoskeleton (Upgrades Stage 3 Advanced or War Machine)
        addGenerationSet(
                list,
                IronManSuitTier.HULKBUSTER,
                slot -> Set.of(
                        ModItems.SUIT_SETS.get(IronManSuitTier.ADVANCED).get(slot).get(),
                        ModItems.SUIT_SETS.get(IronManSuitTier.WAR_MACHINE).get(slot).get()
                ),
                slot -> slot == ArmorItem.Type.HELMET
                        ? Set.of(ModItems.HIGH_CAPACITY_ENERGY_CELL.get())
                        : Set.of(ModItems.HYDRAULIC_ACTUATOR.get()),
                () -> Set.of(ModItems.HEAVY_ARMOR_PLATING.get()),
                slot -> switch (slot) {
                    case HELMET -> Set.of(ModItems.TARGETING_PROCESSOR.get());
                    case BOOTS -> Set.of(ModItems.MAGNETIC_STABILIZER.get());
                    default -> Set.of(ModItems.REINFORCED_JOINT.get());
                },
                ModItems.BLUEPRINT_HULKBUSTER,
                18_000,
                0.15F,
                ModItems.DAMAGED_PROCESSOR
        );

        // 7. Nanotech Apex Stage 4 (Upgrades Stage 3 Advanced)
        addGenerationSet(
                list,
                IronManSuitTier.NANOTECH,
                slot -> Set.of(ModItems.SUIT_SETS.get(IronManSuitTier.ADVANCED).get(slot).get()),
                slot -> slot == ArmorItem.Type.CHESTPLATE
                        ? Set.of(ModItems.NANOBOT_CONTROLLER.get())
                        : Set.of(ModItems.COMPACT_ENERGY_CELL.get()),
                () -> Set.of(ModItems.PROGRAMMABLE_NANOMATERIAL.get()),
                slot -> Set.of(ModItems.MOLECULAR_PROCESSOR.get()),
                ModItems.BLUEPRINT_NANOTECH,
                25_000,
                0.15F,
                ModItems.DEFECTIVE_NANOMATERIAL
        );

        return list;
    }

    private static void addGenerationSet(
            List<AssemblyRecipe> list,
            IronManSuitTier targetTier,
            Function<ArmorItem.Type, Set<Item>> basesFn,
            Function<ArmorItem.Type, Set<Item>> coresFn,
            Supplier<Set<Item>> platingsFn,
            Function<ArmorItem.Type, Set<Item>> techsFn,
            Supplier<? extends Item> blueprint,
            int energyCost,
            float failureChance,
            @Nullable Supplier<? extends Item> defectOutput
    ) {
        ArmorItem.Type[] types = {
                ArmorItem.Type.HELMET,
                ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS,
                ArmorItem.Type.BOOTS
        };
        for (ArmorItem.Type type : types) {
            var outputHolder = ModItems.SUIT_SETS.get(targetTier).get(type);
            list.add(new AssemblyRecipe(
                    targetTier.getSerializedName() + "_" + type.getSerializedName(),
                    targetTier,
                    type,
                    basesFn.apply(type),
                    coresFn.apply(type),
                    platingsFn.get(),
                    techsFn.apply(type),
                    blueprint,
                    outputHolder,
                    energyCost,
                    failureChance,
                    defectOutput
            ));
        }
    }
}
