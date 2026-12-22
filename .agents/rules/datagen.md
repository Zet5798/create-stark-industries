---
trigger: glob
globs: "**/src/generated/**, **/src/main/java/**/datagen/**/*.java, **/src/main/resources/assets/**, **/src/main/resources/data/**, **/src/main/templates/**"
description: "Protect generated resource directories while cleanly handling hand-authored ironman assets, recipes, Ponder schematics, and mod metadata templates."
---

# Datagen, Assets & Templates Rules

1. **Read-Only Generated Directory:** Treat `src/generated/resources/` (when present) as pure build output. Never create, edit, or patch JSON files inside `src/generated/resources/` manually.
2. **Provider-First vs. Current Hand-Authored Resources:**
   - Whenever Java providers exist under `datagen/`, declare generated blockstates, models, recipes, loot tables, tags, and lang entries in code rather than hand-editing generated outputs.
   - Currently, this repository stores hand-authored resources directly under `src/main/resources/assets/ironman/` (blockstates, models, textures, `ponder/*.nbt`, `sounds/`, `lang/en_us.json`) and `src/main/resources/data/ironman/` (recipes, loot tables, advancements, worldgen, tags, structures). Edit those source files intentionally when no DataProvider owns them.
3. **Metadata & Access Transformers:** Edit mod metadata in `src/main/templates/META-INF/neoforge.mods.toml` (expanded by Gradle `generateModMetadata`) and access wideners in `src/main/resources/META-INF/accesstransformer.cfg`. Do not place a duplicate `neoforge.mods.toml` inside `src/main/resources/META-INF/`.
4. **Asset Integrity & LabPBR Rules:** Keep armor/addon textures (`src/main/resources/assets/ironman/textures/models/armor/`, `item/`, etc.) as RGBA `.png` images matching exact model UV islands (zero gutter bleed), with valid LabPBR `_n` / `_s` / `_glow` siblings when shader maps are added.
5. **Mandatory Verification After Resource/Datagen Edits:**
   - If `datagen/` changed: run `./gradlew runData --console=plain --offline` and verify generated outputs cleanly (`git status` when `.git` exists, or inspect updated files).
   - If recipes, Ponder schematics/lang, textures, or `SuitColorPreset` finishes changed: run `./gradlew test --console=plain --offline` (executes `PonderAndJeiAssetsTest`, `ThrusterColorsTest`, `SuitCustomizationTest`, etc.) plus `./gradlew processResources --console=plain --offline`.
