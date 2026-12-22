package com.stark.ironman.suit;

import com.mojang.brigadier.CommandDispatcher;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.registry.ModAttachments;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Registers player-accessible {@code /ironman} subcommands (such as per-player J.A.R.V.I.S. toggling).
 */
public final class IronManCommands {
    private IronManCommands() {
    }

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ironman")
                .then(Commands.literal("jarvis")
                        .then(Commands.literal("on").executes(ctx -> setJarvis(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> setJarvis(ctx.getSource(), false)))
                        .then(Commands.literal("toggle").executes(ctx -> toggleJarvis(ctx.getSource())))
                        .then(Commands.literal("status").executes(ctx -> statusJarvis(ctx.getSource())))
                        .executes(ctx -> toggleJarvis(ctx.getSource()))
                )
        );
    }

    private static int setJarvis(CommandSourceStack source, boolean enabled) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.ironman.player_only"));
            return 0;
        }
        JarvisVoiceController.setJarvisEnabled(player, enabled);
        source.sendSuccess(() -> Component.translatable(
                enabled ? "message.ironman.jarvis_on" : "message.ironman.jarvis_off"), false);
        return 1;
    }

    private static int toggleJarvis(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.ironman.player_only"));
            return 0;
        }
        boolean enabled = JarvisVoiceController.toggleJarvis(player);
        source.sendSuccess(() -> Component.translatable(
                enabled ? "message.ironman.jarvis_on" : "message.ironman.jarvis_off"), false);
        return 1;
    }

    private static int statusJarvis(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.translatable("command.ironman.player_only"));
            return 0;
        }
        boolean globalOn = IronManConfig.isJarvisGloballyEnabled();
        boolean playerOn = player.getData(ModAttachments.SUIT_STATE).isJarvisEnabled();
        String key = !globalOn
                ? "command.ironman.jarvis_status_server_disabled"
                : (playerOn ? "command.ironman.jarvis_status_on" : "command.ironman.jarvis_status_off");
        source.sendSuccess(() -> Component.translatable(key), false);
        return 1;
    }
}
