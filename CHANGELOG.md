# Changelog

All notable changes to **Create: Stark Industries** (`ironman`) are documented in this file.

## [1.1.1] - 2026-12-25

### Changed

- Overhauled the Gold-Titanium Casing texture family (`gold_titanium_casing`, `gold_titanium_casing_connected`, `gold_titanium_casing_opening`, `gold_titanium_encased_cogwheel_side`, `gold_titanium_encased_cogwheel_side_connected`, `gold_titanium_casing_inner`, and `gold_titanium_encased_pipe`) to use cohesive brushed dark-titanium armor plating with a sleeker machined gold bevel, matching corner rivets, circular bearing/pipe flange openings, and clean LabPBR 1.3 `_n` / `_s` maps.

### Fixed

- Registered `GOLD_TITANIUM_CASING` and all four encased blocks (`gold_titanium_encased_shaft`, `gold_titanium_encased_cogwheel`, `gold_titanium_encased_large_cogwheel`, and `gold_titanium_encased_pipe`) in Create's `CASING_CONNECTIVITY` during `FMLClientSetupEvent` so adjacent casings and encased blocks now seamlessly connect along valid faces, matching Create's `EncasedCTBehaviour` rules.
- Fixed `GOLD_TITANIUM_ENCASED_COGWHEEL` to pass vertical/horizontal `sideShifts` via the 2-argument `EncasedCogCTBehaviour` constructor instead of defaulting to `large = true`.
- Fixed `gold_titanium_encased_cogwheel_side.png` to use Create's horizontal cutaway slot (`x=2..13, y=6..9` transparent) instead of a square-hole border, added the missing 32x32 `gold_titanium_encased_cogwheel_side_connected.png` sprite sheet, pointed all four `gold_titanium_encased_large_cogwheel*.json` models to it, and replaced the inner cavity texture `"1"` with `gold_titanium_casing_inner`.
- Replaced the copper `create:block/encased_fluid_pipe/block_open` open face on `gold_titanium_encased_pipe` with a matching `gold_titanium_encased_pipe_open` model and texture, and added `.noOcclusion()` to `CreateCompat.casingProps()` to match Create's encased blocks.
- Added `EncasedCasingAssetsTest` to lock texture dimensions, transparent cogwheel slots, and encased model/blockstate references in JUnit.

## [1.1.0] - 2026-12-25

### Added (Phases 7.2 & 7.3)

- The Suit Gantry Platform now offers **Suit Gantry Status** (`ironman:gantry_status`) on Create Display Links. A powered board shows the selected supply, piece count, transfer stage, and power warnings.
- Dedicated Ponder lessons for linking the Suit Remote (`suit_remote`), making Programmable Nanomaterial (`programmable_nanomaterial`), and operating the Suit Gantry Platform (`suit_gantry_platform`).
- A [playback checklist](docs/PONDER_PLAYBACK.md) plus server GameTests (`SuitGantryTests`, `GantryDisplayChecks`, and `IronManMilestone8Tests`) covering linked bays, local priority, ownership, power policy, aborts, comparator output, narrow displays, recipe examples, reactor synthesis, and remote dispatch.

### Changed (Phase 7.3)

- Engineer's Goggles and Display Boards share the same idle supply selection (`previewSupply()`). Goggles now include the linked bay's armor count.

### Fixed (Phases 7.1 & 7.2)

- The Suit Gantry Platform now runs once per automatic visit. Staying on it after a swap or releasing sneak after removing armor no longer triggers another cycle or spends more FE. Clear the pad to rearm it, or send a fresh redstone pulse while idle.
- The platform remembers its occupied state (`WaitingForPadExit`) across saves (migrating legacy `ExitCooldown`) and recognizes an exit while the arms retract. On shared pads, all eligible players must step off before the next automatic visit.
- External automation can insert or extract pieces from the platform's own slots only while it is idle (checked dynamically even on cached capabilities). Adjacent Charging Stations retain their own automation rules.
- The press Ponder scene now turns a Titanium Ingot into Titanium Armor Plating. Reactor synthesis shows the Mk I result before reusing it in the Mk II recipe.
- Local docking and remote dispatch have separate instructions. The two assembly routes show each application and press in order.
- Encased variants now use the obtainable Gold-Titanium Casing as their Ponder entry. Corrected shaft, saw, pump, and cooling layouts and captions that produced formatting errors.

