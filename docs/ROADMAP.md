# Development Roadmap — Create: Stark Industries

This roadmap outlines the next evolution of **Create: Stark Industries** (`ironman`) to make the mod **deeper and more tactile like Create**, give **every one of the 8 armor generations a distinct tactical reason to exist**, deliver **show-stopping 3D holograms and Hall of Armor displays**, add **in-game J.A.R.V.I.S. controls and player preferences**, and give **modpack authors comprehensive balancing tools**.

---

## Vision & Design Pillars

1. **Create-Native Engineering (Not Just FE + Crafting Recipes):** Workstations should look, spin, link, display, and automate like native Create contraptions — using shafts, Mechanical Arms, Deployers, Engineer's Goggles, Display Boards, fluid pipes, and moving Contraptions/Trains.
2. **Meaningful Suit Identities ("Keep a Hall of Armor"):** Replace the pure linear stat ladder (where `nanotech` obsoletes all 7 earlier suits) with distinct roles, handling profiles, and tactical trade-offs so players maintain specialized suits for flight speed, stealth/travel, Create building, ballistic suppression, and heavy boss/excavation duty.
3. **Showcase-Grade Visuals & Holograms:** Upgrade station item-icon spinners into full-scale 3D articulated armor gantries, translucent holographic assembly blueprints, live 3D customization previews, and world-space tactical projections.
4. **Effortless Player Control & J.A.R.V.I.S. Customization:** Give every player instant in-game toggles for J.A.R.V.I.S. voice/subtitles, HUD layout, and a unified radial wheel instead of requiring config file edits or memorizing 13+ separate hotkeys.
5. **First-Class Modpack Configurability:** Expose all 8 tiers, attachments, Create stress/output ratios, grief controls, and recipe/progression overrides cleanly through NeoForge server/client configs and datapacks.

---

## Phase 1 — Player Controls, J.A.R.V.I.S. Toggle & Modpack Config Overhaul

High-impact quality-of-life and pack-integration upgrades that immediately improve everyday play and modpack compatibility.

### 1.1 In-Game J.A.R.V.I.S. Controls & Subtitle System *(Implemented in P0)*
- ✅ **Per-Player Instant Toggle:** Added `jarvisEnabled` on `SuitStateAttachment`, keybind `O` (`key.ironman.toggle_jarvis`), `SuitActionPayload.ACTION_TOGGLE_JARVIS`, top-right `J.A.R.V.I.S.: ON/OFF` toggle tab in `ChargingStationScreen` and `ArmorStationScreen`, and `/ironman jarvis [on|off|toggle|status]` (`IronManCommands`).
- ✅ **Granular Client Audio & Alert Channels (`IronManClientConfig` / `ironman-client.toml`):** Added master client voice toggle, volume slider (`0.0–1.0`), and individual channel toggles for Suit Boot Greetings, Combat & Attachment Callouts, Low-Power Warnings, and Easter Eggs.
- ✅ **Visual J.A.R.V.I.S. Visor Subtitles:** Added translucent fading HUD subtitle ticker in `IronManHudOverlay` reusing localized `subtitles.ironman.jarvis_*` lines.

