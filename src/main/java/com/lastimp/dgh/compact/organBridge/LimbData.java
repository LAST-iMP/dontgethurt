package com.lastimp.dgh.compact.organBridge;

import com.lastimp.dgh.common.utils.ItemStackHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;


/** 物品数据访问集中于此，两版的管理、打包、手术代码使用相同接口。 */
public final class LimbData {
    public static final String PAYLOAD = "dgh_limb";
    private static final String TOKEN = "dgh_installation";

    private LimbData() {
    }

    public static ItemStack mark(ItemStack input, UUID token) {
        ItemStack result = input.copy();
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Id", token);
        ItemStackHelper.write(result, TOKEN, tag);
        return result;
    }

    public static boolean matches(ItemStack stack, UUID token) {
        var tag = ItemStackHelper.read(stack, TOKEN);
        return tag.hasUUID("Id") && tag.getUUID("Id").equals(token);
    }

    public static ItemStack clean(ItemStack input) {
        ItemStack result = input.copy();
        ItemStackHelper.write(result, TOKEN, new CompoundTag());
        return result;
    }
}