## [Phase 3 (P3-Visuals) — Gantry Clamps, Showcase Pod, Holo-Table, Veronica Reticle & First-Person Legs] - 2026-12-06

### Added
- **Charging Station Mechanical Gantry Clamps & Glass Showcase Pod (`ChargingStationRenderer`, `ChargingStationBlockEntity`, `ChargingStationScreen`, `ChargingStationMenu`):**
  - Rendered articulated side gantry rails and sliding hydraulic caliper clamps with glowing diagnostic emitter tips that smoothly extend toward docked suits and scan during active charging.
  - Added persisted/synced `showcaseMode` (`"ShowcaseMode"`) enclosing the station in an illuminated translucent Glass Containment Pod (`showcase_pod_glass.png`), toggled via a new `Pod: OPEN / GLASS` button in `ChargingStationScreen` or clicking the station with `Glass` / `Glass Pane` / `Tinted Glass` (without consuming items), plus Create Goggles telemetry.
- **Stark Holo-Table (`HoloTableBlock`, `HoloTableBlockEntity`, `HoloTableRenderer`):**
  - Added the `ironman:holo_table` projector block with 3 live holographic projection modes (`3D Suit CAD Blueprint`, `24m Tactical Threat Radar`, and `Arc Core Diagnostic`), `Sneak + Right-Click` tier cycling across all 8 armor generations, item-scan locking (`ArmorItem` / `Blueprint` / `ArcReactor`) without consuming items, comparator redstone output (tracking hostile contacts in Radar mode or tier stage), Create Contraption movement permission, `wrench_pickup` tag parity, and `IHaveGoggleInformation` support.
- **Veronica Orbital Drop Target Hologram (`VeronicaPodEntity`, `SuitWorldVfxRenderer`):**
  - Synced full double-precision orbital landing coordinates via `EntityDataSerializers.COMPOUND_TAG` and rendered contracting Crimson hazard rings, rotating Gold lock-on brackets, a Cyan bullseye, and 4 vertical orbital descent rails at the landing zone even while the pod plunges from orbit overhead.
- **Native First-Person Suit Legs (`IronManClientEvents`, `IronManArmorModel`, `IronManClientConfig`):**
  - Added optional `enableFirstPersonSuitLegs = true` setting in `ironman-client.toml` (`[hudAndVisuals]`) rendering articulated Iron Man leggings and boots below the camera in 1st person (`RenderLevelStageEvent.Stage.AFTER_ENTITIES`), matching Hulkbuster `SCALE`, flight pitch/roll, crouching, walk swing, and emissive glow cleanly alongside `RenderArmEvent`.
- **Supersonic Mach Cone, Unibeam Wind-Up & Dynamic Thruster Colors (`ThrusterColors`, `SuitParticleEffects`, `SuitStateAttachment`, `SuitCombatController`):**
  - Dynamically tinted boot/back/wake thruster plumes and flame types across all 8 tiers and `SuitColorPreset` colorways via pure `ThrusterColors.resolve(...)`.
  - Added swept volumetric Prandtl-Glauert Mach shock-cone visuals (`SuitWorldVfxRenderer`) and vortex vapor wakes (`SuitParticleEffects`) at `SPEED_SUPERSONIC`.
  - Added a synchronized 8-tick Unibeam capacitor wind-up (`ACTION_START_UNIBEAM_CHARGE`) animating converging gauntlets, swelling palm/chest flares, and arcing plasma filaments before Unibeam firing while preserving instant `SuitCombatController.activateUnibeam(player)` API behavior.

