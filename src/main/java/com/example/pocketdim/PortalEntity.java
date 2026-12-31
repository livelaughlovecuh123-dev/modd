package com.example.pocketdim;

import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

public class PortalEntity extends Entity {
    public static final int OPEN_TICKS = 20;
    private static final EntityDataAccessor<Boolean> CLOSING =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(PortalEntity.class, EntityDataSerializers.INT);

    UUID owner;
    boolean arrivalOnly;      // the portal you step OUT of; it can't be entered
    private int closeStart = -1;

    public PortalEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public int kind() {
        return entityData.get(KIND);
    }

    void setKind(int kind) {
        entityData.set(KIND, kind);
    }

    public void close() {
        if (closeStart < 0) {
            closeStart = tickCount;
            entityData.set(CLOSING, true);
            playSound(SoundEvents.BEACON_DEACTIVATE, 1f, 1.4f);
        }
    }

    /** 0 = closed, 1 = fully open. Overshoots slightly while opening. */
    public float openAmount(float partialTick) {
        float age = tickCount + partialTick;
        float t = Math.min(1f, age / OPEN_TICKS) - 1f;
        float open = 1f + 2.7f * t * t * t + 1.7f * t * t;
        if (closeStart >= 0) open *= Math.max(0f, 1f - (age - closeStart) / OPEN_TICKS);
        return open;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (CLOSING.equals(key) && entityData.get(CLOSING) && closeStart < 0) closeStart = tickCount;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 3 && closeStart < 0; i++) {
                level().addParticle(ParticleTypes.REVERSE_PORTAL,
                        getX() + (random.nextDouble() - 0.5) * 1.4,
                        getY() + 0.3 + random.nextDouble() * 2.0,
                        getZ() + (random.nextDouble() - 0.5) * 1.4, 0, 0, 0);
            }
            return;
        }
        if (tickCount == 1) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 1.5f);
        }
        if (closeStart >= 0) {
            if (tickCount - closeStart >= OPEN_TICKS) discard();
            return;
        }
        if ((arrivalOnly && tickCount > 60) || tickCount > 20 * 30) {
            close();
            return;
        }
        if (arrivalOnly || tickCount < OPEN_TICKS || owner == null) return;
        ServerPlayer player = level().getServer().getPlayerList().getPlayer(owner);
        if (player != null && player.isAlive() && player.level() == level()
                && player.getBoundingBox().intersects(getBoundingBox().deflate(0.55, 0.1, 0.55))) {
            PocketManager.useLater(player, this);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CLOSING, false);
        builder.define(KIND, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
