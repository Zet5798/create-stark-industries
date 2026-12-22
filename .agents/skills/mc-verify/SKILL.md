---
name: mc-verify
description: Runs the deterministic 4-tier Gradle compile, datagen, JUnit, and headless GameTest verification ladder (standalone and Create runtime) for the ironman mod. Use after Java, asset, or datagen edits. Do not use for markdown-only edits.
---

# Minecraft Mod Verification Protocol

Execute only the tiers required by the files changed, in order. Always pass `--console=plain --offline` (omit `--offline` only when intentionally updating dependencies). Stop immediately on the first non-zero exit code, diagnose the root cause from the stack trace, apply the fix, and re-run from the failed tier.

## Decision Tree
- **Java logic / registration / networking / suit mechanics changed:** Run Tier 1 -> Tier 3 -> Tier 4 (standalone, plus Create runtime if shared stations, energy, recipes, or capabilities changed).
- **Optional compat (`compat/create/` or `compat/jei/`) changed:** Run Tier 1 -> Tier 3 -> Tier 4 **both** standalone and with `-Penable_create_runtime=true` to verify zero missing-class crashes without Create AND full behavior with Create loaded.
- **Client-only renderer / model / HUD / VFX changed:** Run Tier 1 -> Tier 3 -> `./gradlew processResources --console=plain --offline` (note: headless `runGameTestServer` does not execute client-only render paths).
- **Textures, Ponder `.nbt`, lang keys, or JSON assets changed:** Run Tier 3 (`PonderAndJeiAssetsTest`, `ThrusterColorsTest`, `SuitCustomizationTest`, atlas tests) -> `./gradlew processResources --console=plain --offline` -> Tier 4 (if recipes, tags, or loot changed).
- **Datagen provider changed (if `datagen/` exists):** Run Tier 1 -> Tier 2 -> Tier 3 -> Tier 4.
- **Pure math / helper / Codec / Config unit changed:** Run Tier 1 -> Tier 3.

## Verification Ladder

### Tier 1: Fast Compile Gate
```bash
./gradlew compileJava --console=plain --offline
```
Catches missing imports, wrong NeoForge 1.21.1 signatures, generics issues, and optional-compat boundary leaks in seconds.

### Tier 2: Deterministic Datagen (only when `datagen/` changed)
```bash
./gradlew runData --console=plain --offline
```
Verify no missing texture references or provider exceptions. Inspect outputs under `src/generated/resources/` (`git status` if `.git` is present, or updated directory contents).

### Tier 3: JUnit Logic & Asset Integrity Suite
```bash
./gradlew test --console=plain --offline
```
Covers suit stats, energy math, config bounds, flight state, attachment enums, Ponder `.nbt` schematics, JEI coverage, thruster colors, and texture/finish validators without booting full Minecraft.

### Tier 4: Headless In-World GameTests (Standalone + Optional Create Runtime)
Run standalone NeoForge first:
```bash
./gradlew runGameTestServer --console=plain --offline
```
Whenever `compat/create/`, `IronManMod`, `ModCapabilities`, stations, or automation recipes changed, also run with Create + Flywheel + Ponder active:
```bash
./gradlew runGameTestServer -Penable_create_runtime=true --console=plain --offline
```
If the feature introduces new in-world server behavior and no `@GameTest` exists under `src/main/java/com/stark/ironman/gametest/` yet, add a focused `@GameTest` before running Tier 4.

## Failure & Process Handling
- **Single Gradle Owner:** Never run two `./gradlew` processes concurrently (avoids lock contention).
- **Timeout Patience:** Tier 4 (`runGameTestServer`) may spend extra time flushing `run/world` chunk files during clean server exit; wait for completion rather than killing a healthy shutdown.
- **Zero Test Dilution:** Never silence failing tests by weakening assertions or skipping required tiers.
