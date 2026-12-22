package com.stark.ironman.client.render;

import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Client item extension binding {@link TonysWrenchRenderer} to Tony's Wrench both standalone
 * and when Create integration is active.
 */
public final class TonysWrenchClientExtensions implements IClientItemExtensions {
    public static final TonysWrenchClientExtensions INSTANCE = new TonysWrenchClientExtensions();

    private TonysWrenchRenderer renderer;

    private TonysWrenchClientExtensions() {
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) {
            renderer = new TonysWrenchRenderer();
        }
        return renderer;
    }
}
