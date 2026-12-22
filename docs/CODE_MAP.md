# Code Map — `ironman` (Create: Stark Industries)

197 main Java files, 16 JUnit tests, 8 GameTest classes. No Mixins; single AT: `ServerGamePacketListenerImpl.aboveGroundTickCount`. Resources under `src/main/resources/` are hand-authored (`neoforge.mods.toml` is templated from `src/main/templates/`).

```mermaid
flowchart LR
  Mod["IronManMod (common)"] --> Reg["registry/ (13)"]
  Mod --> Ev["event/ + suit/*Events"]
  Mod --> Net["network/ (19)"]
  Mod --> CC["compat/create/ (14, guarded)"]
  ModC["IronManModClient (CLIENT)"] --> Cli["client/ (48)"]
  ModC --> CCC["CreateCompatClient + ponder/ (guarded)"]
  Reg --> Blk["block/ + entity/ (13)"]
  Reg --> Itm["item/ (16)"]
  Reg --> Ent["entity/ (7)"]
  Reg --> Mnu["menu/ (5)"]
  Blk --> En["energy/ (4)"]
  Blk --> Suit["suit/ (34)"]
  Itm --> Suit
  Ev --> Suit
  Net --> Suit
  Cli --> Mnu
  Cli --> Suit
  Cli --> Net
  JEI["compat/jei/ (7, client)"] --> Suit
  JEI --> CC
  Cfg["config/ (2)"] --> Suit
  Cfg --> Cli
```

