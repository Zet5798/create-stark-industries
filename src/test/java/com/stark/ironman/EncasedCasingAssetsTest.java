package com.stark.ironman;

import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EncasedCasingAssetsTest {
    private static final String TEX_ROOT = "/assets/ironman/textures/block/";
    private static final String BLOCK_MODELS_ROOT = "/assets/ironman/models/block/";
    private static final String BLOCKSTATES_ROOT = "/assets/ironman/blockstates/";

    @Test
    void casingTexturesAndCutoutSlotsMatchCreateLayouts() throws IOException {
        assertDimensions("gold_titanium_casing.png", 16, 16);
        assertDimensions("gold_titanium_casing_n.png", 16, 16);
        assertDimensions("gold_titanium_casing_s.png", 16, 16);
        assertDimensions("gold_titanium_casing_connected.png", 128, 128);
        assertDimensions("gold_titanium_casing_inner.png", 16, 16);
        assertDimensions("gold_titanium_casing_opening.png", 16, 16);
        assertDimensions("gold_titanium_casing_opening_n.png", 16, 16);
        assertDimensions("gold_titanium_casing_opening_s.png", 16, 16);
        assertDimensions("gold_titanium_encased_pipe.png", 16, 16);
        assertDimensions("gold_titanium_encased_pipe_n.png", 16, 16);
        assertDimensions("gold_titanium_encased_pipe_s.png", 16, 16);

        BufferedImage cogSide = assertDimensions("gold_titanium_encased_cogwheel_side.png", 16, 16);
        for (int y = 6; y <= 9; y++) {
            for (int x = 2; x <= 13; x++) {
                assertEquals(0, (cogSide.getRGB(x, y) >>> 24) & 0xFF,
                        "Expected transparent cogwheel slot at (" + x + "," + y + ")");
            }
            for (int x : new int[]{0, 1, 14, 15}) {
                assertEquals(255, (cogSide.getRGB(x, y) >>> 24) & 0xFF,
                        "Expected opaque vertical rail at (" + x + "," + y + ")");
            }
        }

        BufferedImage cogConn = assertDimensions("gold_titanium_encased_cogwheel_side_connected.png", 32, 32);
        // Bottom-right tile horizontal bands (large cogwheel UV [8..16, 8..11] and [8..16, 13..16]) must be opaque
        for (int x = 16; x < 32; x++) {
            for (int y = 16; y < 22; y++) {
                assertEquals(255, (cogConn.getRGB(x, y) >>> 24) & 0xFF,
                        "Expected opaque upper band at (" + x + "," + y + ")");
            }
            for (int y = 26; y < 32; y++) {
                assertEquals(255, (cogConn.getRGB(x, y) >>> 24) & 0xFF,
                        "Expected opaque lower band at (" + x + "," + y + ")");
            }
            for (int y = 22; y < 26; y++) {
                assertEquals(0, (cogConn.getRGB(x, y) >>> 24) & 0xFF,
                        "Expected transparent connected slot at (" + x + "," + y + ")");
            }
        }
    }

    @Test
    void encasedModelsAndPipeBlockstateUseMatchingStarkTextures() throws IOException {
        List<String> smallModels = List.of(
                "gold_titanium_encased_cogwheel.json",
                "gold_titanium_encased_cogwheel_top.json",
                "gold_titanium_encased_cogwheel_bottom.json",
                "gold_titanium_encased_cogwheel_top_bottom.json"
        );
        for (String model : smallModels) {
            String json = readResource(BLOCK_MODELS_ROOT + model);
            assertTrue(json.contains("\"1\": \"ironman:block/gold_titanium_casing_inner\""),
                    model + " should use gold_titanium_casing_inner for inner face");
            assertTrue(json.contains("\"side\": \"ironman:block/gold_titanium_encased_cogwheel_side\""),
                    model + " should use gold_titanium_encased_cogwheel_side");
        }

        List<String> largeModels = List.of(
                "gold_titanium_encased_large_cogwheel.json",
                "gold_titanium_encased_large_cogwheel_top.json",
                "gold_titanium_encased_large_cogwheel_bottom.json",
                "gold_titanium_encased_large_cogwheel_top_bottom.json"
        );
        for (String model : largeModels) {
            String json = readResource(BLOCK_MODELS_ROOT + model);
            assertTrue(json.contains("\"1\": \"ironman:block/gold_titanium_casing_inner\""),
                    model + " should use gold_titanium_casing_inner for inner face");
            assertTrue(json.contains("\"side\": \"ironman:block/gold_titanium_encased_cogwheel_side_connected\""),
                    model + " should use gold_titanium_encased_cogwheel_side_connected");
        }

        String pipeState = readResource(BLOCKSTATES_ROOT + "gold_titanium_encased_pipe.json");
        assertFalse(pipeState.contains("create:block/encased_fluid_pipe/block_open"),
                "Encased pipe should use Stark open-face model instead of Create copper pipe collar");
        assertTrue(pipeState.contains("ironman:block/gold_titanium_encased_pipe_open"),
                "Encased pipe should reference gold_titanium_encased_pipe_open");

        String pipeOpen = readResource(BLOCK_MODELS_ROOT + "gold_titanium_encased_pipe_open.json");
        assertTrue(pipeOpen.contains("ironman:block/gold_titanium_encased_pipe"),
                "gold_titanium_encased_pipe_open should reference gold_titanium_encased_pipe texture");
    }

    private static BufferedImage assertDimensions(String file, int width, int height) throws IOException {
        String resourcePath = TEX_ROOT + file;
        try (InputStream in = EncasedCasingAssetsTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(in, "Missing texture on classpath: " + resourcePath);
            BufferedImage img = ImageIO.read(in);
            assertNotNull(img, "Unreadable image: " + resourcePath);
            assertEquals(width, img.getWidth(), file + " width");
            assertEquals(height, img.getHeight(), file + " height");
            return img;
        }
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = EncasedCasingAssetsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "Missing resource on classpath: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
