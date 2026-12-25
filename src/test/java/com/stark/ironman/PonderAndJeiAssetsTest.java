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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

class PonderAndJeiAssetsTest {
    private static final Map<String, Integer> EXPECTED_PONDER_SCENES = Map.ofEntries(
            Map.entry("kinetic_dynamo", 4),
            Map.entry("charging_station", 4),
            Map.entry("arc_reactor_station", 5),
            Map.entry("suit_assembly_station", 3),
            Map.entry("sequenced_assembly", 3),
            Map.entry("programmable_nanomaterial", 4),
            Map.entry("armor_station", 3),
            Map.entry("robotic_gantry", 3),
            Map.entry("fluid_cooling", 3),
            Map.entry("stark_processing", 4),
            Map.entry("stark_automation_tools", 3),
            Map.entry("suit_remote", 5),
            Map.entry("suit_gantry_platform", 6)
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
    void registeredItemsOpenTheIntendedStories() throws IOException {
        Path directory = scenesPath().getParent();
        String plugin = Files.readString(directory.resolve("IronManPonderPlugin.java"));
        String tags = Files.readString(directory.resolve("IronManPonderTags.java"));
        Matcher groups = Pattern.compile("itemHelper\\.forComponents\\((.*?)\\)\\s*(\\.addStoryBoard.*?);",
                Pattern.DOTALL).matcher(plugin);
        Pattern item = Pattern.compile("(\\w+\\.\\w+)\\.get\\(\\)");
        Pattern scene = Pattern.compile("addStoryBoard\\(\"([^\"]+)\"");
        Map<String, Set<String>> bindings = new HashMap<>();
        Set<String> registered = new HashSet<>();
        while (groups.find()) {
            Matcher items = item.matcher(groups.group(1));
            while (items.find()) {
                String component = items.group(1);
                assertFalse(component.contains("GOLD_TITANIUM_ENCASED_"), "Encased blocks have no item");
                assertTrue(tags.contains(".add(" + component + ".get())"), "Missing tag for " + component);
                Matcher stories = scene.matcher(groups.group(2));
                while (stories.find()) {
                    String id = stories.group(1);
                    registered.add(id);
                    assertTrue(bindings.computeIfAbsent(component, k -> new HashSet<>()).add(id),
                            "Duplicate story " + component + " / " + id);
                }
            }
        }
        assertEquals(EXPECTED_PONDER_SCENES.keySet(), registered);
        assertEquals(Set.of("suit_remote"), bindings.get("ModItems.SUIT_REMOTE"));
        assertEquals(Set.of("programmable_nanomaterial"), bindings.get("ModItems.PROGRAMMABLE_NANOMATERIAL"));
        assertEquals(Set.of("suit_gantry_platform"), bindings.get("ModBlocks.SUIT_GANTRY_PLATFORM"));
        assertEquals(Set.of("charging_station"), bindings.get("ModBlocks.ENERGY_STORAGE_BLOCK"));
        assertEquals(Set.of("charging_station", "fluid_cooling"), bindings.get("ModBlocks.CHARGING_STATION"));
        assertEquals(Set.of("kinetic_dynamo", "fluid_cooling", "stark_automation_tools"),
                bindings.get("ModBlocks.GOLD_TITANIUM_CASING"));
        assertEquals(Set.of("sequenced_assembly", "arc_reactor_station"), bindings.get("ModItems.ARC_REACTOR"));
        assertEquals(Set.of("arc_reactor_station"), bindings.get("ModItems.ADVANCED_ARC_REACTOR"));
        assertEquals(Set.of("stark_processing"), bindings.get("ModItems.ARMOR_PLATING"));
    }

    @Test
    void nanomaterialLessonMatchesTheTwoPassRecipe() throws IOException {
        String path = "/data/ironman/recipe/create/sequenced_assembly/programmable_nanomaterial.json";
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            assertNotNull(stream);
            JsonObject recipe = new Gson().fromJson(new String(stream.readAllBytes(), StandardCharsets.UTF_8), JsonObject.class);
            assertEquals(2, recipe.get("loops").getAsInt());
            assertEquals("ironman:titanium_alloy_ingot", recipe.getAsJsonObject("ingredient").get("item").getAsString());
            var sequence = recipe.getAsJsonArray("sequence");
            assertEquals(4, sequence.size());
            var inputs = List.of("cobalt_ingot", "lithium_dust", "energy_crystal");
            for (int i = 0; i < inputs.size(); i++) {
                JsonObject step = sequence.get(i).getAsJsonObject();
                assertEquals("create:deploying", step.get("type").getAsString());
                assertEquals("ironman:" + inputs.get(i),
                        step.getAsJsonArray("ingredients").get(1).getAsJsonObject().get("item").getAsString());
            }
            assertEquals("create:pressing", sequence.get(3).getAsJsonObject().get("type").getAsString());
            var results = recipe.getAsJsonArray("results");
            assertEquals(2, results.size());
            JsonObject good = results.get(0).getAsJsonObject();
            JsonObject defect = results.get(1).getAsJsonObject();
            assertEquals("ironman:programmable_nanomaterial", good.get("id").getAsString());
            assertEquals(2, good.get("count").getAsInt());
            assertEquals(85, good.get("chance").getAsDouble());
            assertEquals("ironman:defective_nanomaterial", defect.get("id").getAsString());
            assertEquals(15, defect.get("chance").getAsDouble());
            assertEquals(1, defect.has("count") ? defect.get("count").getAsInt() : 1);
        }
    }

    private static Path scenesPath() {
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
        return scenesPath;
    }

    @Test
    void ponderScenesJavaAndEnUsHeadersAndTextsMatch() throws IOException {
        String source = Files.readString(scenesPath(), StandardCharsets.UTF_8);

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

        assertEquals(EXPECTED_PONDER_SCENES.keySet(), Set.copyOf(sceneIds));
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
                assertDoesNotThrow(() -> String.format(java.util.Locale.ROOT, javaText),
                        "Ponder must be able to format the caption for " + sceneId);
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