### 1.2 Comprehensive Modpack & Server Settings (`IronManConfig` + `IronManClientConfig`) *(Implemented in P0)*
- ✅ **Full Per-Tier Balancing Matrix (All 8 Suits):** Exposed chestplate max FE (`markIiMaxEnergy`, `markVMaxEnergy`, `warMachineMaxEnergy`, `hulkbusterMaxEnergy`, `nanotechMaxEnergy` alongside existing tiers) plus `[tiers.<tier>]` multipliers (`flightSpeedMultiplier`, `flightEnergyMultiplier`, `weaponDamageScale`) across all 8 `IronManSuitTier` entries.
- ✅ **Nanotech & Heavy Ordnance Tuning + Grief Protection:** Added global damage/energy/cooldown multipliers for Nanotech & Heavy systems, grief toggles (`allowJackhammerBlockBreaking`, `allowSonicCannonBlockBreaking`, `allowSeismicSurfaceCracking`), and `cgsAmmoMode` (`REQUIRE_WHEN_LOADED`, `PREFER_WITH_FE_FALLBACK`, `FE_ONLY`).
- ✅ **Workstation & Create Balance Knobs:** Added `assemblyEnergyMultiplier`, `assemblyFailureChanceMultiplier`, `allowAutomatedRedstoneAssembly`, `chargingStationTransferRate`, `chargingStationWirelessRadius`, `kineticDynamoFePerRpm`, `kineticDynamoStressImpact`, and `starkMachineStressScale`.
- ✅ **Client Visual & Audio Preferences (`IronManClientConfig`):** Exposed HUD opacity, horizontal/vertical margins, thruster sound/particle toggles, and J.A.R.V.I.S. subtitle settings.
- **Remaining Future Config Work:** Per-module individual override maps and NeoForge DataMap / datapack overrides for armor defense/toughness and custom assembly recipes (tracked in Phase 5.2).

---

## Phase 2 — Suit Generation Rework ("Give Every Suit a Reason to Wear") *(Completed)*

All 8 suit tiers now carry distinct tactical roles and trade-offs across `IronManSuitTier`, `IronManArmorEvents`, `SuitFlightController`, `SuitCombatController`, and `CreateCompat`:

| Suit Generation | Target Identity / Niche | Key Signature Mechanics & Trade-Offs |
|---|---|---|
| **Mark I (`prototype`)** | **Early Industrial Steam/Scrap Rig** | ✅ **Implemented:** Full-set (`4/4`) `+25%` block breaking speed and `-45%` blast/fire damage, heavy, no sustained flight, and **Coal/FE Flamethrower Burst** (`G`, `ItemTags.COALS` or `1,200 FE` fallback, block-occluded `7.5m` cone, zero fire blocks placed, HUD cooldown/ready readout). |
| **Mark II (`mark_ii`)** | **High-Altitude Speed Interceptor** | ✅ **Implemented:** Fastest raw flight speed (`1.40x` vs `1.35x` Nanotech) paired with real **High-Altitude Icing** above `Y=185` (drag + freeze ticks). |
| **Mark III (`powered`)** | **Dependable All-Rounder & Customizer** | ✅ **Implemented:** Thermal-insulated Gold-Titanium frame (immune to high-altitude icing) + broad `SuitColorPreset` support. |
| **Mark V (`mark_v`)** | **Rapid-Deploy Travel & Infiltration Suit** | ✅ **Implemented:** `SuitBriefcaseItem` portability + full-set (`4/4`) stealth visibility reduction (`0.62x`) and `0.75x` flight FE drain. |
| **Mark XLVI (`advanced`)** | **Precision Tactical & Engineer's Visor** | ✅ **Implemented:** Twin-lock secondary Repulsor micro-bolt on locked targets, surgical Unibeam (`-25%` FE, `-35%` cooldown), and native closed-visor Create `GogglesItem` integration. |
| **War Machine (`war_machine`)** | **Ballistic Suppression & Area Defense** | ✅ **Implemented:** `+25%` anti-armor damage against armored targets, splash Repulsors, Shoulder Minigun + Auto-Turret, Missile Pods, Sonic Cannon, Tasers, and `cgs` ammo economy. |
| **Hulkbuster (`hulkbuster`)** | **Heavy Siege Mech & Tunnel Bore** | ✅ **Implemented:** `~3.1m` scale, `+6` HP, `+4` ATK, fire/lava immunity (full energized set), `1.0` knockback resistance, `3x3` Jackhammer Arm, Missile Pods, and Seismic Stomp. |
| **Mark L (`nanotech`)** | **Adaptive Morph Specialist** | ✅ **Implemented:** `9` Nanotech chips, Combat Mode arm/shield morphs, and self-repair, balanced by specialized roles on earlier/Stage 3 suits. |

---

## Phase 3 — Impressive Visuals: Hall of Armor, 3D Holograms & Immersion *(Completed)*

