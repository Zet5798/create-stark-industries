# Iron Man: Advanced Powered Armor — Resource Progression & Manufacturing Document

See the complete progression DAG, resource acquisition matrix, dual Blueprint/Engineering routes, selective failure/recovery mechanics, and 8-generation suit specifications maintained in `recipe_progression.md`.

## Summary of Ranks (Strict Acyclic DAG)
- **Rank 0 (Worldgen & Exploration):** Vanilla Overworld/Nether/End + `titanium_ore`, `energy_crystal_ore`, `cobalt_ore`, `lithium_ore`, `tungsten_ore` (Diamond+ pickaxe), plus Exploration Structure Loot for reusable Blueprints (`blueprint_mark_ii` .. `blueprint_nanotech`).
- **Rank 1 (Primary Refining & Substrates):** `titanium_ingot`, `cobalt_ingot`, `tungsten_ingot`, `silicon_wafer`, `precision_gear`, `armor_plating`, `energy_cell`, `focusing_lens`.
- **Rank 2 (Mark I & Metallurgy):** `prototype_*` (Mark I), `titanium_alloy_ingot`, `heavy_alloy_ingot`, `advanced_armor_plating`, `heavy_armor_plating`, `advanced_circuitry`, `magnetic_stabilizer`.
- **Rank 3 (Stage 2 Electronics & Mark II):** `microprocessor`, `high_capacity_energy_cell`, `compact_energy_cell`, `arc_reactor`, `repulsor_component`, `targeting_processor`, `mark_ii_*`.
- **Rank 4 (Mark III, Mark V & Specialized Modules):** `powered_*` (Mark III), `mark_v_*`, `folding_mechanism`, `unibeam_core`, `advanced_arc_reactor`, `ballistic_module`, `ammunition_system`, `hydraulic_actuator`, `reinforced_joint`.
- **Rank 5 (Stage 3 & Heavy Tactical/Siege Suits):** `advanced_*`, `war_machine_*`, `hulkbuster_*`.
- **Rank 6–7 (Nanotech Synthesis & Apex):** `programmable_nanomaterial` -> `molecular_processor` -> `nanobot_controller` -> `nanotech_*`.
- **Selective Failure & Recovery:** `scorched_slag`, `damaged_processor`, `defective_nanomaterial` can always be smelted/crushed/re-stabilized back into usable progression components.
