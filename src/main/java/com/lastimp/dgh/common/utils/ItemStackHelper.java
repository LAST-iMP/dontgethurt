package com.lastimp.dgh.common.utils;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public abstract class ItemStackHelper {
    public static CompoundTag read(ItemStack stack, String key) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(key).copy();
    }

    public static void write(ItemStack stack, String key, CompoundTag value) {
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (value.isEmpty()) tag.remove(key); else tag.put(key, value.copy());
        if (tag.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        else stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static CompoundTag save(ItemStack stack, HolderLookup.Provider provider) {
        return stack.isEmpty() ? new CompoundTag() : (CompoundTag) stack.save(provider);
    }

    public static ItemStack load(CompoundTag tag, HolderLookup.Provider provider) {
        return ItemStack.parseOptional(provider, tag);
    }
}
