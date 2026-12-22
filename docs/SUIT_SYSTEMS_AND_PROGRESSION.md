# Suit Systems & Progression

This document summarizes all gameplay, suit tier, workstation, Combat Mode, Nanotech, Heavy Ordnance, and dispatch systems implemented in **Create: Stark Industries**.

## 1. Eight Suit Generations

Defined in [IronManSuitTier.java](../src/main/java/com/stark/ironman/item/armor/IronManSuitTier.java) and [ModArmorMaterials.java](../src/main/java/com/stark/ironman/registry/ModArmorMaterials.java):

| Tier ID | Stage | Defense (B/L/C/H) | Toughness / KB | Base Max FE | Reactor Gen/t | Speed / Jump / Step | Flight / Unibeam / Targeting | Modules | Repulsor CD (ticks) | Color Presets |
|---|---|---|---|---|---|---|---|---|---|---|
| `prototype` (Mark I) | 1 | 2 / 5 / 6 / 2 | 1.0 / 0.05 | 50,000 | 0 | +0.08 / +0.04 / 0.0 | No / No / No | 0 | 8 (N/A) | Yes |
| `mark_ii` | 2 | 3 / 6 / 8 / 3 | 2.0 / 0.10 | 160,000 | 90 | +0.15 / +0.06 / 0.3 | Yes / No / No | 1 | 8 | No |
| `powered` (Mark III) | 2 | 4 / 7 / 9 / 4 | 3.0 / 0.15 | 250,000 | 120 | +0.18 / +0.08 / 0.4 | Yes / No / No | 2 | 8 | Yes |
| `mark_v` (Briefcase) | 2 | 3 / 7 / 8 / 3 | 2.5 / 0.10 | 220,000 | 110 | +0.26 / +0.10 / 0.4 | Yes / No / No | 2 | 7 | No |
| `advanced` (Mark XLVI) | 3 | 5 / 8 / 10 / 5 | 4.0 / 0.25 | 1,000,000 | 350 | +0.28 / +0.12 / 0.5 | Yes / Yes / Yes | 4 | 5 | Yes |
| `war_machine` | 3 | 5 / 9 / 11 / 5 | 4.5 / 0.35 | 1,200,000 | 380 | +0.20 / +0.08 / 0.4 | Yes / Yes / Yes | 4 | 4 | No |
| `hulkbuster` | 3 | 6 / 10 / 12 / 6 | 5.5 / 0.60 | 1,500,000 | 420 | +0.12 / +0.08 / 0.6 | Yes / Yes / Yes | 4 | 6 | No |
| `nanotech` (Mark L) | 4 | 6 / 9 / 11 / 6 | 5.0 / 0.40 | 2,500,000 | 600 | +0.34 / +0.14 / 0.6 | Yes / Yes / Yes | 6 | 4 | No |

> Notes: All stat, mobility, fall-damage, Night Vision, modular multiplier, and signature suit role buffs (as well as full Hulkbuster scaling to `~1.68+` / `~3.1` blocks) require a complete **4/4 set** equipped. Individual pieces only provide base vanilla armor defense/toughness and piece-level core systems. Stage 2+ full suits grant full fall-damage immunity (`fallDamageReduction = 1.0F`; Stage 1 Prototype full suit grants `0.50F`).

## 2. Workstations & Modular Upgrading

1. **Suit Assembly Station (`SuitAssemblyStationBlockEntity`):**
   - Executes all **28 tier/slot assembly recipes** (`SuitAssemblyRecipes`: 7 upgraded tiers × 4 slots) converting Stage 1 -> Stage 2 -> Stage 3 -> Stage 4 gear, with rising-edge redstone & Deployer (`FakePlayer`) automation triggers plus comparator analog signals (`0`/`3`/`7`/`15`).
   - Optional reusable **Blueprints** (`SuitBlueprintItem`) eliminate unassisted failure risk (e.g. `15%` on Stage 3 Advanced) and cut FE cost.
   - **Carryover preservation (`createAssembledOutput`):** Preserves installed `SUIT_UPGRADES`, reactor capacity/output upgrades, `DataComponents.ENCHANTMENTS`, `CUSTOM_NAME`, `REPAIR_COST`, helmet preferences (`HELMET_OPEN`, `NIGHT_VISION_ENABLED`, `HUD_COMPACT`, `HELMET_STYLE`), and `SUIT_COLOR` (when supported by target tier).
