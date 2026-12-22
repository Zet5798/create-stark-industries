package com.stark.ironman.client.screen;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.menu.ArcReactorStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Stark-Create industrial terminal screen for the Arc Reactor Assembly Station.
 */
public class ArcReactorStationScreen extends AbstractContainerScreen<ArcReactorStationMenu> {
    private static final ResourceLocation BG_TEXTURE =
            IronManMod.id("textures/gui/arc_reactor_station.png");
    private Button jarvisToggleButton;

    public ArcReactorStationScreen(ArcReactorStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 174;
        this.inventoryLabelY = 81;
    }

    @Override
    protected void init() {
        super.init();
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

        // Energy bar fill (x=11, y=22, w=6, h=46)
        int energy = this.menu.getSyncedEnergy();
        int fillH = Math.round((float) energy / ArcReactorStationBlockEntity.MAX_ENERGY * 46);
        if (fillH > 0) {
            g.fill(x + 11, y + 22 + 46 - fillH, x + 17, y + 68, 0xFF4CE8FF);
        }

        // Assembly progress bar (x=85, y=39, w=28, h=10)
        int prog = this.menu.getSyncedProgress();
        if (prog > 0) {
            int pw = Math.round((float) prog / ArcReactorStationBlockEntity.ASSEMBLY_TIME * 28);
            g.fill(x + 85, y + 39, x + 85 + pw, y + 49, 0xFF74ECFF);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 6, 0xFFF2CC66, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0xFFCBD5E1, false);
        g.drawString(this.font, Component.translatable("gui.ironman.reactor_core_hint"), 66, 22, 0xFF7DD3FC, false);
        if (this.menu.getSyncedEnergy() <= 0) {
            g.drawString(this.font, Component.translatable("gui.ironman.reactor_needs_fe"), 80, 54, 0xFFF87171, false);
        } else if (this.menu.getSyncedProgress() > 0) {
            int pct = Math.round((float) this.menu.getSyncedProgress() / ArcReactorStationBlockEntity.ASSEMBLY_TIME * 100);
            g.drawString(this.font, pct + "%", 92, 54, 0xFF4ADE80, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}
