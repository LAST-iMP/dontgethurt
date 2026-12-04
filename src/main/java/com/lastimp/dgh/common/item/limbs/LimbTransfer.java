package com.lastimp.dgh.common.item.limbs;

import com.lastimp.dgh.common.capability.HealthCapability;
import com.lastimp.dgh.common.capability.bodyPart.ConditionAccessor;
import com.lastimp.dgh.common.capability.bodyPart.WholeBody;
import com.lastimp.dgh.common.capability.bodyPart.base.AbstractArm;
import com.lastimp.dgh.common.capability.bodyPart.base.AbstractBody;
import com.lastimp.dgh.common.entry.register.ModItems;
import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.utils.ItemStackHelper;
import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.compact.organBridge.ManagedOrgans;
import com.lastimp.dgh.compact.organBridge.OrganBridge;
import com.lastimp.dgh.compact.organBridge.OrganSurgeryPlan;
import com.lastimp.dgh.compact.organBridge.PreparedSurgery;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.*;

import static com.lastimp.dgh.common.capability.bodyPart.base.BodyCondition.*;

/** 肢体中的物品所有权转移：准备和编码全部成功后才移除，安装全部成功后才消耗肢体。 */
public final class LimbTransfer {
    private LimbTransfer() {
    }

    private static String kind(BodyComponents component) {
        if (component == BodyComponents.LEFT_ARM || component == BodyComponents.RIGHT_ARM) return "ARM";
        if (component == BodyComponents.LEFT_LEG || component == BodyComponents.RIGHT_LEG) return "LEG";
        throw new IllegalArgumentException("只有四肢可以打包");
    }

    private static List<PreparedSurgery> prepare(ServerPlayer player, List<OrganSurgeryPlan.Change> changes, boolean detach) {
        Map<String, List<OrganSurgeryPlan.Change>> groups = new LinkedHashMap<>();
        for (var change : changes)
            groups.computeIfAbsent(change.address().source(), key -> new ArrayList<>()).add(change);

        List<PreparedSurgery> result = new ArrayList<>();
        for (var group : groups.entrySet()) {
            var adapter = OrganBridge.adapter(group.getKey());
            result.add(detach ? adapter.prepareDetach(player, group.getValue()) : adapter.prepare(player, group.getValue()));
        }
        return result;
    }

    private static void apply(List<PreparedSurgery> operations) {
        int attempted = 0;
        try {
            for (var operation : operations) {
                attempted++;
                operation.apply();
            }
        } catch (RuntimeException failure) {
            for (int i = attempted - 1; i >= 0; i--) {
                try {
                    operations.get(i).rollback();
                } catch (RuntimeException rollback) {
                    failure.addSuppressed(rollback);
                }
            }
            throw failure;
        }
    }

    private static void finish(List<PreparedSurgery> operations) {
        for (var operation : operations) {
            try {
                operation.finish();
            } catch (RuntimeException failure) {
                Utils.LOGGER.error("Limb transfer committed; upstream callback failed", failure);
            }
        }
    }

    /** 在截肢标志变化前调用；该方法返回唯一实际肢体物品，不额外发放其中的器官。 */
    public static ItemStack detach(LivingEntity patient, AbstractBody body) {
        var component = body.getBodyType();
        var payload = new CompoundTag();

        payload.putInt("Version", 1);
        payload.putString("Kind", kind(component));
        payload.put("Dgh", body.saveLimbContents(patient));

        var implants = new ListTag();
        List<OrganSurgeryPlan.Change> removals = new ArrayList<>();
        ServerPlayer player = patient instanceof ServerPlayer p ? p : null;
        if (player != null) {
            // 中止该患者正在进行的暂存手术，不能把未安装输入当成身体里的器官。
            OrganSurgeryPlan.cancelPartForDetach(player, component);
            for (var binding : ManagedOrgans.bindings(body)) {
                var actual = OrganBridge.find(player, binding.address());
                if (actual.isEmpty() || !LimbData.matches(actual.get().stack(), binding.installation()))
                    continue;
                var entry = actual.get();
                var tag = new CompoundTag();
                tag.putString("Source", entry.address().source());
                tag.putString("Group", entry.address().group());
                tag.put("Stack", ItemStackHelper.save(LimbData.clean(entry.stack()), patient.registryAccess()));
                tag.put("State", OrganBridge.adapter(entry.address().source()).saveInstalled(player, entry.address()));
                implants.add(tag);
                removals.add(new OrganSurgeryPlan.Change(component, entry.address(), entry.stack(), ItemStack.EMPTY));
            }
        }

        payload.put("Implants", implants);
        ItemStack limb = new ItemStack(body instanceof AbstractArm ? ModItems.HUMAN_HAND.get() : ModItems.HUMAN_LEG.get());
        // 先完成物品编码，编码失败时真实身体仍未修改。
        ItemStackHelper.write(limb, LimbData.PAYLOAD, payload);
        var operations = player == null ? List.<PreparedSurgery>of() : prepare(player, removals, true);
        apply(operations);
        body.clearLimbContents();
        body.setManagedOrganData(new CompoundTag());
        finish(operations);
        return limb;
    }