All workstation showcases, 3D holograms, first-person suit legs, and supersonic/weapon VFX upgrades are now complete:

### 3.1 Hall of Armor 3D Showcase & Animated Docking (`ChargingStation`) *(Implemented)*
- ✅ **Full 3D Articulated Armor Display *(Implemented in P1)*:** `ChargingStationRenderer` + `SuitShowcaseRendererHelper` render the docked 4-piece suit standing upright on the pad (`IronManArmorModel` + emissive glow, `SuitColorPreset`, `HelmetStyle`, visor state, Hulkbuster scaling) with rotating holographic base & scan rings.
- ✅ **Quick Suit-Up *(Implemented in P1)*:** `Sneak + Right-Click` on `ChargingStationBlock` swaps your worn suit with the docked suit in one click.
- ✅ **Mechanical Gantry & Glass Showcase Framing *(Implemented in Phase 3)*:** Articulated side gantry rails/clamps slide inward dynamically when docking/charging, and `ChargingStationBlockEntity` supports a persisted **Glass Showcase Pod** mode toggled in `ChargingStationScreen` or by clicking with Glass/Panes.

### 3.2 3D Holograms (Workstations, Tactical Projections & Veronica) *(Implemented)*
- ✅ **`SuitAssemblyStationRenderer` Assembly Hologram *(Implemented in P1)*:** Projects translucent 3D armor holograms (cyan when Blueprint-calibrated, amber on unassisted risk, red when low FE) with rotating rings above the assembly bed.
- ✅ **`ArmorStationScreen` & `ArmorStationRenderer` Live 3D Hologram *(Implemented in P1)*:** `ArmorStationRenderer` renders the 3D armor piece above the workbench, and `ArmorStationScreen` provides a live mouse-drag rotatable 3D hologram viewport.
- ✅ **Veronica Orbital Drop Target Hologram & Stark Holo-Table *(Implemented in Phase 3)*:** Synced double-precision drop-zone lock reticles & descent rails render below descending `VeronicaPodEntity` drops (`SuitWorldVfxRenderer`), alongside the new craftable `holo_table` block projecting `3D Suit CAD Blueprints`, `24m Tactical Threat Radar`, and `Arc Core Diagnostics`.

### 3.3 First-Person Immersion & Radial Suit Wheel *(Implemented)*
- ~~**Native First-Person Suit Legs *(Removed)*:**~~ First-person lower-body leg rendering and its `enableFirstPersonSuitLegs` config toggle were removed per design preference.
- ✅ **Unified Radial Quick-Action Wheel *(Implemented in P1)*:** Hold `R` (`ModKeybinds.SUIT_WHEEL` -> `SuitRadialWheelScreen`) to toggle flight, hover, speed tier, visor, HUD, J.A.R.V.I.S., Combat Mode holster, suit call, and Nanotech/Heavy attachments.
- ✅ **Supersonic & Impact Polish *(Implemented in Phase 3)*:** Added Prandtl-Glauert Mach shock-cone visuals at `SPEED_SUPERSONIC`, animated 8-tick gauntlet/reactor capacitor build-up before Unibeam discharge, and dynamic thruster trail colors tied to `SuitColorPreset` & tier (`ThrusterColors`).

---

## Phase 4 — Deeper Create 6.0.x Integration ("Feel Unmistakably Like Create")

Currently, `compat/create/` provides `KineticDynamoBlock` (`4.0 SU` -> `rpm * 8 FE/t`), `9` lower-SU Stark machine variants, `4` Gold-Titanium encased blocks, `145` Create recipes, `6` Ponder scenes, and `CreateTonysWrenchItem`. Meanwhile, `ModCapabilities.StationAutomationItemHandler` exposes station slots for funnels/arms, yet `SuitAssemblyStationBlockEntity` only runs when clicking the GUI button.

