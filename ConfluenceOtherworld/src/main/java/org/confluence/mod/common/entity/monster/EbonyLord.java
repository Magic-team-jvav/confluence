package org.confluence.mod.common.entity.monster;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.leaf.WormMovementAction;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.util.ModUtils;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/// 黑檀领主沿用蠕虫体节链，按潜行、破土、再下潜的顺序轮换两种攻击。
public final class EbonyLord extends BaseWormMonster {
    public static final float MODEL_SCALE = 2.0F;
    public static final float SIZE = 2.0F * MODEL_SCALE;

    public enum Attack {BITE}

    private static final RawAnimation BITE = RawAnimation.begin().thenLoop("bite");
    private static final RawAnimation TRANSPORT = RawAnimation.begin().thenLoop("transport");
    private boolean bite;
    private int elapsed;
    private Vec3 breach;
    private Vec3 forward;

    public EbonyLord(EntityType<? extends EbonyLord> type, Level level) {
        super(type, level, MonsterEntities.EBONY_LORD_SEGMENT.get());
    }

    @Override
    protected int getSegmentCount() {
        return 7;
    }

    @Override
    public EntityDimensions segmentDimensions(boolean tail) {
        return EntityDimensions.scalable(SIZE, SIZE);
    }

    @Override
    protected float segmentSpacing() {
        return 3.6F * MODEL_SCALE;
    }

    @Override
    protected boolean mustSeePlayerTarget() {
        return false;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                BTNode attack = new BTNode() {
                    @Override
                    public BTStatus execute() {
                        LivingEntity target = getTarget();
                        if (elapsed == 0) setAggressive(bite);
                        if (elapsed < 40) {
                            breach = target.position();
                            Vec3 approach = breach.subtract(position()).multiply(1, 0, 1);
                            if (approach.lengthSqr() > 1.0E-6) forward = approach.normalize();
                            else if (forward == null)
                                forward = Vec3.directionFromRotation(0, getYRot());
                            Vec3 start = breach.add(0, -6, 0);
                            moveToward(start);
                            if (position().distanceToSqr(start) > 9) return BTStatus.RUNNING;
                        } else if (elapsed < 90) {
                            /// 沿同一条弧线破土和下潜，避免到达最高点后停住再折返。
                            int step = elapsed - 40;
                            if (step == 10) erupt(target);
                            double height = 10 * Math.sin(Math.PI * (step + 1) / 50);
                            moveToward(breach.add(forward.scale((step + 1) * 0.16)).add(0, height - 6, 0));
                        } else {
                            setDeltaMovement(Vec3.ZERO);
                        }
                        if (++elapsed >= 100) {
                            elapsed = 0;
                            bite = !bite;
                        }
                        return BTStatus.RUNNING;
                    }

                    @Override
                    public void stop() {
                        elapsed = 0;
                        forward = null;
                        setAggressive(false);
                    }
                };
                return ConditionalSwitchNode.forTarget(EbonyLord.this, attack,
                        new WormMovementAction(EbonyLord.this, movementProfile()));
            }
        };
    }

    private void moveToward(Vec3 point) {
        Vec3 delta = point.subtract(position());
        setDeltaMovement(delta.normalize().scale(Math.min(0.65, delta.length())));
    }

    private void erupt(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 36, 2, 0.6, 2, 0.1);
        float damage = bite ? specialAttackDamage(Attack.BITE) : (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (LivingEntity victim : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4), this::canContactAttack)) {
            victim.hurt(damageSources().mobAttack(this), damage);
        }
        if (bite) return;
        boolean hardmode = ModUtils.isHardmode();
        for (int i = 0; i < 5; i++) {
            var type = !hardmode ? MonsterEntities.EATER_OF_SOULS.get()
                    : i == 4 ? MonsterEntities.GLIDER.get() : MonsterEntities.CORRUPTOR.get();
            var minion = type.create(server);
            if (minion == null) continue;
            minion.setPos(position().add(0, 1, 0));
            minion.setTarget(target);
            minion.setDeltaMovement(new Vec3(0.55, 0.6, 0).yRot(i * 2 * Mth.PI / 5));
            server.addFreshEntity(minion);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "mouth", 3, state -> state.setAndContinue(isAggressive() ? BITE : TRANSPORT)));
    }
}
