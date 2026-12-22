package com.stark.ironman;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

class PonderAndJeiAssetsTest {
    private static final Map<String, Integer> EXPECTED_PONDER_SCENES = Map.of(
            "kinetic_dynamo", 4,
            "charging_station", 4,
            "arc_reactor_station", 3,
            "suit_assembly_station", 3,
            "sequenced_assembly", 3,
            "armor_station", 3,
            "robotic_gantry", 3,
            "fluid_cooling", 3,
            "stark_processing", 3,
            "stark_automation_tools", 3
    );

    @Test
    void allPonderSchematicsAreValidGzipNbt() throws IOException {
        for (String sceneId : EXPECTED_PONDER_SCENES.keySet()) {
            String name = sceneId + ".nbt";
            String resourcePath = "/assets/ironman/ponder/" + name;
            try (InputStream raw = PonderAndJeiAssetsTest.class.getResourceAsStream(resourcePath)) {
                assertNotNull(raw, "Missing Ponder schematic on classpath: " + resourcePath);
                try (GZIPInputStream gz = new GZIPInputStream(raw);
                     DataInputStream in = new DataInputStream(gz)) {
                    int rootTagType = in.readUnsignedByte();
                    assertEquals(10, rootTagType, "Schematic root NBT tag must be TAG_Compound: " + name);
                    byte[] remaining = in.readAllBytes();
                    assertTrue(remaining.length > 50, "Schematic NBT content unexpectedly small: " + name);
                    String text = new String(remaining, StandardCharsets.UTF_8);
                    assertTrue(text.contains("palette"), "Schematic missing palette: " + name);
                    assertTrue(text.contains("blocks"), "Schematic missing blocks: " + name);
                }
            }
        }
    }

    @Test
    void enUsLangContainsPonderAndJeiKeys() throws IOException {
        String langPath = "/assets/ironman/lang/en_us.json";
        String rawJson;
        try (InputStream raw = PonderAndJeiAssetsTest.class.getResourceAsStream(langPath)) {
            assertNotNull(raw, "Missing en_us.json on classpath: " + langPath);
            rawJson = new String(raw.readAllBytes(), StandardCharsets.UTF_8);
        }
        JsonObject lang = new Gson().fromJson(rawJson, JsonObject.class);

        assertTrue(lang.has("ironman.ponder.tag.stark_engineering"), "Missing Ponder tag key");
        assertTrue(lang.has("ironman.ponder.tag.stark_engineering.description"), "Missing Ponder tag description key");

        for (Map.Entry<String, Integer> entry : EXPECTED_PONDER_SCENES.entrySet()) {
            String sceneId = entry.getKey();
            int textCount = entry.getValue();
            assertTrue(
                    lang.has("ironman.ponder." + sceneId + ".header"),
                    "Missing Ponder header key for scene: " + sceneId
            );
            for (int i = 1; i <= textCount; i++) {
                String textKey = "ironman.ponder." + sceneId + ".text_" + i;
                assertTrue(lang.has(textKey), "Missing Ponder text key: " + textKey);
                assertFalse(lang.get(textKey).getAsString().isBlank(), "Blank Ponder text key: " + textKey);
            }
            assertFalse(
                    lang.has("ironman.ponder." + sceneId + ".text_" + (textCount + 1)),
                    "Unexpected extra Ponder text key in en_us.json for scene: " + sceneId
            );
        }

        for (String key : List.of(
                "jei.ironman.category.suit_assembly",
                "jei.ironman.category.armor_upgrades",
                "jei.ironman.category.reactor_upgrades",
                "jei.ironman.category.arc_reactor_station",
                "jei.ironman.info.upgrade_weapon_damage",
                "jei.ironman.info.reactor_capacity_upgrade",
                "jei.ironman.info.kinetic_dynamo",
                "jei.ironman.assembly.energy",
                "message.ironman.insufficient_energy",
                "block.ironman.holo_table",
                "gui.ironman.showcase_pod_on",
                "gui.ironman.showcase_pod_off",
                "message.ironman.showcase_pod_on",
                "message.ironman.holo_table.mode_suit",
                "message.ironman.holo_table.mode_radar",
                "message.ironman.holo_table.mode_reactor",
                "tooltip.ironman.goggles.showcase_pod",
                "tooltip.ironman.goggles.radar_contacts"
        )) {
            assertTrue(lang.has(key), "Missing en_us key: " + key);
        }

        for (String resource : List.of(
                "/assets/ironman/textures/block/showcase_pod_glass.png",
                "/assets/ironman/textures/block/holo_table_top.png",
                "/assets/ironman/textures/block/holo_table_side.png",
                "/assets/ironman/blockstates/holo_table.json",
                "/assets/ironman/models/block/holo_table.json",
                "/assets/ironman/models/item/holo_table.json",
                "/data/ironman/loot_table/blocks/holo_table.json",
                "/data/ironman/recipe/holo_table.json"
        )) {
            assertNotNull(PonderAndJeiAssetsTest.class.getResource(resource), "Missing P3 asset: " + resource);
        }
    }

