package com.lastimp.dgh.common.capability.bodyFunction;

import com.lastimp.dgh.api.bodyFunction.BodyFunctionSnapshot;
import com.lastimp.dgh.api.bodyFunction.SnapshotReadResult;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class BodyFunctionRuntime {
    private Map<ResourceLocation, BodyFunctionSnapshot> lastGoodSnapshot = new HashMap<>();
    private Map<ResourceLocation, SnapshotRecord> snapshotRecord = new HashMap<>();

    public void refresh(LivingEntity entity, BodyFunctionSnapshot snapshot, ResourceLocation providerId) {
        if (snapshot.providerId().equals(providerId)) {
            this.lastGoodSnapshot.put(providerId, snapshot);
            this.snapshotRecord.put(providerId, new SnapshotRecord(
                    SnapshotReadResult.Status.READY,
                    entity.tickCount,
                    false
            ));
        } else {
            this.snapshotRecord.put(providerId, new SnapshotRecord(
                    this.snapshotRecord.containsKey(providerId) ? this.snapshotRecord.get(providerId).lastSuccessTick : -1
            ));
        }
    }

    public void refresh(ResourceLocation providerId, long currentTick, SnapshotReadResult result) {
        var previous = snapshotRecord.get(providerId);
        long lastSuccessTick = previous == null ? -1 : previous.lastSuccessTick;

        if (result.status() == SnapshotReadResult.Status.READY) {
            var snapshot = result.snapshot().orElseThrow();
            lastGoodSnapshot.put(providerId, snapshot);
            snapshotRecord.put(providerId, new SnapshotRecord(SnapshotReadResult.Status.READY, currentTick, false));
        } else {
            // 保留上次成功快照，但当前不把它视为有效结果。
            snapshotRecord.put(providerId, new SnapshotRecord(result.status(), lastSuccessTick, true));
        }
        snapshotRecord.get(providerId).message = result.message().orElse(null);
    }

    public void markDirty() {
        this.snapshotRecord.values().forEach(record -> record.dirty = true);
    }

    public Optional<BodyFunctionSnapshot> query(ResourceLocation providerId) {
        var record = snapshotRecord.get(providerId);
        if (record == null || record.status != SnapshotReadResult.Status.READY) {
            return Optional.empty();
        }
        return Optional.ofNullable(lastGoodSnapshot.get(providerId));
    }

    public void reset() {
        this.snapshotRecord.clear();
        this.lastGoodSnapshot.clear();
    }

    static class SnapshotRecord {
        private SnapshotReadResult.Status status;
        private final long lastSuccessTick;
        private boolean dirty;
        private String message;

        private SnapshotRecord(SnapshotReadResult.Status status, long lastSuccessTick, boolean dirty) {
            this.status = status;
            this.lastSuccessTick = lastSuccessTick;
            this.dirty = dirty;
        }

        private SnapshotRecord(long lastSuccessTick) {
            this(SnapshotReadResult.Status.ERROR, lastSuccessTick, true);
        }
    }
}
