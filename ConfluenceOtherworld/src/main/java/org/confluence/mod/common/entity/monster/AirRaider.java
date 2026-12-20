package org.confluence.mod.common.entity.monster;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

public final class AirRaider extends CombatMonster {
    public AirRaider(EntityType<? extends AirRaider> type, Level level) {
        super(type, level, Movement.FLY);
        equipWeapon(Items.CROSSBOW);
        setNoGravity(true);
    }

    @Override
    protected void fight(LivingEntity target) {
        double angle = tickCount * 0.025;
        flyTo(target.position().add(Math.cos(angle) * 6, 4, Math.sin(angle) * 6), 0.4);
        if (!prepareShot(target, 18)) return;
        launch(target, 0, true);
        triggerAnim("fire", "attack");
        cooldown = 45;
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (!super.hurt(source, damage)) return false;
        if (!level().isClientSide && random.nextInt(50) == 0) {
            level().explode(this, getX(), getY(), getZ(), 2, Level.ExplosionInteraction.NONE);
            discard();
        }
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "fire", 0, state -> PlayState.STOP)
                .triggerableAnim("attack", RawAnimation.begin().thenPlay("attack")));
    }
}