---

## [Phase 2.1 (P2.1) — Ponder Audit, 10-Scene Overhaul & Localization Fix] - 2026-12-02

### Added & Rebuilt
- **10 Distinct Ponder Schematics (`src/main/resources/assets/ironman/ponder/*.nbt`):** Rebuilt all 6 existing schematics (`kinetic_dynamo`, `charging_station`, `arc_reactor_station`, `suit_assembly_station`, `sequenced_assembly`, `armor_station`) and authored 4 dedicated new schematics: `robotic_gantry.nbt` (Stark Mechanical Arm + Display Link/Board + Deployer + rear Shaft drive), `fluid_cooling.nbt` (Stark Pump + Gold-Titanium Encased Pipe + Create Fluid Tank cooling both stations), `stark_processing.nbt` (Stark Crushing Wheels + Millstone + Heated Mixer/Basin + Stark Press), and `stark_automation_tools.nbt` (Stark Drill + Stark Saw + Gold-Titanium Encased Shaft/Cogwheel/Pipe showcase).
- **Per-Machine Ponder Bindings (`IronManPonderPlugin` & `IronManPonderTags`):** Stopped binding unrelated Stark Create machines to the same workbench scene — each machine now points to its own dedicated tutorial (`stark_crushing_wheel`/`stark_millstone`/`stark_mixer`/`stark_press` -> `stark_processing`; `stark_drill`/`stark_saw`/`gold_titanium_*` -> `stark_automation_tools`; `stark_mechanical_arm`/`stark_deployer` -> `robotic_gantry`; `stark_pump`/`gold_titanium_encased_pipe` -> `fluid_cooling`).
- **Overhauled 10 Storyboards (`IronManPonderScenes`):** Added full `4/4` docked Hall of Armor suits (`ChargingStation` / `KineticDynamo`), live P1 translucent cyber-calibration holograms (`SuitAssemblyStation`), interactive `SuitColorPreset` finish cycling (`ArmorStation`), full 3-Deployer + 1-Press gantry matching `upgrade_powered_chestplate.json` (`sequenced_assembly`), Brass Funnel output extraction (`arc_reactor_station`), live Arm/Board animations (`robotic_gantry`), and active water coolant loops (`fluid_cooling`).
- **Expanded Verification (`PonderAndJeiAssetsTest` & `CreateGameTestHelper`):** Expanded automated unit tests to verify all 10 gzip NBT schematics and 1:1 `IronManPonderScenes.java` <-> `en_us.json` header/text parity, plus strict runtime blockstate property & value checks in `verifyPonderSchematicsLoad`.

### Fixed
- **Missing Ponder Text in Normal Gameplay (`en_us.json`):** Added all missing `ironman.ponder.<scene_id>.header` and `.text_1..text_N` localization keys across all 10 Ponder scenes (in non-editing gameplay, Ponder reads `I18n.get(...)` from lang JSON rather than Java string literals).
- **Ponder Orientation, Kinetics & Props:** Reoriented workstations and chests from backward `facing=north` to viewer-facing `facing=south`, removed duplicate `Y=0` floor cogwheel selections, replaced unpowered floating cogwheels with connected Creative Motors, and added real Brass Funnels instead of disconnected placeholder chests.

---

## [Phase 2 (P2) — Deep Create Identity, Fluid Cooling & Arm Gantry] - 2026-12-02

