# Third-Party Client Compatibility & Manual QA Checklist

The automated test suite verifies compilation, JUnit logic/asset parity, and headless NeoForge GameTests (standalone and with Create 6.0.11). In-client rendering checks against external third-party mods require a GUI client launch and are tracked below.

## Integration Matrix

| Mod | Rendering / Gameplay Hook | Known Considerations & Mitigations | Status |
| --- | --- | --- | --- |
| **Iris / Oculus + LabPBR Shaders** | `1024x1024` armor / `512x512` attachment atlases with `_n` / `_s` / `_glow` LabPBR maps; `RenderType.armorCutoutNoCull` & `RenderType.eyes`; `SuitWorldVfxRenderer` flushes `RenderType.lines()` | No global `buffers.endBatch()` calls remain. Verify bloom/specular response on `_glow` and `_s` maps and confirm translucent `nano_attachments_translucent.png` hex shields sort cleanly. | Needs manual GUI check |
| **First-Person Model** | `IronManClientEvents.onRenderArm` cancels `RenderArmEvent` (`NanoClientEvents`/`HeavyClientEvents` subscribe with `receiveCanceled = true`); `CombatModeClientEvents.onRenderHand` | Native first-person suit legs were removed, avoiding duplicate leg overlap. Confirm arm-morph weapons remain visible and scaled cleanly. | Needs manual GUI check |
| **Shoulder Surfing Reloaded** | `RenderPlayerEvent.Pre` (`EventPriority.LOWEST`) + `Post` (`entityId`-guarded stack); `SuitTargetingHelper.scanCrosshairTarget` uses player look vector | Flight pitch/roll pose stack pushes are matched safely on cancel. Verify crosshair target lock aligns with decoupled third-person camera and `IronManEmissiveLayer` / wings render cleanly from over-the-shoulder angles. | Needs manual GUI check |
| **Curios** | Optional `compileOnly` (`9.5.1+1.21.1`); isolated `compat/curios/CuriosCompat` guarded by `IronManMod.isCuriosLoaded()`; tags in `data/curios/tags/item/{belt,charm,back}.json` and `data/ironman/curios/entities/player.json` | `SuitDispatchHelper.handleCallKeybind`, `SuitRadialWheelScreen`, `HangarRemoteScreen`, and `HangarActionPayload` (`CURIOS_SLOT = -2`) fall back to Curios-equipped `SuitRemoteItem` / `SuitBriefcaseItem` when vanilla inventory has none. | Needs manual GUI check with Curios |

## Manual Verification Smoke Checklist
1. Equip **Mark III** + **Mark L** + **Hulkbuster** with shaders enabled: verify normal/specular bevels, emissive arc/eye glow, and zero z-fighting on first-person gauntlets.
2. Trigger **Unibeam charge**, **Aegis Shield**, **HangarRemoteScreen** (`Sneak+Right-Click` air with `SuitRemoteItem`), and **House Party Protocol** (`HousePartySentryRenderer`) with and without shaders.
3. With *First-Person Model* installed, verify clean transitions across `F5` camera modes.
4. Confirm `F3+T` resource reload re-bakes `IronManArmorModel` and attachment models without stale textures.
