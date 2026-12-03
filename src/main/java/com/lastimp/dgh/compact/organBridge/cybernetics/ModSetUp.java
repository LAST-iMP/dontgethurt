package com.lastimp.dgh.compact.organBridge.cybernetics;

import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.compact.organBridge.OrganBridge;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/** 仅在来源模组存在时实例化直接调用适配类。 */
@EventBusSubscriber(modid = Utils.MODID)
public final class ModSetUp {
    private ModSetUp() {
    }

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        if (ModList.get().isLoaded("createcybernetics")) {
            event.enqueueWork(() -> OrganBridge.add(new CyberneticsOrganAdapter()));
        }
    }
}
