package com.lastimp.dgh.compact.organBridge;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class OrganBridge {
    private static final List<OrganCompatAdapter> ALL = new ArrayList<>();

    private OrganBridge() {

    }

    //一个器官安装位置
    public record Address(String source, String group, int index) {
        public Address {
            Objects.requireNonNull(source);
            Objects.requireNonNull(group);
            if (source.isBlank() || group.isBlank() || index < 0)
                throw new IllegalArgumentException("无效器官地址");
        }
    }
    //该位置上的物品与工作状态
    public record Entry(Address address, ItemStack stack, boolean working, Component positionName) {
        public Entry {
            Objects.requireNonNull(address);
            stack = stack.copy();
            positionName = positionName.copy();
        }
    }
    //一个来源的全部安装位置
    public record Source(String id, List<Entry> entries) {
        public Source {
            entries = List.copyOf(entries);
        }
    }

    public static void add(OrganCompatAdapter adapter) {
        Objects.requireNonNull(adapter);
        if (ALL.stream().anyMatch(existing -> existing.id().equals(adapter.id())))
            throw new IllegalStateException("重复器官来源：" + adapter.id());
        ALL.add(adapter);
    }

    public static OrganCompatAdapter adapter(String source) {
        return ALL.stream().filter(adapter -> adapter.id().equals(source)).findFirst()
            .orElseThrow(()->new IllegalStateException("未启用该来源的器官适配器：" + source));
    }

    public static List<Source> read(ServerPlayer player) {
        List<Source> result = new ArrayList<>();
        for (var adapter : ALL) {
            adapter.read(player).ifPresent(result::add);
        }
        return List.copyOf(result);
    }

    public static Optional<Entry> find(ServerPlayer player, Address address) {
        return adapter(address.source()).read(player).stream().flatMap(source -> source.entries().stream())
                .filter(entry -> entry.address().equals(address)).findFirst();
    }
}
