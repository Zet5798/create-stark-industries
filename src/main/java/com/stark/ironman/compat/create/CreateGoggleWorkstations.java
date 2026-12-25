package com.stark.ironman.compat.create;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.EnergyStorageBlockEntity;
import com.stark.ironman.block.entity.HoloTableBlockEntity;
import com.stark.ironman.block.entity.StationBlockEntityHelper;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;
import java.util.Locale;

/**
 * Create-only {@link IHaveGoggleInformation} workstation variants, only classloaded
 * when Create is installed so standalone environments never load Create types.
 */
public final class CreateGoggleWorkstations {
    private CreateGoggleWorkstations() {
    }

    public static ChargingStationBlockEntity createChargingStation(BlockPos pos, BlockState state) {
        return new ChargingStationGoggleBE(pos, state);
    }

    public static EnergyStorageBlockEntity createEnergyStorage(BlockPos pos, BlockState state) {
        return new EnergyStorageGoggleBE(pos, state);
    }

    public static ArcReactorStationBlockEntity createArcReactorStation(BlockPos pos, BlockState state) {
        return new ArcReactorStationGoggleBE(pos, state);
    }

    public static SuitAssemblyStationBlockEntity createSuitAssemblyStation(BlockPos pos, BlockState state) {
        return new SuitAssemblyStationGoggleBE(pos, state);
    }

    public static ArmorStationBlockEntity createArmorStation(BlockPos pos, BlockState state) {
        return new ArmorStationGoggleBE(pos, state);
    }

    public static HoloTableBlockEntity createHoloTable(BlockPos pos, BlockState state) {
        return new HoloTableGoggleBE(pos, state);
    }

    public static SuitGantryPlatformBlockEntity createSuitGantryPlatform(BlockPos pos, BlockState state) {
        return new SuitGantryPlatformGoggleBE(pos, state);
    }

    private static void addHeader(BlockEntity be, List<Component> tooltip) {
        tooltip.add(Component.literal("    ")
                .append(be.getBlockState().getBlock().getName())
                .withStyle(ChatFormatting.WHITE));
    }

    private static void addEnergyLine(List<Component> tooltip, int stored, int max) {
        int pct = max > 0 ? Math.round(100.0F * stored / max) : 0;
        tooltip.add(Component.literal("    ")
                .append(Component.translatable(
                        "tooltip.ironman.goggles.energy_bar",
                        formatFe(stored),
                        formatFe(max),
                        pct))
                .withStyle(ChatFormatting.AQUA));
    }

    private static String formatFe(int fe) {
        if (fe >= 1_000_000) {
            return String.format(Locale.ROOT, "%.2fM", fe / 1_000_000.0D);
        }
        if (fe >= 1_000) {
            return String.format(Locale.ROOT, "%.1fk", fe / 1_000.0D);
        }
        return String.valueOf(fe);
    }

    private static ItemStack blockIcon(BlockEntity be) {
        return new ItemStack(be.getBlockState().getBlock());
    }

    /**
     * Pulls rotational FE directly from an adjacent Create shaft, cog, or motor coupled
     * into the station's bottom ({@code DOWN}) or rear ({@code FACING.getOpposite()}) face.
     */
    private static void absorbDirectKineticDrive(
            ServerLevel level,
            BlockPos pos,
            BlockState state,
            IEnergyStorage energy,
            BlockEntity owner,
            int[] kineticState
    ) {
        Direction back = state.hasProperty(HorizontalDirectionalBlock.FACING)
                ? state.getValue(HorizontalDirectionalBlock.FACING).getOpposite()
                : Direction.NORTH;
        float bestRpm = Math.max(
                readCoupledShaftRpm(level, pos, Direction.DOWN),
                readCoupledShaftRpm(level, pos, back)
        );
        int rpm = Math.round(bestRpm);
        int feThisTick = 0;
        if (rpm > 0) {
            int rawFe = Math.max(1, Math.round(bestRpm * IronManConfig.getKineticDynamoFePerRpm() * 0.75F));
            feThisTick = energy.receiveEnergy(rawFe, false);
        }
        boolean rpmChanged = kineticState[0] != rpm;
        boolean activityChanged = (kineticState[1] == 0) != (feThisTick == 0);
        if (rpmChanged || (activityChanged && level.getGameTime() % 20 == 0)) {
            kineticState[0] = rpm;
            kineticState[1] = feThisTick;
            owner.setChanged();
            StationBlockEntityHelper.syncToClient(owner);
        } else {
            kineticState[1] = feThisTick;
        }
    }

