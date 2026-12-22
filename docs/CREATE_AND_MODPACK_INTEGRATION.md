# Create, JEI, Ponder & Modpack Integration

**Create: Stark Industries** integrates natively when Create `6.0.0+`, JEI `19.0.0+`, or Create: Gunsmithing (`cgs`) are present, while remaining 100% playable standalone.

## 1. Conditional Architecture (`CreateCompat`)

- Guarded by `IronManMod.isCreateLoaded()` (`ModList.get().isLoaded("create")`) in [IronManMod.java](../src/main/java/com/stark/ironman/IronManMod.java) and [IronManModClient.java](../src/main/java/com/stark/ironman/client/IronManModClient.java).
- Create-only registries, BlockEntities, client visualizers, and Ponder registrations live strictly inside `com.stark.ironman.compat.create.*` so vanilla/standalone environments never classload Create types.

## 2. Create Blocks & Machines (`15` Conditional Blocks)

Registered in [CreateCompat.java](../src/main/java/com/stark/ironman/compat/create/CreateCompat.java) and [StarkCreateMachines.java](../src/main/java/com/stark/ironman/compat/create/StarkCreateMachines.java):

| Block ID | Type / Purpose | Notes |
|---|---|---|
| `kinetic_dynamo` | Rotational SU -> FE generator (`KineticDynamoBlockEntity`) | `IWrenchable`; pushes FE smoothly to adjacent stations/batteries. |
| `gold_titanium_encased_shaft` | Gold-Titanium encased Create shaft | Registered via `EncasingRegistry.addVariant`; drops `create:shaft` (`gold_titanium_encased_shaft.json`). |
| `gold_titanium_encased_cogwheel` | Gold-Titanium encased small cogwheel | Drops `create:cogwheel`. |
| `gold_titanium_encased_large_cogwheel` | Gold-Titanium encased large cogwheel | Drops `create:large_cogwheel`. |
| `gold_titanium_encased_pipe` | Gold-Titanium encased fluid pipe | Drops `create:fluid_pipe`. |
| `stark_press` | Low-SU Mechanical Press | Paired with Create press recipes; Flywheel-visualized in `CreateCompatClient`. |
| `stark_mixer` | Low-SU Mechanical Mixer | Supports Basin heated/superheated alloy & crystal synthesis. |
| `stark_deployer` | Low-SU Deployer | Initializes capability FakePlayer cleanly on first query. |
| `stark_mechanical_arm` | Low-SU Mechanical Arm | Lowers stress impact (`1.5 SU`). |
| `stark_saw` | Low-SU Mechanical Saw | Exposes `Capabilities.ItemHandler.BLOCK` on all faces except `Direction.DOWN`. |
| `stark_drill` | Low-SU Mechanical Drill | Low-stress Stark variant. |
| `stark_millstone` | Low-SU Millstone | Exposes `capability` item handler cleanly. |
| `stark_pump` | Low-SU Mechanical Pump | Fluid transport variant. |
| `stark_crushing_wheel` + `stark_crushing_wheel_controller` | Low-SU Crushing Wheel pair | Pairs cleanly with any `CrushingWheelBlock` axis-matched wheel using Create cross-product controller facing math. |

## 3. Create Automation Recipes (`145` Recipes under `recipe/create/`)

Every Create recipe carries a `"neoforge:mod_loaded"` condition (`"create"`):

- **Renewable Material Factory Chains (No Manual Mining Required):**
  - **Crushing (`16` recipes):** Mod ores (`cobalt`, `lithium`, `titanium`, `tungsten`, `energy_crystal`, + deepslate variants, `raw_titanium`, `scorched_slag`) PLUS bulk renewable blocks:
    - `minecraft:basalt` -> `ironman:titanium_nugget` (25%) + `flint` (20%)
    - `minecraft:blackstone` -> `ironman:titanium_nugget` (25%) + `ironman:raw_tungsten` (12%)
    - `minecraft:crying_obsidian` -> `ironman:raw_cobalt` + `ironman:energy_crystal` (35%) + `obsidian` (50%)
    - `minecraft:end_stone` -> `ironman:lithium_dust` (55%) + `ironman:energy_crystal` (15%)
    - `minecraft:magma_block` -> `ironman:raw_tungsten` (25%) + `magma_cream` (50%)
  - **Milling (`2` recipes):** `minecraft:basalt`, `minecraft:prismarine` (`ironman:raw_cobalt` 35% + `prismarine_shard` x2).
  - **Splashing (`2` recipes):** `minecraft:clay_ball` (`ironman:lithium_dust` 35%), `minecraft:cobbled_deepslate` (`ironman:titanium_nugget` 25%, `ironman:raw_cobalt` 8%).
  - **Haunting (`2` recipes):** `minecraft:lapis_lazuli` (`ironman:raw_cobalt` 45%), `minecraft:quartz` (`minecraft:amethyst_shard` 35%).
  - **Mixing (`12` recipes):** Heated & superheated syntheses for `minecraft:amethyst_shard` (quartz + lapis + redstone + water), `ironman:silicon_wafer`, `ironman:lithium_dust`, `ironman:cobalt_ingot`, `ironman:raw_titanium`, `ironman:raw_tungsten`, `ironman:energy_crystal`, `ironman:titanium_alloy_ingot`, `ironman:heavy_alloy_ingot`, compact/high-cap energy cells, and defective nanomaterial recovery.
