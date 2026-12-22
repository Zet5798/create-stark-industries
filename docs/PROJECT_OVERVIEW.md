# Project Overview — Create: Stark Industries

**Create: Stark Industries** (`ironman`) is a **Minecraft 1.21.1 / NeoForge** technological powered exoskeleton mod requiring **Create 6.0.x** and **Create: Dreams n' Desires (`dndesires`)**, with optional **JEI**, **Curios API (`curios`)**, and **Create: Gunsmithing (`cgs`)** bridges.

## Project Identity & Runtime Environment

| Property | Value | Source |
|---|---|---|
| Mod ID | `ironman` | [gradle.properties](../gradle.properties) |
| Display Name | `Create: Stark Industries` | [gradle.properties](../gradle.properties) |
| Current Version | `1.0.0` | [gradle.properties](../gradle.properties) |
| License | `MIT` | [LICENSE](../LICENSE) |
| Minecraft / NeoForge | `1.21.1` / `[21.1.0,)` (built on `21.1.219`) | [gradle.properties](../gradle.properties), [neoforge.mods.toml](../src/main/templates/META-INF/neoforge.mods.toml) |
| Java / Mappings | Java `21` / Parchment `1.21.1-2024.11.17` | [build.gradle](../build.gradle), [gradle.properties](../gradle.properties) |
| Required Create | `[6.0.0,)` (tested on `6.0.11-346`, Flywheel `1.0.7`, Ponder `1.0.92`) | [gradle.properties](../gradle.properties), [neoforge.mods.toml](../src/main/templates/META-INF/neoforge.mods.toml) |
| Required DnDesires | `[2.0.0,)` (`dndesires`, hydraulic compacting recipes) | [neoforge.mods.toml](../src/main/templates/META-INF/neoforge.mods.toml) |
| Optional JEI | `[19.0.0,)` client-side (`19.27.0.340` API) | [gradle.properties](../gradle.properties), [neoforge.mods.toml](../src/main/templates/META-INF/neoforge.mods.toml) |
| Optional Curios | `[9.0.0,)` (`9.5.1+1.21.1` API) | [gradle.properties](../gradle.properties), [neoforge.mods.toml](../src/main/templates/META-INF/neoforge.mods.toml) |
| Optional CGS | `cgs` (runtime bridge via `ModList.get().isLoaded("cgs")`) | [CgsAmmoHelper.java](../src/main/java/com/stark/ironman/suit/heavy/CgsAmmoHelper.java), [neoforge.mods.toml](../src/main/templates/META-INF/neoforge.mods.toml) |

## Repository & Package Architecture

All mod sources live under `src/main/java/com/stark/ironman/`:

