---
name: mc-audit
description: Runs three adversarial Minecraft mod audits covering dedicated-server sidedness and optional-compat isolation, tick/render-loop performance and NBT persistence, and Mixin, config, and texture/asset integrity. Use before finalizing a feature. Do not run Gradle builds or tests (use mc-verify instead).
---

# Adversarial Minecraft Diff Audit

Inspect the current changes via `git diff` and `git diff --cached` if `.git/` exists; otherwise inspect all files created or modified during the current task explicitly (for example via recent `find src/ -mmin ...` and reading the edited files directly). Run all three passes independently and report concrete findings with `file:line` references. Do not modify files during the audit—output a numbered fix list or `PASS`.

## Pass 1: Dedicated-Server Sidedness & Optional-Compat Isolation Auditor
Check every added or modified Java file outside `com.stark.ironman.client` (and outside client-only `CreateCompatClient` / `compat/create/ponder/`):
- Flag any import from `net.minecraft.client.*`, `com.mojang.blaze3d.*`, `IronManClientConfig`, or client-only NeoForge events (`Render*Event`, `RegisterKeyMappingsEvent`, `ScreenEvent`).
- Flag lambdas or method references inside common classes that capture client-only classes (even behind `if (level.isClientSide)`—JVM class verification can still trigger `NoClassDefFoundError` unless isolated in a client-only helper).
- Flag any import of `com.simibubi.create.*`, `net.createmod.*`, `dev.engine_room.flywheel.*`, `mezz.jei.*`, or `com.tterrag.registrate.*` outside `compat/create/` and `compat/jei/`, or any unguarded call missing `IronManMod.isCreateLoaded()` / `ModList.get().isLoaded(...)`.
- Flag `playToServer` `CustomPacketPayload` handlers missing `context.enqueueWork(...)`, block reach/menu ownership verification, suit/tier/attachment validation, or server-side energy/cooldown checks.

## Pass 2: Tick-Loop, Render-Loop & Persistence Auditor
Check every `tick(...)`, event subscriber, and renderer (`client/render/`, `client/hud/`):
- Flag per-tick or per-frame heap allocations inside hot loops (`BlockPos` lists, `AABB` entity scans, Java streams, or `ResourceLocation.parse` / `IronManMod.id(...)` string building inside `tick` or `render` without caching/throttling such as `gameTime % 20 == 0`).
- Flag unguarded `level.getBlockState(pos)` / `level.getBlockEntity(pos)` calls across chunk boundaries without `level.isLoaded(pos)`.
- Verify every persisted `BlockEntity` field written in `saveAdditional(CompoundTag, HolderLookup.Provider)` is restored in `loadAdditional(...)` with matching keys, bounds safety, and `setChanged()` on mutation, and confirm `level.sendBlockUpdated(...)` / sync packets only fire on actual state change.
- Verify every `ModDataComponents` type has both `Codec` and `StreamCodec` if synced cleanly, and `ModAttachments` data round-trips safely.

## Pass 3: Mixin, Config & Visual Asset Integrity Auditor
Check Mixin classes (if any), configs, tags/capabilities, and updated assets:
- Reject any `@Overwrite`. Flag `@Redirect` where MixinExtras (`@WrapOperation`, `@ModifyExpressionValue`, `@WrapWithCondition`) or NeoForge events should be used. Verify client Mixins (if introduced) live strictly under `"client"` in `*.mixins.json`, never `"mixins"`, and check any edits to `src/main/resources/META-INF/accesstransformer.cfg`.
- Flag hardcoded numeric IDs, raw `instanceof` checks where tags/capabilities apply, non-namespaced registry keys (`ironman:...`), and gameplay balance constants that belong in `IronManConfig` / `IronManClientConfig`.
- Check modified or added Phase 6 textures (`src/main/resources/assets/ironman/textures/models/armor/`, `item/`, etc.): confirm real RGBA alpha channels (never opaque JPEGs), alignment within `IronManArmorModel` / `NanoArmorAttachmentModel` / `HeavyArmorAttachmentModel` UV islands, valid `_n` / `_s` / `_glow` LabPBR sibling paths, and valid `SuitColorPreset` finish paths across all supported tiers.

## Output Format
Return three headings (`Sidedness & Compat Isolation`, `Tick & Persistence`, `Mixin, Config & Assets`). For each:
- Write `PASS` if zero issues exist.
- Otherwise list findings as `[SEVERITY] path/File.ext:LINE — exact flaw and concrete fix`.
