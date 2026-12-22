package com.stark.ironman.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.stark.ironman.client.ModKeybinds;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.CombatModeActionPayload;
import com.stark.ironman.network.HeavyActionPayload;
import com.stark.ironman.network.SelectHeavyAttachmentPayload;
import com.stark.ironman.network.SelectNanoAttachmentPayload;
import com.stark.ironman.network.SuitActionPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitCombatController;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoCombatController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Hold-key Stark Radial Quick-Action Wheel for toggling flight, speed tier, visor, HUD,
 * J.A.R.V.I.S., Combat Mode, and Nanotech/Heavy attachments without memorizing 13+ hotkeys.
 */
public class SuitRadialWheelScreen extends Screen {
    private record WheelOption(Component label, int accentColor, Runnable action) {
    }

    private final List<WheelOption> options = new ArrayList<>();
    private int hoveredIndex = -1;

    public SuitRadialWheelScreen() {
        super(Component.translatable("gui.ironman.radial_wheel"));
    }

    @Override
    protected void init() {
        super.init();
        rebuildOptions();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Keep live world visible behind the translucent Stark radial HUD
    }

    public static boolean isWheelKeyPhysicallyDown(Minecraft mc) {
        if (mc == null || mc.getWindow() == null) {
            return false;
        }
        InputConstants.Key key = ModKeybinds.SUIT_WHEEL.getKey();
        if (key.getValue() == InputConstants.UNKNOWN.getValue()) {
            return false;
        }
        if (!ModKeybinds.SUIT_WHEEL.getKeyModifier().isActive(KeyConflictContext.UNIVERSAL)) {
            return false;
        }
        long window = mc.getWindow().getWindow();
        return switch (key.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
            case MOUSE -> GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
            default -> false;
        };
    }

