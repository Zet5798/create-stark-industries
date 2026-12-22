package com.stark.ironman;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.stark.ironman.data.SuitTierOverride;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataDrivenAssetsTest {
    private static final List<String> UPGRADED_TIERS = List.of(
            "mark_ii", "powered", "mark_v", "advanced", "war_machine", "hulkbuster", "nanotech"
    );
    private static final List<String> ARMOR_SLOTS = List.of("helmet", "chestplate", "leggings", "boots");

    private static String readResource(String path) throws IOException {
        try (InputStream in = DataDrivenAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource on classpath: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void allTwentyEightSuitAssemblyJsonFilesExistAndHaveRequiredFields() throws IOException {
        int count = 0;
        for (String tier : UPGRADED_TIERS) {
            for (String slot : ARMOR_SLOTS) {
                String path = "/data/ironman/recipe/suit_assembly/" + tier + "_" + slot + ".json";
                JsonObject obj = JsonParser.parseString(readResource(path)).getAsJsonObject();
                assertEquals("ironman:suit_assembly", obj.get("type").getAsString(), path);
                for (String key : List.of("target_tier", "slot", "base", "core", "plating", "tech", "result", "energy_cost")) {
                    assertTrue(obj.has(key), "Missing '" + key + "' in " + path);
                }
                assertTrue(obj.get("energy_cost").getAsInt() >= 500, "energy_cost too low in " + path);
                count++;
            }
        }
        assertEquals(28, count);
    }

    @Test
    void suitTierOverrideCodecRoundTripsAndDefaultDataMapIsValidJson() throws IOException {
        String dmPath = "/data/ironman/data_maps/armor_material/suit_tier_overrides.json";
        JsonObject dm = JsonParser.parseString(readResource(dmPath)).getAsJsonObject();
        assertTrue(dm.has("values") && dm.get("values").isJsonObject());

        JsonObject sample = JsonParser.parseString("""
                {
                  "max_energy": 2500000,
                  "generation_per_tick": 500,
                  "flight_speed_multiplier": 1.45,
                  "upgrade_slots": 6
                }
                """).getAsJsonObject();
        var decoded = SuitTierOverride.CODEC.parse(JsonOps.INSTANCE, sample).getOrThrow();
        assertEquals(2_500_000, decoded.maxEnergy().orElseThrow());
        assertEquals(500, decoded.generationPerTick().orElseThrow());
        assertEquals(1.45F, decoded.flightSpeedMultiplier().orElseThrow());
        assertEquals(6, decoded.upgradeSlots().orElseThrow());
        assertTrue(decoded.weaponDamageScale().isEmpty());
    }
}
