
package com.lastimp.dgh.forge.network.handler;

import com.lastimp.dgh.api.client.DGH_ClientAPI;
import com.lastimp.dgh.common.config.ModConfigs;
import com.lastimp.dgh.common.enums.OperationType;
import com.lastimp.dgh.common.menu.HealthMenu;
import com.lastimp.dgh.common.network.message.MyReadAllConditionData;
import com.lastimp.dgh.common.network.message.MyServerConfigSynData;
import com.lastimp.dgh.common.client.ClientAccessor;
import com.lastimp.dgh.common.capability.HealthCapability;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class ClientPayloadHandler {

    public static void handleReadAllConditionData(final MyReadAllConditionData data, final Supplier<NetworkEvent.Context> ctx) {
        var context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            OperationType operation = OperationType.valueOf(data.oper());
            UUID uuid = new UUID(data.id_most(), data.id_least());
            if (operation == OperationType.HEALTH_SCANN) {
                DGH_ClientAPI.updateHealthDisplayData(uuid, data.tag());
            } else if (operation == OperationType.SYN) {
                var entity = ClientAccessor.getLiving(data.entityID());
                if (entity != null && HealthCapability.has(entity)) {
                    HealthCapability.getAndApply(entity, health -> health.lightDeserializeNBT(data.tag()));
                }
            }
        }));
        context.setPacketHandled(true);
    }

    public static void handleServerConfigSYNData(final MyServerConfigSynData data, final Supplier<NetworkEvent.Context> ctx) {
        var context = ctx.get();
        context.enqueueWork(() -> ModConfigs.loadServerData(data.configType(), data.tag()));
        context.setPacketHandled(true);
    }

    public static void handleOrganPage(com.lastimp.dgh.common.network.message.OrganPageData data, Supplier<NetworkEvent.Context> ctx) {
        var context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            var player = ClientAccessor.getPlayer();
            player.ifPresent(p -> {
                if(p.containerMenu instanceof HealthMenu menu)
                    menu.applyCompatPage(data); // 菜单内部再检查ID、目标及revision，过期包只忽略。
            });
        }));
        context.setPacketHandled(true);
    }
}
