package com.lastimp.dgh.api.bodyFunction;

import java.util.Objects;
import java.util.Optional;

public record SnapshotReadResult(
        Status status,
        Optional<BodyFunctionSnapshot> snapshot,
        Optional<String> message
) {
    public enum Status {
        READY,
        NOT_READY,
        ERROR
    }

    public SnapshotReadResult {
        Objects.requireNonNull(status);
        Objects.requireNonNull(snapshot);
        Objects.requireNonNull(message);

        if ((status == Status.READY) != snapshot.isPresent()) {
            throw new IllegalArgumentException("Only READY results must contain a snapshot");
        }
    }

    public static SnapshotReadResult ready(BodyFunctionSnapshot snapshot) {
        return new SnapshotReadResult(Status.READY, Optional.of(snapshot), Optional.empty());
    }

    public static SnapshotReadResult notReady(String message) {
        return new SnapshotReadResult(Status.NOT_READY, Optional.empty(), Optional.of(message));
    }

    public static SnapshotReadResult error(String message) {
        return new SnapshotReadResult(Status.ERROR, Optional.empty(), Optional.of(message));
    }
}
