package com.stark.ironman.entity;

import com.stark.ironman.IronManMod;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.HeavyVfxPayload;
import com.stark.ironman.registry.ModEntities;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.JarvisVoiceController;
import com.stark.ironman.suit.LinkedDockComponent;
import com.stark.ironman.suit.SuitDispatchHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Dramatic orbital drop containment pod ("Veronica") carrying a Hulkbuster armor set
 * from orbit straight down onto the calling player before exploding open and auto-equipping.
 */
public class VeronicaPodEntity extends Entity {
    private static final int MAX_DROP_TICKS = 26;
    private static final EntityDataAccessor<CompoundTag> DATA_TARGET_POS =
            SynchedEntityData.defineId(VeronicaPodEntity.class, EntityDataSerializers.COMPOUND_TAG);

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private transient Player fallbackOwner;
    @Nullable
    private LinkedDockComponent linkedDock;
    private final NonNullList<ItemStack> armorPieces = NonNullList.withSize(4, ItemStack.EMPTY);
    private boolean delivered = false;

    public VeronicaPodEntity(EntityType<? extends VeronicaPodEntity> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public VeronicaPodEntity(
            Level level,
            Player owner,
            @Nullable LinkedDockComponent linkedDock,
            ItemStack[] pieces
    ) {
        this(ModEntities.VERONICA_POD.get(), level);
        this.ownerUuid = owner.getUUID();
        this.fallbackOwner = owner;
        this.linkedDock = linkedDock;
        for (int i = 0; i < 4 && i < pieces.length; i++) {
            this.armorPieces.set(i, pieces[i] == null ? ItemStack.EMPTY : pieces[i].copy());
        }
        double startY = Math.min(level.getMaxBuildHeight() - 2.0D, owner.getY() + 30.0D);
        this.setPos(owner.getX(), startY, owner.getZ());
        this.setDeltaMovement(0.0D, -1.65D, 0.0D);
        updateSyncedTarget(owner.getX(), resolveDropGroundY(level, owner.getX(), owner.getY(), owner.getZ()), owner.getZ());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_TARGET_POS, new CompoundTag());
    }

    private boolean hasSyncedTarget = false;
    private double lastSyncedTargetX;
    private double lastSyncedTargetY;
    private double lastSyncedTargetZ;

    public void updateSyncedTarget(double x, double y, double z) {
        if (hasSyncedTarget) {
            double dx = x - lastSyncedTargetX;
            double dy = y - lastSyncedTargetY;
            double dz = z - lastSyncedTargetZ;
            if (dx * dx + dy * dy + dz * dz <= 0.01D) {
                return;
            }
        }
        hasSyncedTarget = true;
        lastSyncedTargetX = x;
        lastSyncedTargetY = y;
        lastSyncedTargetZ = z;
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", x);
        tag.putDouble("y", y);
        tag.putDouble("z", z);
        this.entityData.set(DATA_TARGET_POS, tag);
    }

    public Vec3 getSyncedTargetPos() {
        CompoundTag tag = this.entityData.get(DATA_TARGET_POS);
        if (tag.contains("x") && tag.contains("y") && tag.contains("z")) {
            return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        }
        return new Vec3(getX(), resolveDropGroundY(level(), getX(), getY(), getZ()), getZ());
    }

