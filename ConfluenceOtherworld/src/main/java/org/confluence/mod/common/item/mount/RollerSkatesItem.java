package org.confluence.mod.common.item.mount;

import net.minecraft.world.entity.EntityType;
import org.confluence.mod.common.entity.mount.RollerSkatesMount;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Supplier;

public final class RollerSkatesItem extends MountItem<RollerSkatesMount> implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public RollerSkatesItem(Supplier<? extends EntityType<RollerSkatesMount>> type) {
        super(type);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