### 4.1 Direct Kinetic Drive & Hands-Free Create Assembly Lines *(Implemented in P2)*
- ✅ **Direct Shaft / Cogwheel Coupling on Stark Stations:** `ChargingStationGoggleBE`, `SuitAssemblyStationGoggleBE`, and `ArcReactorStationGoggleBE` accept direct Create rotational input from shafts/cogs coupled to their bottom (`DOWN`) or rear (`FACING.getOpposite()`) face, converting RPM into station FE without cable clutter.
- ✅ **Automated `SuitAssemblyStation` Execution *(Implemented in P0)*:** Added rising-edge redstone triggers, `FakePlayer` (Create Deployer) right-click execution, and comparator analog output signals (`0` / `3` / `7` / `15`) to `SuitAssemblyStationBlock` / `SuitAssemblyStationBlockEntity`.
- ✅ **Mechanical Arm Station Targets (`CreateArmInteractionPoints`):** Registered custom `ArmInteractionPointType` entries in `CreateRegistries.ARM_INTERACTION_POINT_TYPE` for `SuitAssemblyStation`, `ArcReactorStation`, and `ChargingStation` so Mechanical Arms & Stark Mechanical Arms feed components and extract completed outputs directly.

### 4.2 Engineer's Goggles, Display Links & Fluid Cooling *(Implemented in P2)*
- ✅ **Full `IHaveGoggleInformation` Coverage *(Implemented in P0)*:** Added isolated Create-only `CreateGoggleWorkstations` subclasses for `ChargingStation`, `EnergyStorageBlock`, `ArcReactorStation`, `SuitAssemblyStation`, and `ArmorStation` with client-synced FE, generation, synthesis progress, kinetic shaft drive, coolant, and calibration telemetry.
- ✅ **Integrated Helmet Goggle Telemetry *(Implemented in P1)*:** Wearing a closed Stage 3+ Iron Man helmet (`hasEnhancedTargeting()`) natively activates Create's `GogglesItem.isWearingGoggles` predicate so Engineer's Goggle overlays appear through the visor without swapping helmets.
- ✅ **Create Display Link & Nixie/Board Sources (`CreateDisplaySources`):** Registered `charging_status`, `energy_buffer`, `reactor_synthesis`, and `suit_assembly_status` in `CreateRegistries.DISPLAY_SOURCE` (`DisplaySource.BY_BLOCK`), feeding Display Boards and Nixie Tubes live telemetry.
- ✅ **Fluid Cooling Loops (`Capabilities.FluidHandler.BLOCK`):** Added `4,000 mB` water-coolant reservoirs to `ArcReactorStationBlockEntity` (`2x` synthesis speed at `5 mB/t`) and `ChargingStationBlockEntity` (`+50%` charge throughput at `2 mB/t`), fillable via `Gold-Titanium Encased Pipe` + `Stark Pump` or Water Buckets.

### 4.3 Contraptions, Trains & Expanded Ponder Library *(Implemented in P2 & P2.1)*
- ✅ **Create Contraption & Train Permission:** Registered `BlockMovementChecks.registerMovementAllowedCheck` returning `CheckResult.SUCCESS` for all 5 workstations and `KineticDynamo`.
- ✅ **Complete 10-Storyboard Ponder Library & Machine-Specific Tutorials *(P2.1)*:** Rebuilt all 6 original `.nbt` schematics (`kinetic_dynamo`, `charging_station`, `arc_reactor_station`, `suit_assembly_station`, `sequenced_assembly`, `armor_station`), added 4 dedicated schematics (`robotic_gantry`, `fluid_cooling`, `stark_processing`, `stark_automation_tools`), bound every Stark Create machine to its own tailored scene (`IronManPonderPlugin`), aligned all `en_us.json` keys 1:1 with `IronManPonderScenes.java`, and verified all schematics against live Create 6.0.11 blockstate definitions.

---

## Phase 2.1 — Ponder Audit & Scene Overhaul *(Completed)*

Detailed audit of all 6 `.nbt` schematics (`src/main/resources/assets/ironman/ponder/*.nbt`), `en_us.json`, and `IronManPonderScenes.java` uncovered structural, kinetic, orientation, showcase, per-machine binding, and localization mistakes across all scenes:

