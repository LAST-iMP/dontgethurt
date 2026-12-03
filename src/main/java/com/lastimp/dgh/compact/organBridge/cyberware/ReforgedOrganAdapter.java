package com.lastimp.dgh.compact.organBridge.cyberware;

import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.compact.organBridge.OrganBridge;
import com.lastimp.dgh.compact.organBridge.OrganCompatAdapter;
import com.lastimp.dgh.compact.organBridge.OrganSurgeryPlan;
import com.lastimp.dgh.compact.organBridge.PreparedSurgery;
import com.maxwell.cyber_ware_port.api.json.CyberwareAPI;
import com.maxwell.cyber_ware_port.common.capability.CyberwareCapabilityProvider;
import com.maxwell.cyber_ware_port.common.capability.CyberwareUserData;
import com.maxwell.cyber_ware_port.common.item.base.BodyPartType;
import com.maxwell.cyber_ware_port.common.item.base.CyberwareSlotType;
import com.maxwell.cyber_ware_port.common.block.robosurgeon.RobosurgeonBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.lastimp.dgh.common.enums.BodyComponents.*;

public final class ReforgedOrganAdapter implements OrganCompatAdapter {
    @Override
    public String id() {
        return "cyber_ware_port";
    }

    @Override
    public String name() {
        return "Reforged";
    }

    private CyberwareUserData data(ServerPlayer player) {
        return player.getCapability(CyberwareCapabilityProvider.CYBERWARE_CAPABILITY).orElse(null);
    }

    @Override
    public Optional<OrganBridge.Source> read(ServerPlayer player) {
        var data = data(player);
        if (data == null || !data.isInitialized()) return Optional.empty();
        var inventory = data.getInstalledCyberware();
        List<OrganBridge.Entry> entries = new ArrayList<>();
        for (int i = 0; i < inventory.getSlots(); i++) {
            var stack = inventory.getStackInSlot(i);
            var cyber = CyberwareAPI.getCyberware(stack);
            boolean working = cyber != null && CyberwareUserData.isItemPowered(data, cyber, stack);
            var group = CyberwareSlotType.fromId(i);
            entries.add(new OrganBridge.Entry(new OrganBridge.Address(id(), "installed", i), stack, working,
                    Component.literal("Reforged / ").append(group.getDisplayName())
                            .append(" / " + (i % RobosurgeonBlockEntity.SLOTS_PER_PART + 1))));
        }
        return Optional.of(new OrganBridge.Source(id(), entries));
    }

    @Override
    public boolean belongsTo(OrganBridge.Address address, BodyComponents component) {
        if (!address.source().equals(id()) || !address.group().equals("installed")
                || address.index() >= RobosurgeonBlockEntity.TOTAL_SLOTS) return false;
        // 上游双臂/双腿共用分组，没有独立左右槽；两侧均可进入，但同一地址只能有一个计划。
        return switch (CyberwareSlotType.fromId(address.index())) {
            case EYES, BRAIN -> component == HEAD;
            case ARMS, HANDS -> component == LEFT_ARM || component == RIGHT_ARM;
            case LEGS, BOOTS -> component == LEFT_LEG || component == RIGHT_LEG;
            case HEART, LUNGS, STOMACH, SKIN, MUSCLE, BONES -> component == TORSO;
            default -> false;
        };
    }

    @Override
    public void validateChange(OrganBridge.Address address, ItemStack incoming) {
        if (!address.source().equals(id()) || !address.group().equals("installed")
                || address.index() >= RobosurgeonBlockEntity.TOTAL_SLOTS)
            throw new IllegalArgumentException("无效 Reforged 安装位置");
        if (incoming.isEmpty()) return;
        var cyber = CyberwareAPI.getCyberware(incoming);
        if (cyber == null || cyber.getSlot(incoming) / RobosurgeonBlockEntity.SLOTS_PER_PART
                != address.index() / RobosurgeonBlockEntity.SLOTS_PER_PART)
            throw new IllegalArgumentException("Reforged 植入物与安装分组不匹配");
    }

    @Override
    public PreparedSurgery prepare(ServerPlayer player, List<OrganSurgeryPlan.Change> changes) {
        return prepare(player, changes, false);
    }

    @Override
    public PreparedSurgery prepareDetach(ServerPlayer player, List<OrganSurgeryPlan.Change> changes) {
        if (changes.stream().anyMatch(change -> !change.incoming().isEmpty()))
            throw new IllegalArgumentException("截肢事务只能移除器官");
        return prepare(player, changes, true);
    }

    private PreparedSurgery prepare(ServerPlayer player, List<OrganSurgeryPlan.Change> changes, boolean detaching) {
        var data = data(player);
        if (data == null || !data.isInitialized())
            throw new IllegalStateException("Reforged 身体数据尚未初始化");
        var inventory = data.getInstalledCyberware();
        List<ItemStack> before = new ArrayList<>();
        List<ItemStack> after = new ArrayList<>();
        for (int i = 0; i < inventory.getSlots(); i++) {
            before.add(inventory.getStackInSlot(i).copy());
            after.add(inventory.getStackInSlot(i).copy());
        }
        for (var change : changes) {
            validateChange(change.address(), change.incoming());
            if (!ItemStack.matches(before.get(change.address().index()), change.expected()))
                throw new IllegalStateException("Reforged 器官已改变");
            after.set(change.address().index(), change.incoming().copy());
        }
        if (!detaching) validateFinalBody(after);
        return new PreparedSurgery() {
            @Override
            public void apply() {
                // 仅更改本次手术位置，不把其他身体部位的器官重新安装一遍。
                for (var change : changes) {
                    inventory.setStackInSlot(change.address().index(), change.incoming().copy());
                }
            }

            @Override
            public void rollback() {
                for (var change : changes) {
                    inventory.setStackInSlot(change.address().index(), before.get(change.address().index()).copy());
                }
            }

            @Override
            public void finish() {
                data.recalculateCapacity(player);
                data.syncToClient(player);
            }
        };
    }

    private void validateFinalBody(List<ItemStack> after) {
        Map<Item, Integer> counts = new HashMap<>();
        for (var stack : after) {
            if (!stack.isEmpty()) counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        for (int i = 0; i < after.size(); i++) {
            var stack = after.get(i);
            var cyber = CyberwareAPI.getCyberware(stack);
            if (cyber == null) continue;
            if (counts.get(stack.getItem()) > cyber.getMaxInstallAmount(stack))
                throw new IllegalArgumentException("Reforged 同类植入物超过安装上限");
            for (var required : cyber.getPrerequisites(stack)) {
                if (!counts.containsKey(required))
                    throw new IllegalArgumentException("仍有 Reforged 植入物依赖被拆除的器官");
            }
            for (int j = i + 1; j < after.size(); j++) {
                var other = after.get(j);
                var otherCyber = CyberwareAPI.getCyberware(other);
                if (otherCyber == null) continue;
                boolean samePart = cyber.getBodyPartType(stack) != BodyPartType.NONE
                        && cyber.getBodyPartType(stack) == otherCyber.getBodyPartType(other);
                if (samePart || cyber.isIncompatible(stack, other) || otherCyber.isIncompatible(other, stack))
                    throw new IllegalArgumentException("Reforged 植入物冲突，请先安排拆除冲突件");
            }
        }
        // 不使用 SurgeryManager 的自动冲突淘汰：它可能擅自拆除未打开切口的其他部位。
    }
}
