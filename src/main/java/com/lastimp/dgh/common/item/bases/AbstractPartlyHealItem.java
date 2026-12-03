package com.lastimp.dgh.common.item.bases;

import com.lastimp.dgh.common.enums.BodyComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;

public abstract class AbstractPartlyHealItem extends AbstractHealingItem{
    protected final HashSet<BodyComponents> applicableComponents = new HashSet<>();

    public AbstractPartlyHealItem(Properties properties) {
        super(properties);
        initComponents();
    }

    public boolean heal(@NotNull LivingEntity source, @NotNull LivingEntity entity, BodyComponents component) {
        if (component == null) return false;
        if (!this.getApplicableComponents().contains(component)) return false;
        return this.healOn(source, entity, component);
    }

    public final boolean heal(@NotNull LivingEntity source, @NotNull LivingEntity entity, BodyComponents component, ItemStack stack) {
        if (component == null || !this.getApplicableComponents().contains(component)) return false;
        return healOn(source, entity, component, stack);
    }

    protected abstract boolean healOn(@NotNull LivingEntity source, @NotNull LivingEntity entity, BodyComponents component);

    protected boolean healOn(@NotNull LivingEntity source, @NotNull LivingEntity entity, BodyComponents component, ItemStack stack) {
        return healOn(source, entity, component);
    }

    public HashSet<BodyComponents> getApplicableComponents() {
        return applicableComponents;
    }

    protected void initComponents() {
        applicableComponents.add(BodyComponents.HEAD);
        applicableComponents.add(BodyComponents.TORSO);
        applicableComponents.add(BodyComponents.LEFT_ARM);
        applicableComponents.add(BodyComponents.RIGHT_ARM);
        applicableComponents.add(BodyComponents.LEFT_LEG);
        applicableComponents.add(BodyComponents.RIGHT_LEG);
    }
}
