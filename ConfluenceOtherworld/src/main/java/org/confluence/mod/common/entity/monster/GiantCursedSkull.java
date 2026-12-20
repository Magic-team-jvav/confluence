package org.confluence.mod.common.entity.monster;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.init.entity.ModEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class GiantCursedSkull extends CursedSkull {
    public enum AttackType {
        /// 穿墙暗影焰的直接伤害。
        SHADOWFLAME
    }

    /// 进入 31.25 格内蓄力 40 刻，随后在施法阶段中段发射。受击或脱离范围会中断蓄力。
    private int castTicks;
    private LivingEntity castingAt;

    public GiantCursedSkull(EntityType<? extends GiantCursedSkull> type, Level level) {
        super(type, level);
    }

    @Override
    protected int curseDuration() {
        return LibUtils.switchByDifficulty(level(), 80, 160, 200);
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        if (!super.hurt(source, damage)) return false;
        castTicks = 0;
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != castingAt) {
            castingAt = target;
            castTicks = 0;
        }
        if (target == null || !target.isAlive() || distanceToSqr(target) > 31.25 * 31.25) {
            castTicks = 0;
            return;
        }
        if (++castTicks != 47) return;
        castTicks = 0;
        var shot = ModEntities.GIANT_SKULL_SHADOWFLAME.get().create(level());
        if (shot == null) return;
        var center = getBoundingBox().getCenter();
        var velocity = target.getBoundingBox().getCenter().subtract(center).normalize().scale(3.375);
        shot.configure(this, center, velocity, specialAttackDamage(AttackType.SHADOWFLAME), 40);
        level().addFreshEntity(shot);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation fly = RawAnimation.begin().thenLoop("move.fly");
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(fly)));
    }
}
