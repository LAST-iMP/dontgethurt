package com.lastimp.dgh.api.bodyFunction;

import net.minecraft.resources.ResourceLocation;

import java.util.Set;

public record FunctionState(
        int presentUnits,
        int functionalUnits,
        Set<ResourceLocation> reasons
) {
    public FunctionState {
        if (functionalUnits < 0 || functionalUnits > presentUnits) {
            throw new IllegalArgumentException("Invalid function units");
        }
        reasons = Set.copyOf(reasons);
    }
}
