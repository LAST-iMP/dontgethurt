package com.lastimp.dgh.compact.organBridge;

import com.lastimp.dgh.common.capability.HealthCapability;
import com.lastimp.dgh.common.capability.bodyPart.base.AbstractBody;
import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.item.limbs.LimbData;
import com.lastimp.dgh.common.utils.ItemStackHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 仅记录已经完成的 DGH 安装。初始器官、原生设备安装物没有绑定，不自动接管。 */
public final class ManagedOrgans {
    private ManagedOrgans() {
    }

    public record Binding(OrganBridge.Address address, UUID installation) {
    }

    public static List<Binding> bindings(AbstractBody body) {
        var list = body.getManagedOrganData().getList("Bindings", Tag.TAG_COMPOUND);
        List<Binding> result = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            var tag = list.getCompound(i);
            result.add(new Binding(
                    new OrganBridge.Address(
                            tag.getString("Source"),
                            tag.getString("Group"),
                            tag.getInt("Index")
                    ), tag.getUUID("Installation")
            ));
        }
        return result;
    }

    private static void save(AbstractBody body, List<Binding> bindings) {
        var list = new ListTag();
        for (var binding : bindings) {
            var tag = new CompoundTag();
            tag.putString("Source", binding.address().source());
            tag.putString("Group", binding.address().group());
            tag.putInt("Index", binding.address().index());
            tag.putUUID("Installation", binding.installation());
            list.add(tag);
        }
        var root = new CompoundTag();
        root.put("Bindings", list);
        body.setManagedOrganData(root);
    }

    /** 标识和当前地址都吻合才承认归属，防止把外部换入的另一个物品误当旧安装物。 */
    public static BodyComponents owner(ServerPlayer player, OrganBridge.Entry entry) {
        return HealthCapability.getAndApply(player, health -> {
            for (var component : BodyComponents.VISIBLE_BODIES) {
                for (var binding : bindings(health.getComponent(component))) {
                    if (binding.address().equals(entry.address()) && LimbData.matches(entry.stack(), binding.installation()))
                        return component;
                }
            }
            return null;
        }, null);
    }

    public static boolean belongsTo(ServerPlayer player, OrganBridge.Entry entry, BodyComponents component) {
        var assigned = owner(player, entry);
        // 未接管的安装位置仍按上游分组展示，供拆除/重新安装；只约束已经归类的器官。
        return assigned == null ? OrganBridge.adapter(entry.address().source()).belongsTo(entry.address(), component)
                : assigned == component;
    }

    public static void forget(ServerPlayer player, OrganBridge.Address address) {
        HealthCapability.getAndApply(player, health -> {
            for (var component : BodyComponents.VISIBLE_BODIES) {
                var body = health.getComponent(component);
                var current = new ArrayList<>(bindings(body));
                current.removeIf(binding -> binding.address().equals(address));
                save(body, current);
            }
        });
    }

    public static void committed(ServerPlayer player, List<OrganSurgeryPlan.Change> changes) {
        for (var change : changes) {
            forget(player, change.address());
            if (change.incoming().isEmpty()) continue;
            var token = ItemStackHelper.read(change.incoming(), "dgh_installation").getUUID("Id");
            HealthCapability.getAndApply(player, health -> {
                var body = health.getComponent(change.component());
                var current = new ArrayList<>(bindings(body));
                current.add(new Binding(change.address(), token));
                save(body, current);
            });
        }
    }
}