### Added
- **Direct Create Shaft Coupling (`CreateGoggleWorkstations`):** `ChargingStation`, `SuitAssemblyStation`, and `ArcReactorStation` now draw rotational FE directly from Create shafts/cogs coupled to their bottom (`DOWN`) or rear (`FACING.getOpposite()`) face without cable clutter, displaying live `Kinetic Shaft Drive` telemetry in Goggles.
- **Fluid Cooling Loops (`ModCapabilities`, `StationBlockEntityHelper`):** Added `4,000 mB` water-coolant reservoirs (`Capabilities.FluidHandler.BLOCK` + Water Bucket interaction) to `ArcReactorStation` (`2x` synthesis speed at `5 mB/t`) and `ChargingStation` (`+50%` charging throughput at `2 mB/t`).
- **Create Display Links (`CreateDisplaySources`):** Registered `charging_status`, `energy_buffer`, `reactor_synthesis`, and `suit_assembly_status` Display Sources so Display Boards & Nixie Tubes track docked suits, kinetic RPM, synthesis %, coolant, and assembly calibration live.
- **Mechanical Arm Station Targets (`CreateArmInteractionPoints`):** Registered custom `ArmInteractionPointType` entries allowing Create **Mechanical Arms** & **Stark Mechanical Arms** to load components and extract completed outputs from `SuitAssemblyStation`, `ArcReactorStation`, and `ChargingStation`.
- **Contraption Movement & Expanded Ponder:** Registered `BlockMovementChecks` so Stark stations and `KineticDynamo` move cleanly on Create Contraptions and Trains, added `robotic_gantry` and `fluid_cooling` Ponder storyboards, and bound all `stark_*` machines & encased pipes into the `Stark Engineering` Ponder index.

---

## [Phase 1 (P1) — Hall of Armor, 3D Holograms, Radial Wheel & 8-Suit Roles] - 2026-12-02

### Added
- **Hall of Armor 3D Showcase & Quick-Docking:**
  - Upgraded `ChargingStationRenderer` (backed by `SuitShowcaseRendererHelper` and `IronManArmorModel`) to render full-scale docked suits standing on the illuminated pad with emissive chest reactors, eye glow, visor open/closed hinge state, `SuitColorPreset`, `HelmetStyle`, Hulkbuster scale, and animated holographic base/scan rings.
  - Added `Sneak + Right-Click` quick-docking and rapid suit-up on `ChargingStationBlock` via `toggleDockEquippedSuit`.
- **3D Workstation Holograms & Live Customization Preview:**
  - Upgraded `SuitAssemblyStationRenderer` to project rotating 3D armor pieces: solid completed outputs (green ring) or translucent holographic recipe previews color-coded by status (cyan = calibrated, amber = unassisted defect risk, red = insufficient FE).
  - Upgraded `ArmorStationRenderer` to render the inserted armor piece in 3D above the workbench with a cyan holo ring.
  - Added a live mouse-drag rotatable 3D hologram viewport (`renderHoloViewport`) on the left side of `ArmorStationScreen`.
- **Unified Radial Suit Quick-Action Wheel:**
  - Added `SuitRadialWheelScreen` bound to hold-`R` (`key.ironman.suit_wheel`) to toggle flight, hover, speed tier, visor, HUD, J.A.R.V.I.S., Combat Mode holster, suit call, and Nanotech/Heavy attachments from one wheel.
- **8-Suit Role Specialization & Native Create Goggle Visor:**
  - Differentiated all 8 armor generations: **Mark I** (`+25%` block break speed, `-45%` blast/fire damage), **Mark II** (`1.40x` fastest pure flight speed balanced by high-altitude icing above `Y=185`), **Mark III** (insulated Gold-Titanium frame & broad finish presets), **Mark V** (`0.62x` stealth aggro visibility + compact briefcase deployment), **Mark XLVI** (twin-lock secondary Repulsor micro-bolt + `-25%` FE / `-35%` cooldown surgical Unibeam), **War Machine** (`+25%` anti-armor penetration, explosive splash Repulsors, 4-tick rapid cadence), **Hulkbuster** (`~3.1m` scale, `+6` Max Health, `+4` Attack Damage, fire/lava immunity, `1.0` knockback resistance, `3x3` Jackhammer bore, Seismic Stomp boost), and **Mark L Nanotech** (`9` chips, self-repair, energy efficiency, Nano Wings speed boost).
  - Registered native `GogglesItem` support in `CreateCompat` so closed Stage 3+ helmets (`Mark XLVI`, `War Machine`, `Hulkbuster`, `Nanotech`) show Create kinetic & fluid overlays automatically without swapping helmets.
  - Added role and full-set requirement tooltips across `IronManArmorItem` and `en_us.json`.

