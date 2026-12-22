package com.stark.ironman.entity;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModEntities;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.HousePartyController;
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
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/**
 * Autonomous hovering companion suit deployed by the House Party Protocol.
 * Carries real armor stacks from its linked dock, fires homing repulsor bolts at nearby hostile
 * mobs while energized, and returns every piece safely to the dock (or owner/world) on expiry,
 * depletion, shield break, recall, or owner logout/death/dimension change.
 */
public class HousePartySentryEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> DATA_HEAD =
            SynchedEntityData.defineId(HousePartySentryEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_CHEST =
            SynchedEntityData.defineId(HousePartySentryEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_LEGS =
            SynchedEntityData.defineId(HousePartySentryEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_FEET =
            SynchedEntityData.defineId(HousePartySentryEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> DATA_REMAINING_TICKS =
            SynchedEntityData.defineId(HousePartySentryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SHIELD_HP =
            SynchedEntityData.defineId(HousePartySentryEntity.class, EntityDataSerializers.FLOAT);

    private static final double ENGAGE_RADIUS = 24.0D;
    private static final double MAX_OWNER_DIST_SQR = 34.0D * 34.0D;

    @Nullable
    private UUID ownerUuid;
    @Nullable
    private transient Player fallbackOwner;
    @Nullable
    private LinkedDockComponent linkedDock;
    private final NonNullList<ItemStack> armorPieces = NonNullList.withSize(4, ItemStack.EMPTY);
    private boolean returned = false;
    private int remainingTicks = 1200;
    private int orbitSlot = 0;
    private int fireCooldown = 10;
    private float shieldHp = 50.0F;

    public HousePartySentryEntity(EntityType<? extends HousePartySentryEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public HousePartySentryEntity(
            Level level,
            Player owner,
            @Nullable LinkedDockComponent linkedDock,
            ItemStack[] pieces,
            int durationTicks,
            int orbitSlot
    ) {
        this(ModEntities.HOUSE_PARTY_SENTRY.get(), level);
        this.ownerUuid = owner.getUUID();
        this.fallbackOwner = owner;
        this.linkedDock = linkedDock;
        this.remainingTicks = Math.max(40, durationTicks);
        this.orbitSlot = orbitSlot;
        for (int i = 0; i < 4 && i < pieces.length; i++) {
            this.armorPieces.set(i, pieces[i] == null ? ItemStack.EMPTY : pieces[i].copy());
        }
        IronManSuitTier tier = getSuitTier();
        this.shieldHp = tier == IronManSuitTier.HULKBUSTER || tier == IronManSuitTier.NANOTECH
                ? 80.0F
                : (tier != null && tier.getStage() >= 3 ? 60.0F : 40.0F);
        double angle = orbitSlot * (Math.PI * 2.0D / 4.0D);
        this.setPos(
                owner.getX() + Math.cos(angle) * 2.6D,
                owner.getY() + 2.1D,
                owner.getZ() + Math.sin(angle) * 2.6D
        );
        this.setYRot(owner.getYRot());
        syncArmorData();
        this.entityData.set(DATA_REMAINING_TICKS, this.remainingTicks);
        this.entityData.set(DATA_SHIELD_HP, this.shieldHp);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_HEAD, ItemStack.EMPTY);
        builder.define(DATA_CHEST, ItemStack.EMPTY);
        builder.define(DATA_LEGS, ItemStack.EMPTY);
        builder.define(DATA_FEET, ItemStack.EMPTY);
        builder.define(DATA_REMAINING_TICKS, 0);
        builder.define(DATA_SHIELD_HP, 50.0F);
    }

    private void syncArmorData() {
        this.entityData.set(DATA_HEAD, armorPieces.get(0).copy());
        this.entityData.set(DATA_CHEST, armorPieces.get(1).copy());
        this.entityData.set(DATA_LEGS, armorPieces.get(2).copy());
        this.entityData.set(DATA_FEET, armorPieces.get(3).copy());
    }

    public ItemStack getDisplayPiece(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> this.entityData.get(DATA_HEAD);
            case CHEST -> this.entityData.get(DATA_CHEST);
            case LEGS -> this.entityData.get(DATA_LEGS);
            case FEET -> this.entityData.get(DATA_FEET);
            default -> ItemStack.EMPTY;
        };
    }

    public @Nullable UUID getOwnerUuid() {
        return ownerUuid;
    }

    public int getRemainingTicks() {
        return this.entityData.get(DATA_REMAINING_TICKS);
    }

    public float getShieldHp() {
        return this.entityData.get(DATA_SHIELD_HP);
    }

    public boolean isReturned() {
        return returned;
    }

    private @Nullable IronManSuitTier getSuitTier() {
        ItemStack chest = armorPieces.get(1);
        return chest.getItem() instanceof IronManArmorItem armor ? armor.getSuitTier() : null;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide || returned || amount <= 0.0F) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker != null && ownerUuid != null && attacker.getUUID().equals(ownerUuid)) {
            return false;
        }
        if (attacker != null && this.level() instanceof ServerLevel sl) {
            Player owner = resolveOwner(sl);
            if (owner != null && owner.isAlliedTo(attacker)) {
                return false;
            }
        }
        shieldHp -= amount;
        this.entityData.set(DATA_SHIELD_HP, Math.max(0.0F, shieldHp));
        this.level().playSound(null, blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                SoundSource.PLAYERS, 0.7F, 0.65F);
        if (shieldHp <= 0.0F) {
            returnAndDiscard();
        }
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (ownerUuid != null && player.getUUID().equals(ownerUuid) && player.isShiftKeyDown()) {
            if (!this.level().isClientSide) {
                returnAndDiscard();
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.interact(player, hand);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.FLAME,
                        getX() + (random.nextDouble() - 0.5D) * 0.35D,
                        getY() + 0.08D,
                        getZ() + (random.nextDouble() - 0.5D) * 0.35D,
                        0.0D, -0.09D, 0.0D);
            }
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel) || returned) {
            return;
        }

        Player owner = resolveOwner(serverLevel);
        ItemStack chest = armorPieces.get(1);
        if (owner == null || owner.level() != serverLevel || !owner.isAlive() || owner.isSpectator()
                || chest.isEmpty() || !(chest.getItem() instanceof IronManArmorItem)
                || SuitEnergyHelper.getEnergy(chest) <= 0) {
            returnAndDiscard();
            return;
        }

        remainingTicks--;
        if (remainingTicks % 10 == 0) {
            this.entityData.set(DATA_REMAINING_TICKS, remainingTicks);
        }
        if (remainingTicks <= 0) {
            returnAndDiscard();
            return;
        }

        // Select nearest visible hostile mob within engage range of the owner (throttled every 5 ticks)
        LivingEntity target = resolveOrScanTarget(serverLevel, owner);

        // Smooth hovering orbit around owner (or close flank on engaged target while staying near owner)
        double orbitAngle = (this.tickCount * 0.045D) + (orbitSlot * Math.PI * 0.5D);
        Vec3 anchor;
        if (target != null && owner.distanceToSqr(target) <= MAX_OWNER_DIST_SQR) {
            Vec3 away = this.position().subtract(target.position());
            Vec3 dir = away.horizontalDistanceSqr() > 0.04D
                    ? new Vec3(away.x, 0.0D, away.z).normalize()
                    : new Vec3(Math.cos(orbitAngle), 0.0D, Math.sin(orbitAngle));
            anchor = target.position().add(dir.scale(6.5D)).add(0.0D, 2.4D, 0.0D);
        } else {
            double bob = Math.sin((this.tickCount + orbitSlot * 17) * 0.12D) * 0.28D;
            anchor = owner.position().add(Math.cos(orbitAngle) * 2.8D, 2.1D + bob, Math.sin(orbitAngle) * 2.8D);
        }

        if (this.distanceToSqr(owner) > MAX_OWNER_DIST_SQR) {
            this.setPos(anchor.x, anchor.y, anchor.z);
            this.setDeltaMovement(Vec3.ZERO);
        } else {
            Vec3 delta = anchor.subtract(this.position()).scale(0.16D);
            double len = delta.length();
            if (len > 0.65D) {
                delta = delta.scale(0.65D / len);
            }
            this.setDeltaMovement(delta);
            this.move(MoverType.SELF, delta);
        }

        if (target != null) {
            Vec3 look = target.getBoundingBox().getCenter().subtract(this.position().add(0.0D, 1.3D, 0.0D));
            float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(yaw);
            if (fireCooldown <= 0) {
                fireRepulsorAt(serverLevel, owner, chest, target);
            }
        } else {
            this.setYRot(owner.getYRot());
        }

        if (fireCooldown > 0) {
            fireCooldown--;
        }
    }

    private int cachedTargetId = -1;
    private int targetScanCooldown = 0;

    private @Nullable LivingEntity resolveOrScanTarget(ServerLevel level, Player owner) {
        if (cachedTargetId >= 0) {
            Entity existing = level.getEntity(cachedTargetId);
            if (existing instanceof LivingEntity living && isValidSentryTarget(owner, living)) {
                if (targetScanCooldown > 0) {
                    targetScanCooldown--;
                    return living;
                }
            } else {
                cachedTargetId = -1;
            }
        }
        if (targetScanCooldown > 0) {
            targetScanCooldown--;
            return null;
        }
        LivingEntity found = findTarget(level, owner);
        cachedTargetId = found != null ? found.getId() : -1;
        targetScanCooldown = 4;
        return found;
    }

    private boolean isValidSentryTarget(Player owner, LivingEntity e) {
        return e != owner
                && e.isAlive()
                && !e.isSpectator()
                && e instanceof Enemy
                && !owner.isAlliedTo(e)
                && e.distanceToSqr(this) <= ENGAGE_RADIUS * ENGAGE_RADIUS;
    }

    private @Nullable LivingEntity findTarget(ServerLevel level, Player owner) {
        AABB scan = owner.getBoundingBox().inflate(ENGAGE_RADIUS);
        LivingEntity best = null;
        double bestDistSqr = Double.MAX_VALUE;
        for (LivingEntity candidate : level.getEntitiesOfClass(LivingEntity.class, scan)) {
            if (!isValidSentryTarget(owner, candidate)) {
                continue;
            }
            double distSqr = candidate.distanceToSqr(owner);
            if (distSqr < bestDistSqr) {
                bestDistSqr = distSqr;
                best = candidate;
            }
        }
        return best;
    }

    private void fireRepulsorAt(ServerLevel level, Player owner, ItemStack chest, LivingEntity target) {
        IronManSuitTier tier = getSuitTier();
        int baseCost = Math.max(0, IronManConfig.getRepulsorEnergyCost() / 2);
        int current = SuitEnergyHelper.getEnergy(chest);
        if (current < baseCost) {
            returnAndDiscard();
            return;
        }
        SuitEnergyHelper.setEnergy(chest, current - baseCost);
        this.entityData.set(DATA_CHEST, chest.copy());

        float scale = tier != null ? IronManConfig.getTierWeaponDamageScale(tier) : 1.0F;
        float damage = (float) (IronManConfig.getRepulsorDamage() * scale * 0.85D);
        float splash = tier == IronManSuitTier.WAR_MACHINE ? 1.8F : 0.0F;
        Vec3 muzzle = this.position().add(0.0D, 1.3D, 0.0D);
        Vec3 dir = target.getBoundingBox().getCenter().subtract(muzzle).normalize();

        RepulsorBlastEntity bolt = new RepulsorBlastEntity(level, owner, damage, 0.65F, target.getId(), splash);
        bolt.setPos(muzzle.x + dir.x * 0.6D, muzzle.y + dir.y * 0.6D, muzzle.z + dir.z * 0.6D);
        bolt.setDeltaMovement(dir.scale(2.15D));
        level.addFreshEntity(bolt);
        level.playSound(null, blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                SoundSource.PLAYERS, 0.65F, 1.15F + random.nextFloat() * 0.15F);
        fireCooldown = (tier != null && tier.getStage() >= 3) ? 18 : 26;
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
        if (fallbackOwner != null && !fallbackOwner.isRemoved() && !(fallbackOwner instanceof ServerPlayer)) {
            return fallbackOwner;
        }
        return null;
    }

    public void returnAndDiscard() {
        returnRemainingPieces();
        this.discard();
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide && this.ownerUuid != null && !this.returned) {
            HousePartyController.registerSentry(this);
        }
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!this.level().isClientSide) {
            HousePartyController.unregisterSentry(this);
        }
        RemovalReason reason = getRemovalReason();
        if (!this.level().isClientSide && !returned && reason != null && reason.shouldDestroy()) {
            returnRemainingPieces();
        }
    }

    private void returnRemainingPieces() {
        if (!(this.level() instanceof ServerLevel sl) || returned) {
            return;
        }
        HousePartyController.unregisterSentry(this);
        ItemStack[] arr = new ItemStack[4];
        boolean any = false;
        for (int i = 0; i < 4; i++) {
            arr[i] = armorPieces.get(i);
            if (!arr[i].isEmpty()) {
                any = true;
            }
            armorPieces.set(i, ItemStack.EMPTY);
        }
        returned = true;
        if (!any) {
            return;
        }
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.0D, getZ(), 18, 0.4D, 0.6D, 0.4D, 0.08D);
        sl.playSound(null, blockPosition(), ModSounds.HELMET_TOGGLE.get(), SoundSource.PLAYERS, 0.7F, 0.85F);

        ItemStack[] leftovers = linkedDock != null
                ? SuitDispatchHelper.returnItemsToDock(sl.getServer(), linkedDock, arr, this.ownerUuid)
                : arr;
        Player owner = resolveOwner(sl);
        for (ItemStack rem : leftovers) {
            if (rem.isEmpty()) {
                continue;
            }
            if (owner != null && owner.isAlive() && !owner.isSpectator()) {
                if (!owner.getInventory().add(rem.copy())) {
                    owner.drop(rem.copy(), false);
                }
            } else {
                Containers.dropItemStack(sl, getX(), getY(), getZ(), rem.copy());
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
        this.returned = tag.getBoolean("Returned");
        this.remainingTicks = tag.getInt("RemainingTicks");
        this.orbitSlot = tag.getInt("OrbitSlot");
        this.fireCooldown = tag.getInt("FireCooldown");
        this.shieldHp = tag.contains("ShieldHp") ? tag.getFloat("ShieldHp") : 50.0F;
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
        syncArmorData();
        this.entityData.set(DATA_REMAINING_TICKS, this.remainingTicks);
        this.entityData.set(DATA_SHIELD_HP, this.shieldHp);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (ownerUuid != null) {
            tag.putUUID("Owner", ownerUuid);
        }
        tag.putBoolean("Returned", returned);
        tag.putInt("RemainingTicks", remainingTicks);
        tag.putInt("OrbitSlot", orbitSlot);
        tag.putInt("FireCooldown", fireCooldown);
        tag.putFloat("ShieldHp", shieldHp);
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