    private static float readCoupledShaftRpm(ServerLevel level, BlockPos stationPos, Direction sideFromStation) {
        BlockPos neighborPos = stationPos.relative(sideFromStation);
        if (!level.isLoaded(neighborPos)) {
            return 0.0F;
        }
        if (!(level.getBlockEntity(neighborPos) instanceof KineticBlockEntity kbe) || kbe.isOverStressed()) {
            return 0.0F;
        }
        BlockState neighborState = level.getBlockState(neighborPos);
        if (neighborState.getBlock() instanceof IRotate rot
                && rot.hasShaftTowards(level, neighborPos, neighborState, sideFromStation.getOpposite())) {
            return Math.abs(kbe.getSpeed());
        }
        return 0.0F;
    }

    private static void addKineticLine(List<Component> tooltip, int[] kineticState) {
        if (kineticState[0] > 0) {
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("tooltip.ironman.goggles.kinetic_drive", kineticState[0], kineticState[1]))
                    .withStyle(ChatFormatting.YELLOW));
        }
    }

    private static void addCoolantLine(List<Component> tooltip, int amount, int capacity, String boostKey) {
        if (amount > 0) {
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("tooltip.ironman.goggles.coolant",
                            amount, capacity, Component.translatable(boostKey)))
                    .withStyle(ChatFormatting.AQUA));
        }
    }

    private static void writeKineticTag(CompoundTag tag, int[] kineticState) {
        tag.putInt("KineticInputRpm", kineticState[0]);
        tag.putInt("KineticInputFe", kineticState[1]);
    }

    private static void readKineticTag(CompoundTag tag, int[] kineticState) {
        kineticState[0] = tag.getInt("KineticInputRpm");
        kineticState[1] = tag.getInt("KineticInputFe");
    }

    public static final class ChargingStationGoggleBE extends ChargingStationBlockEntity implements IHaveGoggleInformation {
        private final int[] kineticState = new int[2];

        public ChargingStationGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        public int getKineticInputRpm() {
            return kineticState[0];
        }

        public int getKineticInputFe() {
            return kineticState[1];
        }

        @Override
        protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
            absorbDirectKineticDrive(level, pos, state, getEnergyStorage(), this, kineticState);
            super.tickServer(level, pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            writeKineticTag(tag, kineticState);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            readKineticTag(tag, kineticState);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            addEnergyLine(tooltip, getEnergyStorage().getEnergyStored(), getEnergyStorage().getMaxEnergyStored());
            addKineticLine(tooltip, kineticState);
            addCoolantLine(tooltip, getCoolantAmount(), getCoolantCapacity(), "tooltip.ironman.goggles.coolant_charge_boost");
            if (isShowcaseMode()) {
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable("tooltip.ironman.goggles.showcase_pod"))
                        .withStyle(ChatFormatting.AQUA));
            }
            if (getLastGenerationPerTick() > 0) {
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable("tooltip.ironman.goggles.generation", getLastGenerationPerTick()))
                        .withStyle(ChatFormatting.GREEN));
            }
            int docked = 0;
            for (int slot = SLOT_HEAD; slot <= SLOT_FEET; slot++) {
                if (!getInventory().getStackInSlot(slot).isEmpty()) {
                    docked++;
                }
            }
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable("tooltip.ironman.goggles.docked_pieces", docked))
                    .withStyle(docked > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            if (isPlayerSneaking) {
                ItemStack chest = getInventory().getStackInSlot(SLOT_CHEST);
                if (chest.getItem() instanceof IronManArmorItem armor) {
                    tooltip.add(Component.literal("    ")
                            .append(armor.getSuitTier().getDisplayName())
                            .append(Component.literal(" — " + formatFe(SuitEnergyHelper.getEnergy(chest))
                                    + " / " + formatFe(SuitEnergyHelper.getMaxEnergy(chest)) + " FE"))
                            .withStyle(ChatFormatting.GRAY));
                }
            }
            return true;
        }
    }

    public static final class EnergyStorageGoggleBE extends EnergyStorageBlockEntity implements IHaveGoggleInformation {
        public EnergyStorageGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            addEnergyLine(tooltip, getEnergyStorage().getEnergyStored(), getEnergyStorage().getMaxEnergyStored());
            return true;
        }
    }

    public static final class ArcReactorStationGoggleBE extends ArcReactorStationBlockEntity implements IHaveGoggleInformation {
        private final int[] kineticState = new int[2];

        public ArcReactorStationGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        public int getKineticInputRpm() {
            return kineticState[0];
        }

        @Override
        protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
            absorbDirectKineticDrive(level, pos, state, getEnergyStorage(), this, kineticState);
            super.tickServer(level, pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            writeKineticTag(tag, kineticState);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            readKineticTag(tag, kineticState);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            addEnergyLine(tooltip, getEnergyStorage().getEnergyStored(), getEnergyStorage().getMaxEnergyStored());
            addKineticLine(tooltip, kineticState);
            addCoolantLine(tooltip, getCoolantAmount(), getCoolantCapacity(), "tooltip.ironman.goggles.coolant_reactor_boost");
            int prog = getProgress();
            int pct = Math.min(100, Math.round(100.0F * prog / ASSEMBLY_TIME));
            Component status = prog > 0
                    ? Component.translatable("tooltip.ironman.goggles.reactor_synthesizing", pct)
                    : Component.translatable("tooltip.ironman.goggles.idle");
            tooltip.add(Component.literal("    ").append(status)
                    .withStyle(prog > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            return true;
        }
    }

    public static final class SuitAssemblyStationGoggleBE extends SuitAssemblyStationBlockEntity implements IHaveGoggleInformation {
        private final int[] kineticState = new int[2];

        public SuitAssemblyStationGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        public int getKineticInputRpm() {
            return kineticState[0];
        }

        @Override
        protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
            absorbDirectKineticDrive(level, pos, state, getEnergyStorage(), this, kineticState);
            super.tickServer(level, pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            writeKineticTag(tag, kineticState);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            readKineticTag(tag, kineticState);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            addEnergyLine(tooltip, getEnergyStorage().getEnergyStored(), getEnergyStorage().getMaxEnergyStored());
            addKineticLine(tooltip, kineticState);
            var matchOpt = findMatchingRecipe();
            if (matchOpt.isPresent()) {
                SuitAssemblyRecipes.AssemblyRecipe recipe = matchOpt.get();
                ItemStack bp = getInventory().getStackInSlot(SLOT_BLUEPRINT);
                int feCost = recipe.effectiveEnergyCost(bp);
                float riskPct = recipe.effectiveFailureChance(bp) * 100.0F;
                boolean enoughFe = getEnergyStorage().getEnergyStored() >= feCost;
                tooltip.add(Component.literal("    ")
                        .append(recipe.targetTier().getDisplayName())
                        .append(Component.literal(" (" + formatFe(feCost) + " FE)"))
                        .withStyle(enoughFe ? ChatFormatting.GOLD : ChatFormatting.RED));
                Component mode = riskPct > 0.0F
                        ? Component.translatable("tooltip.ironman.goggles.assembly_risk", Math.round(riskPct))
                        : Component.translatable("tooltip.ironman.goggles.assembly_ready");
                tooltip.add(Component.literal("    ").append(mode)
                        .withStyle(riskPct > 0.0F ? ChatFormatting.YELLOW : ChatFormatting.GREEN));
            } else {
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable("tooltip.ironman.goggles.assembly_status_" + statusKey(getLastStatus())))
                        .withStyle(getLastStatus() == STATUS_DEFECTIVE || getLastStatus() == STATUS_LOW_ENERGY
                                ? ChatFormatting.RED : ChatFormatting.GRAY));
            }
            return true;
        }

        private static String statusKey(int status) {
            return switch (status) {
                case STATUS_ASSEMBLED -> "assembled";
                case STATUS_DEFECTIVE -> "defective";
                case STATUS_LOW_ENERGY -> "low_energy";
                case STATUS_OUTPUT_FULL -> "output_full";
                case STATUS_INVALID_COMBO -> "invalid";
                default -> "idle";
            };
        }
    }

    public static final class ArmorStationGoggleBE extends ArmorStationBlockEntity implements IHaveGoggleInformation {
        public ArmorStationGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            ItemStack armor = getInventory().getStackInSlot(SLOT_ARMOR);
            if (armor.getItem() instanceof IronManArmorItem armorItem) {
                tooltip.add(Component.literal("    ")
                        .append(armorItem.getSuitTier().getDisplayName())
                        .withStyle(ChatFormatting.GOLD));
                int installed = SuitCustomizationHelper.getUpgrades(armor).upgrades().size();
                int max = SuitCustomizationHelper.getMaxUpgradeSlots(armor);
                String preset = SuitCustomizationHelper.getColorPreset(armor).getId().toUpperCase(Locale.ROOT);
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable("tooltip.ironman.goggles.armor_mods", installed, max, preset))
                        .withStyle(ChatFormatting.AQUA));
                if (isPlayerSneaking && armorItem.getType() == ArmorItem.Type.HELMET) {
                    String helmetStyle = SuitCustomizationHelper.getHelmetStyle(armor).getId().toUpperCase(Locale.ROOT);
                    tooltip.add(Component.literal("    ")
                            .append(Component.translatable("tooltip.ironman.helmet_style", helmetStyle))
                            .withStyle(ChatFormatting.GRAY));
                }
            } else {
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable("tooltip.ironman.goggles.idle"))
                        .withStyle(ChatFormatting.GRAY));
            }
            return true;
        }
    }

    public static final class HoloTableGoggleBE extends HoloTableBlockEntity implements IHaveGoggleInformation {
        private int cachedHostiles = 0;
        private long lastRadarScanTime = -1L;

        public HoloTableGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable(getModeLangKey(getProjectionMode())))
                    .withStyle(ChatFormatting.AQUA));
            if (getProjectionMode() == MODE_TACTICAL_RADAR && getLevel() != null) {
                long gameTime = getLevel().getGameTime();
                if (lastRadarScanTime < 0L || gameTime < lastRadarScanTime || gameTime - lastRadarScanTime >= 15L) {
                    cachedHostiles = getLevel().getEntitiesOfClass(
                            net.minecraft.world.entity.LivingEntity.class,
                            new net.minecraft.world.phys.AABB(getBlockPos()).inflate(24.0D),
                            e -> e.isAlive() && e instanceof net.minecraft.world.entity.monster.Enemy
                    ).size();
                    lastRadarScanTime = gameTime;
                }
                int hostiles = cachedHostiles;
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable("tooltip.ironman.goggles.radar_contacts", hostiles))
                        .withStyle(hostiles > 0 ? ChatFormatting.RED : ChatFormatting.GREEN));
            } else {
                tooltip.add(Component.literal("    ")
                        .append(getProjectedTier().getDisplayName())
                        .withStyle(ChatFormatting.GOLD));
            }
            return true;
        }
    }

    public static final class SuitGantryPlatformGoggleBE extends SuitGantryPlatformBlockEntity implements IHaveGoggleInformation {
        private final int[] kineticState = new int[2];

        public SuitGantryPlatformGoggleBE(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        public int getKineticInputRpm() {
            return kineticState[0];
        }

        @Override
        protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
            absorbDirectKineticDrive(level, pos, state, getEnergyStorage(), this, kineticState);
            super.tickServer(level, pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            writeKineticTag(tag, kineticState);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            readKineticTag(tag, kineticState);
        }

        @Override
        public ItemStack getIcon(boolean isPlayerSneaking) {
            return blockIcon(this);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            addHeader(this, tooltip);
            addEnergyLine(tooltip, getEnergyStorage().getEnergyStored(), getEnergyStorage().getMaxEnergyStored());
            addKineticLine(tooltip, kineticState);

            String modeKey = isAutoTriggerEnabled()
                    ? "tooltip.ironman.goggles.gantry_auto"
                    : "tooltip.ironman.goggles.gantry_redstone";
            tooltip.add(Component.literal("    ")
                    .append(Component.translatable(modeKey))
                    .withStyle(isAutoTriggerEnabled() ? ChatFormatting.GREEN : ChatFormatting.YELLOW));

            Phase phase = getPhase();
            if (phase == Phase.IDLE) {
                var supply = previewSupply();
                Direction previewDir = supply.bay();
                if (previewDir == null) {
                    tooltip.add(Component.literal("    ")
                            .append(Component.translatable("tooltip.ironman.goggles.docked_pieces", supply.pieces()))
                            .withStyle(supply.pieces() > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
                } else {
                    Component label = getStationSuitLabel(previewDir);
                    tooltip.add(Component.literal("    ")
                            .append(Component.translatable("tooltip.ironman.goggles.gantry_linked_bay",
                                    previewDir.getName().toUpperCase(Locale.ROOT),
                                    label != null ? label : Component.translatable("message.ironman.gantry.empty_bay"),
                                    supply.pieces()))
                            .withStyle(ChatFormatting.AQUA));
                }
            } else {
                String stageKey = "tooltip.ironman.goggles.gantry_stage_" + phase.name().toLowerCase(Locale.ROOT);
                String actionKey = isStripMode()
                        ? "tooltip.ironman.goggles.gantry_action_strip"
                        : "tooltip.ironman.goggles.gantry_action_equip";
                tooltip.add(Component.literal("    ")
                        .append(Component.translatable(actionKey, Component.translatable(stageKey)))
                        .withStyle(isBackupSlowMode() ? ChatFormatting.YELLOW : ChatFormatting.AQUA));
            }
            return true;
        }
    }
}
