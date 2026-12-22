package com.stark.ironman.suit.heavy;

import com.stark.ironman.config.IronManConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/**
 * Optional soft-compatibility bridge for Create: Gunsmithing ({@code cgs}) ammunition.
 * When {@code cgs} is loaded, consumes real Gatling rounds and Small Rockets directly from player
 * inventory; when absent (e.g., standalone builds/tests), falls back gracefully to Forge Energy.
 */
public final class CgsAmmoHelper {
    public static final String CGS_MOD_ID = "cgs";

    public static final ResourceLocation ROUND_GATLING = ResourceLocation.fromNamespaceAndPath(CGS_MOD_ID, "round_gatling");
    public static final ResourceLocation ROUND_GATLING_PIERCING = ResourceLocation.fromNamespaceAndPath(CGS_MOD_ID, "round_gatling_piercing");
    public static final ResourceLocation ROCKET_SMALL = ResourceLocation.fromNamespaceAndPath(CGS_MOD_ID, "rocket_small");
    public static final ResourceLocation ROCKET_HEAVY = ResourceLocation.fromNamespaceAndPath(CGS_MOD_ID, "rocket");

    public enum BulletResult {
        NONE,
        STANDALONE_FE,
        CGS_STANDARD,
        CGS_PIERCING
    }

    public enum RocketResult {
        NONE,
        STANDALONE_FE,
        CGS_SMALL,
        CGS_HEAVY
    }

    private CgsAmmoHelper() {
    }

    public static boolean isCgsLoaded() {
        return ModList.get().isLoaded(CGS_MOD_ID);
    }

    /**
     * Checks inventory count of compatible CGS Gatling rounds (0 if CGS not loaded).
     */
    public static int countGatlingRounds(Player player) {
        if (!isCgsLoaded() || player == null) {
            return 0;
        }
        return countItem(player.getInventory(), ROUND_GATLING_PIERCING)
                + countItem(player.getInventory(), ROUND_GATLING);
    }

    /**
     * Checks inventory count of compatible CGS Rockets (0 if CGS not loaded).
     */
    public static int countRockets(Player player) {
        if (!isCgsLoaded() || player == null) {
            return 0;
        }
        return countItem(player.getInventory(), ROCKET_HEAVY)
                + countItem(player.getInventory(), ROCKET_SMALL);
    }

    /**
     * Non-consuming peek for Gatling bullet tier so Forge Energy can be verified before consuming ammo.
     */
    public static BulletResult peekGatlingRound(Player player) {
        IronManConfig.CgsAmmoMode mode = IronManConfig.getCgsAmmoMode();
        if (mode == IronManConfig.CgsAmmoMode.FE_ONLY || !isCgsLoaded()) {
            return BulletResult.STANDALONE_FE;
        }
        if (countItem(player.getInventory(), ROUND_GATLING_PIERCING) > 0) {
            return BulletResult.CGS_PIERCING;
        }
        if (player.getAbilities().instabuild || countItem(player.getInventory(), ROUND_GATLING) > 0) {
            return BulletResult.CGS_STANDARD;
        }
        return mode == IronManConfig.CgsAmmoMode.PREFER_WITH_FE_FALLBACK
                ? BulletResult.STANDALONE_FE
                : BulletResult.NONE;
    }

    /**
     * Non-consuming peek for rocket tier so Forge Energy can be verified before consuming ammo.
     */
    public static RocketResult peekRocket(Player player) {
        IronManConfig.CgsAmmoMode mode = IronManConfig.getCgsAmmoMode();
        if (mode == IronManConfig.CgsAmmoMode.FE_ONLY || !isCgsLoaded()) {
            return RocketResult.STANDALONE_FE;
        }
        if (player.getAbilities().instabuild) {
            return countItem(player.getInventory(), ROCKET_HEAVY) > 0
                    ? RocketResult.CGS_HEAVY
                    : RocketResult.CGS_SMALL;
        }
        if (countItem(player.getInventory(), ROCKET_SMALL) > 0) {
            return RocketResult.CGS_SMALL;
        }
        if (countItem(player.getInventory(), ROCKET_HEAVY) > 0) {
            return RocketResult.CGS_HEAVY;
        }
        return mode == IronManConfig.CgsAmmoMode.PREFER_WITH_FE_FALLBACK
                ? RocketResult.STANDALONE_FE
                : RocketResult.NONE;
    }

    /**
     * Consumes one Gatling bullet for War Machine Shoulder Minigun.
     */
    public static BulletResult consumeGatlingRound(Player player) {
        IronManConfig.CgsAmmoMode mode = IronManConfig.getCgsAmmoMode();
        if (mode == IronManConfig.CgsAmmoMode.FE_ONLY || !isCgsLoaded()) {
            return BulletResult.STANDALONE_FE;
        }
        if (player.getAbilities().instabuild) {
            // Prefer piercing aesthetic in creative if carried, otherwise standard CGS
            return countItem(player.getInventory(), ROUND_GATLING_PIERCING) > 0
                    ? BulletResult.CGS_PIERCING
                    : BulletResult.CGS_STANDARD;
        }
        if (consumeOne(player.getInventory(), ROUND_GATLING_PIERCING)) {
            return BulletResult.CGS_PIERCING;
        }
        if (consumeOne(player.getInventory(), ROUND_GATLING)) {
            return BulletResult.CGS_STANDARD;
        }
        return mode == IronManConfig.CgsAmmoMode.PREFER_WITH_FE_FALLBACK
                ? BulletResult.STANDALONE_FE
                : BulletResult.NONE;
    }

    /**
     * Consumes one Rocket for War Machine / Hulkbuster Micro-Missile Pods.
     */
    public static RocketResult consumeRocket(Player player) {
        IronManConfig.CgsAmmoMode mode = IronManConfig.getCgsAmmoMode();
        if (mode == IronManConfig.CgsAmmoMode.FE_ONLY || !isCgsLoaded()) {
            return RocketResult.STANDALONE_FE;
        }
        if (player.getAbilities().instabuild) {
            return countItem(player.getInventory(), ROCKET_HEAVY) > 0
                    ? RocketResult.CGS_HEAVY
                    : RocketResult.CGS_SMALL;
        }
        if (consumeOne(player.getInventory(), ROCKET_SMALL)) {
            return RocketResult.CGS_SMALL;
        }
        if (consumeOne(player.getInventory(), ROCKET_HEAVY)) {
            return RocketResult.CGS_HEAVY;
        }
        return mode == IronManConfig.CgsAmmoMode.PREFER_WITH_FE_FALLBACK
                ? RocketResult.STANDALONE_FE
                : RocketResult.NONE;
    }

    private static final java.util.Map<ResourceLocation, Item> ITEM_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private static Item resolveItem(ResourceLocation id) {
        return ITEM_CACHE.computeIfAbsent(id, key -> BuiltInRegistries.ITEM.getOptional(key).orElse(Items.AIR));
    }

    private static int countItem(Inventory inv, ResourceLocation id) {
        Item item = resolveItem(id);
        if (item == Items.AIR) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(item)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static boolean consumeOne(Inventory inv, ResourceLocation id) {
        Item item = resolveItem(id);
        if (item == Items.AIR) {
            return false;
        }
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(item)) {
                s.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        return false;
    }
}
