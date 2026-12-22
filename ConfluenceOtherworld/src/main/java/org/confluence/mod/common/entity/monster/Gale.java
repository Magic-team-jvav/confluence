package org.confluence.mod.common.entity.monster;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.leaf.FlyWanderAction;
import org.confluence.mod.common.entity.projectile.GaleCharge;
import org.confluence.mod.common.init.entity.ModEntities;
import org.confluence.mod.common.init.entity.MonsterEntities;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

public final class Gale extends BaseFlyingMonster {
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    public Gale(EntityType<? extends Gale> type, Level level) {
        super(type, level);
    }

    // 1.20 没有原版旋风人，兼容注册名为 breeze 的移植模组。
    public static boolean isBreeze(Mob mob) {
        var id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        return mob.isAlive() && id != null && id.getPath().equals("breeze");
    }

    /// 雷击只需一只素材生物，雷暴自然融合需要两只生物相邻。
    ///
    /// @param source  被雷击或参与融合的雨云怪、旋风人
    /// @param partner 自然融合的另一只生物，雷击时传 null
    /// @return 狂风人成功入世并替换素材生物时返回 true
    public static boolean transform(Mob source, @Nullable Mob partner) {
        if (!(source.level() instanceof ServerLevel level) || !source.isAlive() || !ModUtils.isHardmode())
            return false;
        if (!(source instanceof AngryNimbus || isBreeze(source))) return false;
        Gale gale = MonsterEntities.GALE.get().create(level);
        if (gale == null) return false;
        gale.moveTo(source.getX(), source.getY(), source.getZ(), source.getYRot(), 0);
        if (source.hasCustomName()) gale.setCustomName(source.getCustomName());
        if (source.isPersistenceRequired()) gale.setPersistenceRequired();
        if (source.getTarget() != null) gale.setTarget(source.getTarget());
        if (!level.addFreshEntity(gale)) return false;
        source.discard();
        if (partner != null) partner.discard();
        level.sendParticles(ParticleTypes.CLOUD, gale.getX(), gale.getY(0.5), gale.getZ(), 6, 0.6, 0.5, 0.6, 0);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "idle", 0, state -> state.setAndContinue(IDLE)));
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return ConditionalSwitchNode.forTarget(Gale.this, new BTNode() {
                    private int cooldown = 20;

                    @Override
                    public BTStatus execute() {
                        LivingEntity target = getTarget();
                        if (target == null) return BTStatus.FAILURE;
                        getLookControl().setLookAt(target, 30, 30);
                        if (tickCount % 10 == 0) {
                            Vec3 approach = position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(8);
                            Vec3 goal = target.position().add(approach).add(0, 4, 0);
                            getNavigation().moveTo(goal.x, goal.y, goal.z, 1);
                        }
                        if (cooldown > 0) cooldown--;
                        if (cooldown == 0 && distanceToSqr(target) < 32 * 32 && hasLineOfSight(target)) {
                            GaleCharge charge = ModEntities.GALE_CHARGE.get().create(level());
                            if (charge != null) {
                                charge.launch(Gale.this, target);
                                level().addFreshEntity(charge);
                                playSound(SoundEvents.BLAZE_SHOOT, 1, 0.8F);
                            }
                            cooldown = 40;
                        }
                        return BTStatus.RUNNING;
                    }

                    @Override
                    public void stop() {
                        getNavigation().stop();
                        cooldown = 20;
                    }
                }, new FlyWanderAction(Gale.this, 0.25, 10));
            }
        };
    }
}
