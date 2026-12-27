package org.confluence.mod.common.item.flail;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.NotNull;

/// 空闲时用副动作切换旋转与直接投出，主动作由链球控制器处理。
public class FlaironItem extends BaseFlailItem {
    private static final String TAG_PROJECTILE_MODE = "confluence:flairon_projectile";

    public FlaironItem(@NotNull Parameters parameters, @NotNull ModRarity rarity) {
        super(parameters, rarity);
    }

    @Override
    public boolean canSwitchMode() {
        return true;
    }

    @Override
    public void switchMode(ItemStack stack) {
        setProjectileMode(stack, !isProjectileMode(stack));
    }

    @Override
    public boolean isProjectileMode(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean(TAG_PROJECTILE_MODE);
    }

    @Override
    public float getLaunchDamageRatio(ItemStack stack) {
        return 33.0F / 67.0F;
    }

    @Override
    protected EntityType<?> getFlailEntityType(Parameters parameters) {
        return ModEntities.FLAIRON_FLAIL.get();
    }

    private void setProjectileMode(ItemStack stack, boolean mode) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putBoolean(TAG_PROJECTILE_MODE, mode);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
