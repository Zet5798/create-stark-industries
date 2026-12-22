package com.stark.ironman.suit;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.JarvisVoicePayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Server-authoritative J.A.R.V.I.S. AI dialogue controller with per-channel cooldowns,
 * tier-specific suit boot greetings, attachment callouts, low-power alerts, and rare Easter eggs.
 */
public final class JarvisVoiceController {
    private static final Map<Player, PlayerVoiceState> STATES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ResourceLocation CREATE_GOGGLES_ID = ResourceLocation.fromNamespaceAndPath("create", "goggles");

    private static final int UNEQUIP_RESET_TICKS = 100;       // 5s out of suit before re-greeting same tier
    private static final int GREETING_COOLDOWN_TICKS = 900;   // 45s per boot greeting
    private static final int ACTION_COOLDOWN_TICKS = 500;     // 25s per tactical voice callout
    private static final int LOW_POWER_COOLDOWN_TICKS = 3600; // 3m low-power warning cooldown
    private static final int EASTER_EGG_COOLDOWN_TICKS = 12000; // 10m rare Easter egg cooldown

    private static final class PlayerVoiceState {
        IronManSuitTier activeTier;
        int unequippedTicks;
        int nextTickCheck;
        int bootCooldownUntil;
        int actionCooldownUntil;
        int lowPowerCooldownUntil;
        int easterEggCooldownUntil;
        boolean lowPowerAlerted;
        boolean icedWarnedThisFlight;
    }

    private JarvisVoiceController() {
    }

    public static void clearPlayer(Player player) {
        if (player != null) {
            STATES.remove(player);
        }
    }

    private static boolean isVoiceEnabled(Player player) {
        if (!IronManConfig.isJarvisGloballyEnabled()) {
            return false;
        }
        return player == null || player.getData(ModAttachments.SUIT_STATE).isJarvisEnabled();
    }

    public static boolean toggleJarvis(ServerPlayer player) {
        boolean next = !player.getData(ModAttachments.SUIT_STATE).isJarvisEnabled();
        setJarvisEnabled(player, next);
        return next;
    }