| Package | Responsibility |
|---|---|
| `block/` & `block/entity/` | Core workstations (`ChargingStation`, `ArmorStation`, `ArcReactorStation`, `SuitAssemblyStation`, `EnergyStorageBlock`) plus shared drop/sync helper (`StationBlockEntityHelper`). |
| `client/` | Client lifecycle (`IronManModClient`), 1st/3rd-person render hooks (`IronManClientEvents`, `NanoClientEvents`, `HeavyClientEvents`, `CombatModeClientEvents`), keybinds (`ModKeybinds`, `NanoKeybinds`, `HeavyKeybinds`), HUD overlays, custom 3D models (`IronManArmorModel`, `NanoArmorAttachmentModel`, `HeavyArmorAttachmentModel`), world VFX renderers, screens, particles, and J.A.R.V.I.S. / thruster audio. |
| `compat/create/` | Isolated Create `6.0.x` registration (`CreateCompat`), `KineticDynamo`, 9 `StarkCreateMachines`, 4 `GoldTitaniumEncasedBlocks`, `CreateGoggleWorkstations` (`IHaveGoggleInformation`), `CreateTonysWrenchItem`, `ponder/` scenes & schematics, and Create GameTests (`CreateGameTestHelper`). |
| `compat/jei/` | Optional `IronManJeiPlugin`, recipe builder (`IronManJeiRecipes`), and 4 custom JEI recipe categories + item info pages. |
| `config/` | Common/server balancing (`IronManConfig`) covering all 8 tiers, Nanotech/Heavy multipliers, grief toggles, assembly multipliers, Create FE/RPM & SU scale, and CGS ammo policy, plus client HUD/J.A.R.V.I.S. config (`IronManClientConfig`). |
| `energy/` | Suit Forge Energy storage (`SuitItemEnergyStorage`, `SuitEnergyHelper`) and block energy caching (`NotifyingEnergyStorage`, `AdjacentEnergyCaches`). |
| `entity/` | Custom entities: `RepulsorBlastEntity`, `NanoHookEntity`, `NanoCannonShellEntity`, `HeavyMicroMissileEntity`, `VeronicaPodEntity`, plus shared `ProjectileCombatHelper`. |
| `event/` | Server armor protection/bonus events (`IronManArmorEvents`) and flight/sync lifecycle (`IronManFlightEvents`). |
| `gametest/` | 38 `@GameTest` scenarios spanning `IronManMilestone1Tests` through `IronManMilestone8Tests`. |
| `item/` & `item/armor/` | Armor generations (`IronManSuitTier`, `IronManArmorItem`, `IronManSuitHelper`), reactors, modules, upgrade chips, blueprints, `SuitBriefcaseItem`, `SuitRemoteItem`, `TonysWrenchItem`/`TonysWrenchHelper`, and Combat Mode `ManifestedWeaponItem` / `ManifestedShieldItem`. |
| `menu/` | Container menus (`ChargingStationMenu`, `ArmorStationMenu`, `ArcReactorStationMenu`, `SuitAssemblyStationMenu`) + shared slot/quick-move helper (`StationMenuHelper`). |
| `network/` | `ModNetworking` and 15 custom NeoForge payloads (`playToServer` / `playToClient`). |
| `registry/` | Deferred registers: `ModBlocks`, `ModBlockEntities`, `ModItems`, `ModArmorMaterials`, `ModEntities`, `ModMenus`, `ModAttachments`, `ModDataComponents`, `ModCapabilities`, `ModCreativeTabs`, `ModSounds`. |
| `suit/` | Suit assembly (`SuitAssemblyRecipes`), flight physics (`SuitFlightController`), core weapons/targeting (`SuitCombatController`, `SuitTargetingHelper`), briefcase & Veronica dispatch (`SuitDispatchHelper`), customization (`SuitCustomizationHelper`), J.A.R.V.I.S. voice & `/ironman` commands (`JarvisVoiceController`, `IronManCommands`), Combat Mode (`combatmode/`), Nanotech (`nano/`), and War Machine / Hulkbuster (`heavy/`). |

## Core Technical Foundations

### Registry & Data Overview
- **Core Blocks (`ModBlocks`):** 21 blocks (5 ores + 5 deepslate ores for Titanium, Energy Crystal, Cobalt, Lithium, Tungsten; storage/casing blocks; 4 workstations + `EnergyStorageBlock`).
- **Optional Create Blocks (`CreateCompat`):** 15 blocks (`kinetic_dynamo`, 4 `gold_titanium_encased_*` blocks, 9 `stark_*` machines + `stark_crushing_wheel_controller`).
- **DataComponents (`ModDataComponents`):** 15 persisted & synced components (`energy`, `arc_reactor_tier`, `capacity_upgrades`, `output_upgrades`, `helmet_open`, `night_vision_enabled`, `suit_color`, `helmet_style`, `hud_compact`, `suit_upgrades`, `nano_attachments`, `heavy_attachments`, `manifested_attachment`, `briefcase_suit`, `linked_dock`).
- **Attachments (`ModAttachments`):** `SUIT_STATE`, `NANO_STATE`, `HEAVY_STATE` (`copyOnDeath()`), and `COMBAT_MODE` (session-scoped).
- **Network Protocol (`ModNetworking` v1):** 15 payloads handling movement inputs, discrete actions, Combat Mode holster/sync, Nanotech/Heavy attachment selection & VFX, Unibeam/Ground Pound beams, and J.A.R.V.I.S. audio events.
- **Recipes & Loot (`src/main/resources/data/ironman/`):** 270 recipe JSONs (including 122 standalone top-level recipes and 145 Create compatibility recipes), 35 block loot tables, and 5 exploration discovery chest loot tables (`discovery_early`, `discovery_maritime`, `discovery_temple`, `discovery_nether`, `discovery_apex`).

