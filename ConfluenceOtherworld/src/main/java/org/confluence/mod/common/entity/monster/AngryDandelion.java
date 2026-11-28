package org.confluence.mod.common.entity.monster;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.projectile.DandelionSeed;
import org.confluence.mod.common.init.ModSoundEvents;
import org.confluence.mod.common.init.entity.ModEntities;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

import java.util.Comparator;

public final class AngryDandelion extends BaseMonster {
    private static final double ATTACK_RANGE = 31.25;
    private static final double SEED_SPEED = 0.35;
    private static final String ANIM_CONTROLLER = "Idle/Attack";
    private static final String ANIM_IDLE = "idle";
    private static final String ANIM_ATTACK = "attack";
    /// 攻击动作循环播放；每次吐种子续期，停止开火这么多 tick 之后才切回待机。
    /// 必须大于吐种子间隔 14 tick，连射期间才不会中途断开循环。
    private static final int ATTACK_HOLD_TICKS = 15;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop(ANIM_IDLE);
    private static final RawAnimation ATTACK = RawAnimation.begin().thenLoop(ANIM_ATTACK);
    private int attackAnimTicks;

    public AngryDandelion(EntityType<? extends AngryDandelion> type, Level level) {
        super(type, level);
    }

    /// 待机循环 + 循环播放的攻击动作，都由行为树通过触发动画切换。
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, ANIM_CONTROLLER, 3, state -> state.setAndContinue(IDLE))
                .triggerableAnim(ANIM_ATTACK, ATTACK)
                .triggerableAnim(ANIM_IDLE, IDLE));
    }

    @Override
    public void tick() {
        super.tick();
        if (attackAnimTicks > 0 && --attackAnimTicks == 0) triggerAnim(ANIM_CONTROLLER, ANIM_IDLE);
    }

    /// 循环攻击动作：首轮开火时切换过去，之后每轮续期，连射期间一直循环；停火 15 tick 后切回待机。
    private void triggerAttackAnimation() {
        if (attackAnimTicks <= 0) triggerAnim(ANIM_CONTROLLER, ANIM_ATTACK);
        attackAnimTicks = ATTACK_HOLD_TICKS;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean hasEntityContactAttack() {
        return true;
    }

    private boolean canShootAt(LivingEntity target) {
        if (!target.isAlive() || !canAttack(target)) return false;
        // Minecraft 使用三维攻击距离，不再限制顺风半区或狭窄的水平攻击带。
        return distanceToSqr(target) <= ATTACK_RANGE * ATTACK_RANGE;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new BTNode() {
                    private int cooldown = 14;

                    @Override
                    public BTStatus execute() {
                        getNavigation().stop();
                        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
                        if (cooldown > 0) cooldown--;
                        LivingEntity target = getTarget();
                        if (target == null || !canShootAt(target)) {
                            target = ((ServerLevel) level()).players().stream()
                                    .filter(player -> !player.isCreative() && !player.isSpectator() && canShootAt(player))
                                    .min(Comparator.comparingDouble(player -> distanceToSqr(player))).orElse(null);
                        }
                        if (target == null) return BTStatus.RUNNING;
                        Vec3 origin = getEyePosition();
                        Vec3 direction = target.getBoundingBox().getCenter().subtract(origin);
                        faceCombatDirection(direction, 10.0F, 10.0F);
                        if (cooldown > 0 || !getSensing().hasLineOfSight(target))
                            return BTStatus.RUNNING;
                        cooldown = 14;
                        double flightTicks = Math.max(1.0, direction.length() / SEED_SPEED);
                        // 种子每刻会下坠，瞄准时补偿重力，避免远距离目标仍然打不到。
                        Vec3 aimedVelocity = direction.scale(1.0 / flightTicks)
                                .add(0, DandelionSeed.GRAVITY * (flightTicks + 1.0) * 0.5, 0);
                        Vec3 sideways = new Vec3(-direction.z, 0.0, direction.x).normalize();
                        boolean fired = false;
                        int count = 1 + random.nextInt(3);
                        for (int i = 0; i < count; i++) {
                            DandelionSeed seed = ModEntities.DANDELION_SEED.get().create(level());
                            if (seed == null) continue;
                            Vec3 velocity = aimedVelocity.add(sideways.scale((random.nextDouble() - 0.5) * 0.12));
                            seed.configure(AngryDandelion.this, origin, velocity, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), 100);
                            if (level().addFreshEntity(seed)) fired = true;
                            else seed.discard();
                        }
                        if (fired) {
                            triggerAttackAnimation();
                            playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.5F, 1.4F);
                        }
                        return BTStatus.RUNNING;
                    }
                };
            }
        };
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSoundEvents.ROUTINE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSoundEvents.ROUTINE_DEATH.get();
    }

}