### Audited & Fixed Issues
1. **Workstations & Chests Facing Backwards (`facing=north` Away From Camera):**
   - ✅ Rebuilt schematics so every `charging_station`, `armor_station`, `arc_reactor_station`, `suit_assembly_station`, `energy_storage_block`, and `minecraft:chest` faces `south` (`+Z`) toward the viewer camera.
2. **Partial / Missing 3D Hall of Armor & Hologram Showcases:**
   - ✅ `kineticDynamo` and `chargingStation` now populate full `4/4` armor sets (`HEAD`, `CHEST`, `LEGS`, `FEET`) for full standing Hall of Armor displays.
   - ✅ `suitAssemblyStation` populates base + Core + Plating + Tech components alongside the Blueprint to project P1 amber/cyan translucent 3D holograms.
   - ✅ `armorStation` populates Depot upgrade modules, neighboring Charging Station armor, and live `SuitColorPreset` cycling (`ORIGINAL` -> `STEALTH_DARK` -> `GOLD_PLATE`) on the 3D workbench piece.
3. **Disconnected Kinetic Trains & Duplicate `layer(0)` Selections:**
   - ✅ Removed all `Y=0` floor cogwheel blocks from `layer(0)` and connected every spinning kinetic train to a real `create:creative_motor` source on `Y >= 1`.
4. **False Props, Missing Deployer Step 3 & Shared Machine Scenes:**
   - ✅ Replaced disconnected chests with real `create:brass_funnel` / `create:brass_belt_funnel` extraction, expanded `sequenced_assembly.nbt` to `3` Stark Deployers + `1` Stark Press matching `upgrade_powered_chestplate.json`, and split Stark processing/tool machines (`stark_crushing_wheel`, `stark_millstone`, `stark_mixer`, `stark_press`, `stark_drill`, `stark_saw`, `gold_titanium_*`) into dedicated `stark_processing.nbt` and `stark_automation_tools.nbt` scenes instead of sharing `suit_assembly_station.nbt`.
5. **Missing Ponder Localization Keys & Dedicated P2 Schematics:**
   - ✅ Added all 10 `ironman.ponder.<scene>.header` and `.text_1..text_N` keys to `en_us.json` (fixing missing Ponder text in non-editing gameplay), authored `robotic_gantry.nbt` and `fluid_cooling.nbt`, and expanded `PonderAndJeiAssetsTest` + `CreateGameTestHelper.verifyPonderSchematicsLoad` to enforce schematic + blockstate + `en_us.json` parity.

---

## Phase 5 — Hangar Ecosystem, Datapack Extensibility & Engineering QA

### 5.1 Multi-Dock Hangar & House Party Protocol *(Completed)*
- ✅ **Multi-Slot `SuitRemoteItem` Selector:** Added `LinkedHangarComponent` (`MAX_DOCKS = 8`, backwards-compatible with legacy `LINKED_DOCK`), `OpenHangarScreenPayload` + `HangarActionPayload`, and `HangarRemoteScreen` (plus radial-wheel `"Hangar"` shortcut) for selecting, renaming, removing, and summoning named Charging Station docks.
- ✅ **House Party Protocol (Endgame Autonomous Suits):** Added `HousePartyController`, `HousePartySentryEntity`, `HousePartySentryRenderer`, `JarvisVoiceController#onHousePartyDeployed`, and `[houseParty]` config knobs (`enableHouseParty`, `housePartyMaxSuits`, `housePartyDurationTicks`, `housePartyEnergyCost`, `housePartyCooldownTicks`) launching energized Stage 2+ suits as hovering repulsor sentries with zero-loss return to dock.