## Package Pointers
| Package | Hub / Key Files | Role & Coupling |
| --- | --- | --- |
| `com.stark.ironman` | `IronManMod` | Registers all `DeferredRegister`s, `SUIT_CALL_TICKETS`, GameTests, `IronManConfig`, guarded `CreateCompat.register`. |
| `registry/` | `ModBlocks`, `ModItems`, `ModBlockEntities`, `ModEntities`, `ModMenus`, `ModRecipes`, `ModDataMaps`, `ModDataComponents`, `ModAttachments`, `ModCapabilities`, `ModArmorMaterials`, `ModCreativeTabs`, `ModSounds` | Central wiring. `SUIT_SETS` maps `IronManSuitTier -> ArmorItem.Type`. `TONYS_WRENCH` & 6 station BEs swap to `CreateCompat::create*` when Create is loaded. |
| `recipe/` + `data/` | `SuitAssemblyRecipe`, `SuitAssemblyRecipeInput`, `SuitTierOverride` | Data-driven `ironman:suit_assembly` recipes (28 JSONs) and synced `ironman:suit_tier_overrides` DataMap on `Registries.ARMOR_MATERIAL`. |
| `config/` | `IronManConfig`, `IronManClientConfig` | Common/client `ModConfigSpec` with `safe*` fallback helpers. `IronManConfig` static-init reads `IronManSuitTier.values()`. |
| `energy/` | `NotifyingEnergyStorage`, `SuitItemEnergyStorage`, `SuitEnergyHelper`, `AdjacentEnergyCaches` | FE storage, item energy wrapper, suit power math, neighbor push via `BlockCapabilityCache`. |
| `block/` + `block/entity/` | `ChargingStation*`, `ArcReactorStation*`, `ArmorStation*`, `SuitAssemblyStation*`, `EnergyStorage*`, `HoloTable*`, `StationBlockEntityHelper` | Stations, BEs, shared coolant/sync/drop helpers. |
| `menu/` | `*StationMenu` (4), `StationMenuHelper` | Container menus; 16-bit masked int `DataSlot` sync; `clickMenuButton` actions. |
| `item/` | `armor/IronManSuitTier`, `IronManArmorItem`, `IronManSuitHelper`, `ArcReactorItem`, `SuitBriefcaseItem`, `SuitRemoteItem`, `TonysWrenchItem`/`Helper`, `Manifested*` | Armor tiers, reactor/briefcase/remote/wrench logic, manifested hand weapons/shields. |
| `entity/` | `RepulsorBlastEntity`, `NanoHookEntity`, `NanoCannonShellEntity`, `HeavyMicroMissileEntity`, `VeronicaPodEntity`, `HousePartySentryEntity`, `ProjectileCombatHelper` | Projectiles, Hulkbuster drop pod, autonomous House Party sentries. |
| `suit/` | `SuitFlightController`, `SuitCombatController`, `SuitDispatchHelper`, `HousePartyController`, `SuitAssemblyRecipes`, `SuitTargetingHelper`, `SuitStateAttachment`, `LinkedHangarComponent`, `JarvisVoiceController`, `IronManCommands` | Shared suit gameplay, flight, assembly recipes, multi-dock dispatch, House Party Protocol, J.A.R.V.I.S. triggers. |
| `suit/nano/` | `NanoCombatController`, `NanoArmorEvents`, `NanoStateAttachment`, `NanoAttachmentsComponent`, `NanoAttachmentType` | Mark L nanotech attachments, shield, hook, stasis, sentries, wings. |
| `suit/heavy/` | `HeavyCombatController`, `HeavyArmorEvents`, `HeavyStateAttachment`, `HeavyAttachmentsComponent`, `HeavyAttachmentType`, `CgsAmmoHelper` | War Machine & Hulkbuster ordnance + optional `cgs` lookup via `BuiltInRegistries`. |
| `suit/combatmode/` | `CombatModeController`, `CombatModeEvents`, `CombatModeAttachment`, `ManifestedForm`, `ManifestedWeaponComponent` | Manifested held/offhand weapon & shield lifecycle and anti-dupe enforcement. |
| `event/` | `IronManArmorEvents`, `IronManFlightEvents` | Armor tick/effects, Hulkbuster scale modifiers, player sync pump (`% 10` flight, `% 20` nano/heavy), respawn/dim events. |
| `network/` | `ModNetworking`, `ClientPayloadHooks` + 17 `*Payload`s | Version `"2"` NeoForge payloads; all 6 S2C payloads dispatch client logic via `ClientPayloadHooks` (registered from `IronManModClient`) with zero client imports in `network/`. |
| `client/` | `IronManModClient`, `*ClientEvents` (4), `*Keybinds` (3), `hud/` (3), `model/` (3), `render/` (20), `screen/` (7), `audio/` (2), `particle/` (1) | Dist.CLIENT only. Models, entity/block/VFX renderers, HUD layers, GUI screens, keybinds, audio, creative tab banners. |
| `compat/create/` | `CreateCompat`, `CreateCompatClient`, `StarkCreateMachines`, `KineticDynamoBlock*`, `GoldTitaniumEncasedBlocks`, `CreateGoggleWorkstations`, `CreateDisplaySources`, `CreateArmInteractionPoints`, `CreateTonysWrenchItem`, `CreateGameTestHelper`, `ponder/*` | Optional Create 6.0.11 / Ponder 1.0.92 / Flywheel 1.0.7 integration. Never imported outside `compat/create/` (except `IronManJeiPlugin` guarded branch). |
| `compat/jei/` | `IronManJeiPlugin` (client), `IronManJeiRecipes`, 4 `*JeiCategory`, `IronManJeiCategoryHelper` | Optional JEI 19 integration; imports client screen/GUI classes. |
| `compat/curios/` | `CuriosCompat` | Optional Curios 9.5.x integration (`belt`/`charm`/`back` slots for `SuitRemoteItem` & `SuitBriefcaseItem`). Guarded by `IronManMod.isCuriosLoaded()`. |
| `gametest/` | `IronManMilestone1..8Tests` | Registered unconditionally in `IronManMod`; Create cases gated via `IronManMod.isCreateLoaded()`. |

