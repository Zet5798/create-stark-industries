package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers sound events for suit mechanics, thrusters, weapons, HUD interactions, and J.A.R.V.I.S. AI lines.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, IronManMod.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> HELMET_TOGGLE = register("helmet_toggle");
    public static final DeferredHolder<SoundEvent, SoundEvent> THRUSTER_LOOP = register("thruster_loop");
    public static final DeferredHolder<SoundEvent, SoundEvent> REPULSOR_FIRE = register("repulsor_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNIBEAM_FIRE = register("unibeam_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> GROUND_POUND_IMPACT = register("ground_pound_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUIT_POWER_UP = register("suit_power_up");

    // J.A.R.V.I.S. Boot Greetings
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_GENERIC = register("jarvis_boot_generic");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_POWERED = register("jarvis_boot_powered");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_MARK_V = register("jarvis_boot_mark_v");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_ADVANCED = register("jarvis_boot_advanced");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_WAR_MACHINE = register("jarvis_boot_war_machine");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_HULKBUSTER = register("jarvis_boot_hulkbuster");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_BOOT_NANOTECH = register("jarvis_boot_nanotech");

    // J.A.R.V.I.S. Attachments & Power Alerts
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_UNIBEAM = register("jarvis_unibeam");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_NANO_WINGS = register("jarvis_nano_wings");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_NANO_SENTRIES = register("jarvis_nano_sentries");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_NANO_AEGIS = register("jarvis_nano_aegis");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_NANO_CANNON = register("jarvis_nano_cannon");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_WM_TURRET = register("jarvis_wm_turret");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_HB_JACKHAMMER = register("jarvis_hb_jackhammer");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_LOW_POWER = register("jarvis_low_power");

    // J.A.R.V.I.S. Rare Easter Eggs
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_EGG_HOUSE_PARTY = register("jarvis_egg_house_party");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_EGG_ICED = register("jarvis_egg_iced");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_EGG_GOGGLES = register("jarvis_egg_goggles");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_EGG_SLEEP = register("jarvis_egg_sleep");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_EGG_TEETH = register("jarvis_egg_teeth");
    public static final DeferredHolder<SoundEvent, SoundEvent> JARVIS_EGG_ESPRESSO = register("jarvis_egg_espresso");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(IronManMod.id(name)));
    }
}