### 5.2 Data-Driven Recipes, DataMaps & Modpack Tooling *(Completed)*
- ✅ **Data-Driven `SuitAssemblyRecipes` & Tier Stats:** Registered `ModRecipes` (`ironman:suit_assembly` `RecipeType`/`RecipeSerializer`, `SuitAssemblyRecipe`, `SuitAssemblyRecipeInput`) backed by 28 JSON files under `src/main/resources/data/ironman/recipe/suit_assembly/`, wired `SuitAssemblyRecipes.getAll(Level)` / `SuitAssemblyStationBlockEntity` / `SuitAssemblyStationScreen` / `IronManJeiPlugin` to live `RecipeManager` queries (retaining built-in fallback for unit tests), and registered synced `ModDataMaps.SUIT_TIER_OVERRIDES` (`Registries.ARMOR_MATERIAL`, `SuitTierOverride`) with default `data/ironman/data_maps/armor_material/suit_tier_overrides.json`.
- ✅ **Optional Companion Modpack Kit:** Added `docs/MODPACK_GUIDE.md` with copy-paste datapack recipe JSON, KubeJS `event.custom(...)`, NeoForge DataMap override JSON, and FTB Quests Create chapter snippets.

### 5.3 CI Automation, Asset Validation & Compatibility Polish *(Completed; Manual 3rd-Party GUI Checks Documented)*
- ✅ **Upgrade Existing CI ([build.yml](../.github/workflows/build.yml)):** Enabled `preserveFileTimestamps = false` / `reproducibleFileOrder = true` in `build.gradle`, expanded CI to run `./gradlew build`, verify deterministic JAR SHA-256 via `jar --rerun`, run headless `runGameTestServer` both standalone and with `-Penable_create_runtime=true`, upload JAR+checksum artifacts, and publish GitHub Releases on `v*` tags.
- ✅ **Automated Asset & Lang Parity Tests:** Added `AssetAndLangParityTest` validating zero duplicate `en_us.json` keys, all `IronManSuitTier` × 4 armor slots, `NanoAttachmentType`, `HeavyAttachmentType`, `ManifestedForm`, 22 core + 15 Create blocks (plus blockstate model refs), 6 entities, 4 JEI categories, `sounds.json` `.ogg` files, and `jarvis_*` subtitles via classpath.
- 🟡 **Third-Party Client Mod Verification:** Documented integration hooks, mitigations, and manual GUI smoke checklist for *Iris* / LabPBR shaders, *First-Person Model*, *Shoulder Surfing Reloaded*, and optional *Curios* slot support in [CLIENT_COMPATIBILITY.md](CLIENT_COMPATIBILITY.md) (requires a GUI client launch).

---

## Suggested Implementation Priority

