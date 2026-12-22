package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.CombatLookControl;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/// 由冰西瓜结构建造，只对敌怪投掷范围冰球。
public final class IceMelonGolem extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int nextThrow;

    public IceMelonGolem(EntityType<? extends IceMelonGolem> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 5, true, false, this::canAttack));
        goalSelector.addGoal(2, new RandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }
        });
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return target instanceof Enemy && super.canAttack(target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity enemy = getTarget();
        if (enemy == null || !enemy.isAlive()) return;
        getLookControl().setLookAt(enemy, 30, 30);
        if (distanceToSqr(enemy) > 256 || !hasLineOfSight(enemy)) {
            getNavigation().moveTo(enemy, 1);
            return;
        }
        getNavigation().stop();
        if (tickCount < nextThrow || !CombatLookControl.faces(this, enemy.getBoundingBox())) return;
        Vec3 delta = enemy.getBoundingBox().getCenter().subtract(getEyePosition());
        double ticks = Math.max(7, delta.length() / 0.85);
        CreatureShot.launch(ModEntities.MELON_ICE_BALL.get(), this, enemy, getEyePosition(), delta.scale(1 / ticks).add(0, 0.0175 * (ticks + 1), 0));
        nextThrow = tickCount + 50;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}
