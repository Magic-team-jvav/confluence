package org.confluence.mod.common.entity.monster;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTRoot;
import org.confluence.mod.common.entity.ai.bt.BTStatus;
import org.confluence.mod.common.entity.ai.bt.composite.ConditionalSwitchNode;
import org.confluence.mod.common.entity.ai.bt.leaf.LookForwardWanderFlyAction;
import org.confluence.mod.common.entity.projectile.FireworksRocketProjectile;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/// 行为树负责选定目标后的移动与攻击，索敌和接触伤害沿用 BaseMonster。
public abstract class CombatMonster extends BaseMonster {
    /// 按模型已有的片段选择移动控制器；只有步行动画的模型在静止时恢复默认姿势。
    protected enum Movement {
        WALK_IDLE, WALK, FLY, NONE
    }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation FLY = RawAnimation.begin().thenLoop("move.fly");

    private final Movement movement;
    /// 距离下一次主动攻击的剩余刻数。
    protected int cooldown;

    protected CombatMonster(EntityType<? extends Monster> type, Level level) {
        this(type, level, Movement.WALK_IDLE);
    }

    protected CombatMonster(EntityType<? extends Monster> type, Level level, Movement movement) {
        super(type, level);
        this.movement = movement;
    }

    @Override
    protected BTRoot createBT() {
        return new BTRoot() {
            @Override
            protected BTNode createTree() {
                return new CombatCycle();
            }
        };
    }

    /// 每刻只读取一次目标，观察和攻击共用通过校验的同一实体。
    private final class CombatCycle extends BTNode {
        private LivingEntity activeTarget;
        private final BTNode wandering = new ConditionalSwitchNode(CombatMonster.this::isNoGravity,
                new LookForwardWanderFlyAction(CombatMonster.this, 0.18, 0.0F), createDefaultIdleNode());

        @Override
        public BTStatus execute() {
            if (cooldown > 0) cooldown--;
            LivingEntity target = getTarget();
            if (target == null || target.isRemoved() || !target.isAlive() || target.level() != level() || !canAttack(target)) {
                if (activeTarget != null) stop();
                idle();
                if (canWander()) return wandering.execute();
                wandering.stop();
                return BTStatus.RUNNING;
            }
            if (target != activeTarget) {
                stop();
                activeTarget = target;
            }
            getLookControl().setLookAt(target, 30, 30);
            fight(target);
            return BTStatus.RUNNING;
        }

        @Override
        public void stop() {
            wandering.stop();
            if (activeTarget == null) return;
            activeTarget = null;
            stopCombat();
        }
    }

    /// 失去目标、切换目标或行为被抢占时终止本轮动作，保留已经产生的冷却。
    protected void stopCombat() {
        getNavigation().stop();
        lowerWeapon();
    }

    /// 处理脱战后的状态恢复，不接管导航。
    protected void idle() {}

    /// 栖息、引信和脱离方块等状态可以暂时禁止漫游。
    protected boolean canWander() {
        return true;
    }

    protected abstract void fight(LivingEntity target);

    /// 在射击间隔的末段拉弓或装弩。仅同步原版使用姿势，弹幕仍由各自的技能发射。
    protected final boolean prepareShot(LivingEntity target, double range) {
        if (distanceToSqr(target) > range * range || !hasLineOfSight(target)) {
            lowerWeapon();
            return false;
        }
        setAggressive(true);
        int duration = getMainHandItem().is(Items.CROSSBOW) ? CrossbowItem.getChargeDuration(getMainHandItem(), this) : 20;
        aimAt(target, 30, 30);
        if (cooldown > duration) return false;
        if (!isUsingItem()) {
            startUsingItem(InteractionHand.MAIN_HAND);
            cooldown = duration;
            return false;
        }
        if (cooldown > 0 || !isAimingAt(target)) return false;
        stopUsingItem();
        return true;
    }

    protected final void lowerWeapon() {
        setAggressive(false);
        if (isUsingItem()) stopUsingItem();
    }

    protected void approach(LivingEntity target, double range) {
        if (distanceToSqr(target) > range * range || !hasLineOfSight(target)) {
            getNavigation().moveTo(target, 1);
        } else getNavigation().stop();
    }

    /// 远程施法者在射程内停步，敌人逼近时沿可通行路径后撤。
    protected void keepDistance(LivingEntity target, double minimum, double maximum) {
        aimAt(target, 30, 30);
        if (distanceToSqr(target) >= minimum * minimum) {
            approach(target, maximum);
            return;
        }
        if (tickCount % 8 != 0 && !getNavigation().isDone()) return;
        Vec3 away = DefaultRandomPos.getPosAway(this, 8, 4, target.position());
        if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.15);
    }

    protected void flyTo(Vec3 point, double speed) {
        Vec3 delta = point.subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(delta.normalize().scale(Math.min(speed, delta.length())), 0.18));
    }

    protected void melee(LivingEntity target) {
        if (!isWithinMeleeAttackRange(target) || !hasLineOfSight(target)) {
            getNavigation().moveTo(target, 1);
            return;
        }
        getNavigation().stop();
        if (cooldown == 0) {
            swing(getUsedItemHand());
            doHurtTarget(target);
            cooldown = 20;
        }
    }

    /// 手持装备只表现武器外观，攻击数值来自生物属性表。
    protected final void equipWeapon(Item item) {
        var stack = item.getDefaultInstance();
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, stack);
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    protected Arrow createArrow() {
        return new Arrow(level(), this, Items.ARROW.getDefaultInstance(), null);
    }

    protected void launch(LivingEntity target, double angle, boolean rocket) {
        Arrow arrow = createArrow();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(arrow.position()).yRot((float) angle);
        arrow.shoot(aim.x, aim.y + aim.horizontalDistance() * 0.035, aim.z, 1.6F, 2);
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) / 1.6);
        if (rocket) {
            FireworksRocketProjectile projectile = new FireworksRocketProjectile(arrow);
            projectile.setDamage((float) getAttributeValue(Attributes.ATTACK_DAMAGE));
            level().addFreshEntity(projectile);
        } else level().addFreshEntity(arrow);
        swing(getUsedItemHand());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        if (movement == Movement.NONE) return;
        controllers.add(new AnimationController<>(this, "movement", 3, state -> {
            if (movement == Movement.FLY) return state.setAndContinue(FLY);
            if (state.isMoving()) return state.setAndContinue(WALK);
            if (movement == Movement.WALK) return PlayState.STOP;
            return state.setAndContinue(IDLE);
        }));
    }
}
