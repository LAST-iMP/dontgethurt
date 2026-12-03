package com.lastimp.dgh.compact.organBridge;
import com.lastimp.dgh.common.container.DynamicItemHandler;
import com.lastimp.dgh.common.container.DynamicSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class CompatMirrorSlot extends DynamicSlot {
    public CompatMirrorSlot(DynamicItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    @Override
    public ItemStack getItem() {
        return super.getItem().copy();
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayPickup(Player player) {
        return false;
    }

    @Override
    public ItemStack remove(int amount) {
        return ItemStack.EMPTY;
    }
}
