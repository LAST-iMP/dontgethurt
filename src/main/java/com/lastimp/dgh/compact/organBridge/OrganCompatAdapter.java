package com.lastimp.dgh.compact.organBridge;

import com.lastimp.dgh.common.enums.BodyComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

public interface OrganCompatAdapter {
    String id();

    String name();

    Optional<OrganBridge.Source> read(ServerPlayer player);
    /** 空安装位置也必须能够确定所属部位，不能根据当前放入的物品猜测。 */
    boolean belongsTo(OrganBridge.Address address, BodyComponents component);
    /** 单次操作检查位置、物品类型；整个术后配置在 prepare 中统一校验。 */
    void validateChange(OrganBridge.Address address, ItemStack incoming);

    PreparedSurgery prepare(ServerPlayer player, List<OrganSurgeryPlan.Change> changes);
    /** 物理截肢只移出已接管器官，不擅自淘汰未接管的上游内容。 */
    default PreparedSurgery prepareDetach(ServerPlayer player, List<OrganSurgeryPlan.Change> changes) {
        return prepare(player, changes);
    }

    default CompoundTag saveInstalled(ServerPlayer player, OrganBridge.Address address) {
        return new CompoundTag();
    }

    default String limbGroup(String previousGroup, BodyComponents component) {
        return previousGroup;
    }
}
