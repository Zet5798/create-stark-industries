package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.SuitColorPreset;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Validates Phase 6 HD armor/attachment atlases, LabPBR (_n/_s) siblings, custom finish parity,
 * RGBA alpha preservation, and strict UV island mask boundaries without gutter bleed.
 */
class Phase6AtlasAndAssetTest {
    private static final int ARMOR_HD_SIZE = 1024;
    private static final int ATTACHMENT_HD_SIZE = 512;

    @Test
    void allTierAndPresetArmorTexturesAndLabPbrMapsAreValidHdRgba() throws IOException {
        BufferedImage canonicalArmor = loadImage("/assets/ironman/textures/models/armor/ironman_powered.png");
        assertEquals(ARMOR_HD_SIZE, canonicalArmor.getWidth());
        assertEquals(ARMOR_HD_SIZE, canonicalArmor.getHeight());
        assertTrue(canonicalArmor.getColorModel().hasAlpha(), "Armor atlas must preserve RGBA alpha");
        int expectedOpaqueCount = countOpaquePixels(canonicalArmor);
        assertTrue(expectedOpaqueCount >= 90_000, "Expected 2x HD armor UV coverage >= 90,000 pixels, got " + expectedOpaqueCount);

        for (IronManSuitTier tier : IronManSuitTier.values()) {
            String basePath = "/assets/ironman/" + tier.getArmorModelTexture().getPath();
            String glowPath = "/assets/ironman/" + tier.getArmorGlowTexture().getPath();
            assertHdArmorBundle(basePath, canonicalArmor, expectedOpaqueCount);
            BufferedImage glow = loadImage(glowPath);
            assertEquals(ARMOR_HD_SIZE, glow.getWidth(), "Glow width mismatch: " + glowPath);
            assertEquals(ARMOR_HD_SIZE, glow.getHeight(), "Glow height mismatch: " + glowPath);
            assertTrue(glow.getColorModel().hasAlpha(), "Glow must have RGBA alpha: " + glowPath);
            assertTrue(countOpaquePixels(glow) > 0, "Glow must contain emissive texels: " + glowPath);

            if (tier.supportsColorPresets()) {
                for (SuitColorPreset preset : SuitColorPreset.values()) {
                    if (preset == SuitColorPreset.CLASSIC) {
                        continue;
                    }
                    String finishPath = "/assets/ironman/textures/models/armor/ironman_"
                            + tier.getSerializedName() + "_" + preset.getId() + ".png";
                    assertHdArmorBundle(finishPath, canonicalArmor, expectedOpaqueCount);
                }
            }
        }

        for (String extraGlow : List.of(
                "/assets/ironman/textures/models/armor/ironman_war_machine_glow.png",
                "/assets/ironman/textures/models/armor/ironman_stealth_glow.png",
                "/assets/ironman/textures/models/armor/ironman_heartbreaker_glow.png",
                "/assets/ironman/textures/models/armor/ironman_hulkbuster_glow.png"
        )) {
            BufferedImage g = loadImage(extraGlow);
            assertEquals(ARMOR_HD_SIZE, g.getWidth());
            assertEquals(ARMOR_HD_SIZE, g.getHeight());
            assertTrue(g.getColorModel().hasAlpha());
        }
    }

    @Test
    void allAttachmentAtlasesAreValidHdRgbaWithLabPbrSiblings() throws IOException {
        for (String stem : List.of("nano_attachments", "heavy_attachments")) {
            String base = "/assets/ironman/textures/models/armor/" + stem + ".png";
            BufferedImage diff = loadImage(base);
            assertEquals(ATTACHMENT_HD_SIZE, diff.getWidth(), base);
            assertEquals(ATTACHMENT_HD_SIZE, diff.getHeight(), base);
            assertTrue(diff.getColorModel().hasAlpha(), base);
            int opaque = countOpaquePixels(diff);
            assertTrue(opaque > 5_000, "Attachment UV sheet too sparse: " + base);

            for (String suffix : List.of("_n.png", "_s.png", "_glow.png")) {
                String sib = "/assets/ironman/textures/models/armor/" + stem + suffix;
                BufferedImage img = loadImage(sib);
                assertEquals(ATTACHMENT_HD_SIZE, img.getWidth(), sib);
                assertEquals(ATTACHMENT_HD_SIZE, img.getHeight(), sib);
                assertTrue(img.getColorModel().hasAlpha(), sib);
            }
        }

        BufferedImage trans = loadImage("/assets/ironman/textures/models/armor/nano_attachments_translucent.png");
        assertEquals(ATTACHMENT_HD_SIZE, trans.getWidth());
        assertEquals(ATTACHMENT_HD_SIZE, trans.getHeight());
        assertTrue(trans.getColorModel().hasAlpha());
        assertTrue(countOpaquePixels(trans) > 1_000);
    }