    @Override
    public void tick() {
        super.tick();
        if (this.minecraft != null && this.minecraft.screen != this) {
            return;
        }
        if (!isWheelKeyPhysicallyDown(this.minecraft)) {
            executeHoveredAndClose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            updateHovered((int) mouseX, (int) mouseY);
            executeHoveredAndClose();
            return true;
        }
        if (button == 1) {
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateHovered(mouseX, mouseY);

        int cx = this.width / 2;
        int cy = this.height / 2;
        int count = options.size();
        int maxRadius = Math.max(56, Math.min(this.width, this.height) / 2 - 26);
        int radius = Math.min(maxRadius, 84 + Math.max(0, count - 8) * 9);
        int backdrop = radius + 42;

        // Subtle dark HUD backdrop ring
        g.fill(cx - backdrop, cy - backdrop, cx + backdrop, cy + backdrop, 0x33060B12);

        // Central diagnostic hub
        g.fill(cx - 34, cy - 18, cx + 34, cy + 18, 0xCC0A0F17);
        g.renderOutline(cx - 34, cy - 18, 68, 36, 0xCC38E8FF);
        if (hoveredIndex >= 0 && hoveredIndex < count) {
            WheelOption hovered = options.get(hoveredIndex);
            g.drawCenteredString(this.font, hovered.label(), cx, cy - 4, hovered.accentColor());
        } else {
            g.drawCenteredString(this.font, Component.translatable("gui.ironman.radial_cancel"), cx, cy - 4, 0xFF94A3B8);
        }

        if (count > 0) {
            for (int i = 0; i < count; i++) {
                WheelOption opt = options.get(i);
                double angle = -Math.PI / 2.0D + (Math.PI * 2.0D * i) / count;
                int nx = cx + (int) Math.round(Math.cos(angle) * radius);
                int ny = cy + (int) Math.round(Math.sin(angle) * radius);

                boolean selected = (i == hoveredIndex);
                int w = Math.max(54, this.font.width(opt.label()) + 12);
                int h = 18;
                int bx = nx - w / 2;
                int by = ny - h / 2;

                int bg = selected ? 0xEE132436 : 0xCC0A0F17;
                int border = selected ? 0xFFFFFFFF : ((0xCC << 24) | (opt.accentColor() & 0x00FFFFFF));
                g.fill(bx, by, bx + w, by + h, bg);
                g.renderOutline(bx, by, w, h, border);
                g.drawCenteredString(this.font, opt.label(), nx, ny - 4, selected ? 0xFFFFFFFF : opt.accentColor());
            }
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void updateHovered(int mouseX, int mouseY) {
        if (options.isEmpty()) {
            hoveredIndex = -1;
            return;
        }
        int cx = this.width / 2;
        int cy = this.height / 2;
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        if (dx * dx + dy * dy < 22.0D * 22.0D) {
            hoveredIndex = -1;
            return;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        if (angle < 0.0D) {
            angle += Math.PI * 2.0D;
        }
        int count = options.size();
        double sector = (Math.PI * 2.0D) / count;
        hoveredIndex = ((int) Math.round(angle / sector)) % count;
    }

    private void executeHoveredAndClose() {
        if (hoveredIndex >= 0 && hoveredIndex < options.size()) {
            options.get(hoveredIndex).action().run();
        }
        if (this.minecraft == null || this.minecraft.screen == this) {
            onClose();
        }
    }

    private void rebuildOptions() {
        options.clear();
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        var caps = SuitCombatController.resolveCapabilities(player);

        if (caps.canFly()) {
            options.add(new WheelOption(
                    Component.translatable(state.isFlightActive() ? "gui.ironman.radial.flight_off" : "gui.ironman.radial.flight_on"),
                    state.isFlightActive() ? 0xFF4ADE80 : 0xFF38E8FF,
                    () -> sendAction(SuitActionPayload.ACTION_TOGGLE_FLIGHT)
            ));
            options.add(new WheelOption(
                    Component.translatable("gui.ironman.radial.speed"),
                    0xFF74ECFF,
                    () -> sendAction(SuitActionPayload.ACTION_CYCLE_SPEED)
            ));
            options.add(new WheelOption(
                    Component.translatable(state.isHoverMode() ? "gui.ironman.radial.hover_off" : "gui.ironman.radial.hover_on"),
                    0xFF9CD4FF,
                    () -> sendAction(SuitActionPayload.ACTION_TOGGLE_HOVER)
            ));
        }

        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof IronManArmorItem) {
            options.add(new WheelOption(
                    Component.translatable("gui.ironman.radial.visor"),
                    0xFFF2CC66,
                    () -> sendAction(SuitActionPayload.ACTION_TOGGLE_VISOR)
            ));
            options.add(new WheelOption(
                    Component.translatable("gui.ironman.radial.hud"),
                    0xFF7DD3FC,
                    () -> sendAction(SuitActionPayload.ACTION_TOGGLE_HUD)
            ));
        }

        options.add(new WheelOption(
                Component.translatable(state.isJarvisEnabled() ? "gui.ironman.jarvis_on" : "gui.ironman.jarvis_off"),
                state.isJarvisEnabled() ? 0xFF4ADE80 : 0xFFF87171,
                () -> sendAction(SuitActionPayload.ACTION_TOGGLE_JARVIS)
        ));

        if (player.getData(ModAttachments.COMBAT_MODE).isActive()) {
            options.add(new WheelOption(
                    Component.translatable("gui.ironman.radial.holster"),
                    0xFFFF6B6B,
                    () -> PacketDistributor.sendToServer(new CombatModeActionPayload(CombatModeActionPayload.ACTION_HOLSTER))
            ));
        }

        if (NanoCombatController.hasNanotechChestplate(player)) {
            List<NanoAttachmentType> unlocked = NanoCombatController.getUnlockedOrdered(player);
            for (int i = 0; i < Math.min(4, unlocked.size()); i++) {
                NanoAttachmentType type = unlocked.get(i);
                options.add(new WheelOption(
                        type.getShortName(),
                        type.getAccentColor(),
                        () -> PacketDistributor.sendToServer(new SelectNanoAttachmentPayload(type.getId()))
                ));
            }
        } else if (HeavyCombatController.hasHeavyChestplate(player)) {
            if (IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST).orElse(null) == IronManSuitTier.WAR_MACHINE
                    && HeavyCombatController.getChestComponent(player).hasInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN)) {
                options.add(new WheelOption(
                        Component.translatable("gui.ironman.radial.turret"),
                        0xFFFFB020,
                        () -> PacketDistributor.sendToServer(new HeavyActionPayload(HeavyActionPayload.ACTION_TOGGLE_AUTO_TURRET, false))
                ));
            }
            for (HeavyAttachmentType type : HeavyCombatController.getInstalledForSuit(player)) {
                options.add(new WheelOption(
                        type.getShortName(),
                        type.getAccentColor(),
                        () -> PacketDistributor.sendToServer(new SelectHeavyAttachmentPayload(type.getId()))
                ));
            }
        }

        options.add(new WheelOption(
                Component.translatable("gui.ironman.radial.call_suit"),
                0xFFE4B956,
                () -> sendAction(SuitActionPayload.ACTION_CALL_SUIT)
        ));

        int remoteSlot = findSuitRemoteSlot(player);
        if (remoteSlot != -1) {
            options.add(new WheelOption(
                    Component.translatable("gui.ironman.radial.hangar"),
                    0xFF56EEFF,
                    () -> Minecraft.getInstance().setScreen(new HangarRemoteScreen(remoteSlot))
            ));
        }
    }

    private static int findSuitRemoteSlot(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (inv.getItem(i).getItem() instanceof com.stark.ironman.item.SuitRemoteItem) {
                return i;
            }
        }
        if (com.stark.ironman.IronManMod.isCuriosLoaded()
                && !com.stark.ironman.compat.curios.CuriosCompat.findAnyRemote(player).isEmpty()) {
            return com.stark.ironman.network.HangarActionPayload.CURIOS_SLOT;
        }
        return -1;
    }

    private static void sendAction(int actionId) {
        PacketDistributor.sendToServer(new SuitActionPayload(actionId));
    }
}
