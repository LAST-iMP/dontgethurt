package com.lastimp.dgh.common.network.message;

import com.lastimp.dgh.common.config.ModConfigs;
import com.lastimp.dgh.common.utils.ResourceHelper;
import com.lastimp.dgh.compact.organBridge.OrganBridge.Address;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;


public record OrganPageData(int containerId, UUID target, int component, int page, int pageCount, int revision, List<SlotView> entries) implements CustomPacketPayload {
    public static final int PAGE_SIZE = 36;
    public static final Type<OrganPageData> TYPE = new Type<>(ResourceHelper.ModResource("my_organ_page_data"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OrganPageData> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public OrganPageData decode(RegistryFriendlyByteBuf buffer) {
            return read(buffer);
        }

        @Override
        public void encode(RegistryFriendlyByteBuf buffer, OrganPageData data) {
            data.toBytes(buffer);
        }
    };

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

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static OrganPageData read(RegistryFriendlyByteBuf buffer) {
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
            Component name = ComponentSerialization.STREAM_CODEC.decode(buffer);
            entries.add(new SlotView(address, name, buffer.readBoolean(), buffer.readBoolean()));
        }
        return new OrganPageData(containerId, target, component, page, pageCount, revision, entries);
    }

    public void toBytes(RegistryFriendlyByteBuf buffer) {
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
            ComponentSerialization.STREAM_CODEC.encode(buffer, entry.positionName());
            buffer.writeBoolean(entry.working());
            buffer.writeBoolean(entry.pending());
        }
    }
}