| Priority | Track | Why First? |
|---|---|---|
| **P0 (Quick High-Impact Wins)** | **✅ Completed:** J.A.R.V.I.S. per-player toggle + subtitles; `IronManConfig` + `IronManClientConfig` split (all 8 tiers + grief toggles + Create/CGS knobs); `IHaveGoggleInformation` on all 5 workstations; Redstone & Deployer-triggered `SuitAssemblyStation` | Smallest code footprint, solves immediate player pain points (muting J.A.R.V.I.S., pack balancing, automating assembly, Create Goggles). |
| **P1 (Signature Showcase)** | **✅ Completed:** Hall of Armor 3D `ChargingStationRenderer` + quick-dock; translucent Assembly & Customization 3D holograms + `ArmorStationScreen` rotatable 3D viewport; Radial Suit Wheel (`R`); 8-Suit Role Rework (`Mark I`–`Mark L`) + Stage 3+ Create Goggle visor | Dramatically elevates visual polish, suit variety, and everyday controls. |
| **P2 (Deep Create Identity)** | **✅ Completed:** Direct bottom/rear shaft input on stations; Create Display Links (`CreateDisplaySources`); custom Mechanical Arm points (`CreateArmInteractionPoints`); Fluid cooling (`ArcReactorStation` `2x` synthesis, `ChargingStation` `+50%` throughput); Contraption movement checks & expanded Ponder scenes | Makes the mod feel genuinely built *with and for* Create rather than merely compatible with it. |
| **P2.1 (Ponder Audit & Overhaul)** | **✅ Completed:** Rebuilt all 6 `.nbt` schematics + added 4 dedicated schematics (`robotic_gantry`, `fluid_cooling`, `stark_processing`, `stark_automation_tools`); `facing=south` stations; 3-Deployer + 1-Press Sequenced Assembly; 4/4 Hall of Armor & P1 hologram scenes; per-machine Ponder bindings; 1:1 `en_us.json` localization keys & strict schematic/blockstate tests | Ensures every Ponder scene shows the right machine, accurate Create kinetics, and reliable normal-mode text. |
| **Phase 3 (Visual & Immersion Completion)** | **✅ Completed:** Charging Station animated side gantry clamps + Glass Showcase Pod; Stark Holo-Table (`holo_table`, CAD/Radar/Reactor modes); Veronica orbital drop target hologram; Mach shock cone, 8-tick Unibeam wind-up & preset-tinted `ThrusterColors` *(1st-person suit legs removed)* | Completes the full visual, holographic, and first-person Stark workshop & flight experience. |
| **Phase 5 (Endgame & Ecosystem)** | **✅ Implemented (Manual 3rd-Party GUI Checks Pending):** Multi-dock `SuitRemoteItem` hangar selector & House Party Protocol (`5.1`); data-driven `ironman:suit_assembly` recipes, synced `suit_tier_overrides` DataMap & `MODPACK_GUIDE.md` (`5.2`); upgraded GameTest/release CI, deterministic JARs, `AssetAndLangParityTest` & `CLIENT_COMPATIBILITY.md` (`5.3`) | Completes endgame hangar logistics, modpack extensibility, and CI/asset regression gates. |
| **Phase 6 (Next-Gen Nano Banana Visual Overhaul)** | **✅ Completed:** Hybrid Nano Banana swatch + UV-baked `2x HD` (`1024x1024` armor / `512x512` attachment) atlases + LabPBR (`_n`/`_s`/`_glow`) + `32x32` beveled icons; full 7-tier custom finish parity; 1st-person nano-morph & shield hex ripples + leg boot thrust + visor glint/impact telemetry; synced `suitDeployTicks` wave, articulated minigun heat/shell casings, missile salvo launch articulation, nano wing flex & Mark II frost / Mark I soot / Hulkbuster footsteps | Elevates both wearer immersion and multiplayer bystander visuals to cinematic quality. |

---

## Phase 6 — Next-Gen Suit & Addon Visual Overhaul *(Completed)*

Verified empirically with Nano Banana (`image-generator` subagent): direct diffusion edits of raw Minecraft UV sheets shift cube-net seams and export opaque 3-channel `1024x1024` JPEGs without alpha, whereas a **hybrid Nano Banana -> UV-Locked Python Baker pipeline** produces crisp metallic plates, brushed titanium grain, chamfered panel seams, and nanite hex lattices safely mapped inside exact `ModelPart` UV islands alongside matching LabPBR normal (`_n`), specular (`_s`), and emissive (`_glow`) maps.

### 6.1 Hybrid Nano Banana + 2x HD Armor & Addon Texture + LabPBR Pipeline *(Completed)*
- ✅ **Nano Banana Material Swatches + Hybrid Procedural UV Baker:** Extracted brushed-hex alloy & diagonal twill carbon-weave detail from Nano Banana `1024x1024` swatches (`nanobana_swatch_test` & `swatch_tactical_gunmetal`) combined with tier-specific brushed/hammered relief to bake `1024x1024` RGBA armor atlases (`64` variants across `PROTOTYPE` + all `7` finish-enabled tiers), `512x512` `nano_attachments*` & `heavy_attachments*`, beveled LabPBR `_n` / `_s` maps, hex-grid `nano_attachments_translucent.png`, and preset-tinted `_glow` maps (`war_machine`, `stealth`, `heartbreaker`, `hulkbuster`) with zero transparent gutter bleed.
- ✅ **Custom Finish Parity Audit:** Enabled `supportsColorPresets = true` across `MARK_II`, `POWERED`, `MARK_V`, `ADVANCED`, `WAR_MACHINE`, `HULKBUSTER`, and `NANOTECH` (preserving `PROTOTYPE` as raw `STOCK` iron), isolated `TierSilhouette` in `IronManArmorModel` so tier geometry stays intact under any paint finish, updated `IronManEmissiveLayer` & `ArmorStationScreen` (`STOCK` label when unpaintable), and cleaned up orphaned prototype preset files.

