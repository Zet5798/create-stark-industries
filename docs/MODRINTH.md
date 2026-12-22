# Create: Stark Industries

**Build, automate, power, and pilot eight generations of Iron Man armor in Minecraft 1.21.1 NeoForge — built for Create 6.0.x and Create: Dreams n' Desires.**

## Suit Progression (8 Generations)

1. **Mark I (Prototype):** Early heavy iron exoskeleton with mechanical HUD gauges and Arc power storage.
2. **Mark II:** Smooth chrome flight frame unlocking thruster propulsion, hover mode, and palm Repulsors.
3. **Mark III (Powered):** Gold-Titanium alloy armor with variable flight speed tiers (**Precision / Cruise / Supersonic**) and modular color/visor presets.
4. **Mark V (Briefcase):** Compact folding suit carried inside the **Mark V Briefcase** for instant deployment anywhere (`Right-Click` or press `K`).
5. **Mark XLVI (Stage 3 Advanced):** Adds Chest **Unibeam**, aerial **Ground Pound**, hostile target-lock HUD brackets, and **Suit Remote** dock dispatch.
6. **War Machine:** Heavy tactical ordnance suit featuring a manual & autonomous **Shoulder Minigun**, homing **Missile Pods**, **Sonic Cannon**, and **Non-Lethal Tasers**.
7. **Hulkbuster (Veronica):** Heavy siege armor summoned from an orbiting **Veronica Pod** linked to your Charging Station, complete with **Jackhammer Arm**, **Carapace Missile Pods**, and **Seismic Foot Smash**.
8. **Mark L (Nanotech):** Unlocked nanite chips powering morphable arms and energy systems: **Nano Blade & Buckler**, **Aegis Hard-Light Shield**, **Cannon Arm**, **Mega Cannon**, **Zero-Point Stasis Cannon**, **Hook Cannon**, **Maneuvering Wings**, **Displacer Sentries**, and **Heat-Pulse Thrusters**.

## Create 6.0.x Integration & Factory Automation (Optional)

When **Create `6.0.0+`** is installed:
- **Kinetic Dynamo:** Converts Create rotational Stress (SU) into Forge Energy (FE) to power Charging Stations, Arc Reactor Synthesis, Suit Assembly, and Energy Storage blocks.
- **Stark Kinetic & Fluid Machinery:** Craft low-stress Stark variants of key Create machines (`Stark Press`, `Stark Mixer`, `Stark Deployer`, `Stark Mechanical Arm`, `Stark Saw`, `Stark Drill`, `Stark Millstone`, `Stark Pump`, and `Stark Crushing Wheel`) alongside **Gold-Titanium Casings** and encased shafts, cogwheels, and pipes.
- **Automated Material Factory Chains:** Produce mod ores and components renewably using Create Contraptions instead of manual mining:
  - **Crushing Wheels:** `Basalt`, `Blackstone`, `Crying Obsidian`, `End Stone`, and `Magma Block` -> Titanium nuggets, Raw Cobalt, Raw Tungsten, Lithium Dust, and Energy Crystals.
  - **Millstone / Splashing / Haunting:** `Prismarine` milling (`Raw Cobalt`), `Clay Ball` & `Cobbled Deepslate` splashing (`Lithium Dust`, `Titanium Nugget`, `Raw Cobalt`), `Lapis Lazuli` haunting (`Raw Cobalt`), and `Quartz` haunting (`Amethyst Shard`).
  - **Heated & Superheated Basin Mixing:** Renewable synthesis of `Amethyst Shards`, `Silicon Wafers`, `Lithium Dust`, `Cobalt Ingot`, `Raw Titanium`, `Raw Tungsten`, `Energy Crystals`, and alloy ingots.
- **Automated Suit Fabrication:** Assemble armor tiers, chips, and modules via Create **Deploying**, **Mechanical Crafting**, and **Sequenced Assembly**, documented with in-game **Ponder** tutorials under the **Stark Engineering** tag.

## Dependencies

| Mod / Platform | Requirement | Version Range | Purpose |
|---|---|---|---|
| **Minecraft** | Required | `1.21.1` | Base game |
| **NeoForge** | Required | `[21.1.0,)` | Mod loader |
| **Create** | Required | `[6.0.0,)` | Kinetic Dynamo, Stark machines, encased shafts/pipes/cogs, Ponder scenes, and Create automation recipes |
| **Create: Dreams n' Desires (`dndesires`)** | Required | `[2.0.0,)` | Adds hydraulic compacting recipes for Titanium, Tungsten, and Energy Crystals |
| **Just Enough Items (JEI)** | Optional (Client) | `[19.0.0,)` | Shows Suit Assembly Station, Armor Customization, Reactor Upgrade, and Arc Reactor Synthesis categories |
| **Curios API (`curios`)** | Optional | `[9.0.0,)` | Allows equipping the Suit Remote and Mark V Briefcase in `belt`, `charm`, or `back` slots |
| **Create: Gunsmithing (`cgs`)** | Optional | Any compatible `1.21.1` build | When loaded, War Machine & Hulkbuster minigun/missile launchers consume CGS Gatling rounds and Rockets (otherwise runs purely on FE) |

## Quick Controls Reference

- **Flight & HUD:** `V` Toggle Flight · `H` Hover · `B` Speed Tier · `N` HUD · `M` Visor · `T` Target Lock · `K` Call Suit / Briefcase
- **Weapons & Combat Mode:** `G` Fire Repulsor · `U` Unibeam · `X` Ground Pound · `Y` Cycle Weapon · `Z` Trigger / Deploy Attachment (`Sneak+Z` holster) · `Left Alt + Scroll` Swap Attachment · `J` War Machine Auto-Turret · `Q` Holster manifested gear

## License

Released under the **MIT License** (`LICENSE` bundled inside the mod JAR).
