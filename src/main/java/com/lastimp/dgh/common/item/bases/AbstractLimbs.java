package com.lastimp.dgh.common.item.bases;

import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.capability.HealthCapability;
import com.lastimp.dgh.common.utils.ItemStackHelper;
import com.lastimp.dgh.compact.organBridge.LimbData;
import com.lastimp.dgh.compact.organBridge.LimbTooltip;
import com.lastimp.dgh.compact.organBridge.LimbTransfer;
import com.lastimp.dgh.compact.organBridge.OrganSurgeryPlan;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static com.lastimp.dgh.common.capability.bodyPart.base.BodyCondition.*;

public abstract class AbstractLimbs extends AbstractPartlyHealItem {
    public AbstractLimbs(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean healOn(@NotNull LivingEntity source, @NotNull LivingEntity entity, BodyComponents component) {
        return false;
    }

    protected boolean healOn(@NotNull LivingEntity source, @NotNull LivingEntity entity, BodyComponents component, ItemStack stack) {
        if (entity.level().isClientSide) return false;
        return HealthCapability.getAndApply(entity, health -> {
            var body = health.getComponent(component);
            if (!body.abnormal(SURGICAL_AMPUTATION) || !body.abnormal(RETRACTED_SKIN) || body.abnormal(SAWED_BONES)) return false;
            try {
                if (entity instanceof ServerPlayer patient) return OrganSurgeryPlan.stageLimb(patient, component, stack);
                // 非玩家没有兼容库存；保留本体肢体的原有即时治疗入口。
                LimbTransfer.install(entity, component, stack);
                return true;
            } catch (RuntimeException failure) {
                if (source instanceof ServerPlayer operator) operator.sendSystemMessage(Component.literal("无法接回肢体：" + failure.getMessage()));
                return false;
            }
        }, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        LimbTooltip.append(ItemStackHelper.read(stack, LimbData.PAYLOAD), tooltipComponents, context.registries() == null ? null : tag -> ItemStackHelper.load(tag, context.registries()));
    }
}
