package com.lastimp.dgh.api.bodyFunction;

import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public record BodyFunctionSnapshot(
        ResourceLocation providerId,
        Map<BodyFunctionKey, FunctionState> states
) {
    public BodyFunctionSnapshot {
        Objects.requireNonNull(providerId);
        states = Map.copyOf(states);
    }
}
