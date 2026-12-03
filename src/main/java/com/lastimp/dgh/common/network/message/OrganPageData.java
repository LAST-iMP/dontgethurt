package com.lastimp.dgh.common.network.message;

import com.lastimp.dgh.compact.organBridge.OrganBridge.Address;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;


public record OrganPageData(int containerId, UUID target, int component, int page, int pageCount, int revision, List<SlotView> entries)  {
    public static final int PAGE_SIZE = 36;

    public OrganPageData {
        Objects.requireNonNull(target);
        entries = List.copyOf(entries);
        if (containerId < 0 || component < -1 || component > 5 || page < 0 || pageCount < page
                || revision < 0 || entries.size() > PAGE_SIZE || (page == 0 && !entries.isEmpty()))
            throw new IllegalArgumentException("非法器官页元数据");
    }

    public record SlotView(Address address, Component positionName, boolean working, boolean pending) {
        public SlotView {
            Objects.requireNonNull(address);
            positionName = Objects.requireNonNull(positionName).copy();
        }
    }


    public static OrganPageData read(FriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        UUID target = buffer.readUUID();
        int component = buffer.readVarInt();
        int page = buffer.readVarInt();
        int pageCount = buffer.readVarInt();
        int revision = buffer.readVarInt();
        int count = buffer.readVarInt();
        if (count < 0 || count > PAGE_SIZE) throw new IllegalArgumentException("器官页条目数量超限");
        List<SlotView> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Address address = new Address(buffer.readUtf(256), buffer.readUtf(1024), buffer.readVarInt());
            Component name = buffer.readComponent();
            entries.add(new SlotView(address, name, buffer.readBoolean(), buffer.readBoolean()));
        }
        return new OrganPageData(containerId, target, component, page, pageCount, revision, entries);
    }

    public void toBytes(FriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeUUID(target);
        buffer.writeVarInt(component);
        buffer.writeVarInt(page);
        buffer.writeVarInt(pageCount);
        buffer.writeVarInt(revision);
        buffer.writeVarInt(entries.size());
        for (var entry : entries) {
            buffer.writeUtf(entry.address().source(), 256);
            buffer.writeUtf(entry.address().group(), 1024);
            buffer.writeVarInt(entry.address().index());
            buffer.writeComponent(entry.positionName());
            buffer.writeBoolean(entry.working());
            buffer.writeBoolean(entry.pending());
        }
    }
}
