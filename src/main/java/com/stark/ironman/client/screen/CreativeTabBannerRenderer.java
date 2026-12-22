package com.stark.ironman.client.screen;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModItems;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.Map;

/**
 * Renders full-row 162x16 Stark-themed category banners inside the Iron Man Creative Mode tab
 * and suppresses hover highlights/tooltips on padding and banner spacer slots.
 */
public final class CreativeTabBannerRenderer {
    private static final Map<String, ResourceLocation> BANNERS = Map.of(
            "suits", IronManMod.id("textures/gui/creative_banner_suits.png"),
            "stations", IronManMod.id("textures/gui/creative_banner_stations.png"),
            "attachments", IronManMod.id("textures/gui/creative_banner_attachments.png"),
            "blueprints", IronManMod.id("textures/gui/creative_banner_blueprints.png"),
            "blocks", IronManMod.id("textures/gui/creative_banner_blocks.png"),
            "materials", IronManMod.id("textures/gui/creative_banner_materials.png"),
            "create", IronManMod.id("textures/gui/creative_banner_create.png")
    );

    private CreativeTabBannerRenderer() {
    }

    @SubscribeEvent
    public static void onRenderForeground(ContainerScreenEvent.Render.Foreground event) {
        if (!(event.getContainerScreen() instanceof CreativeModeInventoryScreen creative)
                || creative.isInventoryOpen()) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        // Creative tab grid holds 45 slots (5 rows x 9 cols) in slots 0..44
        int limit = Math.min(45, creative.getMenu().slots.size());
        for (int i = 0; i < limit; i++) {
            Slot slot = creative.getMenu().slots.get(i);
            ItemStack stack = slot.getItem();
            if (!stack.is(ModItems.TAB_SPACER.get())) {
                continue;
            }
            CustomData data = stack.get(DataComponents.CUSTOM_DATA);
            if (data == null) {
                continue;
            }
            @SuppressWarnings("deprecation") // Read-only inspection; avoids copying NBT every frame for up to 45 slots
            CompoundTag tag = data.getUnsafe();
            if (i % 9 == 0 && tag.contains("stark_banner") && tag.getInt("stark_col") == 0) {
                ResourceLocation tex = BANNERS.get(tag.getString("stark_banner"));
                if (tex != null) {
                    graphics.blit(tex, slot.x, slot.y, 162, 16, 0.0F, 0.0F, 324, 32, 324, 32);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(ModItems.TAB_SPACER.get())) {
            event.getToolTip().clear();
        }
    }
}
