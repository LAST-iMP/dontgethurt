package com.lastimp.dgh.common.item.limbs;

import com.lastimp.dgh.compact.organBridge.OrganBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** 只读物品中携带的数据；不访问患者库存，不调用上游安装逻辑，也不递归生成内含物品的完整 tooltip。 */
public final class LimbTooltip {
    private LimbTooltip() {
    }

    private static final class Group {
        private final List<ItemStack> stacks = new ArrayList<>();
        private final List<Component> unknown = new ArrayList<>();
    }

    /** 解码器由物品传入，隔离 120 的 NBT 和 121 必须提供注册表的物品读取。 */
    public static void append(CompoundTag payload, List<Component> tooltip, Function<CompoundTag, ItemStack> decoder) {
        if (payload.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.dgh.limb.unpacked").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (payload.getInt("Version") != 1) {
            tooltip.add(Component.translatable("tooltip.dgh.limb.version", payload.getInt("Version")).withStyle(ChatFormatting.RED));
            return;
        }
        if (decoder == null) {
            tooltip.add(Component.translatable("tooltip.dgh.limb.unavailable").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.dgh.limb.stored").withStyle(ChatFormatting.GOLD));
        Group dgh = new Group();
        var organs = payload.getCompound("Dgh").getCompound("Organ");
        // DynamicItemHandler 的实际保存格式是 item_0 ... item_35，不是 Forge ItemStackHandler 的 Items 列表。
        for (int slot = 0; slot < 36; slot++) {
            if (organs.contains("item_" + slot, Tag.TAG_COMPOUND))
                read(dgh, organs.getCompound("item_" + slot), decoder);
        }
        appendGroup(tooltip, Component.literal("DGH"), dgh);

        Map<String, Group> sources = new LinkedHashMap<>();
        var implants = payload.getList("Implants", Tag.TAG_COMPOUND);
        // 与安装入口相同的上限；损坏数据也不能让一次物品悬停遍历无限条目。
        int limit = Math.min(implants.size(), 256);
        for (int i = 0; i < limit; i++) {
            var implant = implants.getCompound(i);
            read(sources.computeIfAbsent(implant.getString("Source"), key -> new Group()), implant.getCompound("Stack"), decoder);
        }
        sources.forEach((source, group) -> appendGroup(tooltip, sourceName(source), group));
        if (implants.size() > limit)
            tooltip.add(Component.translatable("tooltip.dgh.limb.more", implants.size() - limit).withStyle(ChatFormatting.GRAY));
    }

    private static void read(Group group, CompoundTag saved, Function<CompoundTag, ItemStack> decoder) {
        if (saved.isEmpty()) return;
        ItemStack stack;
        try {
            // 给解码器副本，后续合并计数也仅修改展示用的 ItemStack 副本。
            stack = decoder.apply(saved.copy());
        } catch (RuntimeException failure) {
            stack = ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            group.unknown.add(Component.translatable("tooltip.dgh.limb.unknown", saved.getString("id")));
            return;
        }
        for (var previous : group.stacks) {
            if (ItemStack.isSameItemSameComponents(previous, stack)) {
                previous.grow(stack.getCount());
                return;
            }
        }
        group.stacks.add(stack.copy());
    }

    private static Component sourceName(String source) {
        try {
            return Component.literal(OrganBridge.adapter(source).name());
        } catch (IllegalStateException missing) {
            // 显示保存的来源 ID；不要求安装来源模组，也不硬编码具体兼容模组的名字。
            return Component.literal(source);
        }
    }

    private static void appendGroup(List<Component> tooltip, Component name, Group group) {
        tooltip.add(name.copy().withStyle(ChatFormatting.AQUA));
        for (var stack : group.stacks) {
            tooltip.add(Component.literal("  · ").append(stack.getHoverName().copy())
                    .append(" × " + stack.getCount()).withStyle(ChatFormatting.GRAY));
        }
        for (var unknown : group.unknown)
            tooltip.add(Component.literal("  · ").append(unknown).withStyle(ChatFormatting.RED));
        if (group.stacks.isEmpty() && group.unknown.isEmpty())
            tooltip.add(Component.translatable("tooltip.dgh.limb.empty").withStyle(ChatFormatting.GRAY));
    }
}
