package org.confluence.mod.common.entity.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.leaf.FlyWanderAction;
import org.confluence.mod.common.entity.projectile.NimbusRain;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.util.ModUtils;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

public final class AngryNimbus extends BaseFlyingMonster {
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");

    public AngryNimbus(EntityType<? extends AngryNimbus> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server && isAlive() && tickCount % 10 == 0 && server.isThundering() && ModUtils.isHardmode()) {
            for (Breeze breeze : server.getEntitiesOfClass(Breeze.class, getBoundingBox().inflate(2), Breeze::isAlive)) {
                if (hasLineOfSight(breeze) && Gale.transform(this, breeze)) break;
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "Fly", 0, state -> state.setAndContinue(FLY)));
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return ConditionalSwitchNode.forTarget(AngryNimbus.this, new BTNode() {
                    private int pathTicks;
                    private int rainTicks;

                    @Override
                    public BTStatus execute() {
                        LivingEntity target = getTarget();
                        if (target == null) return BTStatus.FAILURE;
                        if (--pathTicks <= 0) {
                            pathTicks = 10;
                            getNavigation().moveTo(target.getX(), Math.min(level().getMaxBuildHeight() - getBbHeight() - 1.0, target.getY() + target.getBbHeight() + 10.0), target.getZ(), 1.0);
                        }
                        if (++rainTicks >= 6) {
                            rainTicks = 0;
                            NimbusRain rain = ModEntities.NIMBUS_RAIN.get().create(level());
                            if (rain != null) {
                                Vec3 origin = new Vec3(getRandomX(0.7), getY() - 1.0, getRandomZ(0.7));
                                rain.configure(AngryNimbus.this, origin, new Vec3(0.0, -0.6, 0.0), (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 100);
                                if (!level().addFreshEntity(rain)) rain.discard();
                            }
                        }
                        return BTStatus.RUNNING;
                    }

                    @Override
                    public void stop() {
                        getNavigation().stop();
                        pathTicks = 0;
                        rainTicks = 0;
                    }
                }, new FlyWanderAction(AngryNimbus.this, 0.2, 8));
            }
        };
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSoundEvents.ANGRY_NIMBUS_FREE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.ANGRY_NIMBUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.ANGRY_NIMBUS_DEATH.get();
    }

}