### Changed & Fixed
- **Full-Set (`4/4`) Armor Buff Enforcement:** Gated all armor stat modifiers (`MOVEMENT_SPEED`, `JUMP_STRENGTH`, `STEP_HEIGHT`, `SAFE_FALL_DISTANCE`, Hulkbuster `+6` Max Health / `+4` Attack Damage), fall damage reduction/negation, closed-visor Night Vision, modular upgrade multipliers (`FLIGHT_EFFICIENCY`, `WEAPON_DAMAGE`, `MOVEMENT_SERVO`), and signature suit role perks (`Mark I`–`Mark L`) to require wearing a complete 4-piece set; partial pieces now retain base vanilla defense, toughness, and piece-level core mechanics only.
- **Hall of Armor Orientation & Limb Alignment Fixes:** Fixed `ChargingStationRenderer` facing math (`180° - facing.toYRot()` + pad Z/Y alignment and extended `getRenderBoundingBox`) so docked suits face out the front of the station pad, and replaced `IronManArmorModel#resetNeutralPose` zeroing with `ModelPart#resetPose()` plus `SuitShowcaseRendererHelper#getSlotCenterY` so arms, leggings, and boots render cleanly without collapsing or clipping.

---

## [Phase 0 (P0) — J.A.R.V.I.S. Controls, Modpack Configs, Goggles & Automation] - 2026-12-02

### Added
- **In-Game J.A.R.V.I.S. Controls & Visor Subtitles:**
  - Added per-player persistent `jarvisEnabled` toggle (`SuitStateAttachment` synced via `SuitStateSyncPayload` and `SuitActionPayload.ACTION_TOGGLE_JARVIS`), hotkey `O` (`key.ironman.toggle_jarvis`), `/ironman jarvis [on|off|toggle|status]` command (`IronManCommands`), and a `J.A.R.V.I.S.: ON/OFF` toggle tab on `ChargingStationScreen` and `ArmorStationScreen`.
  - Added translucent fading visor subtitle ticker in `IronManHudOverlay` powered by `JarvisClientPlayer` and `IronManClientConfig` channel toggles (Suit Boot Greetings, Combat & Attachment Callouts, Low-Power Warnings, Easter Eggs, and client voice volume).
- **Modpack & Client Configuration Overhaul:**
  - Split client visual/audio settings into `ironman-client.toml` (`IronManClientConfig`) and expanded `ironman-server.toml` (`IronManConfig`) with max FE & `[tiers.<tier>]` scales (`flightSpeedMultiplier`, `flightEnergyMultiplier`, `weaponDamageScale`) for all 8 armor generations.
  - Exposed Nanotech & Heavy ordnance multipliers, block-breaking grief toggles (`allowJackhammerBlockBreaking`, `allowSonicCannonBlockBreaking`, `allowSeismicSurfaceCracking`), `SuitAssemblyRecipes` cost/risk multipliers, `ChargingStation` transfer/wireless radius, `KineticDynamo` FE/RPM & SU impact, `stark_*` stress scale, and `cgsAmmoMode` (`REQUIRE_WHEN_LOADED`, `PREFER_WITH_FE_FALLBACK`, `FE_ONLY`).
