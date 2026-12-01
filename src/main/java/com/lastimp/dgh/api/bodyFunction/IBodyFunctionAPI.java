package com.lastimp.dgh.api.bodyFunction;

import com.lastimp.dgh.common.capability.HealthCapability;
import net.minecraft.world.entity.LivingEntity;

import java.util.OptionalInt;

public interface IBodyFunctionAPI {
    void registerProvider(IBodyFunctionProvider provider);

    void refresh(HealthCapability health, LivingEntity entity);

    boolean isManaged(HealthCapability health, BodyFunctionKey key);

    OptionalInt effectiveCount(HealthCapability health, BodyFunctionKey key);

    OptionalInt presentCount(HealthCapability health, BodyFunctionKey key);
}
