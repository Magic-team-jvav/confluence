package org.confluence.mod.common.entity.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.projectile.ClownBomb;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class ChatteringTeethBomb extends CombatMonster {
    /// 每三次短跳接一次高跳。靠近目标或浸入液体后停止追击，引信进入倒计时。
    private int jumps;
    private int fuse;

    public ChatteringTeethBomb(EntityType<? extends ChatteringTeethBomb> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (fuse == 0) {
            if (!isInWaterOrBubble() && !isInLava() && (getTarget() == null || distanceToSqr(getTarget()) >= 16))
                return;
            fuse = 4;
            setInvulnerable(true);
            setDeltaMovement(0, 0, 0);
        } else if (--fuse == 0) {
            ClownBomb.detonate(server, this, this, 5, (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
    }

    @Override
    protected boolean canWander() {
        return fuse <= 0;
    }

    @Override
    protected void fight(LivingEntity target) {
        if (fuse > 0 || !onGround() || cooldown > 0) return;
        boolean high = ++jumps % 4 == 0;
        var direction = target.position().subtract(position()).multiply(1, 0, 1).normalize();
        setDeltaMovement(direction.scale(high ? 0.48 : 0.75).add(0, high ? 0.85 : 0.48, 0));
        cooldown = high ? 24 : 12;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation jump = RawAnimation.begin().thenLoop("move.fly");
        controllers.add(new AnimationController<>(this, state -> state.setAndContinue(jump)));
    }
}
