# Phase 7.2 Ponder playback

The original plugin declared 32 links across 10 scenes. Only 28 links had an inventory item. The updated plugin retains 24, removes eight and adds eight. There are now 32 usable links across 24 items and 13 scenes.

## How to read the checks

The two client columns cover automated playback. A pass means the item resolved to the expected storyboard in a running client, rendered sampled frames and reached the end of its timeline. A separate QA harness opened the Ponder UI with editing off in a single-player world. It advanced the simulation between rendered frames and recorded Depot, armor stand and bay contents. The harness is excluded from the mod.

**Survival sign-off remains open.** For each row, hover over the entry item, hold the Ponder key and select the indicated scene. Rebuild the setup and perform the action using only the lesson. Record a player pass only if the expected result is reproducible in both modes. Log missing steps or incorrect outcomes as failures. Repeat probabilistic recipes over multiple runs.

Test environment on 25 December 2026 used Java 21, Minecraft 1.21.1, NeoForge 21.1.219, Create 6.0.11, Ponder 1.0.92 and Dreams n' Desires 2.3a-BETA. JEI was absent in the first configuration and 19.27.0.340 in the second. Rendering used Mesa software OpenGL. The [other client checks](CLIENT_COMPATIBILITY.md) remain open.

## Current links

All IDs below use the ironman namespace.

| Change | Entry item | Scene | Visible action or instruction | Expected result | JEI off | JEI on | Survival |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Added | `advanced_arc_reactor` | `arc_reactor_station` | Combine core component, microprocessor and crystal. Reuse Mk I with Nether Star and high-capacity cell | Separate Mk I and Mk II results in order | Pass | Pass | Open |
| Added | `arc_reactor` | `arc_reactor_station` | Combine core component, microprocessor and crystal. Reuse Mk I with Nether Star and high-capacity cell | Separate Mk I and Mk II results in order | Pass | Pass | Open |
| Kept | `arc_reactor_station` | `arc_reactor_station` | Combine core component, microprocessor and crystal. Reuse Mk I with Nether Star and high-capacity cell | Separate Mk I and Mk II results in order | Pass | Pass | Open |
| Kept | `armor_station` | `armor_station` | Install a weapon upgrade and change the helmet finish | Customized Mark III preview | Pass | Pass | Open |
| Kept | `charging_station` | `charging_station` | Power the station with the adjacent bank. Sneak-right-click with empty hand | Mark III docks locally and can be retrieved | Pass | Pass | Open |
| Kept | `energy_storage_block` | `charging_station` | Place a charged Capacitor Bank beside the station | FE is available for docked armor | Pass | Pass | Open |
| Kept | `arc_reactor_station` | `fluid_cooling` | Drive the pump from the side. Branch the pipe to both stations | Water reaches both reservoirs for cooling | Pass | Pass | Open |
| Kept | `charging_station` | `fluid_cooling` | Drive the pump from the side. Branch the pipe to both stations | Water reaches both reservoirs for cooling | Pass | Pass | Open |
| Added | `gold_titanium_casing` | `fluid_cooling` | Apply casing to the connected fluid pipe | Encased branch connects to both stations | Pass | Pass | Open |
| Kept | `stark_pump` | `fluid_cooling` | Drive the pump from the side. Branch the pipe to both stations | Water reaches both reservoirs for cooling | Pass | Pass | Open |
| Added | `gold_titanium_casing` | `kinetic_dynamo` | Right-click the rear shaft with the casing | An encased shaft still drives the dynamo | Pass | Pass | Open |
| Kept | `kinetic_dynamo` | `kinetic_dynamo` | Drive the rear shaft, then increase RPM | FE reaches the bank and charger | Pass | Pass | Open |
| Added | `programmable_nanomaterial` | `programmable_nanomaterial` | Start with Titanium Alloy. Apply Cobalt, Lithium Dust and an Arc Energy Crystal, then press. Repeat on the same piece | Two good units (85 percent) or one defective clump (15 percent) | Pass | Pass | Open |
| Kept | `stark_deployer` | `robotic_gantry` | Set arm input to the Depot and output to the assembly station. Trigger with a Deployer | Reactor transferred and assembly started | Pass | Pass | Open |
| Kept | `stark_mechanical_arm` | `robotic_gantry` | Set arm input to the Depot and output to the assembly station. Trigger with a Deployer | Reactor transferred and assembly started | Pass | Pass | Open |
| Kept | `suit_assembly_station` | `robotic_gantry` | Set arm input to the Depot and output to the assembly station. Trigger with a Deployer | Reactor transferred and assembly started | Pass | Pass | Open |
| Kept | `arc_reactor` | `sequenced_assembly` | Apply Gold-Titanium Armor Plating, Mk I and Repulsor Emitter Core to a Mark II chestplate, then press | Mark III chestplate after one pass | Pass | Pass | Open |
| Kept | `powered_chestplate` | `sequenced_assembly` | Apply Gold-Titanium Armor Plating, Mk I and Repulsor Emitter Core to a Mark II chestplate, then press | Mark III chestplate after one pass | Pass | Pass | Open |
| Kept | `repulsor_component` | `sequenced_assembly` | Apply Gold-Titanium Armor Plating, Mk I and Repulsor Emitter Core to a Mark II chestplate, then press | Mark III chestplate after one pass | Pass | Pass | Open |
| Kept | `stark_deployer` | `sequenced_assembly` | Apply Gold-Titanium Armor Plating, Mk I and Repulsor Emitter Core to a Mark II chestplate, then press | Mark III chestplate after one pass | Pass | Pass | Open |
| Kept | `suit_assembly_station` | `sequenced_assembly` | Apply Gold-Titanium Armor Plating, Mk I and Repulsor Emitter Core to a Mark II chestplate, then press | Mark III chestplate after one pass | Pass | Pass | Open |
| Kept | `gold_titanium_casing` | `stark_automation_tools` | Right-click a rotating shaft with the casing | Shaft becomes encased and keeps turning | Pass | Pass | Open |
| Kept | `stark_drill` | `stark_automation_tools` | Aim the powered drill at ore | The block in front breaks | Pass | Pass | Open |
| Kept | `stark_saw` | `stark_automation_tools` | Power the rear of a horizontal saw facing a log | The trunk is cut | Pass | Pass | Open |
| Added | `armor_plating` | `stark_processing` | Press one Titanium Ingot on a Depot | One Titanium Armor Plating | Pass | Pass | Open |
| Kept | `stark_crushing_wheel` | `stark_processing` | Feed Titanium Ore between inward-turning wheels | Raw Titanium drops onto the Depot | Pass | Pass | Open |
| Kept | `stark_millstone` | `stark_processing` | Mill Basalt | Chance of Titanium Nuggets | Pass | Pass | Open |
| Kept | `stark_mixer` | `stark_processing` | Mix one ingot each of Titanium, Iron, Cobalt and Brass with Coal over heat | Three Titanium Alloy Ingots | Pass | Pass | Open |
| Kept | `stark_press` | `stark_processing` | Press one Titanium Ingot on a Depot | One Titanium Armor Plating | Pass | Pass | Open |
| Kept | `suit_assembly_station` | `suit_assembly_station` | Load the four inputs and matching reusable blueprint | Cyan calibration and upgraded chestplate | Pass | Pass | Open |
| Added | `suit_gantry_platform` | `suit_gantry_platform` | Supply FE, cycle two bays with empty hand and buffer, walk on, exit and sneak back on | Boots first on equip, helmet first on return. Empty-hand sneak-click changes trigger mode | Pass | Pass | Open |
| Added | `suit_remote` | `suit_remote` | Sneak-click an accessible powered bay to link. Call Mark III, then Mark XLVI in air | Stage 2 stays docked. Stage 3 equips and the station pays FE | Pass | Pass | Open |