## Hard Invariants
- **Sidedness & optional compat:** Zero `net.minecraft.client.*` / `com.mojang.blaze3d.*` / `IronManClientConfig` outside `client/`, `CreateCompatClient`, `compat/create/ponder/`, and `compat/jei/`. Never import Create/Ponder/Flywheel/Registrate outside `compat/create/` or Curios outside `compat/curios/`; guard every call with `IronManMod.isCreateLoaded()` / `IronManMod.isCuriosLoaded()`. `CreateCompat::create*` factories called from `ModItems`/`ModBlockEntities` must return common supertypes (`Item`, base `*BlockEntity`). Create setup hooks (`BlockStressValues`, `EncasingRegistry`, `CreateDisplaySources`, `BlockMovementChecks`, `GogglesItem`) run inside `FMLCommonSetupEvent#enqueueWork`. `CgsAmmoHelper` & `JarvisVoiceController` resolve optional items only by `BuiltInRegistries.ITEM.getOptional(...)`.
- **Registry init order:** `IronManSuitTier.armorMaterialSupplier` must stay lazy (`() -> ModArmorMaterials.*`) because `IronManConfig`'s static initializer loops `IronManSuitTier.values()`. `GoldTitaniumEncasedBlocks` intentionally have no `BlockItem`.
- **Data-driven recipes & DataMap precedence:** `SuitAssemblyRecipes.getAll(level)` queries `RecipeManager` (`ironman:suit_assembly`) and falls back to the built-in 28 only when `level == null` or empty. Keep `data/ironman/recipe/suit_assembly/*.json` synced if built-ins change. `ModDataMaps.SUIT_TIER_OVERRIDES` overrides `IronManConfig` and `IronManSuitTier` defaults (`DataMap > config > enum`).
- **Attachments & lifecycle:** `SUIT_STATE`, `NANO_STATE`, `HEAVY_STATE` use `.copyOnDeath()`. `COMBAT_MODE` intentionally does NOT — retract in `LivingDeathEvent` (safety net in `LivingDropsEvent`). `SuitStateAttachment.lockedTargetEntityId`, `NanoStateAttachment.zeroStasisTargetId`, and `NanoStateAttachment.hookEntityId` are dimension-local entity IDs; reset on respawn and dimension change (`hookEntityId` resets to `-1` on NBT load).
- **Energy & BE persistence:** `NotifyingEnergyStorage.addInternal`/`consumeInternal`/`setEnergy` do NOT fire `setChanged()` — callers (including `AdjacentEnergyCaches.pushToNeighbors`) must check `prev != curr` and call `setChanged()`. `ChargingStationBlockEntity.energyStorage` `maxExtract` (`10_000`) caps single calls (loop `extractEnergy`/`receiveEnergy` for larger costs like `HOUSE_PARTY_ENERGY_COST`). `SuitEnergyHelper.hasSuitPower` checks chestplate + Stage 2+ reactor tier only; callers of `consumePieceOrSuitEnergy` must verify suit/chest power first.
- **Chunk tickets:** `IronManMod.SUIT_CALL_TICKETS` keys on `BlockPos dockPos` (non-ticking). Pair `forceChunk(true)` + `getChunk` with `forceChunk(false)` inside `try/finally` only when `!wasLoaded`.
- **Combat Mode anti-dupe:** Only `CombatModeController.deployOrMorph` creates `ManifestedWeaponItem`/`ManifestedShieldItem` (tagged with `MANIFESTED_ATTACHMENT`: `ownerId` + `formId`). `enforceInventoryTick` deletes stacks failing owner or exact-reference (`==`) slot checks. Always run attachment activation hooks when morphing in Combat Mode (and never hold `allowDrop=false` pending restores across `keepInventory=true` death without clone handling).
- **Station slots, buttons & JEI constants:** Keep indices/IDs synced across BE, Menu, `ModCapabilities`, `SuitAssemblyRecipes`, `IronManJeiRecipes`, `CreateDisplaySources`, Ponder, and Screens:
  - `ChargingStation`: `0=HEAD, 1=CHEST, 2=LEGS, 3=FEET, 4=REACTOR, 5=UPGRADE_FUEL` (`SuitDispatchHelper.DOCK_SLOTS = 0..3`; `ChargingStationItemHandler` blocks extracting `4..5` and uncharged armor; btn `0..1`).
  - `ArcReactorStation`: `0=CORE, 1=CATALYST, 2=CRYSTAL, 3=OUTPUT` (`outputSlot=3`; `IronManJeiRecipes` hard-codes `9_600` FE = `80 * 120`; `completeAssembly` assumes `ArcReactorItem` stacks to 1).
  - `ArmorStation`: `0=ARMOR, 1=MODULE` (no `ItemHandler`; btn `0..3`).
  - `SuitAssemblyStation`: `0=BASE, 1=CORE, 2=PLATING, 3=TECH, 4=BLUEPRINT, 5=OUTPUT` (`outputSlot=5`; btn `0`; `SuitAssemblyRecipes.isValidInputForSlot` hard-codes `0..4`).
  - `CreateDisplaySources.EnergyBufferDisplaySource` hard-codes `KineticDynamoBlockEntity.MAX_BUFFER` (`100_000`).