- **Fabrication Chains:**
  - `pressing` (`3`), `deploying` (`13`), `mechanical_crafting` (`31`), `sequenced_assembly` (`48` recipes covering armor generations, reactors, Nanotech/Heavy attachments, and core components), `crafting` (`5`), plus 11 top-level `recipe/create/*.json` machine & wrench conversion recipes.

## 4. Ponder, Engineer's Goggles, Tony's Wrench, JEI & CGS Integration

- **Ponder (`IronManPonderPlugin` & `IronManPonderScenes`):** 10 dedicated animated storyboards + `.nbt` schematics under the **Stark Engineering** tag (`kinetic_dynamo`, `charging_station`, `arc_reactor_station`, `suit_assembly_station`, `sequenced_assembly`, `armor_station`, `robotic_gantry`, `fluid_cooling`, `stark_processing`, `stark_automation_tools`) giving every workstation, armor tier, Mechanical Arm gantry, cooling loop, processing machine, and automation tool its own tailored Ponder scene with synced `en_us.json` localization.
- **Direct Kinetic Shaft Drive & Coolant Loops:** `ChargingStation`, `SuitAssemblyStation`, and `ArcReactorStation` accept direct rotational shafts coupled to their bottom or rear face (`CreateGoggleWorkstations`), while `ArcReactorStation` and `ChargingStation` expose `4,000 mB` water-coolant reservoirs (`Capabilities.FluidHandler.BLOCK`) for `2x` synthesis speed and `+50%` charging throughput.
- **Mechanical Arm Targets & Display Links (`CreateArmInteractionPoints` & `CreateDisplaySources`):** Registered `ArmInteractionPointType` entries for `SuitAssemblyStation`, `ArcReactorStation`, and `ChargingStation`, registered 4 Create `DisplaySource` providers (`charging_status`, `energy_buffer`, `reactor_synthesis`, `suit_assembly_status`), and enabled Create Contraption movement via `BlockMovementChecks` (including `holo_table`).
- **Engineer's Goggles (`CreateGoggleWorkstations`):** When Create is installed, all workstations and `holo_table` expose `IHaveGoggleInformation` telemetry (FE, output/t, kinetic shaft RPM, coolant level/boost, Showcase Pod status, docked suits, synthesis %, calibration, Holo-Table mode & radar contacts), and closed Stage 3+ helmets natively trigger `GogglesItem.isWearingGoggles`.
- **Automated Suit Assembly:** `SuitAssemblyStation` supports rising-edge redstone triggers, Create Deployer (`FakePlayer`) interaction, and analog comparator signals (`0`/`3`/`7`/`15`) alongside `StationAutomationItemHandler`.
- **Tony's Wrench Flex Parity (`TonysWrenchHelper` & `CreateTonysWrenchItem`):**
  - Both Tony's Wrench (`c:tools/wrench`) and Create's Brass Wrench rotate/dismantle workstations tagged `ironman:wrench_pickup` (`charging_station`, `armor_station`, `arc_reactor_station`, `suit_assembly_station`, `energy_storage_block`, `holo_table`).
  - `CreateTonysWrenchItem` extends Create's `WrenchItem`, and `TonysWrenchHelper` explicitly skips `IWrenchable` blocks (`kinetic_dynamo`, `stark_*` machines, and `gold_titanium_encased_*` blocks) so Create handles their kinetic wrench actions cleanly.
- **JEI (`IronManJeiPlugin`):** Registers 4 categories (`suit_assembly`, `armor_upgrades`, `reactor_upgrades`, `arc_reactor_station`), screen click areas, catalyst blocks, slot-filtered module previews, and detailed Usage/Recipe info pages.
- **Create: Gunsmithing (`CgsAmmoHelper`):** Soft-depends on `cgs`. Configurable via `IronManConfig.cgsAmmoMode` (`REQUIRE_WHEN_LOADED`, `PREFER_WITH_FE_FALLBACK`, or `FE_ONLY`); when using physical rounds, verifies sufficient suit FE (`peekGatlingRound` / `peekRocket`) before consuming `cgs:round_gatling`, `cgs:round_gatling_piercing`, `cgs:rocket_small`, and `cgs:rocket`.