## Removed links

| Original component | Original scene | Reason and replacement |
| --- | --- | --- |
| `gold_titanium_encased_shaft` | `kinetic_dynamo` | No inventory item. Use Gold-Titanium Casing for this scene. |
| `suit_remote` | `charging_station` | Local charging and coolant do not explain dispatch. Use the dedicated remote scene. |
| `energy_storage_block` | `fluid_cooling` | The bank supplies FE. Use the local charging lesson. |
| `suit_remote` | `fluid_cooling` | Local charging and coolant do not explain dispatch. Use the dedicated remote scene. |
| `gold_titanium_encased_pipe` | `fluid_cooling` | No inventory item. Use Gold-Titanium Casing for this scene. |
| `programmable_nanomaterial` | `sequenced_assembly` | The Mark III recipe uses no nanomaterial. Use the dedicated two-pass scene. |
| `gold_titanium_encased_cogwheel` | `stark_automation_tools` | No inventory item. Use Gold-Titanium Casing for this scene. |
| `gold_titanium_encased_large_cogwheel` | `stark_automation_tools` | No inventory item. Use Gold-Titanium Casing for this scene. |

## Regression coverage

- The press check looks up the current pressing recipe. The reactor check ticks a real station and feeds its first output into the second recipe. Both use the same examples as the lessons.
- The remote check links a powered bay, verifies the Stage 2 rejection leaves the item and FE untouched, then sends a Stage 3 chestplate from the same bay.
- The asset tests check the deployed ingredients, loop count, output weights, item bindings, English captions and formatting. Server tests validate the block states in each schematic.
- For the gantry, leave the local buffer empty and clear the pad completely between visits. Check one automatic swap per visit and one action per fresh redstone pulse in pulse mode.

## Known issue outside these lessons

The client also logged a pre-existing invalid 67.5 degree rotation in the Tony's Wrench core model. This separate asset needs correction. It did not prevent Ponder playback.
