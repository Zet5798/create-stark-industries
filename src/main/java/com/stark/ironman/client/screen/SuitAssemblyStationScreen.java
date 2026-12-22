package com.stark.ironman.client.screen;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.menu.SuitAssemblyStationMenu;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import com.stark.ironman.suit.SuitAssemblyRecipes.AssemblyRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Interactive Stark-Create industrial workbench screen for the Suit Assembly Station.
 * Displays target generation schematic, calibration status (Blueprint Guided vs. Unassisted),
 * selective failure warning on risky advanced suits, and real-time FE reserves.
 */
public class SuitAssemblyStationScreen extends AbstractContainerScreen<SuitAssemblyStationMenu> {
    private static final ResourceLocation BG_TEXTURE =
            IronManMod.id("textures/gui/suit_assembly_station.png");
    private static final Component TEXT_CLEAR_OUTPUT = Component.translatable("gui.ironman.assembly_clear_output");
    private static final Component TEXT_COMPLETE = Component.translatable("gui.ironman.assembly_complete");
    private static final Component TEXT_DEFECTIVE = Component.translatable("gui.ironman.assembly_defective");
    private static final Component TEXT_INSUFFICIENT_FE = Component.translatable("gui.ironman.assembly_insufficient_fe");
    private static final Component TEXT_IDLE_HINT = Component.translatable("gui.ironman.assembly_idle_hint");
    private Button jarvisToggleButton;
    private ItemStack cachedBase = ItemStack.EMPTY;
    private ItemStack cachedCore = ItemStack.EMPTY;
    private ItemStack cachedPlating = ItemStack.EMPTY;
    private ItemStack cachedTech = ItemStack.EMPTY;
    private int cachedRecipeEpoch = -1;
    private Optional<AssemblyRecipe> cachedMatch = Optional.empty();

    public SuitAssemblyStationScreen(SuitAssemblyStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 174;
        this.inventoryLabelY = 82;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(
                Button.builder(Component.translatable("gui.ironman.btn_assemble"), b -> {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(
                                this.menu.containerId, SuitAssemblyStationMenu.BUTTON_ASSEMBLE
                        );
                    }
                }).bounds(this.leftPos + 104, this.topPos + 46, 62, 18).build()
        );
        this.jarvisToggleButton = this.addRenderableWidget(
                StationScreenHelper.createJarvisToggleButton(this.leftPos, this.topPos, this.imageWidth)
        );
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        StationScreenHelper.refreshJarvisButton(this.jarvisToggleButton);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        g.blit(BG_TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        int energy = this.menu.getSyncedEnergy();
        int fillH = Math.round((float) energy / SuitAssemblyStationBlockEntity.MAX_ENERGY * 48);
        if (fillH > 0) {
            g.fill(x + 11, y + 20 + 48 - fillH, x + 17, y + 68, 0xFF4CE8FF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 6, 0xFFF2CC66, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0xFFCBD5E1, false);

        ItemStack base = this.menu.getSlot(SuitAssemblyStationBlockEntity.SLOT_BASE).getItem();
        ItemStack core = this.menu.getSlot(SuitAssemblyStationBlockEntity.SLOT_CORE).getItem();
        ItemStack plating = this.menu.getSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING).getItem();
        ItemStack tech = this.menu.getSlot(SuitAssemblyStationBlockEntity.SLOT_TECH).getItem();
        ItemStack blueprint = this.menu.getSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT).getItem();

        int epoch = SuitAssemblyRecipes.getCacheEpoch();
        if (cachedRecipeEpoch != epoch
                || !ItemStack.isSameItemSameComponents(cachedBase, base)
                || !ItemStack.isSameItemSameComponents(cachedCore, core)
                || !ItemStack.isSameItemSameComponents(cachedPlating, plating)
                || !ItemStack.isSameItemSameComponents(cachedTech, tech)) {
            cachedBase = base.copy();
            cachedCore = core.copy();
            cachedPlating = plating.copy();
            cachedTech = tech.copy();
            cachedRecipeEpoch = epoch;
            cachedMatch = SuitAssemblyRecipes.findMatch(
                    this.minecraft != null ? this.minecraft.level : null, base, core, plating, tech);
        }
        Optional<AssemblyRecipe> matchOpt = cachedMatch;
        if (matchOpt.isPresent()) {
            AssemblyRecipe recipe = matchOpt.get();
            boolean guided = recipe.hasBlueprint(blueprint);
            float failPct = recipe.effectiveFailureChance(blueprint) * 100.0F;
            int feCost = recipe.effectiveEnergyCost(blueprint);

            g.drawString(this.font, recipe.targetTier().getDisplayName(), 72, 65, 0xFF74ECFF, false);
            if (this.menu.getSyncedStatus() == SuitAssemblyStationBlockEntity.STATUS_OUTPUT_FULL
                    && !this.menu.getSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT).getItem().isEmpty()) {
                g.drawString(this.font, TEXT_CLEAR_OUTPUT, 72, 73, 0xFFF87171, false);
            } else if (this.menu.getSyncedEnergy() < feCost) {
                g.drawString(this.font, Component.translatable("gui.ironman.assembly_low_fe", feCost / 1000), 72, 73, 0xFFF87171, false);
            } else {
                Component modeText = guided
                        ? Component.translatable("gui.ironman.assembly_guided", feCost / 1000)
                        : (failPct > 0
                                ? Component.translatable("gui.ironman.assembly_risk", Math.round(failPct), feCost / 1000)
                                : Component.translatable("gui.ironman.assembly_safe", feCost / 1000));
                int modeColor = guided ? 0xFF4ADE80 : (failPct > 0 ? 0xFFFBBF24 : 0xFF7DD3FC);
                g.drawString(this.font, modeText, 72, 73, modeColor, false);
            }
        } else {
            Component statusMsg = switch (this.menu.getSyncedStatus()) {
                case SuitAssemblyStationBlockEntity.STATUS_ASSEMBLED -> TEXT_COMPLETE;
                case SuitAssemblyStationBlockEntity.STATUS_DEFECTIVE -> TEXT_DEFECTIVE;
                case SuitAssemblyStationBlockEntity.STATUS_LOW_ENERGY -> TEXT_INSUFFICIENT_FE;
                case SuitAssemblyStationBlockEntity.STATUS_OUTPUT_FULL -> TEXT_CLEAR_OUTPUT;
                default -> TEXT_IDLE_HINT;
            };
            int statusCol = this.menu.getSyncedStatus() == SuitAssemblyStationBlockEntity.STATUS_DEFECTIVE ? 0xFFF87171
                    : (this.menu.getSyncedStatus() == SuitAssemblyStationBlockEntity.STATUS_ASSEMBLED ? 0xFF4ADE80 : 0xFF94A3B8);
            g.drawString(this.font, statusMsg, 70, 69, statusCol, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}
