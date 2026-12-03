package com.lastimp.dgh.compact.organBridge.cyberware;

import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.compact.organBridge.OrganBridge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod.EventBusSubscriber(modid = Utils.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModSetUp {
    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        if (ModList.get().isLoaded("cyber_ware_port")) {
            event.enqueueWork(() -> OrganBridge.add(new ReforgedOrganAdapter()));
        }
    }
}