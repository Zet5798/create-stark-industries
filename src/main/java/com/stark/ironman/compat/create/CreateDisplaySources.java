package com.stark.ironman.compat.create;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.EnergyStorageBlockEntity;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.registry.ModBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Native Create {@link DisplaySource} providers allowing Display Links attached to Stark
 * workstations and Kinetic Dynamos to drive Create Display Boards and Nixie Tubes.
 */
public final class CreateDisplaySources {
    public static final DeferredRegister<DisplaySource> DISPLAY_SOURCES =
            DeferredRegister.create(CreateRegistries.DISPLAY_SOURCE, IronManMod.MODID);

    public static final DeferredHolder<DisplaySource, DisplaySource> CHARGING_STATUS =
            DISPLAY_SOURCES.register("charging_status", ChargingStationDisplaySource::new);
    public static final DeferredHolder<DisplaySource, DisplaySource> ENERGY_BUFFER =
            DISPLAY_SOURCES.register("energy_buffer", EnergyBufferDisplaySource::new);
    public static final DeferredHolder<DisplaySource, DisplaySource> REACTOR_SYNTHESIS =
            DISPLAY_SOURCES.register("reactor_synthesis", ArcReactorDisplaySource::new);
    public static final DeferredHolder<DisplaySource, DisplaySource> SUIT_ASSEMBLY_STATUS =
            DISPLAY_SOURCES.register("suit_assembly_status", SuitAssemblyDisplaySource::new);
    public static final DeferredHolder<DisplaySource, DisplaySource> GANTRY_STATUS =
            DISPLAY_SOURCES.register("gantry_status", GantryDisplaySource::new);

    private CreateDisplaySources() {
    }

    public static void register(IEventBus modEventBus) {
        DISPLAY_SOURCES.register(modEventBus);
    }

