package com.lastimp.dgh.compact.organBridge.cybernetics;

import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.compact.organBridge.OrganBridge;
import com.lastimp.dgh.compact.organBridge.OrganCompatAdapter;
import com.lastimp.dgh.compact.organBridge.OrganSurgeryPlan;
import com.lastimp.dgh.compact.organBridge.PreparedSurgery;
import com.perigrine3.createcybernetics.api.CyberwareSlot;
import com.perigrine3.createcybernetics.api.ICyberwareItem;
import com.perigrine3.createcybernetics.api.InstalledCyberware;
import com.perigrine3.createcybernetics.common.capabilities.CyberwareAccess;
import com.perigrine3.createcybernetics.common.capabilities.ModAttachments;
import com.perigrine3.createcybernetics.common.capabilities.PlayerCyberwareData;
import com.perigrine3.createcybernetics.common.durability.CyberwareDurabilityManager;
import com.perigrine3.createcybernetics.event.custom.CyberwareSurgeryEvent;
import com.perigrine3.createcybernetics.item.cyberware.brain.CerebralProcessingUnitItem;
import com.perigrine3.createcybernetics.item.cyberware.organs.OregrinderItem;
import com.perigrine3.createcybernetics.util.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

import static com.lastimp.dgh.common.enums.BodyComponents.*;

/** 仅 NeoForge 1.21.1；所有 Cybernetics 类型引用均留在此适配类内。 */
public final class CyberneticsOrganAdapter implements OrganCompatAdapter {
    @Override
    public String id() {
        return "createcybernetics";
    }

    @Override
    public String name() {
        return "Cybernetics";
    }

    @Override
    public Optional<OrganBridge.Source> read(ServerPlayer player) {
        var all = CyberwareAccess.getAll(player);
        List<OrganBridge.Entry> entries = new ArrayList<>();
        for (var group : CyberwareSlot.values()) {
            var installed = all.get(group);
            if (installed == null) continue;
            for (int i = 0; i < installed.length; i++) {
                var implant = installed[i];
                var stack = implant == null ? ItemStack.EMPTY : implant.getItem();
                boolean working = implant != null && !stack.isEmpty()
                        && stack.getItem() instanceof ICyberwareItem item
                        && CyberwareDurabilityManager.isFunctional(player, implant)
                        && CyberwareAccess.isEnabled(player, group, i)
                        && (!item.requiresEnergyToFunction(player, stack, group) || implant.isPowered());
                entries.add(new OrganBridge.Entry(new OrganBridge.Address(id(), group.name(), i), stack, working,
                        Component.literal("Cybernetics / " + group.name() + " / " + (i + 1))));
            }
        }
        return entries.isEmpty() ? Optional.empty() : Optional.of(new OrganBridge.Source(id(), entries));
    }

    private CyberwareSlot group(OrganBridge.Address address) {
        if (!address.source().equals(id())) throw new IllegalArgumentException("器官来源不匹配");
        var group = CyberwareSlot.valueOf(address.group());
        if (address.index() >= group.size) throw new IllegalArgumentException("器官索引越界");
        return group;
    }

    @Override
    public boolean belongsTo(OrganBridge.Address address, BodyComponents component) {
        return switch (group(address)) {
            case BRAIN, EYES -> component == HEAD;
            case LARM -> component == LEFT_ARM;
            case RARM -> component == RIGHT_ARM;
            case LLEG -> component == LEFT_LEG;
            case RLEG -> component == RIGHT_LEG;
            case HEART, LUNGS, ORGANS -> component == TORSO;
            case SKIN, MUSCLE, BONE -> component == LEFT_ARM || component == RIGHT_ARM || component == LEFT_LEG || component == RIGHT_LEG || component == TORSO;
        };
    }

