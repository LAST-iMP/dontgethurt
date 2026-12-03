package com.lastimp.dgh.common.utils;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

public abstract class ItemStackHelper {
    public static CompoundTag read(ItemStack stack, String key) {
        return stack.hasTag() ? stack.getTag().getCompound(key).copy() : new CompoundTag();
    }

    public static void write(ItemStack stack, String key, CompoundTag value) {
        var tag = stack.getOrCreateTag();
        if (value.isEmpty()) tag.remove(key); else tag.put(key, value.copy());
        if (tag.isEmpty()) stack.setTag(null);
    }

    public static CompoundTag save(ItemStack stack) {
        return stack.save(new CompoundTag());
    }

    public static ItemStack load(CompoundTag tag) {
        return ItemStack.of(tag);
    }
}
