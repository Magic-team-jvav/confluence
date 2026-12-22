package org.confluence.mod.common.entity.monster;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.projectile.CreatureShot;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;

/// 雪人军团共用跳跃节奏，暴徒射击、巴拉雪人投雪球、戳刺先生突刺。
public final class LegionSnowman extends CombatMonster {
    private static final RawAnimation STAB = RawAnimation.begin().thenPlay("attack");
    private int jumps;

    public LegionSnowman(EntityType<? extends LegionSnowman> type, Level level) {
        super(type, level, Movement.NONE);
        cooldown = 40;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    @Override
    protected void fight(LivingEntity target) {
        aimAt(target, 30, 30);
        boolean gun = getType() == MonsterEntities.SNOWMAN_GANGSTA.get();
        boolean stab = getType() == MonsterEntities.MISTER_STABBY.get();
        if (cooldown == 0 && (gun || jumps >= 3) && hasLineOfSight(target) && isAimingAt(target)) {
            if (gun) {
                CreatureShot.shoot(ModEntities.LEGION_BULLET.get(), this, target, 1.4);
                cooldown = 40;
            } else if (stab) {
                triggerAnim("stab", "attack");
                setDeltaMovement(target.position().subtract(position()).normalize().scale(0.9).add(0, 0.24, 0));
                cooldown = 67;
            } else {
                Vec3 delta = target.getEyePosition().subtract(getEyePosition());
                double ticks = Math.max(8, delta.length() / 0.9);
                CreatureShot.launch(ModEntities.LEGION_SNOWBALL.get(), this, target, getEyePosition(),
                        delta.scale(1 / ticks).add(0, 0.0175 * (ticks + 1), 0));
                cooldown = 30;
            }
            jumps = 0;
            return;
        }
        if (onGround()) {
            jumps++;
            Vec3 direction = target.position().subtract(position()).multiply(1, 0, 1).normalize();
            setDeltaMovement(direction.scale(gun ? 0.22 : 0.31).add(0, 0.4, 0));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if (getType() == MonsterEntities.MISTER_STABBY.get())
            controllers.add(new AnimationController<>(this, "stab", 0, state -> PlayState.STOP).triggerableAnim("attack", STAB));
    }
}
