# Minecraft Mod Architecture & Agent Rules

## Project Identity
- **Mod ID:** `ironman` (**Create: Stark Industries**)
- **Base Package:** `com.stark.ironman`
- **Target Stack:** Minecraft `1.21.1` | NeoForge `21.1.219` (ModDevGradle `2.0.148`) | Java `21` | Parchment `2024.11.17`
- **Optional Integrations:** Create `6.0.11` / Ponder `1.0.92` / Flywheel `1.0.7`, JEI `19.27.0.340`, CGS (`compileOnly` by default; Create runtime enabled via `-Penable_create_runtime=true`)

## Core Coding Invariants
- **Modern 1.21.1 APIs only:** Use `DeferredRegister` (`DeferredRegister.Blocks`, `DeferredRegister.Items`, `DeferredRegister.DataComponents`, `DeferredRegister.create(...)`) and `DeferredHolder` / `DeferredBlock` / `DeferredItem`. Never use legacy 1.20 `RegistryObject` or `ItemStack#getOrCreateTag()`.
- **Item & Entity Data:** Store item state in `ModDataComponents` (`DataComponentType` with `Codec` + `StreamCodec`), player/suit state in `ModAttachments` (`SuitStateAttachment`, `NanoStateAttachment`, `HeavyStateAttachment`, `CombatModeAttachment`), and block/item FE capabilities in `ModCapabilities` (`RegisterCapabilitiesEvent`).
- **Persistence Signatures:** `BlockEntity#saveAdditional` and `loadAdditional` MUST use the 1.21+ `(CompoundTag tag, HolderLookup.Provider registries)` signature, reuse existing helpers (`StationBlockEntityHelper`, `NotifyingEnergyStorage`), and call `setChanged()` whenever persistent state mutates.
- **Networking:** Register `CustomPacketPayload` handlers in `ModNetworking` (`RegisterPayloadHandlersEvent`). Every `playToServer` handler must run via `context.enqueueWork(...)` and re-validate player reach, open menu/dock ownership, equipped suit tier, energy balance, and cooldowns server-side.
- **Client & Optional-Compat Isolation:**
  - Never import `net.minecraft.client.*`, `com.mojang.blaze3d.*`, `Screen`, `PoseStack`, or `IronManClientConfig` inside common or server packages. Keep models, renderers, HUDs, screens, particles, audio, and keybinds under `client/` (`Dist.CLIENT`, wired from `IronManModClient`).
  - Optional mods (`create`, `ponder`, `flywheel`, `jei`, `cgs`) MUST NEVER be imported outside `compat/create/` (`CreateCompat`, `CreateCompatClient`, `compat/create/ponder/`) and `compat/jei/` (`IronManJeiPlugin`). Always guard optional calls with `IronManMod.isCreateLoaded()` or `ModList.get().isLoaded(...)` so standalone launches without Create/JEI never throw `NoClassDefFoundError`.
- **Assets, Templates & Datagen:** Currently, hand-authored resources (`assets/ironman/`, `data/ironman/`, `META-INF/accesstransformer.cfg`) live under `src/main/resources/`, while `neoforge.mods.toml` is generated from `src/main/templates/META-INF/neoforge.mods.toml`. Never hand-edit JSON files under `src/generated/resources/` when `datagen/` providers own them—update the DataProvider and run `./gradlew runData --console=plain --offline`.
- **Mixins & Access Transformers:** `@Overwrite` and fragile `@Redirect` are banned. Use NeoForge events, `IClientItemExtensions`, and `src/main/resources/META-INF/accesstransformer.cfg` first; when a Mixin is unavoidable, use MixinExtras (`@WrapOperation`, `@ModifyExpressionValue`, `@WrapWithCondition`) or `@Inject`.
- **Phase 6 Nano Banana & HD Texture Workflow:** Never apply direct diffusion edits over raw Minecraft UV atlases (seams shift and JPEGs lack alpha). Generate seamless `1024x1024` material swatches/concepts via `image-generator`, then bake RGBA `.png` textures cleanly inside exact `ModelPart` `texOffs` UV islands alongside LabPBR `_n` / `_s` / `_glow` maps using a deterministic Python UV baker, and validate coverage in JUnit.

## Team Roles & Operating Protocol
- **Director (Main Session / `/swarm` Coordinator):** Owns architecture, plans work slices from `docs/ROADMAP.md`, avoids overlapping file edits, delegates visual generation to `image-generator`, and gates completion on Reviewer (`mc-audit`) + Tester (`mc-verify`).
- **Scout (`mc-scout`, `.agents/agents/scout.md`):** Fast read-only codebase recon (`model: flash`, no shell). Invoke before editing unfamiliar registries, Create/Ponder compatibility, client render layers, or multi-file features.
- **Engineer(s) (Main Agent or `/swarm` workers `@core-logic`, `@client`, `@visual-assets`, `@compat-create`):** Implement modular changes following `.agents/rules/sidedness.md` and `.agents/rules/datagen.md`.
- **Reviewer (`mc-audit` skill):** Runs the 3-pass adversarial audit (Sidedness & Optional-Compat Isolation, Tick-Loop & Persistence, Mixin/Config/Asset Integrity) on all changed files before finalizing.
- **Tester / Verifier (`mc-verify` skill / `@verifier`):** Runs the deterministic 4-tier Gradle ladder (`compileJava`, optional `runData`, JUnit `test`, and `runGameTestServer` both standalone and with `-Penable_create_runtime=true`).
- **Single Gradle Owner & Clean Output:** Never run concurrent `./gradlew` processes. In `/swarm` runs, only `@verifier` invokes `./gradlew`. Always pass `--console=plain --offline` (unless intentionally refreshing remote dependencies).
- **Change Tracking Note:** This workspace may not have `.git` initialized; track created/modified files explicitly per task (or run `git diff` when `.git` exists) so `mc-audit` checks every changed file.
