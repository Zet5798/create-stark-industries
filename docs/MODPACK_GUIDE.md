# Modpack & Datapack Integration Guide — Create: Stark Industries

Customize **Suit Assembly Station** progression and rebalance **all 8 armor tiers** using standard Minecraft 1.21.1 datapacks, NeoForge DataMaps, KubeJS, or FTB Quests — no Mixins required.

---

## 1. Custom / Overridden `ironman:suit_assembly` Recipes

Built-in recipes live at `data/ironman/recipe/suit_assembly/<tier>_<slot>.json` (28 files: 7 upgraded tiers × 4 slots). Override any file in a datapack with the same path, or add new recipe IDs under your own namespace.

### Datapack JSON Schema
```json
{
  "type": "ironman:suit_assembly",
  "target_tier": "mark_ii",
  "slot": "chestplate",
  "base": { "item": "ironman:prototype_chestplate" },
  "core": [
    { "item": "ironman:arc_reactor" },
    { "tag": "c:storage_blocks/gold" }
  ],
  "plating": { "item": "ironman:armor_plating" },
  "tech": { "item": "ironman:magnetic_stabilizer" },
  "blueprint": "ironman:blueprint_mark_ii",
  "result": "ironman:mark_ii_chestplate",
  "energy_cost": 4000,
  "failure_chance": 0.0,
  "defect_output": "ironman:damaged_processor"
}
```
- `target_tier`: `prototype`, `mark_ii`, `powered`, `mark_v`, `advanced`, `war_machine`, `hulkbuster`, `nanotech`.
- `slot`: `helmet`/`head`, `chestplate`/`chest`, `leggings`/`legs`, `boots`/`feet`.
- `base`, `core`, `plating`, `tech`: any standard MC 1.21 `Ingredient` (single item, tag, or array).
- `blueprint` & `defect_output`: optional item IDs. Using the matching Blueprint grants 0% defect risk and `-25%` FE cost.

### KubeJS Example (`kubejs/server_scripts/stark_assembly.js`)
```js
ServerEvents.recipes(event => {
  event.remove({ id: 'ironman:suit_assembly/nanotech_chestplate' })
  event.custom({
    type: 'ironman:suit_assembly',
    target_tier: 'nanotech',
    slot: 'chestplate',
    base: { item: 'ironman:advanced_chestplate' },
    core: { item: 'ironman:nanobot_controller' },
    plating: { item: 'ironman:programmable_nanomaterial' },
    tech: { item: 'create:precision_mechanism' },
    blueprint: 'ironman:blueprint_nanotech',
    result: 'ironman:nanotech_chestplate',
    energy_cost: 60000,
    failure_chance: 0.25,
    defect_output: 'ironman:defective_nanomaterial'
  })
})
```

---

## 2. Suit Tier Stat Overrides (NeoForge DataMap)

Attach overrides at `data/ironman/data_maps/armor_material/suit_tier_overrides.json`.
Precedence: **DataMap override → `ironman-common.toml` → built-in tier default**.
Synced automatically to joining clients.

```json
{
  "replace": false,
  "values": {
    "ironman:mark_ii": {
      "flight_speed_multiplier": 1.55,
      "max_energy": 200000
    },
    "ironman:hulkbuster": {
      "max_energy": 2200000,
      "weapon_damage_scale": 1.45,
      "upgrade_slots": 6
    },
    "ironman:nanotech": {
      "generation_per_tick": 450,
      "flight_energy_multiplier": 0.85,
      "repulsor_cooldown_ticks": 5
    }
  }
}
```
Supported optional fields:
`max_energy` (`1000..100000000`), `generation_per_tick` (`0..100000`), `movement_speed_bonus` (`0..2`), `jump_strength_bonus` (`0..1`), `step_height_bonus` (`0..3`), `fall_damage_reduction` (`0..1`), `flight_energy_multiplier` (`0..10`), `flight_speed_multiplier` (`0.1..5`), `weapon_damage_scale` (`0..10`), `repulsor_cooldown_ticks` (`1..200`), `upgrade_slots` (`0..16`).

---

## 3. FTB Quests / Create Chapter Progression Snippet

```snbt
{
  title: "Chapter: Stark Industries"
  icon: "ironman:arc_reactor"
  quests: [
    {
      title: "Prototype Rig (Mark I)"
      tasks: [{ type: "item", item: "ironman:prototype_chestplate" }]
      rewards: [{ type: "item", item: "ironman:blueprint_mark_ii" }]
    },
    {
      title: "Kinetic Foundry"
      tasks: [
        { type: "item", item: "ironman:kinetic_dynamo" }
        { type: "item", item: "ironman:suit_assembly_station" }
      ]
      rewards: [{ type: "item", item: "create:brass_hand" }]
    },
    {
      title: "House Party Hangar"
      tasks: [
        { type: "item", item: "ironman:charging_station", count: 3L }
        { type: "item", item: "ironman:suit_remote" }
      ]
    }
  ]
}
```
