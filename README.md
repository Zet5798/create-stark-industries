# Create: Stark Industries (`ironman`)

**Create: Stark Industries** (`mod_id`: `ironman`, version `1.1.0`) is a technological Iron Man powered armor mod for **Minecraft 1.21.1 NeoForge** requiring **Create 6.0.x** and **Create: Dreams n' Desires**, with optional **JEI**, **Curios API**, and **Create: Gunsmithing (`cgs`)** integration.

## Features

- **Eight Suit Generations Across 4 Stages**
  - **Mark I (Prototype):** Heavy early exoskeleton with mechanical HUD gauges and base suit power.
  - **Mark II & Mark III (Powered) & Mark V (Briefcase):** Powered thruster flight, hover stabilization, variable speed tiers (Precision / Cruise / Supersonic), palm Repulsors, and foldable Mark V portable briefcase deployment.
  - **Stage 3 (`Mark XLVI` Advanced), `War Machine`, & `Hulkbuster`:** Chest Unibeam, aerial Ground Pound, enhanced helmet target-locking brackets, Suit Call Remote dock dispatch, Veronica orbital drop pod (`Hulkbuster`), War Machine Shoulder Minigun + Auto-Turret, Missile Pods, Sonic Cannon, Non-Lethal Tasers, Jackhammer Arm, and Seismic Stomp.
  - **Mark L (Nanotech):** Unlocked nanotech chips with Combat Mode arm morphs and energy projections (Nano Blade & Buckler, Aegis Shield, Cannon Arm, Mega Cannon, Zero-Point Cannon, Hook Cannon, Maneuvering Wings, Displacer Sentries, Heat-Pulse Thrusters).
- **Workstations & Power Systems**
  - **Charging Station, Armor Customization Station, Arc Reactor Station, Suit Assembly Station, and Energy Storage Block.**
  - Preserves enchantments, custom names, repair cost, modular upgrades (`ENERGY_CAPACITY`, `FLIGHT_EFFICIENCY`, `WEAPON_DAMAGE`, `MOVEMENT_SERVO`), and reactor upgrades across tier assembly.
- **Optional Create 6.0.x Integration**
  - **Kinetic Dynamo** converting rotational stress (SU) into Forge Energy (FE).
  - **Stark Machinery:** `stark_press`, `stark_mixer`, `stark_deployer`, `stark_mechanical_arm`, `stark_saw`, `stark_drill`, `stark_millstone`, `stark_pump`, and `stark_crushing_wheel`, plus `gold_titanium_casing` encased shafts, cogwheels, large cogwheels, and fluid pipes.
  - **Renewable Material Factory Routes:** Crushing, Milling, Splashing, Haunting, and Heated/Superheated Mixing recipes turning renewable/bulk blocks (`basalt`, `blackstone`, `crying_obsidian`, `end_stone`, `magma_block`, `prismarine`, `cobbled_deepslate`, `clay_ball`, `quartz`, `lapis_lazuli`, `obsidian`, lava) into Titanium, Cobalt, Tungsten, Lithium Dust, Energy Crystals, Silicon Wafers, Amethyst Shards, and alloys, plus Deploying/Mechanical Crafting/Sequenced Assembly recipes and in-game **Ponder** scenes under **Stark Engineering**.
  - **Tony's Wrench:** Works as a `c:tools/wrench` and mirrors Create's Wrench on `IWrenchable` blocks when Create is installed.

## Controls (Defaults)

| Key | Action |
|---|---|
| `V` | Toggle thruster flight |
| `H` | Toggle hover mode |
| `B` | Cycle flight speed tier |
| `G` | Fire palm Repulsor (or bound active suit weapon) |
| `U` | Fire Chest Unibeam (Stage 3+) |
| `X` | Aerial Ground Pound (Stage 3+ / Hulkbuster) |
| `Z` | Activate / toggle active Nanotech or Heavy attachment (or deploy Combat Mode; `Sneak+Z` retracts Combat Mode / toggles War Machine Auto-Turret) |
| `J` | Toggle War Machine Shoulder Auto-Turret |
| `Left Alt + Scroll` | Switch unlocked Nanotech / installed Heavy attachments |
| `N` / `M` | Toggle Helmet HUD / toggle animated helmet visor |
| `T` / `Y` | Lock hostile target / cycle primary suit weapon mode |
| `K` | Deploy Mark V Briefcase or summon suit from linked Suit Remote |
| `O` | Toggle J.A.R.V.I.S. AI voice/subtitles for your player (`/ironman jarvis`) |
| `R` (Hold) | Open the Stark Radial Quick-Action Wheel |
| `Q` (in Combat Mode) | Holster manifested weapon/shield safely |

## Dependencies

- **Required:**
  - Minecraft `1.21.1`
  - NeoForge `[21.1.0,)` (developed on `21.1.219`)
  - Java `21`
  - Create `[6.0.0,)` (`create`, tested against `6.0.11-346`, with Flywheel `1.0.7` & Ponder `1.0.92`)
  - Create: Dreams n' Desires `[2.0.0,)` (`dndesires`, enables hydraulic compacting recipes for Titanium, Tungsten, and Energy Crystals)
- **Optional:**
  - Just Enough Items `[19.0.0,)` (`jei`, client-side recipe & info categories)
  - Curios API `[9.0.0,)` (`curios`, built against `9.5.1+1.21.1`; `belt`/`charm`/`back` slots for Suit Remote & Mark V Briefcase)
  - Create: Gunsmithing (`cgs`, optional physical Gatling rounds & Rockets for War Machine / Hulkbuster; falls back to FE cleanly when absent)

## License

This project is licensed under the **MIT License** — see [LICENSE](LICENSE).

## Building & Verification

```bash
./gradlew test --rerun-tasks --offline
./gradlew runGameTestServer --offline
./gradlew runGameTestServer -Penable_create_runtime=true --offline
./gradlew jar
```

## Project Documentation

- [Project Overview & Architecture](docs/PROJECT_OVERVIEW.md) — Stack, package map, registries, controls, and build commands.
- [Suit Systems & Progression](docs/SUIT_SYSTEMS_AND_PROGRESSION.md) — All 8 suit tiers, workstations, Combat Mode, Nanotech, Heavy Ordnance, and Veronica/Briefcase dispatch.
- [Create & Modpack Integration](docs/CREATE_AND_MODPACK_INTEGRATION.md) — Kinetic Dynamo, 9 Stark machines, 4 encased blocks, renewable factory chains, Ponder, JEI, and CGS ammo bridge.
- [Recipe Progression Reference](docs/RECIPE_PROGRESSION.md) — Acyclic crafting DAG from worldgen/blueprints to Nanotech.
- [Development Roadmap](docs/ROADMAP.md) — Planned Create-native mechanics, 8-suit tactical rework, 3D holograms & Hall of Armor displays, J.A.R.V.I.S. toggles, and modpack configs.
- [Engineering Changelog & Roadmap](docs/ENGINEERING_CHANGELOG_AND_ROADMAP.md) — Completed bug-fix/security audit record, test verification baseline, and roadmap summary.
- [Modrinth Description & Dependencies](docs/MODRINTH.md) · [Release Changelog](CHANGELOG.md)