- **Create Engineer's Goggles & Automated Suit Assembly:**
  - Added isolated `CreateGoggleWorkstations` (`IHaveGoggleInformation`) subclasses for all 5 workstations (`ChargingStation`, `EnergyStorageBlock`, `ArcReactorStation`, `SuitAssemblyStation`, `ArmorStation`) with live FE, reactor generation, docked piece count, synthesis %, calibration risk, and mod count telemetry.
  - Added rising-edge redstone automation (`onRedstoneSignalChanged`), `FakePlayer` (Create Deployer) right-click execution, and analog comparator signals (`0` = idle, `3` = recipe waiting/invalid, `7` = ready/risk-aware, `15` = output ready) on `SuitAssemblyStationBlock`.

---

## [1.0.0] - 2026-12-01

### Added
- Eight progressive Iron Man suit generations (`Mark I` Prototype, `Mark II`, `Mark III` Powered, `Mark V` Briefcase, `Mark XLVI` Advanced, `War Machine`, `Hulkbuster`, and `Mark L` Nanotech).
- Workstation suite: Charging Station, Armor Customization Station, Arc Reactor Station, Suit Assembly Station, and Energy Storage Block, with optional Blueprint-assisted 0%-risk assembly and recoverable defect outputs.
- Combat Mode manifestation system (`ManifestedWeaponItem` / `ManifestedShieldItem` / `NanoHookEntity` / `NanoCannonShellEntity`) with inventory & external-container protection, slot-safe restoration, and server-side suit/attachment authorization checks.
- Optional Create 6.0.x integration: Kinetic Dynamo, Stark kinetic & fluid machines, Gold-Titanium encased shafts/cogwheels/pipes, Ponder scenes (`Stark Engineering`), Deploying/Sequenced Assembly/Mechanical Crafting suit recipes, and renewable Create factory automation routes (`crushing`, `milling`, `splashing`, `haunting`, `mixing`, including renewable `amethyst_shard` routes).
- Optional JEI recipe categories (`suit_assembly`, `armor_upgrades`, `reactor_upgrades`, `arc_reactor_station`) and optional Create: Gunsmithing (`cgs`) ammo bridge with standalone FE fallback.
- Root MIT `LICENSE`, Modrinth release documentation (`docs/MODRINTH.md`), and NeoForge metadata updates.

### Fixed & Hardened
- Fixed `VeronicaPodEntity` chunk-unload duplication (`RemovalReason.shouldDestroy()` guard) and mock/disconnected owner checks, preventing Hulkbuster suit duplication on chunk unload and safely dropping leftover pieces if delivery fails.
- Fixed station inventory drops, shift-click synchronization, Curse of Binding protection, upgrade slot validation (`ENERGY_CAPACITY` chest-only, `MOVEMENT_SERVO` legs-only), Reactor upgrade transfer/clamping, and preservation of enchantments/custom names/repair cost across `SuitAssemblyRecipes`.
- Fixed CGS ammo consumption occurring before FE checks (`peekGatlingRound`/`peekRocket`), added block-break protection checks (`mayBuild`, `mayInteract`, `BlockEvent.BreakEvent`), spectator/alive/ally guards across controllers, projectiles, and server payloads, and eliminated signed-int overflow in cooldown rate limits and per-tick Unibeam cooldown packet spam.
- Fixed Create wrench interception so `stark_*` machines, `gold_titanium_encased_*` blocks, and `kinetic_dynamo` delegate cleanly to Create's `IWrenchable`; added missing `gold_titanium_encased_*` loot tables; fixed `StarkCrushingWheelBlock.updateControllers` facing math & `CrushingWheelBlock` pairing; restricted `STARK_SAW_BE` capability away from `Direction.DOWN`; and aligned `sequenced_assembly` Ponder cogwheel speeds.
- Fixed `NanoClientEvents`/`HeavyClientEvents` `RenderArmEvent` (`receiveCanceled = true`), restored exact player skin layer visibility on `RenderPlayerEvent.Post`, bounded world VFX lists, synced live HUD keybind labels, enabled Stage 3+ enhanced helmet targeting highlights, and stabilized FPS-independent armor visor animation.