    @Test
    void ponderScenesJavaAndEnUsHeadersAndTextsMatch() throws IOException {
        Path cwd = Path.of("").toAbsolutePath();
        Path scenesPath = null;
        for (Path dir = cwd; dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("src/main/java/com/stark/ironman/compat/create/ponder/IronManPonderScenes.java");
            if (Files.exists(candidate)) {
                scenesPath = candidate;
                break;
            }
        }
        assertNotNull(scenesPath, "Could not locate IronManPonderScenes.java walking up from " + cwd);
        String source = Files.readString(scenesPath, StandardCharsets.UTF_8);

        String langPath = "/assets/ironman/lang/en_us.json";
        JsonObject lang;
        try (InputStream raw = PonderAndJeiAssetsTest.class.getResourceAsStream(langPath)) {
            assertNotNull(raw);
            lang = new Gson().fromJson(new String(raw.readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
        }

        Pattern titlePattern = Pattern.compile("scene\\.title\\(\"([^\"]+)\",\\s*\"([^\"]+)\"\\)");
        Matcher titleMatcher = titlePattern.matcher(source);
        int matchedScenes = 0;
        List<Integer> titleStarts = new java.util.ArrayList<>();
        List<String> sceneIds = new java.util.ArrayList<>();
        List<String> sceneHeaders = new java.util.ArrayList<>();
        while (titleMatcher.find()) {
            titleStarts.add(titleMatcher.start());
            sceneIds.add(titleMatcher.group(1));
            sceneHeaders.add(titleMatcher.group(2));
            matchedScenes++;
        }
        assertEquals(EXPECTED_PONDER_SCENES.size(), matchedScenes, "Unexpected scene count in IronManPonderScenes.java");

        Pattern textPattern = Pattern.compile("\\.text\\(\"([^\"]+)\"\\)");
        for (int i = 0; i < matchedScenes; i++) {
            String sceneId = sceneIds.get(i);
            String javaHeader = sceneHeaders.get(i);
            assertEquals(
                    lang.get("ironman.ponder." + sceneId + ".header").getAsString(),
                    javaHeader,
                    "Header mismatch between IronManPonderScenes.java and en_us.json for " + sceneId
            );

            int start = titleStarts.get(i);
            int end = (i + 1 < matchedScenes) ? titleStarts.get(i + 1) : source.length();
            String section = source.substring(start, end);
            Matcher textMatcher = textPattern.matcher(section);
            int textIdx = 0;
            while (textMatcher.find()) {
                textIdx++;
                String javaText = textMatcher.group(1);
                String langKey = "ironman.ponder." + sceneId + ".text_" + textIdx;
                assertTrue(lang.has(langKey), "Missing lang key " + langKey + " for IronManPonderScenes text");
                assertEquals(
                        lang.get(langKey).getAsString(),
                        javaText,
                        "Text mismatch between IronManPonderScenes.java and en_us.json for " + langKey
                );
            }
            assertEquals(EXPECTED_PONDER_SCENES.get(sceneId), textIdx, "Unexpected .text() count in " + sceneId);
        }
    }
}
