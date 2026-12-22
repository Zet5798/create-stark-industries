package com.stark.ironman.item.armor;

import com.stark.ironman.IronManMod;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitUpgradesComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Base powered armor item representing one piece of an Iron Man exoskeleton suit.
 */
public class IronManArmorItem extends ArmorItem {
    public static final int NIGHT_VISION_ENERGY_COST = 15;

    private final IronManSuitTier suitTier;

    public IronManArmorItem(IronManSuitTier suitTier, Type type, Properties properties) {
        super(suitTier.getArmorMaterial(), type, properties);
        this.suitTier = suitTier;
    }

    public IronManSuitTier getSuitTier() {
        return suitTier;
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        if (this.type == Type.CHESTPLATE && suitTier.getStage() >= 2) {
            SuitEnergyHelper.setReactorTier(stack, suitTier.getStage() >= 3 ? 2 : 1);
        }
        SuitEnergyHelper.setEnergy(stack, SuitEnergyHelper.getMaxEnergy(stack));
        return stack;
    }

    public static boolean isHelmetOpen(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(ModDataComponents.HELMET_OPEN.get()));
    }

    public static void setHelmetOpen(ItemStack stack, boolean open) {
        stack.set(ModDataComponents.HELMET_OPEN.get(), open);
    }

    public static boolean isNightVisionEnabled(ItemStack stack) {
        return !Boolean.FALSE.equals(stack.get(ModDataComponents.NIGHT_VISION_ENABLED.get()));
    }

    public static void setNightVisionEnabled(ItemStack stack, boolean enabled) {
        stack.set(ModDataComponents.NIGHT_VISION_ENABLED.get(), enabled);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int max = Math.max(1, SuitEnergyHelper.getMaxEnergy(stack));
        return Math.round(13.0F * SuitEnergyHelper.getEnergy(stack) / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        int max = Math.max(1, SuitEnergyHelper.getMaxEnergy(stack));
        float ratio = (float) SuitEnergyHelper.getEnergy(stack) / max;
        if (ratio < 0.20F) {
            return 0xFF4C4C;
        }
        return 0x4CE8FF;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        // Only vanilla per-piece armor/toughness modifiers belong on single pieces;
        // suit movement, fall, health, melee, and role buffs require a full 4/4 suit.
        return super.getDefaultAttributeModifiers(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && this.type == Type.HELMET) {
            if (!level.isClientSide) {
                boolean nextOpen = !isHelmetOpen(stack);
                setHelmetOpen(stack, nextOpen);
                player.displayClientMessage(
                        Component.translatable(nextOpen ? "message.ironman.visor_opened" : "message.ironman.visor_closed"),
                        true
                );
                level.playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_OPEN, player.getSoundSource(), 0.45F, nextOpen ? 1.35F : 0.95F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (level.isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (living.getItemBySlot(this.getEquipmentSlot()) != stack) {
            return;
        }

        if (suitTier == IronManSuitTier.NANOTECH && stack.isDamaged() && living.tickCount % 40 == 0
                && IronManSuitHelper.hasFullSuit(living, IronManSuitTier.NANOTECH)
                && SuitEnergyHelper.getEnergy(stack) >= 250) {
            SuitEnergyHelper.extractEnergy(stack, 250, false);
            stack.setDamageValue(stack.getDamageValue() - 1);
        }

        if (this.type == Type.CHESTPLATE) {
            SuitEnergyHelper.tickChestplatePower(living, stack);
        } else if (this.type == Type.HELMET && isNightVisionEnabled(stack) && !isHelmetOpen(stack)
                && IronManSuitHelper.getFullSuitTier(living).isPresent()) {
            if (living.tickCount % 20 == 0 || !living.hasEffect(MobEffects.NIGHT_VISION)) {
                boolean canOperate = suitTier == IronManSuitTier.PROTOTYPE
                        || SuitEnergyHelper.consumePieceOrSuitEnergy(living, EquipmentSlot.HEAD, NIGHT_VISION_ENERGY_COST);
                if (canOperate) {
                    living.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false, false));
                }
            }
        }
    }

    private static final Map<IronManSuitTier, Map<SuitColorPreset, ResourceLocation>> PRESET_TEXTURE_CACHE =
            new java.util.EnumMap<>(IronManSuitTier.class);

    @Override
    public @Nullable ResourceLocation getArmorTexture(
            ItemStack stack,
            Entity entity,
            EquipmentSlot slot,
            ArmorMaterial.Layer layer,
            boolean innerModel
    ) {
        SuitColorPreset color = SuitCustomizationHelper.getColorPreset(stack);
        if (color != SuitColorPreset.CLASSIC && suitTier.supportsColorPresets()) {
            return PRESET_TEXTURE_CACHE
                    .computeIfAbsent(suitTier, t -> new java.util.EnumMap<>(SuitColorPreset.class))
                    .computeIfAbsent(color, c -> IronManMod.id(
                            "textures/models/armor/ironman_" + suitTier.getSerializedName() + "_" + c.getId() + ".png"));
        }
        return suitTier.getArmorModelTexture();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.tier", suitTier.getDisplayName())
                .withStyle(ChatFormatting.GOLD));
        if (this.type == Type.CHESTPLATE) {
            tooltipComponents.add(Component.translatable("tooltip.ironman.role." + suitTier.getSerializedName())
                    .withStyle(ChatFormatting.DARK_AQUA));
            if (suitTier == IronManSuitTier.HULKBUSTER) {
                tooltipComponents.add(Component.translatable("tooltip.ironman.full_set_hulkbuster_stats")
                        .withStyle(ChatFormatting.GREEN));
            }
            tooltipComponents.add(Component.translatable("tooltip.ironman.full_set_required")
                    .withStyle(ChatFormatting.GRAY));
        } else if (this.type == Type.LEGGINGS) {
            int speedPct = (int) Math.round((suitTier.getMovementSpeedBonus() + SuitCustomizationHelper.getMovementUpgradeBonus(stack)) * 100.0D);
            tooltipComponents.add(Component.translatable("tooltip.ironman.full_set_legs", speedPct)
                    .withStyle(ChatFormatting.GREEN));
        } else if (this.type == Type.BOOTS) {
            int safeFall = suitTier == IronManSuitTier.PROTOTYPE ? 3 : 12;
            tooltipComponents.add(Component.translatable("tooltip.ironman.full_set_boots", safeFall)
                    .withStyle(ChatFormatting.GREEN));
        }
        tooltipComponents.add(Component.translatable(
                "tooltip.ironman.energy",
                SuitEnergyHelper.getEnergy(stack),
                SuitEnergyHelper.getMaxEnergy(stack)
        ).withStyle(ChatFormatting.AQUA));
        SuitColorPreset color = SuitCustomizationHelper.getColorPreset(stack);
        if (color != SuitColorPreset.CLASSIC) {
            tooltipComponents.add(Component.translatable("tooltip.ironman.color_preset", color.getId())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        int maxSlots = SuitCustomizationHelper.getMaxUpgradeSlots(stack);
        if (maxSlots > 0) {
            SuitUpgradesComponent upg = SuitCustomizationHelper.getUpgrades(stack);
            tooltipComponents.add(Component.translatable("tooltip.ironman.upgrade_slots", upg.upgrades().size(), maxSlots)
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (this.type == Type.CHESTPLATE) {
            int reactorTier = SuitEnergyHelper.getReactorTier(stack);
            if (reactorTier > 0) {
                tooltipComponents.add(Component.translatable(
                        "tooltip.ironman.reactor_installed",
                        reactorTier,
                        SuitEnergyHelper.getReactorGenerationPerTick(stack)
                ).withStyle(ChatFormatting.GREEN));
            } else {
                tooltipComponents.add(Component.translatable("tooltip.ironman.reactor_missing")
                        .withStyle(ChatFormatting.RED));
            }
            int capUp = SuitEnergyHelper.getCapacityUpgrades(stack);
            int outUp = SuitEnergyHelper.getOutputUpgrades(stack);
            if (capUp > 0 || outUp > 0) {
                tooltipComponents.add(Component.translatable("tooltip.ironman.reactor_upgrades", capUp, outUp)
                        .withStyle(ChatFormatting.YELLOW));
            }
            if (suitTier == IronManSuitTier.NANOTECH) {
                var nanoComp = stack.getOrDefault(
                        ModDataComponents.NANO_ATTACHMENTS.get(),
                        com.stark.ironman.suit.nano.NanoAttachmentsComponent.EMPTY
                );
                tooltipComponents.add(Component.translatable(
                        "tooltip.ironman.nano_unlocked_count",
                        nanoComp.unlockedIds().size(),
                        com.stark.ironman.suit.nano.NanoAttachmentType.values().length
                ).withStyle(ChatFormatting.AQUA));
                if (nanoComp.getActiveType() != null) {
                    tooltipComponents.add(Component.translatable(
                            "tooltip.ironman.nano_active",
                            nanoComp.getActiveType().getDisplayName()
                    ).withStyle(ChatFormatting.GOLD));
                }
            } else if (suitTier == IronManSuitTier.WAR_MACHINE || suitTier == IronManSuitTier.HULKBUSTER) {
                var heavyComp = stack.getOrDefault(
                        ModDataComponents.HEAVY_ATTACHMENTS.get(),
                        com.stark.ironman.suit.heavy.HeavyAttachmentsComponent.EMPTY
                );
                long maxForTier = java.util.Arrays.stream(com.stark.ironman.suit.heavy.HeavyAttachmentType.values())
                        .filter(t -> t.getRequiredTier() == suitTier)
                        .count();
                tooltipComponents.add(Component.translatable(
                        "tooltip.ironman.heavy_installed_count",
                        heavyComp.installedIds().size(),
                        maxForTier
                ).withStyle(ChatFormatting.GOLD));
            }
        }
        tooltipComponents.add(Component.translatable("tooltip.ironman.piece." + this.type.getSerializedName())
                .withStyle(ChatFormatting.GRAY));
        if (this.type == Type.HELMET) {
            boolean open = isHelmetOpen(stack);
            HelmetStyle style = SuitCustomizationHelper.getHelmetStyle(stack);
            tooltipComponents.add(Component.translatable("tooltip.ironman.helmet_style", style.getId())
                    .withStyle(ChatFormatting.GRAY));
            tooltipComponents.add(Component.translatable(
                    "tooltip.ironman.visor_state",
                    Component.translatable(open ? "state.ironman.open" : "state.ironman.closed")
            ).withStyle(ChatFormatting.AQUA));
        }
    }
}