    /** 在患者缝合时执行；失败保留原身体，调用方返还完整肢体物品。 */
    public static void install(LivingEntity patient, BodyComponents component, ItemStack limb) {
        var payload = ItemStackHelper.read(limb, LimbData.PAYLOAD);
        boolean packed = !payload.isEmpty();

        if (packed && (payload.getInt("Version") != 1 || !payload.getString("Kind").equals(kind(component))))
            throw new IllegalArgumentException("肢体数据版本或类型不匹配");

        boolean installed = HealthCapability.getAndApply(patient, h -> {
            var body = h.getComponent(component);

            if (!body.abnormal(SURGICAL_AMPUTATION) || !body.abnormal(RETRACTED_SKIN))
                throw new IllegalStateException("目标部位没有进行截肢手术");

            for (int i = 0; i < body.organ().getSlots(); i++) {
                if (!body.organ().getStackInSlot(i).isEmpty())
                    throw new IllegalStateException("目标肢体DGH器官栏非空，请先取出残留物");
            }
            CompoundTag dgh = packed ? payload.getCompound("Dgh") : new WholeBody().getComponent(component).saveLimbContents(patient);

            var implants = payload.getList("Implants", Tag.TAG_COMPOUND);
            if (implants.size() > 256)
                throw new IllegalArgumentException("肢体包含过多植入物");

            ServerPlayer server = patient instanceof ServerPlayer player ? player : null;
            if (server == null && !implants.isEmpty())
                throw new IllegalStateException("该肢体包含仅支持玩家的兼容植入物");

            Set<OrganBridge.Address> reserved = new HashSet<>();
            List<OrganSurgeryPlan.Change> installs = new ArrayList<>();

            for (int i = 0; i < implants.size(); i++) {
                var tag = implants.getCompound(i);
                var adapter = OrganBridge.adapter(tag.getString("Source"));
                var incoming = ItemStackHelper.load(tag.getCompound("Stack"), patient.registryAccess());
                if (incoming.isEmpty() || incoming.getCount() != 1)
                    throw new IllegalArgumentException("肢体植入物数据无效或来源模组缺失");

                String group = adapter.limbGroup(tag.getString("Group"), component);
                var source = adapter.read(server).orElseThrow(() -> new IllegalStateException("来源尚未准备好：" + adapter.id()));

                OrganBridge.Address destination = null;
                for (var entry : source.entries()) {
                    if (!entry.stack().isEmpty() || reserved.contains(entry.address()) || !entry.address().group().equals(group)
                            || !adapter.belongsTo(entry.address(), component)) continue;
                    try {
                        adapter.validateChange(entry.address(), incoming);
                    } catch (IllegalArgumentException mismatch) {
                        continue;
                    }
                    destination = entry.address();
                    break;
                }
                if (destination == null) throw new IllegalStateException("没有可用的植入位置：" + adapter.name());
                reserved.add(destination);
                installs.add(new OrganSurgeryPlan.Change(component, destination, ItemStack.EMPTY,
                        LimbData.mark(incoming, UUID.randomUUID()), tag.getCompound("State")));
            }
            var operations = server == null ? List.<PreparedSurgery>of() : prepare(server, installs, false);
            apply(operations);
            // 以下是已经解析过的本体数据赋值，不再次执行上游安装或发放物品。
            body.restoreLimbContents(patient, dgh);
            if (server != null) ManagedOrgans.committed(server, installs);
            // 新接回的肢体不能继承残端的隐藏截肢或锯骨状态；保留切口供 Sutures 正常关闭。
            for (var condition : List.of(SURGICAL_AMPUTATION, DRILLED_BONES)) {
                body.setConditionValue(condition, ConditionAccessor.get(condition).defaultValue());
                body.setConditionHidden(condition, ConditionAccessor.get(condition).defaultValue());
            }
            finish(operations);
            if (server != null) server.sendSystemMessage(Component.literal("已在缝合时接回肢体及其携带的器官"));
            return true;
        }, false);
        if (!installed) throw new IllegalStateException("患者健康数据不存在");
    }
}
