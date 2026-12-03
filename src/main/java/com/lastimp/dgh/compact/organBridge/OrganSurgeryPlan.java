package com.lastimp.dgh.compact.organBridge;

import com.lastimp.dgh.common.capability.HealthCapability;
import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.menu.HealthMenu;
import com.lastimp.dgh.common.utils.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.lastimp.dgh.common.capability.bodyPart.base.BodyCondition.RETRACTED_SKIN;

public final class OrganSurgeryPlan {
    private final Player owner;
    private final Level startingLevel;
    private final List<Change> changes = new ArrayList<>();
    private boolean closed;

    public OrganSurgeryPlan(Player owner) {
        this.owner = owner;
        this.startingLevel = owner.level();
    }

    private static OrganSurgeryPlan current(ServerPlayer player) {
        if (player.containerMenu instanceof HealthMenu menu && menu.targetEntity.equals(player.getUUID()))
            return menu.getSurgeryPlan();
        return null;
    }

    private boolean active(ServerPlayer player) {
        return !this.closed && this.owner == player && OrganSurgeryPlan.current(player) == this
                && player.isAlive() && !player.isRemoved() && player.level() == this.startingLevel;
    }

    public boolean canContinue(ServerPlayer player) {
        if (!active(player) || !HealthCapability.canApplyHealing(player)) return false;
        if (this.changes.isEmpty()) return true;
        return HealthCapability.getAndApply(player, health -> health.safeSurgery()
                && this.changes.stream().allMatch(change -> health.getComponent(change.component()).abnormal(RETRACTED_SKIN)), false);
    }

    public record Change(BodyComponents component, OrganBridge.Address address, ItemStack expected, ItemStack incoming) {
        public Change {
            expected = expected.copy();
            incoming = incoming.copy();
        }
    }

    public static void requireOpen(ServerPlayer player, BodyComponents component) {
        var plan = current(player);
        if (plan == null || !plan.active(player))
            throw new IllegalStateException("本次手术已结束");
        boolean allowed = BodyComponents.VISIBLE_BODIES.contains(component)
                && HealthCapability.getAndApply(player, health -> health.safeSurgery()
                && health.getComponent(component).abnormal(RETRACTED_SKIN), false);
        if (!allowed) throw new IllegalStateException("需要该部位已撑开皮肤，并满足 DGH 安全手术条件");
    }

    public static List<Change> read(ServerPlayer player) {
        var plan = current(player);
        return plan == null ? List.of() : List.copyOf(plan.changes);
    }

    private static void save(ServerPlayer player, List<Change> changes) {
        var plan = current(player);
        if (plan == null) throw new IllegalStateException("健康界面已关闭");
        plan.changes.clear();
        plan.changes.addAll(changes);
    }

