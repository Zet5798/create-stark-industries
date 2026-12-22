package com.stark.ironman.client.screen;

import com.stark.ironman.item.SuitRemoteItem;
import com.stark.ironman.network.HangarActionPayload;
import com.stark.ironman.suit.LinkedHangarComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Stark holographic Multi-Dock Hangar selector UI bound to a {@link SuitRemoteItem}.
 * Lets players pick the active dock, summon any dock directly, rename/remove docks,
 * or trigger/recall the House Party Protocol.
 */
public class HangarRemoteScreen extends Screen {
    private static final int PANEL_W = 296;
    private static final int PANEL_H = 216;
    private static final int ROW_H = 18;
    private static final int ACTION_DEBOUNCE_TICKS = 3;

    private final int remoteSlot;
    private int selectedIndex = 0;
    private EditBox renameBox;
    private LinkedHangarComponent lastHangar = null;
    private long lastActionGameTime = Long.MIN_VALUE;

    public HangarRemoteScreen(int remoteSlot) {
        super(Component.translatable("gui.ironman.hangar.title"));
        this.remoteSlot = remoteSlot;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private LinkedHangarComponent readHangar() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return LinkedHangarComponent.EMPTY;
        }
        if (remoteSlot == HangarActionPayload.CURIOS_SLOT) {
            if (!com.stark.ironman.IronManMod.isCuriosLoaded()) {
                return LinkedHangarComponent.EMPTY;
            }
            ItemStack curiosStack = com.stark.ironman.compat.curios.CuriosCompat.findAnyRemote(mc.player);
            return curiosStack.getItem() instanceof SuitRemoteItem
                    ? SuitRemoteItem.getHangar(curiosStack)
                    : LinkedHangarComponent.EMPTY;
        }
        Inventory inv = mc.player.getInventory();
        if (remoteSlot < 0 || remoteSlot >= inv.getContainerSize()) {
            return LinkedHangarComponent.EMPTY;
        }
        ItemStack stack = inv.getItem(remoteSlot);
        return stack.getItem() instanceof SuitRemoteItem
                ? SuitRemoteItem.getHangar(stack)
                : LinkedHangarComponent.EMPTY;
    }

    private int panelTop() {
        return Math.max(4, (this.height - PANEL_H) / 2);
    }

    private boolean canSendAction() {
        Minecraft mc = this.minecraft;
        if (mc == null || mc.level == null) {
            return true;
        }
        long now = mc.level.getGameTime();
        if (lastActionGameTime != Long.MIN_VALUE && now >= lastActionGameTime && now - lastActionGameTime < ACTION_DEBOUNCE_TICKS) {
            return false;
        }
        lastActionGameTime = now;
        return true;
    }

    private void submitRename() {
        if (renameBox == null) {
            return;
        }
        LinkedHangarComponent current = readHangar();
        if (selectedIndex >= 0 && selectedIndex < current.docks().size() && canSendAction()) {
            PacketDistributor.sendToServer(new HangarActionPayload(
                    HangarActionPayload.ACTION_RENAME, selectedIndex, renameBox.getValue(), remoteSlot
            ));
        }
    }

    @Override
    protected void init() {
        super.init();
        LinkedHangarComponent hangar = readHangar();
        if (hangar.isEmpty()) {
            selectedIndex = 0;
        } else {
            selectedIndex = Math.max(0, Math.min(hangar.docks().size() - 1, hangar.activeIndex()));
        }
        lastHangar = hangar;
        rebuildHangarWidgets();
    }

    private void rebuildHangarWidgets() {
        this.clearWidgets();
        int left = (this.width - PANEL_W) / 2;
        int top = panelTop();
        LinkedHangarComponent hangar = readHangar();
        boolean empty = hangar.isEmpty();

        for (int i = 0; i < hangar.docks().size(); i++) {
            final int idx = i;
            var entry = hangar.docks().get(i);
            boolean active = i == hangar.activeIndex();
            int ry = top + 22 + i * ROW_H;
            String prefix = active ? "> " : "  ";
            String coords = " [" + entry.pos().getX() + "," + entry.pos().getY() + "," + entry.pos().getZ() + "]";
            int maxLabelPx = Math.max(24, 188 - this.font.width(prefix) - this.font.width(coords));
            String rawLabel = entry.displayLabel(i);
            String label = this.font.plainSubstrByWidth(rawLabel, maxLabelPx);
            if (label.length() < rawLabel.length() && maxLabelPx > 12) {
                label = this.font.plainSubstrByWidth(rawLabel, maxLabelPx - this.font.width("..")) + "..";
            }
            String text = prefix + label + coords;
            addRenderableWidget(Button.builder(Component.literal(text), b -> {
                if (!canSendAction()) {
                    return;
                }
                selectedIndex = idx;
                PacketDistributor.sendToServer(new HangarActionPayload(HangarActionPayload.ACTION_SELECT, idx, "", remoteSlot));
                syncRenameBox(hangar.getEntry(idx));
            }).bounds(left + 10, ry, 200, ROW_H - 1).build());

            addRenderableWidget(Button.builder(Component.translatable("gui.ironman.hangar.call"), b -> {
                if (!canSendAction()) {
                    return;
                }
                PacketDistributor.sendToServer(new HangarActionPayload(HangarActionPayload.ACTION_DISPATCH, idx, "", remoteSlot));
                onClose();
            }).bounds(left + 214, ry, 44, ROW_H - 1).build());

            addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                if (!canSendAction()) {
                    return;
                }
                PacketDistributor.sendToServer(new HangarActionPayload(HangarActionPayload.ACTION_REMOVE, idx, "", remoteSlot));
                if (selectedIndex >= hangar.docks().size() - 1) {
                    selectedIndex = Math.max(0, hangar.docks().size() - 2);
                }
            }).bounds(left + 262, ry, 24, ROW_H - 1).build());
        }

        int controlsY = top + PANEL_H - 42;
        renameBox = new EditBox(this.font, left + 10, controlsY, 152, 16, Component.translatable("gui.ironman.hangar.rename_hint"));
        renameBox.setMaxLength(LinkedHangarComponent.MAX_LABEL_LENGTH);
        renameBox.setEditable(!empty);
        renameBox.active = !empty;
        syncRenameBox(hangar.getEntry(selectedIndex));
        addRenderableWidget(renameBox);

        Button renameBtn = Button.builder(Component.translatable("gui.ironman.hangar.rename"), b -> submitRename())
                .bounds(left + 166, controlsY - 1, 56, 18).build();
        renameBtn.active = !empty;
        addRenderableWidget(renameBtn);

        addRenderableWidget(Button.builder(Component.translatable("gui.ironman.hangar.close"), b -> onClose())
                .bounds(left + 226, controlsY - 1, 60, 18).build());

        int hpY = top + PANEL_H - 22;
        Button housePartyBtn = Button.builder(Component.translatable("gui.ironman.hangar.house_party"), b -> {
            if (!canSendAction()) {
                return;
            }
            PacketDistributor.sendToServer(new HangarActionPayload(HangarActionPayload.ACTION_HOUSE_PARTY, 0, "", remoteSlot));
            onClose();
        }).bounds(left + 10, hpY, 168, 17).build();
        housePartyBtn.active = !empty;
        addRenderableWidget(housePartyBtn);

        addRenderableWidget(Button.builder(Component.translatable("gui.ironman.hangar.recall"), b -> {
            if (!canSendAction()) {
                return;
            }
            PacketDistributor.sendToServer(new HangarActionPayload(HangarActionPayload.ACTION_RECALL_SENTRIES, 0, "", remoteSlot));
            onClose();
        }).bounds(left + 184, hpY, 102, 17).build());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (renameBox != null && renameBox.isFocused()
                && (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER)) {
            submitRename();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void syncRenameBox(LinkedHangarComponent.DockEntry entry) {
        if (renameBox != null) {
            renameBox.setValue(entry != null ? entry.label() : "");
        }
    }

    @Override
    public void tick() {
        super.tick();
        LinkedHangarComponent hangar = readHangar();
        if (!hangar.equals(lastHangar) && (renameBox == null || !renameBox.isFocused())) {
            lastHangar = hangar;
            rebuildHangarWidgets();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Keep world softly visible behind holographic hangar console
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - PANEL_W) / 2;
        int top = panelTop();
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xD80A1019);
        g.renderOutline(left, top, PANEL_W, PANEL_H, 0xFF38E8FF);
        g.fill(left, top, left + PANEL_W, top + 2, 0xFF56EEFF);

        LinkedHangarComponent hangar = readHangar();
        g.drawString(this.font, this.title, left + 10, top + 8, 0xFFF2CC66, true);
        String cap = hangar.docks().size() + "/" + LinkedHangarComponent.MAX_DOCKS;
        g.drawString(this.font, cap, left + PANEL_W - 10 - this.font.width(cap), top + 8, 0xFF74ECFF, false);

        if (hangar.isEmpty()) {
            g.drawCenteredString(this.font, Component.translatable("tooltip.ironman.remote_unlinked"),
                    this.width / 2, top + 82, 0xFF94A3B8);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }
}