### 6.2 Wearer (First-Person Cockpit & Arm Hardware Immersion) *(Completed)*
- ✅ **Rich 1st-Person Addon Weapon & Shield Rigs (`HeavyClientEvents`, `NanoClientEvents`):** Added `Left Alt + Scroll` nanite morph interference waves, cannon/mega-cannon/blade recoil flares, War Machine taser arc crackle flicker, Hulkbuster jackhammer heat glow, and animated hexagonal shield-ripple/deflection bursts on `BLADE_BUCKLER` & `AEGIS_SHIELD`.
- ✅ **1st-Person Leg Thrust & Visor Telemetry (`IronManArmorModel`, `IronManHudOverlay`, `IronManClientConfig`):** Scaled 1st-person boot thruster flame cones cleanly with `speedTier`, and added `enableVisorImpactEffects` (`IronManClientConfig`) driving visor close scanline glints and perimeter impact warning bars + `"// IMPACT ABSORBED"` telemetry flashes.

### 6.3 Bystander / Multiplayer Showcase & Articulated Addon VFX *(Completed)*
- ✅ **Head-to-Toe Suit Materialize / Deploy Sweep (`SuitStateAttachment`, `IronManEmissiveLayer`):** Synced `suitDeployTicks` across `SuitStateSyncPayload` (triggered by `SuitBriefcaseItem`, `VeronicaPodEntity`, `SuitDispatchHelper`, and `NANOTECH` equip) rendering a staggered `HEAD -> CHEST -> LEGS -> FEET` assembly wave visible to bystanders.
- ✅ **Articulated Addon Polish:** Velocity-flexing feathered Nano Wings, animated Mega Cannon petal bloom, multi-axis Zero-Point gyroscope spin (`NanoArmorAttachmentModel`), cherry-hot spinning War Machine minigun barrel emissive tint (`HeavyAttachmentsRenderLayer`), and salvo missile pod door articulation (`HeavyArmorAttachmentModel`).
- ✅ **Environmental Tier Signatures (`SuitParticleEffects`, `IronManEmissiveLayer`):** High-altitude Mark II frost crystals + frozen translucent sheen above `Y=185`, Mark I industrial steam/soot vents, Hulkbuster hydraulic steam & heavy footstep dust ripples, War Machine minigun shell casing sparks, and Nanotech Displacer Sentry tether sparks.

### 6.4 Crisp 2D Item, Module & HUD Icon Upgrade *(Completed)*
- ✅ Upgraded `104` item PNG sprites (`16x16` -> crisp beveled EPX `32x32` RGBA matching the `32x32` manifested weapons) across armor pieces, Arc Reactors, Blueprints, Nano/Heavy attachments, Briefcase, Suit Remote, Tony's Wrench, and tech modules.

### 6.5 Automated UV-Coverage & Shader Texture Verification *(Completed)*
- ✅ Added `Phase6AtlasAndAssetTest` + expanded `SuitCustomizationTest` & `IronManMilestone8Tests` (`phase6VisualSyncAndFinishParityVerification`) verifying `1024x1024` / `512x512` / `32x32` RGBA PNGs, exact UV island mask equality, valid `_n` / `_s` / `_glow` siblings, `9/9` custom finish parity across all post-Prototype tiers, and `suitDeployTicks` sync/serialization.

## Phase 7 - Workshop reliability

- **7.1** Automatic Suit Gantry cycles wait for the pad to clear. Active transfers lock the automation slots.
- **7.2** Added three Ponder lessons and corrected the press, reactor and local docking demonstrations. The [playback checklist](PONDER_PLAYBACK.md) tracks client coverage and pending player verification.
- **7.3** Added [Suit Gantry Status](CREATE_AND_MODPACK_INTEGRATION.md#suit-gantry-status) for Create Display Links. Server GameTests check board output, supply selection, access, power and interrupted transfers.
