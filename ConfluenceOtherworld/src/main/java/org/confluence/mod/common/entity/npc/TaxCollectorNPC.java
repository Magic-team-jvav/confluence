package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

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