    public static void setJarvisEnabled(ServerPlayer player, boolean enabled) {
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        state.setJarvisEnabled(enabled);
        if (!enabled) {
            STATES.remove(player);
        }
        player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable(
                        enabled ? "message.ironman.jarvis_on" : "message.ironman.jarvis_off"),
                true
        );
        if (state.consumeDirty()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                    player, com.stark.ironman.network.SuitStateSyncPayload.fromPlayer(player, state));
        }
    }

    private static PlayerVoiceState getState(Player player) {
        return STATES.computeIfAbsent(player, p -> new PlayerVoiceState());
    }

    public static void tickPlayer(Player player) {
        if (player.level().isClientSide || !(player instanceof ServerPlayer serverPlayer) || !isVoiceEnabled(serverPlayer)) {
            return;
        }
        PlayerVoiceState vs = getState(serverPlayer);
        if (serverPlayer.tickCount < vs.nextTickCheck) {
            return;
        }
        vs.nextTickCheck = serverPlayer.tickCount + 10;

        Optional<IronManSuitTier> chestTierOpt = IronManSuitHelper.getPieceTier(serverPlayer, EquipmentSlot.CHEST);
        if (chestTierOpt.isEmpty() || chestTierOpt.get().getStage() < 2) {
            vs.unequippedTicks += 10;
            if (vs.unequippedTicks >= UNEQUIP_RESET_TICKS) {
                vs.activeTier = null;
            }
            vs.icedWarnedThisFlight = false;
            return;
        }

        IronManSuitTier tier = chestTierOpt.get();
        vs.unequippedTicks = 0;
        ItemStack chest = serverPlayer.getItemBySlot(EquipmentSlot.CHEST);
        boolean energized = SuitEnergyHelper.getEnergy(chest) > 0 && SuitEnergyHelper.getReactorTier(chest) > 0;
        if (!energized) {
            return;
        }

        // 1. Suit boot greeting (upon switching tiers or putting a Stage 2+ chestplate back on)
        if (vs.activeTier != tier) {
            boolean tierChanged = vs.activeTier != null && vs.activeTier != tier;
            vs.activeTier = tier;
            if (serverPlayer.tickCount >= vs.bootCooldownUntil || tierChanged) {
                triggerBootLine(serverPlayer, vs, tier);
                return;
            }
        }

        // 2. Low power warning (< 15% remaining reactor buffer, resets > 30%)
        int maxEnergy = Math.max(1, SuitEnergyHelper.getMaxEnergy(chest));
        float ratio = (float) SuitEnergyHelper.getEnergy(chest) / maxEnergy;
        if (ratio >= 0.30F) {
            vs.lowPowerAlerted = false;
        } else if (ratio < 0.15F && !vs.lowPowerAlerted && serverPlayer.tickCount >= vs.lowPowerCooldownUntil) {
            vs.lowPowerAlerted = true;
            vs.lowPowerCooldownUntil = serverPlayer.tickCount + LOW_POWER_COOLDOWN_TICKS;
            sendLine(serverPlayer, ModSounds.JARVIS_LOW_POWER.get(), true);
            return;
        }

        // 3. Rare high-altitude icing Easter egg
        SuitStateAttachment suitState = serverPlayer.getData(ModAttachments.SUIT_STATE);
        if (!suitState.isFlightActive()) {
            vs.icedWarnedThisFlight = false;
        } else if (!vs.icedWarnedThisFlight && serverPlayer.getY() >= 185.0D
                && (tier == IronManSuitTier.MARK_II || tier == IronManSuitTier.POWERED)
                && serverPlayer.tickCount >= vs.easterEggCooldownUntil) {
            float chance = tier == IronManSuitTier.MARK_II ? 0.08F : 0.02F;
            if (serverPlayer.getRandom().nextFloat() < chance) {
                vs.icedWarnedThisFlight = true;
                vs.easterEggCooldownUntil = serverPlayer.tickCount + EASTER_EGG_COOLDOWN_TICKS;
                sendLine(serverPlayer, ModSounds.JARVIS_EGG_ICED.get(), false);
            }
        }
    }

    private static void triggerBootLine(ServerPlayer player, PlayerVoiceState vs, IronManSuitTier tier) {
        RandomSource rng = player.getRandom();
        vs.bootCooldownUntil = player.tickCount + GREETING_COOLDOWN_TICKS;

        if (player.tickCount >= vs.easterEggCooldownUntil) {
            // Creeper nearby espresso Easter egg
            boolean creeperNear = !player.level().getEntitiesOfClass(
                    Creeper.class, new AABB(player.blockPosition()).inflate(24.0D)).isEmpty();
            if ((creeperNear && rng.nextFloat() < 0.20F) || rng.nextFloat() < 0.015F) {
                vs.easterEggCooldownUntil = player.tickCount + EASTER_EGG_COOLDOWN_TICKS;
                sendLine(player, ModSounds.JARVIS_EGG_ESPRESSO.get(), true);
                return;
            }

            // Engineer's Goggles under faceplate Easter egg
            if (IronManSuitHelper.getPieceTier(player, EquipmentSlot.HEAD).isPresent()
                    && hasCreateGoggles(player) && rng.nextFloat() < 0.14F) {
                vs.easterEggCooldownUntil = player.tickCount + EASTER_EGG_COOLDOWN_TICKS;
                sendLine(player, ModSounds.JARVIS_EGG_GOGGLES.get(), true);
                return;
            }

            // House Party Protocol Easter egg when carrying extra Iron Man suits
            if (countSuitTiersCarried(player) >= 2 && rng.nextFloat() < 0.10F) {
                vs.easterEggCooldownUntil = player.tickCount + EASTER_EGG_COOLDOWN_TICKS;
                sendLine(player, ModSounds.JARVIS_EGG_HOUSE_PARTY.get(), true);
                return;
            }

            // Nanotech dentist Easter egg
            if (tier == IronManSuitTier.NANOTECH && rng.nextFloat() < 0.05F) {
                vs.easterEggCooldownUntil = player.tickCount + EASTER_EGG_COOLDOWN_TICKS;
                sendLine(player, ModSounds.JARVIS_EGG_TEETH.get(), true);
                return;
            }
        }

        SoundEvent greeting = switch (tier) {
            case POWERED -> ModSounds.JARVIS_BOOT_POWERED.get();
            case MARK_V -> ModSounds.JARVIS_BOOT_MARK_V.get();
            case ADVANCED -> ModSounds.JARVIS_BOOT_ADVANCED.get();
            case WAR_MACHINE -> ModSounds.JARVIS_BOOT_WAR_MACHINE.get();
            case HULKBUSTER -> ModSounds.JARVIS_BOOT_HULKBUSTER.get();
            case NANOTECH -> ModSounds.JARVIS_BOOT_NANOTECH.get();
            default -> ModSounds.JARVIS_BOOT_GENERIC.get();
        };
        sendLine(player, greeting, true);
    }

    public static void onUnibeamFired(Player player) {
        playActionLine(player, ModSounds.JARVIS_UNIBEAM.get(), true);
    }

    public static void onHousePartyDeployed(ServerPlayer player) {
        if (!isVoiceEnabled(player)) {
            return;
        }
        PlayerVoiceState vs = getState(player);
        vs.actionCooldownUntil = player.tickCount + ACTION_COOLDOWN_TICKS;
        sendLine(player, ModSounds.JARVIS_EGG_HOUSE_PARTY.get(), true);
    }

    public static void onNanoWingsDeployed(Player player) {
        playActionLine(player, ModSounds.JARVIS_NANO_WINGS.get(), false);
    }

    public static void onNanoSentriesDeployed(Player player) {
        playActionLine(player, ModSounds.JARVIS_NANO_SENTRIES.get(), false);
    }

    public static void onNanoModeEngaged(Player player, NanoAttachmentType type) {
        if (type == NanoAttachmentType.AEGIS_SHIELD || type == NanoAttachmentType.BLADE_BUCKLER) {
            playActionLine(player, ModSounds.JARVIS_NANO_AEGIS.get(), false);
        } else if (type == NanoAttachmentType.MEGA_CANNON
                || type == NanoAttachmentType.ZERO_CANNON
                || type == NanoAttachmentType.CANNON_ARM) {
            playActionLine(player, ModSounds.JARVIS_NANO_CANNON.get(), false);
        }
    }

    public static void onWarMachineTurretOnline(Player player) {
        playActionLine(player, ModSounds.JARVIS_WM_TURRET.get(), false);
    }

    public static void onHulkbusterJackhammerEngaged(Player player) {
        if (!(player instanceof ServerPlayer sp) || !isVoiceEnabled(sp)) {
            return;
        }
        PlayerVoiceState vs = getState(sp);
        if (sp.tickCount >= vs.easterEggCooldownUntil && sp.getRandom().nextFloat() < 0.05F) {
            vs.easterEggCooldownUntil = sp.tickCount + EASTER_EGG_COOLDOWN_TICKS;
            vs.actionCooldownUntil = sp.tickCount + ACTION_COOLDOWN_TICKS;
            sendLine(sp, ModSounds.JARVIS_EGG_SLEEP.get(), false);
            return;
        }
        playActionLine(player, ModSounds.JARVIS_HB_JACKHAMMER.get(), false);
    }

    public static void onHulkbusterJackhammerHit(Player player) {
        if (!(player instanceof ServerPlayer sp) || !isVoiceEnabled(sp)) {
            return;
        }
        PlayerVoiceState vs = getState(sp);
        if (sp.tickCount >= vs.easterEggCooldownUntil && sp.getRandom().nextFloat() < 0.05F) {
            vs.easterEggCooldownUntil = sp.tickCount + EASTER_EGG_COOLDOWN_TICKS;
            vs.actionCooldownUntil = sp.tickCount + ACTION_COOLDOWN_TICKS;
            sendLine(sp, ModSounds.JARVIS_EGG_SLEEP.get(), false);
        }
    }

    /**
     * Immediately triggers a suit tier boot greeting when deployed via Briefcase, Remote, or Veronica,
     * and synchronizes the internal state so the periodic tick does not repeat it.
     */
    public static void triggerImmediateTierBoot(ServerPlayer player, IronManSuitTier tier) {
        if (!isVoiceEnabled(player) || tier == null || tier.getStage() < 2) {
            return;
        }
        PlayerVoiceState vs = getState(player);
        vs.activeTier = tier;
        vs.unequippedTicks = 0;
        vs.bootCooldownUntil = player.tickCount + GREETING_COOLDOWN_TICKS;
        SoundEvent greeting = switch (tier) {
            case POWERED -> ModSounds.JARVIS_BOOT_POWERED.get();
            case MARK_V -> ModSounds.JARVIS_BOOT_MARK_V.get();
            case ADVANCED -> ModSounds.JARVIS_BOOT_ADVANCED.get();
            case WAR_MACHINE -> ModSounds.JARVIS_BOOT_WAR_MACHINE.get();
            case HULKBUSTER -> ModSounds.JARVIS_BOOT_HULKBUSTER.get();
            case NANOTECH -> ModSounds.JARVIS_BOOT_NANOTECH.get();
            default -> ModSounds.JARVIS_BOOT_GENERIC.get();
        };
        sendLine(player, greeting, true);
    }

    private static void playActionLine(Player player, SoundEvent sound, boolean interrupt) {
        if (!(player instanceof ServerPlayer sp) || !isVoiceEnabled(sp)) {
            return;
        }
        PlayerVoiceState vs = getState(sp);
        if (sp.tickCount < vs.actionCooldownUntil && !interrupt) {
            return;
        }
        vs.actionCooldownUntil = sp.tickCount + ACTION_COOLDOWN_TICKS;
        sendLine(sp, sound, interrupt);
    }

    private static void sendLine(ServerPlayer player, SoundEvent sound, boolean interrupt) {
        PacketDistributor.sendToPlayer(player, new JarvisVoicePayload(sound.getLocation(), interrupt));
    }

    private static boolean hasCreateGoggles(ServerPlayer player) {
        Item gogglesItem = BuiltInRegistries.ITEM.getOptional(CREATE_GOGGLES_ID).orElse(null);
        if (gogglesItem == null) {
            return false;
        }
        if (player.getInventory().countItem(gogglesItem) > 0) {
            return true;
        }
        return player.getOffhandItem().is(gogglesItem);
    }

    private static int countSuitTiersCarried(ServerPlayer player) {
        Set<IronManSuitTier> tiers = new HashSet<>();
        ItemStack equipped = player.getItemBySlot(EquipmentSlot.CHEST);
        if (equipped.getItem() instanceof IronManArmorItem armor) {
            tiers.add(armor.getSuitTier());
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.getItem() instanceof IronManArmorItem armor && armor.getEquipmentSlot() == EquipmentSlot.CHEST) {
                tiers.add(armor.getSuitTier());
            }
        }
        return tiers.size();
    }
}
