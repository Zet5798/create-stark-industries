package com.stark.ironman.client.render;

import com.stark.ironman.client.model.IronManArmorModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.NotNull;

/**
 * Provides the custom 3D {@link IronManArmorModel} to NeoForge's armor rendering pipeline
 * and drives per-frame animation hooks (visor hinge, dorsal flight flaps, thruster flames, palm repulsors).
 */
public final class IronManArmorClientExtensions implements IClientItemExtensions {
    public static final IronManArmorClientExtensions INSTANCE = new IronManArmorClientExtensions();

    private IronManArmorModel cachedModel;

    private IronManArmorClientExtensions() {
    }

    public void invalidateCachedModel() {
        cachedModel = null;
    }

    public IronManArmorModel getOrCreateModel() {
        if (cachedModel == null) {
            cachedModel = new IronManArmorModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(IronManArmorModel.LAYER_LOCATION)
            );
        }
        return cachedModel;
    }

    @Override
    public @NotNull HumanoidModel<?> getHumanoidArmorModel(
            LivingEntity livingEntity,
            ItemStack itemStack,
            EquipmentSlot equipmentSlot,
            HumanoidModel<?> original
    ) {
        IronManArmorModel model = getOrCreateModel();
        model.configureForSlot(equipmentSlot, itemStack, livingEntity, false);
        return model;
    }

    @Override
    public void setupModelAnimations(
            LivingEntity livingEntity,
            ItemStack itemStack,
            EquipmentSlot equipmentSlot,
            Model model,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (model instanceof IronManArmorModel armorModel) {
            armorModel.applyLiveAnimations(livingEntity, itemStack, equipmentSlot, ageInTicks, partialTick);
        }
    }
}