    @Override
    public void validateChange(OrganBridge.Address address, ItemStack incoming) {
        var group = group(address);
        if (incoming.isEmpty()) return;
        if (!(incoming.getItem() instanceof ICyberwareItem item)
                || !item.supportsSlot(group) || !item.surgeryInstallable())
            throw new IllegalArgumentException("Cybernetics 植入物不能安装到此位置");
        if (incoming.getItem() instanceof CerebralProcessingUnitItem
                && !CerebralProcessingUnitItem.hasCompletedBiochipBinding(incoming))
            throw new IllegalArgumentException("CPU 尚未完成生物芯片绑定");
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
        PlayerCyberwareData data = player.getData(ModAttachments.CYBERWARE);
        Map<OrganBridge.Address, ItemStack> after = new LinkedHashMap<>();
        read(player).orElseThrow(() -> new IllegalStateException("Cybernetics 数据尚未准备好"))
                .entries().forEach(entry -> after.put(entry.address(), entry.stack().copy()));
        Map<OrganBridge.Address, InstalledCyberware> before = new LinkedHashMap<>();
        Map<OrganBridge.Address, Boolean> enabled = new LinkedHashMap<>();
        for (var change : changes) {
            var group = group(change.address());
            validateChange(change.address(), change.incoming());
            if (!ItemStack.matches(after.get(change.address()), change.expected()))
                throw new IllegalStateException("Cybernetics 器官已改变");
            before.put(change.address(), data.get(group, change.address().index()));
            enabled.put(change.address(), data.isEnabled(group, change.address().index()));
            after.put(change.address(), change.incoming().copy());
        }
        if (!detaching) validateFinalBody(after);
        return new PreparedSurgery() {
            @Override
            public void apply() {
                for (var change : changes) {
                    var address = change.address();
                    var group = group(address);
                    if (change.incoming().isEmpty()) {
                        data.remove(group, address.index());
                    } else {
                        var item = (ICyberwareItem) change.incoming().getItem();
                        var installed = new InstalledCyberware(change.incoming().copy(), group,
                                address.index(), item.getHumanityCost());
                        if (!change.nativeState().isEmpty()) {
                            var saved = change.nativeState().copy();
                            saved.putString("Slot", group.name());
                            saved.putInt("Index", address.index());
                            saved.putInt("Humanity", item.getHumanityCost());
                            saved.put("Item", com.lastimp.dgh.common.utils.ItemStackHelper.save(change.incoming(), player.registryAccess()));
                            installed = InstalledCyberware.load(saved, player.registryAccess());
                        }
                        installed.setPowered(true);
                        data.set(group, address.index(), installed);
                        if (change.nativeState().contains("DghEnabled"))
                            data.setEnabled(group, address.index(), change.nativeState().getBoolean("DghEnabled"));
                    }
                }
            }

            @Override
            public void rollback() {
                for (var address : before.keySet()) {
                    data.set(group(address), address.index(), before.get(address));
                    data.setEnabled(group(address), address.index(), enabled.get(address));
                }
                data.recomputeHumanityBaseFromInstalled(player);
            }

            @Override
            public void finish() {
                List<CyberwareSurgeryEvent.Change> installedChanges = new ArrayList<>();
                List<CyberwareSurgeryEvent.Change> removedChanges = new ArrayList<>();
                for (var change : changes) {
                    var address = change.address();
                    var group = group(address);
                    if (!change.expected().isEmpty()) {
                        removedChanges.add(new CyberwareSurgeryEvent.Change(group, address.index(), change.expected().copy()));
                        // 与上游手术一致，移除装有子库存的植入物时返还其内部物品。
                        runCallback(() -> data.ejectInventoryForRemovedCyberware(player, change.expected()));
                        if (change.expected().getItem() instanceof ICyberwareItem item)
                            runCallback(() -> item.onRemoved(player));
                    }
                    if (!change.incoming().isEmpty()) {
                        var installed = data.get(group, address.index());
                        var item = (ICyberwareItem) installed.getItem().getItem();
                        runCallback(() -> item.onInstalled(player, installed.getItem()));
                        installedChanges.add(new CyberwareSurgeryEvent.Change(group, address.index(), installed.getItem().copy()));
                    }
                }
                data.recomputeHumanityBaseFromInstalled(player);
                data.setDirty();
                runCallback(() -> NeoForge.EVENT_BUS.post(new CyberwareSurgeryEvent(player,
                        installedChanges.size(), removedChanges.size(), installedChanges, removedChanges)));
                ModAttachments.syncCyberware(player);
            }
        };
    }