    @Test
    void heroAndSuitItemIconsAreUpgradedHdRgba() throws IOException {
        for (String itemPath : List.of(
                "/assets/ironman/textures/item/arc_reactor.png",
                "/assets/ironman/textures/item/advanced_arc_reactor.png",
                "/assets/ironman/textures/item/mark_v_briefcase.png",
                "/assets/ironman/textures/item/suit_remote.png",
                "/assets/ironman/textures/item/tonys_wrench.png",
                "/assets/ironman/textures/item/nanotech_chestplate.png",
                "/assets/ironman/textures/item/hulkbuster_chestplate.png",
                "/assets/ironman/textures/item/war_machine_helmet.png",
                "/assets/ironman/textures/item/mark_ii_helmet.png",
                "/assets/ironman/textures/item/nano_attachment_nano_wings.png",
                "/assets/ironman/textures/item/heavy_attachment_wm_shoulder_minigun.png",
                "/assets/ironman/textures/item/manifested_aegis_shield.png",
                "/assets/ironman/textures/item/blueprint_nanotech.png"
        )) {
            BufferedImage icon = loadImage(itemPath);
            assertEquals(32, icon.getWidth(), "Expected 32x32 HD item sprite: " + itemPath);
            assertEquals(32, icon.getHeight(), "Expected 32x32 HD item sprite: " + itemPath);
            assertTrue(icon.getColorModel().hasAlpha(), itemPath);
        }
    }

    private static void assertHdArmorBundle(String diffusePath, BufferedImage canonical, int expectedOpaqueCount) throws IOException {
        BufferedImage diffuse = loadImage(diffusePath);
        assertEquals(ARMOR_HD_SIZE, diffuse.getWidth(), "Diffuse width mismatch: " + diffusePath);
        assertEquals(ARMOR_HD_SIZE, diffuse.getHeight(), "Diffuse height mismatch: " + diffusePath);
        assertTrue(diffuse.getColorModel().hasAlpha(), "Missing RGBA alpha: " + diffusePath);
        assertEquals(expectedOpaqueCount, countOpaquePixels(diffuse), "UV mask pixel count shifted (possible gutter bleed): " + diffusePath);
        assertSameAlphaMask(canonical, diffuse, diffusePath);

        String stem = diffusePath.substring(0, diffusePath.length() - 4);
        for (String pbrSuffix : List.of("_n.png", "_s.png")) {
            String pbrPath = stem + pbrSuffix;
            BufferedImage pbr = loadImage(pbrPath);
            assertEquals(ARMOR_HD_SIZE, pbr.getWidth(), pbrPath);
            assertEquals(ARMOR_HD_SIZE, pbr.getHeight(), pbrPath);
            assertTrue(pbr.getColorModel().hasAlpha(), pbrPath);
            assertSameAlphaMask(canonical, pbr, pbrPath);
        }
    }

    private static void assertSameAlphaMask(BufferedImage canonical, BufferedImage candidate, String path) {
        int w = canonical.getWidth();
        int h = canonical.getHeight();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean cOpaque = ((canonical.getRGB(x, y) >>> 24) & 0xFF) > 0;
                boolean kOpaque = ((candidate.getRGB(x, y) >>> 24) & 0xFF) > 0;
                if (cOpaque != kOpaque) {
                    fail("UV island mask mismatch at (" + x + "," + y + ") in " + path);
                }
            }
        }
    }

    private static int countOpaquePixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (((image.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                    count++;
                }
            }
        }
        return count;
    }

    private static BufferedImage loadImage(String classpathResource) throws IOException {
        try (InputStream in = Phase6AtlasAndAssetTest.class.getResourceAsStream(classpathResource)) {
            assertNotNull(in, "Missing texture resource on classpath: " + classpathResource);
            BufferedImage img = ImageIO.read(in);
            assertNotNull(img, "Unreadable PNG image: " + classpathResource);
            return img;
        }
    }
}
