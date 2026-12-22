package com.stark.ironman;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AssetAndLangParityTest {
    private static final List<String> ARMOR_SLOTS = List.of("helmet", "chestplate", "leggings", "boots");

    private static final List<String> CORE_BLOCKS = List.of(
            "titanium_ore", "deepslate_titanium_ore", "titanium_block", "raw_titanium_block",
            "titanium_alloy_block", "gold_titanium_casing", "energy_crystal_ore", "deepslate_energy_crystal_ore",
            "energy_crystal_block", "charging_station", "armor_station", "arc_reactor_station",
            "energy_storage_block", "cobalt_ore", "deepslate_cobalt_ore", "lithium_ore", "deepslate_lithium_ore",
            "tungsten_ore", "deepslate_tungsten_ore", "tungsten_block", "suit_assembly_station", "holo_table",
            "suit_gantry_platform"
    );

    private static final List<String> CREATE_BLOCKS = List.of(
            "kinetic_dynamo", "gold_titanium_encased_shaft", "gold_titanium_encased_cogwheel",
            "gold_titanium_encased_large_cogwheel", "gold_titanium_encased_pipe",
            "stark_press", "stark_mixer", "stark_millstone", "stark_crushing_wheel",
            "stark_crushing_wheel_controller", "stark_saw", "stark_drill", "stark_deployer",
            "stark_pump", "stark_mechanical_arm"
    );

    private static final List<String> ENTITIES = List.of(
            "repulsor_blast", "nano_hook", "nano_cannon_shell", "heavy_micro_missile",
            "veronica_pod", "house_party_sentry"
    );

    private static final List<String> JEI_CATEGORY_KEYS = List.of(
            "jei.ironman.category.suit_assembly",
            "jei.ironman.category.armor_upgrades",
            "jei.ironman.category.reactor_upgrades",
            "jei.ironman.category.arc_reactor_station"
    );

    private static String readResource(String path) throws IOException {
        try (InputStream in = AssetAndLangParityTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource on classpath: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static boolean resourceExists(String path) {
        return AssetAndLangParityTest.class.getResource(path) != null;
    }

    private static JsonObject loadLang() throws IOException {
        String raw = readResource("/assets/ironman/lang/en_us.json");
        Set<String> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        try (JsonReader reader = new JsonReader(new InputStreamReader(
                new java.io.ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8))) {
            reader.beginObject();
            while (reader.hasNext()) {
                String key = reader.nextName();
                if (!seen.add(key)) {
                    duplicates.add(key);
                }
                if (reader.peek() == JsonToken.STRING) {
                    reader.nextString();
                } else {
                    reader.skipValue();
                }
            }
            reader.endObject();
        }
        assertTrue(duplicates.isEmpty(), "Duplicate keys in en_us.json: " + duplicates);
        return JsonParser.parseString(raw).getAsJsonObject();
    }

    @Test
    void allSuitTiersAttachmentsAndManifestedItemsHaveLangAndModels() throws IOException {
        JsonObject lang = loadLang();

        for (IronManSuitTier tier : IronManSuitTier.values()) {
            String t = tier.getSerializedName();
            assertTrue(lang.has("tier.ironman." + t), "Missing tier lang: " + t);
            assertTrue(lang.has("tooltip.ironman.role." + t), "Missing role tooltip lang: " + t);
            for (String slot : ARMOR_SLOTS) {
                String id = t + "_" + slot;
                assertTrue(lang.has("item.ironman." + id), "Missing armor lang: " + id);
                assertTrue(resourceExists("/assets/ironman/models/item/" + id + ".json"), "Missing armor item model: " + id);
            }
        }

        for (NanoAttachmentType type : NanoAttachmentType.values()) {
            String id = "nano_attachment_" + type.getId();
            assertTrue(lang.has("item.ironman." + id), "Missing nano item lang: " + id);
            assertTrue(lang.has("nano_attachment.ironman." + type.getId()), "Missing nano label lang: " + type.getId());
            assertTrue(lang.has("jei.ironman.info." + id), "Missing nano JEI info lang: " + id);
            assertTrue(resourceExists("/assets/ironman/models/item/" + id + ".json"), "Missing nano item model: " + id);
        }

        for (HeavyAttachmentType type : HeavyAttachmentType.values()) {
            String id = "heavy_attachment_" + type.getId();
            assertTrue(lang.has("item.ironman." + id), "Missing heavy item lang: " + id);
            assertTrue(lang.has("heavy_attachment.ironman." + type.getId()), "Missing heavy label lang: " + type.getId());
            assertTrue(lang.has("jei.ironman.info." + id), "Missing heavy JEI info lang: " + id);
            assertTrue(resourceExists("/assets/ironman/models/item/" + id + ".json"), "Missing heavy item model: " + id);
        }

        for (ManifestedForm form : ManifestedForm.values()) {
            String id = "manifested_" + form.getId();
            assertTrue(lang.has("item.ironman." + id), "Missing manifested lang: " + id);
            assertTrue(resourceExists("/assets/ironman/models/item/" + id + ".json"), "Missing manifested model: " + id);
        }
    }

    @Test
    void allBlocksEntitiesJeiCategoriesAndBlockstateModelsResolve() throws IOException {
        JsonObject lang = loadLang();

        List<String> allBlocks = new ArrayList<>(CORE_BLOCKS);
        allBlocks.addAll(CREATE_BLOCKS);
        for (String block : allBlocks) {
            assertTrue(lang.has("block.ironman." + block), "Missing block lang: " + block);
            String bsPath = "/assets/ironman/blockstates/" + block + ".json";
            JsonObject bs = JsonParser.parseString(readResource(bsPath)).getAsJsonObject();
            verifyModelRefs(bs, bsPath);
        }

        for (String entity : ENTITIES) {
            assertTrue(lang.has("entity.ironman." + entity), "Missing entity lang: " + entity);
        }

        for (String key : JEI_CATEGORY_KEYS) {
            assertTrue(lang.has(key), "Missing JEI category lang: " + key);
        }
    }

    @Test
    void allSoundsAndJarvisSubtitlesExistOnClasspath() throws IOException {
        JsonObject lang = loadLang();
        JsonObject sounds = JsonParser.parseString(readResource("/assets/ironman/sounds.json")).getAsJsonObject();
        assertFalse(sounds.isEmpty(), "sounds.json must not be empty");

        for (Map.Entry<String, JsonElement> entry : sounds.entrySet()) {
            String soundId = entry.getKey();
            if (soundId.startsWith("jarvis_")) {
                assertTrue(lang.has("subtitles.ironman." + soundId),
                        "Missing J.A.R.V.I.S. subtitle key for " + soundId);
            }
            var arr = entry.getValue().getAsJsonObject().getAsJsonArray("sounds");
            assertNotNull(arr, "Missing 'sounds' array for " + soundId);
            for (JsonElement elem : arr) {
                String name = elem.isJsonPrimitive()
                        ? elem.getAsString()
                        : elem.getAsJsonObject().get("name").getAsString();
                if (name.startsWith("ironman:")) {
                    String oggPath = "/assets/ironman/sounds/" + name.substring("ironman:".length()) + ".ogg";
                    assertTrue(resourceExists(oggPath), "Missing OGG audio for " + soundId + ": " + oggPath);
                }
            }
        }
    }

    private static void verifyModelRefs(JsonElement elem, String source) {
        if (elem.isJsonObject()) {
            JsonObject obj = elem.getAsJsonObject();
            if (obj.has("model") && obj.get("model").isJsonPrimitive()) {
                String model = obj.get("model").getAsString();
                if (model.startsWith("ironman:")) {
                    String modelPath = "/assets/ironman/models/" + model.substring("ironman:".length()) + ".json";
                    assertTrue(resourceExists(modelPath), "Missing model " + modelPath + " referenced by " + source);
                }
            }
            for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                verifyModelRefs(e.getValue(), source);
            }
        } else if (elem.isJsonArray()) {
            for (JsonElement child : elem.getAsJsonArray()) {
                verifyModelRefs(child, source);
            }
        }
    }
}
