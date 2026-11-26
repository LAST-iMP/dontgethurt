package com.lastimp.dgh.common.capability.healthCore.healingSystem;

import com.lastimp.dgh.common.PlatformService;
import com.lastimp.dgh.common.container.IBackpackInventory;
import com.lastimp.dgh.common.enums.BodyComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class BagHealerHandler {
    public static HealingResult handleBagHealing(ItemStack stack, ServerPlayer player, LivingEntity target, BodyComponents component) {
        IBackpackInventory inv = PlatformService.BACKPACK_FACTORY.get(stack);
        for (int i = 0; i < inv.getSlots(); i++) {
            var slotItem = inv.getStackInSlot(i);
            var result = HealingHandler.useItemOn(slotItem, player, target, component);
            if (result == HealingResult.SUCCESS) {
                inv.setStackInSlot(i, slotItem);
                return result;
            }
        }
        var bagTag = stack.getOrCreateTag();
        bagTag.put("inv", inv.serialize());
        return HealingResult.ITEM_USING_FAILED;
    }
}