2. **Charging Station (`ChargingStationBlockEntity`):**
   - Charges docked 4-piece suits (FE storage + fuel burning + energy cells), installs Arc Reactors (Mk I / Mk II while preserving reactor upgrades), installs Reactor Capacity/Output upgrades (`MAX_REACTOR_CAPACITY_UPGRADES = 4`, `MAX_REACTOR_OUTPUT_UPGRADES = 4`), and acts as a persistent remote telemetry dock (`SuitRemoteItem`), enforcing Curse of Binding checks when swapping suits in survival.
3. **Armor Customization Station (`ArmorStationBlockEntity`):**
   - Installs modular `SuitUpgradeType` upgrades respecting slot compatibility:
     - `ENERGY_CAPACITY`: Chestplate only
     - `MOVEMENT_SERVO`: Leggings only
     - `FLIGHT_EFFICIENCY` & `WEAPON_DAMAGE`: All armor slots
   - Cycles supported color finishes (`SuitColorPreset`), helmet visor geometry (`HelmetStyle`), and compact HUD mode; installs permanent Heavy attachments (War Machine / Hulkbuster) and unlocks Nanotech chips (Mark L).
4. **Arc Reactor Station (`ArcReactorStationBlockEntity`) & Energy Storage Block (`EnergyStorageBlockEntity`):**
   - Synthesizes Mk I & Mk II Arc Reactors using catalytic components + FE; transfers and buffers block FE cleanly via `NotifyingEnergyStorage` and `AdjacentEnergyCaches`.

## 3. Combat Mode & Manifested Projections

Managed server-authoritatively by [CombatModeController.java](../src/main/java/com/stark/ironman/suit/combatmode/CombatModeController.java) and [CombatModeEvents.java](../src/main/java/com/stark/ironman/suit/combatmode/CombatModeEvents.java):

- **Manifested Forms (`ManifestedForm`):**
  - **Mainhand Weapons:** `NANO_BLADE` (`12.0` dmg, `-2.2` spd), `NANO_CANNON_ARM` (`3.0` dmg), `NANO_MEGA_CANNON` (`4.0` dmg), `NANO_ZERO_CANNON` (`3.0` dmg), `NANO_HOOK_CANNON` (`2.0` dmg), `WM_ARC_TASER` (`2.0` dmg), `HB_JACKHAMMER_FIST` (`16.0` dmg).
  - **Offhand Shields:** `NANO_BUCKLER`, `AEGIS_SHIELD`.
  - **1st-Person & 3rd-Person Visibility:** `isArmMorph()` replaces held-item sticks cleanly via `ManifestedArmMorphClientExtensions` + `CombatModeClientEvents.onRenderHand`, while `NanoClientEvents.onRenderArm` and `HeavyClientEvents.onRenderArm` use `@SubscribeEvent(receiveCanceled = true)` so suit arm attachments render continuously in 1st person.
- **Anti-Storage & Anti-Duplication Rules:**
  - Displaced mainhand/offhand items are stashed cleanly in `CombatModeAttachment` and restored on retract (`Sneak+Z`, `Q`, container open, respawn, or armor unequip/suit loss).
  - Item tosses (`Q`), offhand swaps (`F`), death drops, and container clicks/moves on manifested stacks are canceled server-side, and misplaced manifested items are purged on inventory tick.

## 4. Mark L Nanotech Attachments (9 Modules)

Defined in [NanoAttachmentType.java](../src/main/java/com/stark/ironman/suit/nano/NanoAttachmentType.java):

| ID | Category | Mode | Cooldown | FE Cost | Role |
|---|---|---|---|---|---|
| `nano_wings` | Mobility | Toggle | 16t | 120 (+periodic) | +25% flight thrust |
| `heat_pulse_thrusters` | Mobility | Instant | 40t | 2,400 | High-impulse dash & burst AoE |
| `displacer_sentries` | Support | Toggle | 10t | 200 (+periodic) | 4x floating sentries (+45% blast amp & zap) |
| `hook_cannon` | Utility | Instant | 16t | 600 | Zip grapple to blocks / yank targets (`NanoHookEntity`) |
| `cannon_arm` | Offense | Instant | 14t | 1,800 | Rapid forearm explosive micro-ordnance (`NanoCannonShellEntity`) |
| `mega_cannon` | Offense | Instant | 130t | 22,000 | Heavy plasma blast beam (`NanoCannonShellEntity`) |
| `zero_cannon` | Offense | Instant | 100t | 14,000 | Zero-Point Stasis suspension & downward slam |
| `blade_buckler` | Arsenal | Toggle / Combat Mode | 8t | 450 | Mainhand energy blade cleave + offhand physical buckler |
| `aegis_shield` | Defense | Toggle / Combat Mode | 10t | 500 (+periodic) | Reactive Absorption barrier + hard-light projectile reflection |

