package com.lastimp.dgh.api.bodyFunction;

import com.lastimp.dgh.common.capability.HealthCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;
import java.util.Set;

public interface IBodyFunctionProvider {
    ResourceLocation id();

    Set<BodyFunctionKey> supportedFunctions();

    SnapshotReadResult apply(LivingEntity entity);
}
