package com.lastimp.dgh.common.capability.bodyFunction;

import com.lastimp.dgh.api.bodyFunction.BodyFunctionKey;
import com.lastimp.dgh.common.utils.ResourceHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record BodyFunctionBinding (
    ResourceLocation providerId,
    Set<BodyFunctionKey> managedFunctions,
    int schemaVersion
) {
    public BodyFunctionBinding {
        Objects.requireNonNull(providerId);
        managedFunctions = Set.copyOf(managedFunctions);
        if (schemaVersion < 1)
            throw new IllegalArgumentException("Invalid schema version");
    }

    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("providerId", providerId.toString());
        tag.putInt("schemaVersion", schemaVersion);
        ListTag keyList = new ListTag();
        managedFunctions.forEach(key -> keyList.add(key.serialize()));
        tag.put("managedFunctions", keyList);
        return tag;
    }

    public static BodyFunctionBinding deserialize(CompoundTag nbt) {
        return new BodyFunctionBinding(
                ResourceHelper.ResourceLocation(nbt.getString("providerId")),
                nbt.getList("managedFunctions", ListTag.TAG_COMPOUND).stream()
                        .map(tag -> BodyFunctionKey.deserialize((CompoundTag) tag))
                        .collect(Collectors.toSet()),
                nbt.getInt("schemaVersion")
        );
    }
}
