package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public final class TaxCollectorNPC extends MeleeNPC {
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    public TaxCollectorNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "cane", 0, state -> PlayState.STOP).triggerableAnim("attack", ATTACK));
    }

    @Override
    public void beginAttack() {
        triggerAnim("cane", "attack");
    }
}