    public static void registerBlockAssociations() {
        DisplaySource.BY_BLOCK.add(ModBlocks.CHARGING_STATION.get(), CHARGING_STATUS.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.CHARGING_STATION.get(), ENERGY_BUFFER.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.ENERGY_STORAGE_BLOCK.get(), ENERGY_BUFFER.get());
        DisplaySource.BY_BLOCK.add(CreateCompat.KINETIC_DYNAMO.get(), ENERGY_BUFFER.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.ARC_REACTOR_STATION.get(), REACTOR_SYNTHESIS.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.SUIT_ASSEMBLY_STATION.get(), SUIT_ASSEMBLY_STATUS.get());
        DisplaySource.BY_BLOCK.add(ModBlocks.SUIT_GANTRY_PLATFORM.get(), GANTRY_STATUS.get());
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

    private static List<MutableComponent> lines(DisplayTargetStats stats, String line1, String line2) {
        List<MutableComponent> out = new ArrayList<>(2);
        out.add(Component.literal(line1));
        if (stats.maxRows() > 1 && line2 != null && !line2.isEmpty()) {
            out.add(Component.literal(line2));
        }
        return out;
    }

    private static final class ChargingStationDisplaySource extends DisplaySource {
        @Override
        protected String getTranslationKey() {
            return "display_source.ironman.charging_status";
        }

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof ChargingStationBlockEntity station)) {
                return EMPTY;
            }
            int docked = 0;
            for (int slot = ChargingStationBlockEntity.SLOT_HEAD; slot <= ChargingStationBlockEntity.SLOT_FEET; slot++) {
                if (!station.getInventory().getStackInSlot(slot).isEmpty()) {
                    docked++;
                }
            }
            ItemStack chest = station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST);
            String suitLabel = chest.getItem() instanceof IronManArmorItem armor
                    ? armor.getSuitTier().getDisplayName().getString()
                    : (docked > 0 ? docked + "/4 Suit" : "Pad Empty");
            int suitPct = chest.getItem() instanceof IronManArmorItem
                    ? Math.round(100.0F * SuitEnergyHelper.getEnergy(chest) / Math.max(1, SuitEnergyHelper.getMaxEnergy(chest)))
                    : 0;
            String line1 = chest.getItem() instanceof IronManArmorItem
                    ? suitLabel + " " + suitPct + "% (" + docked + "/4)"
                    : suitLabel + " | FE " + formatFe(station.getEnergyStorage().getEnergyStored());
            String line2 = "Buf " + formatFe(station.getEnergyStorage().getEnergyStored()) + "/"
                    + formatFe(station.getEnergyStorage().getMaxEnergyStored())
                    + " | Cool " + station.getCoolantAmount() + "mB";
            return lines(stats, line1, line2);
        }
    }

    private static final class EnergyBufferDisplaySource extends DisplaySource {
        @Override
        protected String getTranslationKey() {
            return "display_source.ironman.energy_buffer";
        }

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            var be = context.getSourceBlockEntity();
            if (be instanceof KineticDynamoBlockEntity dynamo) {
                int gen = dynamo.getGenerationPerTick();
                int stored = dynamo.getEnergyStorage().getEnergyStored();
                String line1 = Math.round(Math.abs(dynamo.getSpeed())) + " RPM | +" + gen + " FE/t";
                String line2 = "Buffer: " + formatFe(stored) + " / " + formatFe(KineticDynamoBlockEntity.MAX_BUFFER) + " FE";
                return lines(stats, line1, line2);
            }
            if (be instanceof EnergyStorageBlockEntity bank) {
                int stored = bank.getEnergyStorage().getEnergyStored();
                int max = bank.getEnergyStorage().getMaxEnergyStored();
                int pct = max > 0 ? Math.round(100.0F * stored / max) : 0;
                return lines(stats, "Capacitor " + pct + "%", formatFe(stored) + " / " + formatFe(max) + " FE");
            }
            if (be instanceof ChargingStationBlockEntity charger) {
                int stored = charger.getEnergyStorage().getEnergyStored();
                int max = charger.getEnergyStorage().getMaxEnergyStored();
                int pct = max > 0 ? Math.round(100.0F * stored / max) : 0;
                return lines(stats, "Charger " + pct + "%", formatFe(stored) + " / " + formatFe(max) + " FE");
            }
            return EMPTY;
        }
    }

    private static final class ArcReactorDisplaySource extends DisplaySource {
        @Override
        protected String getTranslationKey() {
            return "display_source.ironman.reactor_synthesis";
        }

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof ArcReactorStationBlockEntity station)) {
                return EMPTY;
            }
            int pct = Math.min(100, Math.round(100.0F * station.getProgress() / ArcReactorStationBlockEntity.ASSEMBLY_TIME));
            boolean hasOut = !station.getInventory().getStackInSlot(ArcReactorStationBlockEntity.SLOT_OUTPUT).isEmpty();
            String line1 = hasOut ? "Reactor Complete" : (pct > 0 ? "Synthesis " + pct + "%" : "Reactor Idle");
            String line2 = "FE " + formatFe(station.getEnergyStorage().getEnergyStored())
                    + " | Cool " + station.getCoolantAmount() + "mB";
            return lines(stats, line1, line2);
        }
    }

    private static final class GantryDisplaySource extends DisplaySource {
        @Override
        public int getPassiveRefreshTicks() {
            // The shortest stage (locking) lasts 10 ticks. Create normally waits 100.
            return 5;
        }

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!context.level().isLoaded(context.getSourcePos())
                    || !(context.getSourceBlockEntity() instanceof SuitGantryPlatformBlockEntity gantry)) {
                return EMPTY;
            }

            int width = Math.max(1, stats.maxColumns());
            int stored = gantry.getEnergyStorage().getEnergyStored();
            String power = "FE " + formatFe(stored);
            if (power.length() > width) {
                // Keep the unit on narrow boards. A clipped "250.0k" would read as "250.0".
                String amount = stored >= 1000 ? stored / 1000 + "k" : Integer.toString(stored);
                power = amount.length() + 3 <= width ? "FE " + amount : amount;
            }
            var phase = gantry.getPhase();
            if (phase != SuitGantryPlatformBlockEntity.Phase.IDLE) {
                String action = gantry.isStripMode() ? "Stripping" : "Equipping";
                String stage = titleCase(phase.name());
                String status = action + " - " + stage;
                if (status.length() > width) {
                    status = (gantry.isStripMode() ? "Strip " : "Equip ") + stage;
                }
                if (status.length() > width) {
                    status = (gantry.isStripMode() ? "-" : "+") + stage.substring(0, Math.min(stage.length(), width - 1));
                }
                // Energy was charged at lock time, so use the actual speed of this cycle.
                return lines(stats, status, gantry.isBackupSlowMode() ? slowLabel(width) : power);
            }

            var supply = gantry.previewSupply();
            if (supply.pieces() == 0) {
                return lines(stats, width < 5 ? "None" : "Empty", power);
            }
            String origin = supply.bay() == null ? "Local" : titleCase(supply.bay().getName());
            String count = supply.pieces() + "/4";
            String source = origin + " " + count;
            if (source.length() > width) {
                source = origin.charAt(0) + (width < 5 ? "" : " ") + count;
            }
            if (stored < IronManConfig.getGantryEnergyCost()) {
                String warning = IronManConfig.allowGantryBackupUnpowered()
                        ? slowLabel(width) : (width < 6 ? "Low" : width < 11 ? "Low FE" : "Needs power");
                return lines(stats, warning, source);
            }
            String ready = "Ready - " + source;
            return lines(stats, ready.length() > width ? source : ready, power);
        }

        private static String slowLabel(int width) {
            return width < 6 ? "Slow" : width < 11 ? "Backup" : "Slow backup";
        }

        private static String titleCase(String name) {
            return Character.toUpperCase(name.charAt(0)) + name.substring(1).toLowerCase(Locale.ROOT);
        }
    }

    private static final class SuitAssemblyDisplaySource extends DisplaySource {
        @Override
        protected String getTranslationKey() {
            return "display_source.ironman.suit_assembly_status";
        }

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            if (!(context.getSourceBlockEntity() instanceof SuitAssemblyStationBlockEntity station)) {
                return EMPTY;
            }
            ItemStack out = station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT);
            if (!out.isEmpty()) {
                return lines(stats, "Ready: " + out.getHoverName().getString(),
                        "FE " + formatFe(station.getEnergyStorage().getEnergyStored()));
            }
            var matchOpt = station.findMatchingRecipe();
            if (matchOpt.isPresent()) {
                var recipe = matchOpt.get();
                ItemStack bp = station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT);
                int cost = recipe.effectiveEnergyCost(bp);
                int risk = Math.round(recipe.effectiveFailureChance(bp) * 100.0F);
                String cal = risk > 0 ? ("Risk " + risk + "%") : "Calibrated";
                return lines(stats, recipe.targetTier().getDisplayName().getString() + " (" + cal + ")",
                        "Need " + formatFe(cost) + " FE | Have " + formatFe(station.getEnergyStorage().getEnergyStored()));
            }
            return lines(stats, "Assembly Idle",
                    "FE " + formatFe(station.getEnergyStorage().getEnergyStored()) + "/"
                            + formatFe(station.getEnergyStorage().getMaxEnergyStored()));
        }
    }
}