## 5. Heavy Ordnance & Siege Systems (7 Modules)

Defined in [HeavyAttachmentType.java](../src/main/java/com/stark/ironman/suit/heavy/HeavyAttachmentType.java):

- **War Machine (`WAR_MACHINE`):**
  - `wm_shoulder_minigun` (8t CD, 450 FE): Manual 3-round bursts + toggleable autonomous Shoulder Auto-Turret (`J` / `Sneak+Z`).
  - `wm_missile_pods` (36t CD, 3,500 FE): 4x homing micro-missiles (`HeavyMicroMissileEntity`).
  - `wm_sonic_cannon` (50t CD, 4,200 FE): Concussive sonic boom cone breaking brittle ice/glass safely within build permissions.
  - `wm_nonlethal_taser` (30t CD, 1,800 FE): High-voltage arc stun locking targets at >= 1 HP.
- **Hulkbuster (`HULKBUSTER`):**
  - `hb_jackhammer_arm` (24t CD, 4,500 FE): Empty-hand / Combat Mode piston smash with bonus armor-crushing damage & protected 3x3 breach.
  - `hb_missile_pods` (44t CD, 4,800 FE): 6x heavy cluster homing missiles.
  - `hb_seismic_stomp` (42t CD, 4,200 FE): Standing seismic shockwave + supercharged aerial Ground Pound.

## 6. Suit Call, Briefcase & Telemetry Dispatch

- **Mark V Briefcase (`SuitBriefcaseItem` + `BriefcaseSuitComponent`):** Folds all 4 worn/carried Mark V armor pieces (`Sneak+Right-Click`) and hot-swaps them onto the wearer (`Right-Click` or `K`), displacing existing armor into inventory while respecting Curse of Binding.
- **Suit Remote & Veronica (`SuitRemoteItem` + `SuitDispatchHelper` + `VeronicaPodEntity`):** Links (`Sneak+Right-Click`) to any `ChargingStationBlockEntity` (maintaining temporary NeoForge chunk tickets via `IronManMod.SUIT_CALL_TICKETS`) to either direct-swap Stage 3+ suits or launch an orbital `VeronicaPodEntity` for Hulkbuster.

## 7. Configurable Balance & Client Defaults (`IronManConfig` & `IronManClientConfig`)

Key defaults in [IronManConfig.java](../src/main/java/com/stark/ironman/config/IronManConfig.java):
- `[energy]`: Max FE configurable for all 8 tiers (`50k`–`2.5M`), `arcReactorGenMk1 = 120` FE/t, `arcReactorGenMk2 = 350` FE/t, `chargingStationTransferRate = 4,000` FE/t, `chargingStationWirelessRadius = 2.2`
- `[flight]`: `flightEnergyCost = 60` FE/t (`baseFlightSpeed = 0.085`, `boostFlightSpeed = 0.16`)
- `[weapons]`: `repulsorDamage = 9.0` (`1,500` FE) · `unibeamDamage = 28.0` (`35,000` FE, `200t` CD) · `groundPoundDamage = 16.0` (`6.0` radius, `5,000` FE), plus Nanotech/Heavy multipliers, block-breaking toggles (`allowJackhammerBlockBreaking`, `allowSonicCannonBlockBreaking`, `allowSeismicSurfaceCracking`), and `cgsAmmoMode`
- `[assembly]` & `[tiers.<tier>]` & `[create]`: Assembly energy/risk multipliers, `allowAutomatedRedstoneAssembly`, per-tier speed/energy/damage multipliers, `kineticDynamoFePerRpm = 8`, `kineticDynamoStressImpact = 4.0`, `starkMachineStressScale = 1.0`
- `[hud]` & [IronManClientConfig.java](../src/main/java/com/stark/ironman/config/IronManClientConfig.java): `defaultHostileHighlight = true`, `enableJarvisVoice = true` (server), per-player toggle (`O`, `/ironman jarvis`, or station tab), J.A.R.V.I.S. volume/channel filters, HUD subtitle banner, and HUD margins/opacity.
