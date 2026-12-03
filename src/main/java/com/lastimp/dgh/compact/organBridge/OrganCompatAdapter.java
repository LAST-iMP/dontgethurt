package com.lastimp.dgh.compact.organBridge;

import com.lastimp.dgh.common.enums.BodyComponents;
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
}
