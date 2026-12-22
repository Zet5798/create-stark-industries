package com.stark.ironman.client.screen;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.client.render.SuitShowcaseRendererHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.menu.ArmorStationMenu;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitUpgradesComponent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Interactive Stark-Create Armor Customization & Upgrade Workbench screen
 * with a live rotatable 3D armor hologram viewport.
 */
public class ArmorStationScreen extends AbstractContainerScreen<ArmorStationMenu> {
    private static final ResourceLocation BG_TEXTURE =
            IronManMod.id("textures/gui/armor_station.png");
    private Button colorButton;
    private Button helmetButton;
    private Button hudButton;
    private Button installButton;
    private Button jarvisToggleButton;
    private float previewYaw = 25.0F;
    private boolean draggingPreview = false;

    public ArmorStationScreen(ArmorStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 174;
        this.inventoryLabelY = 81;
    }

    @Override
    protected void init() {
        super.init();
        this.colorButton = addBtn(56, 20, 112, 16, "gui.ironman.btn_color", ArmorStationMenu.BUTTON_CYCLE_COLOR);
        this.helmetButton = addBtn(56, 38, 112, 16, "gui.ironman.btn_helmet", ArmorStationMenu.BUTTON_CYCLE_HELMET);
        this.hudButton = addBtn(56, 56, 55, 16, "gui.ironman.btn_hud", ArmorStationMenu.BUTTON_TOGGLE_HUD_COMPACT);
        this.installButton = addBtn(113, 56, 55, 16, "gui.ironman.btn_install", ArmorStationMenu.BUTTON_INSTALL_MODULE);
        this.jarvisToggleButton = this.addRenderableWidget(
                StationScreenHelper.createJarvisToggleButton(this.leftPos, this.topPos, this.imageWidth)
        );
        refreshButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        StationScreenHelper.refreshJarvisButton(this.jarvisToggleButton);
        refreshButtons();
    }

    private void refreshButtons() {
        ItemStack armor = this.menu.getSlot(ArmorStationBlockEntity.SLOT_ARMOR).getItem();
        boolean isIronMan = armor.getItem() instanceof IronManArmorItem;
        IronManArmorItem armorItem = isIronMan ? (IronManArmorItem) armor.getItem() : null;
        if (this.colorButton != null) {
            this.colorButton.active = armorItem != null && armorItem.getSuitTier().supportsColorPresets();
        }
        if (this.helmetButton != null) {
            this.helmetButton.active = armorItem != null && armorItem.getType() == ArmorItem.Type.HELMET;
        }
        if (this.hudButton != null) {
            this.hudButton.active = armorItem != null && armorItem.getType() == ArmorItem.Type.HELMET;
        }
        if (this.installButton != null) {
            this.installButton.active = armorItem != null && !this.menu.getSlot(ArmorStationBlockEntity.SLOT_MODULE).getItem().isEmpty();
        }
    }

    private Button addBtn(int rx, int ry, int w, int h, String key, int buttonId) {
        return this.addRenderableWidget(
                Button.builder(Component.translatable(key), b -> {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
                    }
                }).bounds(this.leftPos + rx, this.topPos + ry, w, h).build()
        );
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        g.blit(BG_TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);

        // Color finish swatch next to Armor slot
        ItemStack armor = this.menu.getSlot(ArmorStationBlockEntity.SLOT_ARMOR).getItem();
        if (armor.getItem() instanceof IronManArmorItem armorItem) {
            boolean supportsPresets = armorItem.getSuitTier().supportsColorPresets();
            SuitColorPreset preset = SuitCustomizationHelper.getColorPreset(armor);
            int primary = supportsPresets ? preset.getPrimaryColor() : 0xFF6B7280;
            int secondary = supportsPresets ? preset.getSecondaryColor() : 0xFF475569;
            g.fill(x + 9, y + 26, x + 21, y + 36, primary);
            g.fill(x + 9, y + 36, x + 21, y + 43, secondary);
            g.renderOutline(x + 9, y + 26, 12, 17, supportsPresets ? 0xFFF2CC66 : 0xFF94A3B8);
        }

        renderHoloViewport(g, armor, partialTick);
    }

    private void renderHoloViewport(GuiGraphics g, ItemStack armorStack, float partialTick) {
        if (this.leftPos < 72) {
            return;
        }
        int vx = this.leftPos - 70;
        int vy = this.topPos + 10;
        int vw = 66;
        int vh = 94;
        g.fill(vx, vy, vx + vw, vy + vh, 0xCC0A0F17);
        g.renderOutline(vx, vy, vw, vh, 0xCC38E8FF);
        g.drawCenteredString(this.font, Component.translatable("gui.ironman.holo_preview"), vx + vw / 2, vy + 4, 0xFF74ECFF);

        if (!(armorStack.getItem() instanceof IronManArmorItem armor)) {
            return;
        }
        float time = this.minecraft != null && this.minecraft.level != null
                ? this.minecraft.level.getGameTime() + partialTick
                : 0.0F;
        float yaw = this.draggingPreview ? this.previewYaw : (this.previewYaw + time * 1.2F);

        double slotCenterY = SuitShowcaseRendererHelper.getSlotCenterY(armor.getEquipmentSlot());

        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(vx + vw / 2.0D, vy + 54.0D, 80.0D);
        pose.scale(30.0F, 30.0F, -30.0F);
        pose.mulPose(Axis.XP.rotationDegrees(10.0F));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(0.0D, -slotCenterY, 0.0D);

        Lighting.setupForEntityInInventory();
        try {
            SuitShowcaseRendererHelper.renderStandaloneArmorPiece(
                    pose, g.bufferSource(), LightTexture.FULL_BRIGHT, armorStack, time
            );
            g.flush();
        } finally {
            Lighting.setupFor3DItems();
            pose.popPose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.leftPos >= 72) {
            int vx = this.leftPos - 70;
            int vy = this.topPos + 10;
            if (mouseX >= vx && mouseX <= vx + 66 && mouseY >= vy && mouseY <= vy + 94) {
                this.draggingPreview = true;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.draggingPreview = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.draggingPreview) {
            this.previewYaw += (float) dragX * 2.2F;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, 8, 6, 0xFFF2CC66, false);
        g.drawString(this.font, this.playerInventoryTitle, 8, this.inventoryLabelY, 0xFFCBD5E1, false);

        ItemStack armor = this.menu.getSlot(ArmorStationBlockEntity.SLOT_ARMOR).getItem();
        if (armor.getItem() instanceof IronManArmorItem armorItem) {
            SuitUpgradesComponent upg = SuitCustomizationHelper.getUpgrades(armor);
            int maxSlots = SuitCustomizationHelper.getMaxUpgradeSlots(armor);
            String finishLabel = armorItem.getSuitTier().supportsColorPresets()
                    ? SuitCustomizationHelper.getColorPreset(armor).getId().toUpperCase(java.util.Locale.ROOT)
                    : "STOCK";
            String info = finishLabel + " | Mod " + upg.upgrades().size() + "/" + maxSlots;
            if (armorItem.getType() == ArmorItem.Type.HELMET) {
                HelmetStyle style = SuitCustomizationHelper.getHelmetStyle(armor);
                info = style.getId().toUpperCase(java.util.Locale.ROOT) + " | " + info;
            }
            String clipped = this.font.plainSubstrByWidth(info, 112);
            g.drawString(this.font, clipped, 56, 74, 0xFF74ECFF, false);
        } else {
            g.drawString(this.font, Component.translatable("gui.ironman.insert_armor"), 56, 74, 0xFF94A3B8, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }
}
