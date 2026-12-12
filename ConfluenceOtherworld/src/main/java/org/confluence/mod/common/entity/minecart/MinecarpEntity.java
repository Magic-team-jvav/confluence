package org.confluence.mod.common.entity.minecart;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/// 这是鲤鱼矿车，结合 minecart 矿车和 carp 鲤鱼。
public class MinecarpEntity extends BaseMinecartEntity {
    /// 尾巴摆动动画，见 `animations/entity/minecart/minecarp.animation.json`。
    private static final RawAnimation MOVE = RawAnimation.begin().thenLoop("move");

    public MinecarpEntity(EntityType<? extends BaseMinecartEntity> entityType, Level level) {
        super(entityType, level);
    }

    public MinecarpEntity(Level level, double x, double y, double z, Abilities<? extends BaseMinecartEntity> abilities) {
        super(level, x, y, z, abilities);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(MOVE)));
    }
}
