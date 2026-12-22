package com.stark.ironman.client.screen;

import com.stark.ironman.IronManMod;
import com.stark.ironman.menu.ChargingStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Stark-Create terminal GUI screen for the Suit Charging Station showing FE reserves,
 * docked armor slots, reactor generation, and one-click suit dock/equip button.
 */
public class ChargingStationScreen extends AbstractContainerScreen<ChargingStationMenu> {
    private static final ResourceLocation BG_TEXTURE =
            IronManMod.id("textures/gui/charging_station.png");
    private Button jarvisToggleButton;
    private Button showcaseToggleButton;

    public ChargingStationScreen(ChargingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 180;
        this.inventoryLabelY = 87;
    }

    @Override
    protected void init() {
        super.init();
        this.addRenderableWidget(
                Button.builder(
                                Component.translatable("gui.ironman.dock_suit"),
                                btn -> {
                                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                                        this.minecraft.gameMode.handleInventoryButtonClick(
                                                this.menu.containerId,
                                                ChargingStationMenu.BUTTON_TOGGLE_DOCK
                                        );
                                    }
                                }
                        )
                        .bounds(this.leftPos + 106, this.topPos + 66, 62, 18)
                        .build()
        );
        this.showcaseToggleButton = this.addRenderableWidget(
                Button.builder(
                                showcaseLabel(),
                                btn -> {
                                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                                        this.minecraft.gameMode.handleInventoryButtonClick(
                                                this.menu.containerId,
                                                ChargingStationMenu.BUTTON_TOGGLE_SHOWCASE
                                        );
                                    }
                                }
                        )
                        .bounds(this.leftPos, Math.max(2, this.topPos - 18), 86, 16)
                        .build()
        );
        this.jarvisToggleButton = this.addRenderableWidget(
                StationScreenHelper.createJarvisToggleButton(this.leftPos, this.topPos, this.imageWidth)
        );
    }

    private Component showcaseLabel() {
        return Component.translatable(
                menu.isSyncedShowcaseMode() ? "gui.ironman.showcase_pod_on" : "gui.ironman.showcase_pod_off"
        );
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        StationScreenHelper.refreshJarvisButton(this.jarvisToggleButton);
        if (this.showcaseToggleButton != null) {
            this.showcaseToggleButton.setMessage(showcaseLabel());
        }
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(BG_TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Station FE vertical bar fill (x=152, y=18, w=14, h=42)
        int energy = menu.getSyncedEnergy();
        int max = menu.getSyncedMaxEnergy();
        int fillH = Math.round((float) energy / max * 42);
        if (fillH > 0) {
            guiGraphics.fill(x + 152, y + 60 - fillH, x + 166, y + 60, 0xFF22B8EB);
            guiGraphics.fill(x + 155, y + 60 - fillH, x + 161, y + 60, 0xFF74ECFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        guiGraphics.drawString(this.font, this.title, 8, 6, 0xFFF2CC66, false);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0xFFCBD5E1, false);

        guiGraphics.drawString(this.font, Component.translatable("gui.ironman.slot_reactor"), 52, 20, 0xFF94A3B8, false);
        guiGraphics.drawString(this.font, Component.translatable("gui.ironman.slot_upgrade"), 52, 50, 0xFF94A3B8, false);

        guiGraphics.drawString(this.font, formatFe(menu.getSyncedEnergy()), 106, 22, 0xFF74ECFF, false);
        guiGraphics.drawString(this.font, "/ " + formatFe(menu.getSyncedMaxEnergy()), 106, 33, 0xFF94A3B8, false);
        if (menu.getSyncedGeneration() > 0) {
            guiGraphics.drawString(this.font, "+" + menu.getSyncedGeneration() + " FE/t", 106, 46, 0xFF4ADE80, false);
        } else if (menu.isSyncedCharging()) {
            guiGraphics.drawString(this.font, "CHARGING", 106, 46, 0xFF38E8FF, false);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    private static String formatFe(int fe) {
        if (fe >= 1_000_000) {
            return String.format(java.util.Locale.ROOT, "%.2fM", fe / 1_000_000.0);
        }
        if (fe >= 1_000) {
            return String.format(java.util.Locale.ROOT, "%.1fk", fe / 1_000.0);
        }
        return fe + " FE";
    }
}
