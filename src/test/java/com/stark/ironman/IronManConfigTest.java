package com.stark.ironman;

import com.mojang.serialization.JsonOps;
import com.stark.ironman.config.IronManClientConfig;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.SuitStateAttachment;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IronManConfigTest {
    @Test
    void allEightTiersRegisteredAndSafeFallbacksMatchDefaults() {
        assertNotNull(IronManConfig.SPEC);
        assertNotNull(IronManClientConfig.SPEC);
        assertEquals(IronManSuitTier.values().length, IronManConfig.TIER_CONFIGS.size());

        for (IronManSuitTier tier : IronManSuitTier.values()) {
            assertEquals(tier.getBaseMaxEnergy(), IronManConfig.getTierMaxEnergy(tier));
            assertEquals(tier.getFlightSpeedMultiplier(), IronManConfig.getTierFlightSpeedMultiplier(tier), 1e-5F);
            assertEquals(tier.getFlightEnergyMultiplier(), IronManConfig.getTierFlightEnergyMultiplier(tier), 1e-5F);
            assertEquals(tier.getWeaponDamageScale(), IronManConfig.getTierWeaponDamageScale(tier), 1e-5F);
        }

        assertEquals(8, IronManConfig.getKineticDynamoFePerRpm());
        assertEquals(4.0D, IronManConfig.getKineticDynamoStressImpact(), 1e-5D);
        assertEquals(IronManConfig.CgsAmmoMode.REQUIRE_WHEN_LOADED, IronManConfig.getCgsAmmoMode());
        assertTrue(IronManConfig.allowAutomatedRedstoneAssembly());
        assertTrue(IronManConfig.allowJackhammerBlockBreaking());
        assertTrue(IronManClientConfig.isJarvisSubtitlesEnabled());
        assertTrue(IronManClientConfig.isJarvisVoiceAudioEnabled());
    }

    @Test
    void suitStatePersistsAndStreamsJarvisToggle() {
        SuitStateAttachment state = new SuitStateAttachment();
        assertTrue(state.isJarvisEnabled());

        state.setJarvisEnabled(false);
        assertFalse(state.isJarvisEnabled());

        var buf = Unpooled.buffer();
        SuitStateAttachment.STREAM_CODEC.encode(buf, state);
        SuitStateAttachment decoded = SuitStateAttachment.STREAM_CODEC.decode(buf);
        assertFalse(decoded.isJarvisEnabled());

        SuitStateAttachment copied = new SuitStateAttachment();
        copied.copyFrom(state);
        assertFalse(copied.isJarvisEnabled());

        var encodedJson = SuitStateAttachment.CODEC.encodeStart(JsonOps.INSTANCE, state).getOrThrow();
        SuitStateAttachment fromJson = SuitStateAttachment.CODEC.parse(JsonOps.INSTANCE, encodedJson).getOrThrow();
        assertFalse(fromJson.isJarvisEnabled());
    }
}
