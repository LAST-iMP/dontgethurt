package com.lastimp.dgh.mixin.entity;

import com.lastimp.dgh.common.event.eventHandler.VillagerEventHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public class VillagerMixin {
    @Inject(method = "refreshBrain", at = @At("TAIL"))
    private void dgh$restoreDoctorBehavior(ServerLevel level, CallbackInfo ci) {
        Villager villager = (Villager) (Object) this;
        VillagerEventHandler.addBrain(villager);
    }
}