    /** 校验整个术后身体，拒绝跨部位强制拆除；缺依赖时让玩家显式安排后续手术。 */
    private void validateFinalBody(Map<OrganBridge.Address, ItemStack> after) {
        for (var entry : after.entrySet()) {
            var stack = entry.getValue();
            if (stack.isEmpty()) continue;
            var group = group(entry.getKey());
            if (!(stack.getItem() instanceof ICyberwareItem item))
                throw new IllegalStateException("Cybernetics 身体中存在未知植入物");
            long copies = after.entrySet().stream().filter(other -> group(other.getKey()) == group
                    && !other.getValue().isEmpty() && other.getValue().getItem() == stack.getItem()).count();
            if (copies > Math.max(1, item.maxStacksPerSlotType(stack, group)))
                throw new IllegalArgumentException("Cybernetics 同分组植入物超过上限");
            var required = item.requiresCyberware(stack, group);
            var tags = item.requiresCyberwareTags(stack, group);
            boolean itemsMet = required == null || required.isEmpty() || after.entrySet().stream().anyMatch(other ->
                    group(other.getKey()) == group && !other.getValue().isEmpty() && required.contains(other.getValue().getItem()));
            boolean tagsMet = tags == null || tags.isEmpty() || after.entrySet().stream().anyMatch(other ->
                    group(other.getKey()) == group && hasTag(other.getValue(), tags));
            if (!itemsMet || !tagsMet)
                throw new IllegalArgumentException("Cybernetics 植入物仍依赖被拆除的器官");
            if (stack.getItem() instanceof OregrinderItem && after.values().stream()
                    .anyMatch(other -> !other.isEmpty() && other.is(ModTags.Items.WETWARE_ITEM)))
                throw new IllegalArgumentException("Oregrinder 与湿件不兼容");
            for (var other : after.entrySet()) {
                if (other.getKey().equals(entry.getKey()) || other.getValue().isEmpty()) continue;
                var incompatible = item.incompatibleCyberware(stack, group);
                boolean itemConflict = incompatible != null && incompatible.contains(other.getValue().getItem());
                boolean tagConflict = hasTag(other.getValue(), item.incompatibleCyberwareTags(stack, group));
                boolean sameSlotConflict = group(other.getKey()) == group
                        && hasTag(other.getValue(), item.sameSlotIncompatibleCyberwareTags(stack, group));
                if (itemConflict || tagConflict || sameSlotConflict)
                    throw new IllegalArgumentException("Cybernetics 植入物冲突，请先安排拆除冲突件");
            }
        }
    }

    private static boolean hasTag(ItemStack stack, Set<TagKey<Item>> tags) {
        return !stack.isEmpty() && tags != null && tags.stream().anyMatch(tag -> tag != null && stack.is(tag));
    }

    private static void runCallback(Runnable callback) {
        try {
            callback.run();
        } catch (RuntimeException failure) {
            // 第三方监听器异常不能令已完成的手术再次发放器官，也不能跳过后续同步。
            Utils.LOGGER.error("Cybernetics surgery callback failed after commit", failure);
        }
    }
    @Override
    public CompoundTag saveInstalled(ServerPlayer player, OrganBridge.Address address) {
        var data = player.getData(ModAttachments.CYBERWARE);
        var installed = data.get(group(address), address.index());
        if (installed == null) throw new IllegalStateException("植入物已不存在");
        var tag = installed.save(player.registryAccess());
        tag.putBoolean("DghEnabled", data.isEnabled(group(address), address.index()));
        return tag;
    }

    @Override
    public String limbGroup(String previousGroup, BodyComponents component) {
        if (previousGroup.equals("LARM") || previousGroup.equals("RARM"))
            return component == LEFT_ARM ? "LARM" : "RARM";
        if (previousGroup.equals("LLEG") || previousGroup.equals("RLEG"))
            return component == LEFT_LEG ? "LLEG" : "RLEG";
        return previousGroup;
    }
}