- **Wrench & Create reflection:** `TonysWrenchHelper` skips `kinetic_dynamo` and blocks outside `ironman:wrench_pickup` (left to Create `IWrenchable`). `CreateTonysWrenchItem#initializeClient` must stay a no-op. Create 6.0.11 private reflection lives in `StarkCreateMachines.StarkDeployerBlockEntity` (`invHandler`, `initHandler`) and `CreateCompatClient.StarkArmVisual` (`ArmVisual.models`, `ArmBlockEntity.goggles`).
- **Client models, layers, UI & assets:**
  - `IronManArmorModel` = `512x512` `LayerDefinition` (`0.5F` detail rigs); `Nano*`/`HeavyArmorAttachmentModel` = `256x256` backed by `512x512` PNGs (`nano_attachments{,_glow,_translucent}.png` share identical UVs). Keep `getChild(...)` names matched to `createLayerDefinition()`.
  - `HeavyArmorAttachmentModel` Hulkbuster offsets must match `IronManArmorModel.applyDetailScales`.
  - Entity layer order: `IronManEmissiveLayer` -> `NanoAttachmentsRenderLayer` -> `HeavyAttachmentsRenderLayer`. HUD order: `CROSSHAIR` -> `suit_hud` -> `nano_attachments_hud` -> `heavy_attachments_hud`.
  - `IronManClientEvents.onRenderArm` cancels `RenderArmEvent`; `NanoClientEvents`/`HeavyClientEvents.onRenderArm` must keep `receiveCanceled = true`.
  - `TonysWrenchBakedModel` wraps `ModelResourceLocation.inventory(ironman:tonys_wrench)`; `TonysWrenchRenderer` requires `item/tonys_wrench/{core,body}` in `RegisterAdditional`.
  - `CreativeTabBannerRenderer` expects `TAB_SPACER` with `CUSTOM_DATA` `"stark_banner"` + `"stark_col"=0` at `slot % 9 == 0` in slots `0..44`.
  - Every `supportsColorPresets()` tier (all except `PROTOTYPE`) x non-`CLASSIC` `SuitColorPreset` needs `textures/models/armor/ironman_<tier>_<preset>.png`.
  - Every Ponder `.addStoryBoard("<id>", ...)` needs `assets/ironman/ponder/<id>.nbt`.
- **Ambient NV & combat targeting:** `ProjectileCombatHelper.isValidLivingTarget(owner, target)` returns `true` for hittable non-allied living targets. `IronManArmorEvents.onEquipmentChange` strips ambient night vision (`isAmbient && !showIcon && duration <= 260`), coupled to `IronManArmorItem.inventoryTick` (`240`).
