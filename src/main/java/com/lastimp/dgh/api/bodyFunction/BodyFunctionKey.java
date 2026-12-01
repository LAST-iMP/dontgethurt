package com.lastimp.dgh.api.bodyFunction;

import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.utils.ResourceHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.Objects;

public record BodyFunctionKey(
        BodyComponents part,
        TagKey<Item> tag
) {
    public BodyFunctionKey {
        Objects.requireNonNull(part);
        Objects.requireNonNull(tag);
    }

    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("part", part().name());
        tag.putString("tag", tag().location().toString());
        return tag;
    }

    public static BodyFunctionKey deserialize(CompoundTag nbt) {
        return new BodyFunctionKey(
                BodyComponents.valueOf(nbt.getString("part")),
                ItemTags.create(ResourceHelper.ResourceLocation(nbt.getString("tag")))
        );
    }
}
