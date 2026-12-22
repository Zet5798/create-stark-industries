package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Milestone 1 registries, armor equipping, attributes,
 * night vision, and fall damage mechanics.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone1Tests {

    @GameTest(template = "empty")
    public static void allArmorAndBlocksRegistered(GameTestHelper helper) {
        helper.assertTrue(ModBlocks.TITANIUM_ORE.get() != null, "Titanium ore should be registered");
        helper.assertTrue(ModBlocks.DEEPSLATE_TITANIUM_ORE.get() != null, "Deepslate titanium ore should be registered");
        helper.assertTrue(ModBlocks.TITANIUM_BLOCK.get() != null, "Titanium block should be registered");

        for (IronManSuitTier tier : IronManSuitTier.values()) {
            var slotMap = ModItems.SUIT_SETS.get(tier);
            helper.assertTrue(slotMap != null && slotMap.size() == 4, "Each tier must have 4 armor pieces: " + tier);
            for (ArmorItem.Type type : new ArmorItem.Type[]{
                    ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
            }) {
                IronManArmorItem piece = slotMap.get(type).get();
                helper.assertTrue(piece.getSuitTier() == tier, "Piece tier mismatch for " + type);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitHelperAndAttributesWorkWhenEquipped(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemSlot(EquipmentSlot.HEAD, ModItems.POWERED_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.POWERED_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.POWERED_BOOTS.get().getDefaultInstance());

        // Force tick so attribute modifiers and helmet night vision apply
        player.tick();
        player.getItemBySlot(EquipmentSlot.HEAD).inventoryTick(helper.getLevel(), player, 0, false);

        helper.assertTrue(IronManSuitHelper.hasAnySuitPiece(player), "Player should have suit pieces");
        helper.assertTrue(IronManSuitHelper.countEquippedPieces(player) == 4, "Player should wear 4 suit pieces");
        helper.assertTrue(
                IronManSuitHelper.getFullSuitTier(player).orElse(null) == IronManSuitTier.POWERED,
                "Full suit tier should be POWERED"
        );
        helper.assertTrue(player.hasEffect(MobEffects.NIGHT_VISION), "Helmet should grant night vision");

        // Verify attribute bonuses from leggings & boots
        double baseSpeed = player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        double actualSpeed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(actualSpeed > baseSpeed, "Leggings should increase movement speed");
        helper.assertTrue(IronManSuitHelper.getFallDamageReduction(player) >= 1.0F, "Powered boots should prevent fall damage");

        // Visor open disables night vision refresh
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        IronManArmorItem.setHelmetOpen(helmet, true);
        helper.assertTrue(IronManArmorItem.isHelmetOpen(helmet), "Helmet visor state should toggle open");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mixedTierResolvesLowestStage(GameTestHelper helper) {
        ArmorStand stand = new ArmorStand(helper.getLevel(), 1.5, 2.0, 1.5);
        helper.getLevel().addFreshEntity(stand);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.ADVANCED_HELMET.get()));
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.POWERED_CHESTPLATE.get()));
        stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.PROTOTYPE_LEGGINGS.get()));
        stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.ADVANCED_BOOTS.get()));

        helper.assertTrue(
                IronManSuitHelper.getFullSuitTier(stand).orElse(null) == IronManSuitTier.PROTOTYPE,
                "Mixed full suit tier should resolve to lowest equipped stage"
        );
        helper.assertTrue(
                IronManSuitHelper.getFallDamageReduction(stand) >= 1.0F,
                "Advanced boots should give full fall damage reduction"
        );
        helper.succeed();
    }
}
