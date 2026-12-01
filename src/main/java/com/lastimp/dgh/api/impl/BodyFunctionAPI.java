package com.lastimp.dgh.api.impl;

import com.lastimp.dgh.api.bodyFunction.BodyFunctionKey;
import com.lastimp.dgh.api.bodyFunction.IBodyFunctionProvider;
import com.lastimp.dgh.api.bodyFunction.IBodyFunctionAPI;
import com.lastimp.dgh.api.bodyFunction.SnapshotReadResult;
import com.lastimp.dgh.common.capability.HealthCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

public class BodyFunctionAPI implements IBodyFunctionAPI {
    private final Map<ResourceLocation, IBodyFunctionProvider> providers = new HashMap<>();
    private static Phase phase = Phase.REGISTERING;

    @Override
    public void registerProvider(IBodyFunctionProvider provider) {
        if (phase == Phase.FROZEN) {
            throw new IllegalStateException("Cannot register provider after API is frozen");
        }
        if (phase != Phase.REGISTERING) {
            throw new IllegalStateException("Cannot register provider outside of registration phase");
        }
        if (providers.containsKey(provider.id())) {
            throw new IllegalArgumentException("Provider with ID " + provider.id() + " is already registered");
        }
        providers.put(provider.id(), provider);
    }

    @Override
    public void refresh(HealthCapability health, LivingEntity entity) {
        if (entity.level().isClientSide()) {
            return;
        }
        if (phase != Phase.FROZEN) {
            throw new IllegalStateException("Cannot refresh API before it is frozen");
        }

        var runtime = health.getBodyFunctionRuntime();

        for (var binding : health.getBodyFunctionBinding()) {
            var providerId = binding.providerId();
            var provider = providers.get(providerId);

            SnapshotReadResult result;
            if (provider == null) {
                result = SnapshotReadResult.error("Unknown provider: " + providerId);
            } else {
                try {
                    var supported = Objects.requireNonNull(provider.supportedFunctions(), "supportedFunctions");
                    if (!supported.containsAll(binding.managedFunctions())) {
                        throw new IllegalStateException("Binding contains unsupported functions");
                    }
                    // 实际读取外部模组。
                    result = Objects.requireNonNull(provider.apply(entity), "Provider returned null");
                    if (result.status() == SnapshotReadResult.Status.READY) {
                        var snapshot = result.snapshot().orElseThrow(() -> new IllegalStateException("READY result has no snapshot"));
                        if (!providerId.equals(snapshot.providerId())) {
                            throw new IllegalStateException("Snapshot provider ID does not match binding");
                        }
                        // 所有已接管功能都必须明确返回状态，包括数量为0。
                        if (!snapshot.states().keySet().containsAll(binding.managedFunctions())) {
                            throw new IllegalStateException("Snapshot is missing managed functions");
                        }
                    }
                } catch (RuntimeException exception) {
                    result = SnapshotReadResult.error(providerId + ": " + exception);
                }
            }
            runtime.refresh(providerId, entity.tickCount, result);
        }
    }

    public static void frozen() {
        if (phase == Phase.FROZEN) {
            throw new IllegalStateException("Cannot build API after it is frozen");
        }
        phase = Phase.FROZEN;
    }

    @Override
    public boolean isManaged(HealthCapability health, BodyFunctionKey key) {
        if (phase != Phase.FROZEN) {
            throw new IllegalStateException("Cannot query API before it is frozen");
        }

        return health.getBodyFunctionBinding().stream().anyMatch(
                binding -> binding.managedFunctions().contains(key)
        );
    }

    @Override
    public OptionalInt effectiveCount(HealthCapability health, BodyFunctionKey key) {
        if (phase != Phase.FROZEN) {
            throw new IllegalStateException("Cannot query API before it is frozen");
        }

        int count = 0;
        boolean present = false;
        if (!isManaged(health, key)) {
            count = health.getComponent(key.part()).countOrganMatch(key.tag());
            present = true;
        } else {
            for (var binding : health.getBodyFunctionBinding()) {
                var provider = binding.providerId();
                var snapshot = health.getBodyFunctionRuntime().query(provider);
                if (snapshot.isPresent() && snapshot.get().states().containsKey(key)) {
                    count += snapshot.get().states().get(key).functionalUnits();
                    present = true;
                }
            }
        }
        return present ? OptionalInt.of(count) : OptionalInt.empty();
    }

    @Override
    public OptionalInt presentCount(HealthCapability health, BodyFunctionKey key) {
        if (phase != Phase.FROZEN) {
            throw new IllegalStateException("Cannot query API before it is frozen");
        }
        int count = 0;
        boolean present = false;
        if (!isManaged(health, key)) {
            count = health.getComponent(key.part()).countOrganMatch(key.tag());
            present = true;
        } else {
            for (var binding : health.getBodyFunctionBinding()) {
                var provider = binding.providerId();
                var snapshot = health.getBodyFunctionRuntime().query(provider);
                if (snapshot.isPresent() && snapshot.get().states().containsKey(key)) {
                    count += snapshot.get().states().get(key).presentUnits();
                    present = true;
                }
            }
        }
        return present ? OptionalInt.of(count) : OptionalInt.empty();
    }

    private enum Phase {
        REGISTERING,
        FROZEN
    }
}