    private static double resolveDropGroundY(Level level, double x, double refY, double z) {
        BlockPos.MutableBlockPos cursor = BlockPos.containing(x, refY, z).mutable();
        BlockPos.MutableBlockPos below = new BlockPos.MutableBlockPos();
        int minY = Math.max(level.getMinBuildHeight(), (int) Math.floor(refY) - 18);
        while (cursor.getY() > minY) {
            below.set(cursor.getX(), cursor.getY() - 1, cursor.getZ());
            if (!level.isLoaded(below) || !level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
                break;
            }
            cursor.move(0, -1, 0);
        }
        if (cursor.getY() <= minY) {
            return refY;
        }
        return cursor.getY();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(
                        ParticleTypes.FLAME,
                        getX() + (random.nextDouble() - 0.5D) * 0.65D,
                        getY() + 1.4D,
                        getZ() + (random.nextDouble() - 0.5D) * 0.65D,
                        0.0D, 0.14D, 0.0D
                );
                level().addParticle(
                        ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        getX() + (random.nextDouble() - 0.5D) * 0.5D,
                        getY() + 1.7D,
                        getZ() + (random.nextDouble() - 0.5D) * 0.5D,
                        0.0D, 0.08D, 0.0D
                );
            }
            return;
        }

        if (!(level() instanceof ServerLevel serverLevel) || delivered) {
            return;
        }

        Player owner = resolveOwner(serverLevel);
        if (owner == null || owner.level() != serverLevel || !owner.isAlive() || owner.isSpectator()) {
            refundAndDiscard();
            return;
        }

        // Gently home X/Z toward the calling player during the 1-second orbital plunge
        updateSyncedTarget(owner.getX(), resolveDropGroundY(serverLevel, owner.getX(), owner.getY(), owner.getZ()), owner.getZ());
        double dx = (owner.getX() - getX()) * 0.28D;
        double dz = (owner.getZ() - getZ()) * 0.28D;
        double nextYVel = -1.65D;
        this.setDeltaMovement(dx, nextYVel, dz);
        this.move(net.minecraft.world.entity.MoverType.SELF, this.getDeltaMovement());
        this.hurtMarked = true;

        if (tickCount % 3 == 0) {
            PacketDistributor.sendToPlayersNear(serverLevel, null, owner.getX(), owner.getY(), owner.getZ(), 64.0D, new HeavyVfxPayload(
                    HeavyVfxPayload.VFX_JACKHAMMER_SHOCK,
                    owner.getX(), owner.getY() + 0.12D, owner.getZ(),
                    owner.getX(), owner.getY() + 0.12D, owner.getZ(),
                    owner.getId()
            ));
        }

        boolean reachedOwner = getY() <= owner.getY() + 1.4D || position().distanceToSqr(owner.position()) <= 6.25D;
        if (this.onGround() || this.verticalCollision || reachedOwner || this.tickCount >= MAX_DROP_TICKS) {
            deployOnImpact(serverLevel, owner);
        }
    }

    private @Nullable Player resolveOwner(ServerLevel serverLevel) {
        if (ownerUuid != null) {
            ServerPlayer listed = serverLevel.getServer().getPlayerList().getPlayer(ownerUuid);
            if (listed != null && !listed.isRemoved() && !listed.hasDisconnected()) {
                return listed;
            }
            Player levelPlayer = serverLevel.getPlayerByUUID(ownerUuid);
            if (levelPlayer != null && !levelPlayer.isRemoved()
                    && !(levelPlayer instanceof ServerPlayer sp && sp.hasDisconnected())) {
                return levelPlayer;
            }
        }
        // Allow non-ServerPlayer test/mock players while never reusing stale disconnected ServerPlayers.
        if (fallbackOwner != null && !fallbackOwner.isRemoved() && !(fallbackOwner instanceof ServerPlayer)) {
            return fallbackOwner;
        }
        return null;
    }

    private void deployOnImpact(ServerLevel serverLevel, Player owner) {
        if (delivered) {
            return;
        }
        delivered = true;

        ItemStack[] arr = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            arr[i] = armorPieces.get(i);
            armorPieces.set(i, ItemStack.EMPTY);
        }

        SuitDispatchHelper.equipDispatchedSuit(owner, arr, linkedDock);
        owner.getData(com.stark.ironman.registry.ModAttachments.SUIT_STATE)
                .triggerSuitDeploy(com.stark.ironman.suit.SuitStateAttachment.SUIT_DEPLOY_DURATION);

        Vec3 center = owner.position();
        double impactRadius = com.stark.ironman.config.IronManConfig.getVeronicaImpactRadius();
        float impactDamage = com.stark.ironman.config.IronManConfig.getVeronicaImpactDamage();
        AABB area = owner.getBoundingBox().inflate(impactRadius, 3.0D, impactRadius);
        for (LivingEntity target : serverLevel.getEntitiesOfClass(
                LivingEntity.class, area, e -> e != owner && e.isAlive() && !owner.isAlliedTo(e))) {
            double dist = target.position().distanceTo(center);
            if (dist <= impactRadius) {
                float factor = (float) Math.max(0.35D, 1.0D - dist / (impactRadius + 1.5D));
                if (target instanceof Enemy && impactDamage > 0.0F) {
                    target.hurt(owner.damageSources().playerAttack(owner), impactDamage * factor);
                }
                Vec3 push = target.position().subtract(center);
                Vec3 horiz = push.horizontalDistanceSqr() < 0.01D
                        ? new Vec3(0, 0, 1)
                        : new Vec3(push.x, 0, push.z).normalize();
                target.push(horiz.x * 1.4D * factor, 0.55D * factor, horiz.z * 1.4D * factor);
                target.hurtMarked = true;
            }
        }

        serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.3D, center.z, 1, 0, 0, 0, 0);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.4D, center.z, 52, 2.5D, 0.6D, 2.5D, 0.18D);
        serverLevel.sendParticles(ParticleTypes.FLAME, center.x, center.y + 0.2D, center.z, 36, 2.2D, 0.25D, 2.2D, 0.09D);

        PacketDistributor.sendToPlayersNear(serverLevel, null, center.x, center.y, center.z, 64.0D, new HeavyVfxPayload(
                HeavyVfxPayload.VFX_SEISMIC_STOMP,
                center.x, center.y + 0.14D, center.z,
                center.x, center.y + 0.14D, center.z,
                owner.getId()
        ));

        serverLevel.playSound(null, owner.blockPosition(), ModSounds.GROUND_POUND_IMPACT.get(),
                SoundSource.PLAYERS, 1.45F, 0.68F);
        if (owner instanceof ServerPlayer sp) {
            JarvisVoiceController.triggerImmediateTierBoot(sp, IronManSuitTier.HULKBUSTER);
        }
        owner.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.ironman.veronica_deployed"), true);
        this.discard();
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        RemovalReason reason = getRemovalReason();
        if (!level().isClientSide && !delivered && reason != null && reason.shouldDestroy()) {
            refundRemainingPieces();
        }
    }

    private void refundAndDiscard() {
        refundRemainingPieces();
        this.discard();
    }

    private void refundRemainingPieces() {
        if (!(level() instanceof ServerLevel sl)) {
            return;
        }
        ItemStack[] arr = new ItemStack[4];
        boolean any = false;
        for (int i = 0; i < 4; i++) {
            arr[i] = armorPieces.get(i);
            if (!arr[i].isEmpty()) {
                any = true;
            }
            armorPieces.set(i, ItemStack.EMPTY);
        }
        if (!any) {
            return;
        }
        delivered = true;
        Player owner = resolveOwner(sl);
        if (owner != null && owner.isAlive() && !owner.isSpectator()) {
            for (ItemStack st : arr) {
                if (!st.isEmpty() && !owner.getInventory().add(st.copy())) {
                    owner.drop(st.copy(), false);
                }
            }
            return;
        }

        ItemStack[] leftovers = linkedDock != null
                ? SuitDispatchHelper.returnItemsToDock(sl.getServer(), linkedDock, arr, this.ownerUuid)
                : arr;
        for (ItemStack rem : leftovers) {
            if (!rem.isEmpty()) {
                Containers.dropItemStack(sl, getX(), getY(), getZ(), rem.copy());
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.delivered = tag.getBoolean("Delivered");
        this.linkedDock = null;
        if (tag.contains("DockDim") && tag.contains("DockPos")) {
            ResourceLocation dim = ResourceLocation.tryParse(tag.getString("DockDim"));
            if (dim != null) {
                NbtUtils.readBlockPos(tag, "DockPos").ifPresent(pos -> this.linkedDock = new LinkedDockComponent(dim, pos));
            }
        }
        ListTag list = tag.getList("Pieces", Tag.TAG_COMPOUND);
        for (int i = 0; i < 4; i++) {
            this.armorPieces.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < list.size() && i < 4; i++) {
            CompoundTag slotTag = list.getCompound(i);
            int slot = slotTag.getByte("Slot") & 255;
            if (slot < 4) {
                this.armorPieces.set(slot, ItemStack.parseOptional(level().registryAccess(), slotTag));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) {
            tag.putUUID("Owner", ownerUuid);
        }
        tag.putBoolean("Delivered", delivered);
        if (linkedDock != null) {
            tag.putString("DockDim", linkedDock.dimensionId().toString());
            tag.put("DockPos", NbtUtils.writeBlockPos(linkedDock.pos()));
        }
        ListTag list = new ListTag();
        for (int i = 0; i < 4; i++) {
            ItemStack st = armorPieces.get(i);
            if (!st.isEmpty()) {
                CompoundTag itemTag = new CompoundTag();
                itemTag.putByte("Slot", (byte) i);
                list.add(st.save(level().registryAccess(), itemTag));
            }
        }
        tag.put("Pieces", list);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128.0D * 128.0D;
    }
}
