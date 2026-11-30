
package com.lastimp.dgh.common.capability.bodyPart.base;

import com.lastimp.dgh.common.PlatformService;
import com.lastimp.dgh.common.utils.Serializable;
import com.lastimp.dgh.common.utils.Utils;
import lombok.Getter;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.NotNull;

public class ConditionState implements Serializable {
    public static final int MAX_TICK = 20;
    public static final float[] EASE_OUT_QUART = {
        0.0f,       0.18549375f,    0.3439f,    0.47799375f,    0.59034f,   0.68359375f,    0.7599f,    0.82149375f,
        0.8704f,    0.90849375f,    0.9375f,    0.95899375f,    0.9744f,    0.98499375f,    0.9919f,    0.99609375f,
        0.9984f,    0.99949375f,    0.9999f,    0.99999375f,    1.0f
    };

    private float lastDisplayValue;
    private float displayValue;
    private int tickCounter;
    @Getter
    private float value;
    private float hiddenValue;

    protected ConditionState(float value) {
        this.build(value, value, 21, value, value);
    }

    private void build(float lastDisplayValue, float displayValue, int tickCounter, float value, float hiddenValue) {
        this.lastDisplayValue = lastDisplayValue;
        this.displayValue = displayValue;
        this.tickCounter = tickCounter;
        this.value = value;
        this.hiddenValue = hiddenValue;
    }

    public float getDisplayValue() {
        return Math.min(2.0f, displayValue);
    }

    public float getHiddenValue() {
        return hiddenValue;
    }

    public float getTotalValue() {
        return hiddenValue + value;
    }

    protected void setHiddenValue(float hiddenValue) {
        this.hiddenValue = hiddenValue;
    }

    protected void tick() {
        if (this.tickCounter >= MAX_TICK) {
            this.displayValue = this.value;
            return;
        }

        this.tickCounter = Math.min(MAX_TICK, this.tickCounter + PlatformService.CONFIG.UPDATE_RATE());
        float weight = ConditionState.EASE_OUT_QUART[this.tickCounter];
        this.displayValue = this.lastDisplayValue * (1 - weight) + this.value * weight;
        if (this.tickCounter >= MAX_TICK) {
            this.displayValue = this.value;
            this.lastDisplayValue = this.displayValue;
        }
    }

    protected void setValue(float value) {
        this.lastDisplayValue = this.displayValue;
        this.value = value;
        this.tickCounter = 0;
    }

    public boolean isDefault(BodyCondition condition) {
        if (Math.abs(this.value - condition.defaultValue()) > Utils.EPS) return false;
        if (Math.abs(this.hiddenValue) > Utils.EPS) return false;
        return this.tickCounter >= MAX_TICK;
    }

    @Override
    public @NotNull CompoundTag serialize(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("lastDisplayValue", this.lastDisplayValue);
        tag.putFloat("displayValue", this.displayValue);
        tag.putInt("tickCounter", this.tickCounter);
        tag.putFloat("value", this.value);
        tag.putFloat("hiddenValue", this.hiddenValue);
        return tag;
    }

    @Override
    public void deserialize(HolderLookup.Provider provider, @NotNull CompoundTag tag) {
        this.build(
                tag.getFloat("lastDisplayValue"),
                tag.getFloat("displayValue"),
                tag.getInt("tickCounter"),
                tag.getFloat("value"),
                tag.getFloat("hiddenValue")
        );
    }
}
