---
trigger: glob
globs: "**/src/main/java/**/*.java"
description: "Enforce dedicated-server client isolation, optional-mod compat boundaries, logical side checks, and safe networking across Java sources."
---

# Client/Server Sidedness & Compat Isolation Rules

1. **Strict Client Package Separation:** Keep renderers (`client/render/`), models (`client/model/`), `Screen` subclasses (`client/screen/`), HUD overlays (`client/hud/`), particles (`client/particle/`), audio (`client/audio/`), key mappings (`ModKeybinds`, `NanoKeybinds`, `HeavyKeybinds`), and client event handlers (`IronManModClient`, `*ClientEvents`) inside `com.stark.ironman.client.*` on `Dist.CLIENT`, plus Create client/ponder code strictly under `CreateCompatClient` and `compat/create/ponder/`.
2. **No Client Classloading on Dedicated Servers:** Never reference `Minecraft.getInstance()`, `LocalPlayer`, `PoseStack`, `Screen`, `ParticleEngine`, `IronManClientConfig`, or any `net.minecraft.client.*` / `com.mojang.blaze3d.*` import inside `block/`, `item/`, `entity/`, `suit/`, `energy/`, `event/`, `menu/`, `network/`, or `registry/`. Avoid lambdas inside common classes that capture client-only classes even behind `if (level.isClientSide)`.
3. **Optional Compat Isolation (Create / Ponder / Flywheel / JEI / CGS):** Never import `com.simibubi.create.*`, `net.createmod.*`, `dev.engine_room.flywheel.*`, `mezz.jei.*`, or `com.tterrag.registrate.*` outside `compat/create/` and `compat/jei/`. Gate calls through `IronManMod.isCreateLoaded()` or `ModList.get().isLoaded(...)` so headless servers and Create-less clients never fail class verification.
4. **Logical Side Guards:** Check `level.isClientSide` before running simulation mutations, inventory changes, entity spawning (`RepulsorBlastEntity`, `NanoHookEntity`, `VeronicaPodEntity`, etc.), energy transfers, or block updates. Server-only logic must live under `if (!level.isClientSide)`.
5. **Syncing BlockEntity & Suit State:** Override `getUpdateTag(HolderLookup.Provider)` and `getUpdatePacket()` on stations cleanly (`StationBlockEntityHelper`) and call `level.sendBlockUpdated(...)`—or dispatch `SuitStateSyncPayload` / `NanoStateSyncPayload` / `HeavyStateSyncPayload` / `CombatModeSyncPayload`—only when visible state actually changes, never unconditionally every tick.
6. **Untrusted Client Packets:** Treat every incoming `playToServer` `CustomPacketPayload` as untrusted. Enqueue server work with `context.enqueueWork(...)` and verify reach distance, open `AbstractContainerMenu` match, equipped suit set/tier, unlocked attachment, and FE/resource availability server-side.