## Default Controls

| Default Key | Binding Key | Function |
|---|---|---|
| `V` | `key.ironman.toggle_flight` | Toggle thruster flight |
| `H` | `key.ironman.toggle_hover` | Toggle hover stabilization |
| `B` | `key.ironman.cycle_speed` | Cycle flight speed (`PRECISION` / `CRUISE` / `SUPERSONIC`) |
| `G` | `key.ironman.fire_repulsor` | Fire Repulsor (or bound primary weapon) |
| `U` | `key.ironman.activate_unibeam` | Fire chest Unibeam |
| `X` | `key.ironman.ground_pound` | Aerial Ground Pound / Seismic slam |
| `N` | `key.ironman.toggle_hud` | Toggle helmet HUD overlay |
| `M` | `key.ironman.toggle_visor` | Toggle animated helmet faceplate |
| `T` | `key.ironman.lock_target` | Lock / clear hostile HUD target |
| `Y` | `key.ironman.cycle_weapon` | Cycle primary suit weapon mode |
| `K` | `key.ironman.call_suit` | Deploy Mark V Briefcase or trigger Suit Remote call |
| `O` | `key.ironman.toggle_jarvis` | Toggle J.A.R.V.I.S. AI on/off for the local player (also `/ironman jarvis`) |
| `R` (Hold) | `key.ironman.suit_wheel` | Open the Stark Radial Quick-Action Wheel |
| `Z` | `key.ironman.use_nano_attachment` | Activate / toggle selected Nano or Heavy attachment (`Sneak+Z` retracts Combat Mode or toggles War Machine Auto-Turret) |
| `J` | `key.ironman.toggle_auto_turret` | Toggle War Machine Shoulder Auto-Turret |
| `Left Alt + Scroll` | *(client event)* | Quick-swap unlocked Nano or installed Heavy attachments |
| `Q` (Drop) | *(Combat Mode intercept)* | Holsters active Combat Mode projection cleanly instead of dropping |

## Build & Verification Commands

```bash
# Compile, run all JUnit unit tests (24 tests), and build the release JAR
./gradlew clean test jar --offline

# Run all 38 NeoForge GameTests in standalone mode (without Create)
./gradlew runGameTestServer --offline

# Run all 38 NeoForge GameTests with Create 6.0.11 runtime active
./gradlew runGameTestServer -Penable_create_runtime=true --offline
```

## Documentation Index

- [Suit Systems & Progression](SUIT_SYSTEMS_AND_PROGRESSION.md) — 8 suit tiers, stations, Combat Mode, Nanotech & Heavy attachments, Veronica & Briefcase systems.
- [Create & Modpack Integration](CREATE_AND_MODPACK_INTEGRATION.md) — Kinetic Dynamo, Stark machines, renewable material factory routes, Ponder, JEI, Wrench & CGS integrations.
- [Recipe Progression Reference](RECIPE_PROGRESSION.md) — Progression DAG summary from ores/blueprints to Nanotech.
- [Future Development Roadmap](ROADMAP.md) — Planned Create integration upgrades, 8-suit role rework, Hall of Armor & 3D holograms, J.A.R.V.I.S. toggles, and modpack configs.
- [Engineering Changelog & Roadmap](ENGINEERING_CHANGELOG_AND_ROADMAP.md) — Detailed record of completed fixes, test verification status, and roadmap summary.
- [Modrinth Release Copy](MODRINTH.md) — Ready-to-publish Modrinth description, dependencies table, and controls overview.