    public static void stage(ServerPlayer player, BodyComponents component, OrganBridge.Address address, ItemStack expected, ItemStack carried) {
        requireOpen(player, component);
        var adapter = OrganBridge.adapter(address.source());
        if (!adapter.belongsTo(address, component))
            throw new IllegalArgumentException("安装位置不属于当前身体部位");
        List<Change> changes = new ArrayList<>(read(player));
        if (changes.stream().anyMatch(change -> change.address().equals(address)))
            throw new IllegalStateException("此位置已有计划；右键取消后可重新安排");
        var actual = OrganBridge.find(player, address).orElseThrow(() -> new IllegalStateException("安装位置不存在"));
        if (!ItemStack.matches(actual.stack(), expected))
            throw new IllegalStateException("器官已被其他操作改变，请等待刷新");
        ItemStack incoming = carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1);
        adapter.validateChange(address, incoming);
        if (actual.stack().isEmpty() && incoming.isEmpty()) return;
        changes.add(new Change(component, address, actual.stack(), incoming));
        save(player, changes);
        // 先记录菜单托管，再从光标移走输入；之后不再调用上游方法。
        if (!carried.isEmpty()) carried.shrink(1);
    }

    public static void cancel(ServerPlayer player, BodyComponents component, OrganBridge.Address address) {
        requireOpen(player, component);
        List<Change> changes = new ArrayList<>(read(player));
        var found = changes.stream().filter(change -> change.component() == component
                && change.address().equals(address)).findFirst();
        if (found.isEmpty()) return;
        changes.remove(found.get());
        save(player, changes);
        Utils.drop(found.get().incoming(), player);
    }

    /** 只改变显示副本，真实器官及其生理效果在缝合之前保持原状。 */
    public static ItemStack preview(ServerPlayer player, OrganBridge.Entry entry) {
        return read(player).stream().filter(change -> change.address().equals(entry.address()))
                .map(change -> change.incoming().copy()).findFirst().orElseGet(() -> entry.stack().copy());
    }

    public static boolean pending(ServerPlayer player, OrganBridge.Address address) {
        return read(player).stream().anyMatch(change -> change.address().equals(address));
    }

    /**
     * 在 Sutures 清除 RETRACTED_SKIN 之前调用。失败返回 false，保留切口和缝合线，
     * 取消该部位计划并返还输入物；玩家需要重新安排手术，不能继续失败的计划。
     * 所有来源先检查，再统一写入；尚未发放拆出物、调用回调时允许回滚身体数据。
     */
    public static boolean closeIncision(ServerPlayer patient, BodyComponents component) {
        List<Change> changes = read(patient);
        List<Change> current = changes.stream().filter(change -> change.component() == component).toList();
        if (current.isEmpty()) return true;
        List<PreparedSurgery> prepared = new ArrayList<>();
        int attempted = 0;
        try {
            requireOpen(patient, component);
            Map<String, List<Change>> groups = new LinkedHashMap<>();
            for (var change : current) {
                var adapter = OrganBridge.adapter(change.address().source());
                if (!adapter.belongsTo(change.address(), component))
                    throw new IllegalStateException("计划中的身体位置不匹配");
                var actual = OrganBridge.find(patient, change.address()).orElseThrow();
                if (!ItemStack.matches(actual.stack(), change.expected()))
                    throw new IllegalStateException("原器官已改变；请取消该位置的计划后重新操作");
                groups.computeIfAbsent(change.address().source(), key -> new ArrayList<>()).add(change);
            }
            for (var group : groups.entrySet()) {
                prepared.add(OrganBridge.adapter(group.getKey()).prepare(patient, List.copyOf(group.getValue())));
            }
            for (var operation : prepared) {
                attempted++;
                operation.apply();
            }
            // 所有来源的数据写入成功后，才从当前菜单的托管列表移除输入。
            List<Change> remaining = new ArrayList<>(changes);
            remaining.removeAll(current);
            save(patient, remaining);
        } catch (RuntimeException failure) {
            boolean restored = true;
            for (int i = attempted - 1; i >= 0; i--) {
                try {
                    prepared.get(i).rollback();
                } catch (RuntimeException rollbackFailure) {
                    restored = false;
                    failure.addSuppressed(rollbackFailure);
                }
            }
            // 回滚失败不能声称可安全重试；保留服务端日志交由管理员处理。
            if (restored) {
                List<Change> remaining = new ArrayList<>(changes);
                remaining.removeAll(current);
                save(patient, remaining);
                for (var change : current) {
                    Utils.drop(change.incoming(), patient);
                }
            }
            Utils.LOGGER.error("DGH compatible organ surgery failed, rollback={}", restored, failure);
            patient.sendSystemMessage(Component.literal(restored ? "手术失败，已返还该部位的安装物"
                    : "手术状态异常，请联系管理员检查日志"));
            return false;
        }
        for (var change : current) {
            Utils.drop(change.expected(), patient);
        }
        for (var operation : prepared) {
            try {
                operation.finish();
            } catch (RuntimeException failure) {
                // 身体和物品已经提交，不能恢复旧计划或再次返还物品。
                Utils.LOGGER.error("DGH organ change committed, upstream callback/sync failed", failure);
                patient.sendSystemMessage(Component.literal("器官已更改，但上游回调失败，请查看服务端日志"));
            }
        }
        patient.sendSystemMessage(Component.literal("已在缝合时应用该部位的器官修改"));
        return true;
    }

    /** 事件入口只清理当前菜单，不建立任何全局玩家计划表。 */
    public static void abortAndRefund(ServerPlayer player) {
        if (player.containerMenu instanceof HealthMenu menu && menu.targetEntity.equals(player.getUUID()))
            menu.abortOrganSurgery(player);
    }

    /**
     * 先标记结束并移走所有权，再返还，以免死亡/退出/removed 多次回调重复给物品。
     * 不要求玩家存活或仍然打开本菜单；这些恰好是必须优先返还的时机。
     */
    public void abort(ServerPlayer player) {
        if (this.owner != player || this.closed) return;
        this.closed = true;
        this.changes.forEach(change -> Utils.drop(change.incoming(), player));
        this.changes.clear();
    }
}
