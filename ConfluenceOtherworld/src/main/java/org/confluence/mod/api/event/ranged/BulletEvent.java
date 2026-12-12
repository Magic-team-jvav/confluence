package org.confluence.mod.api.event.ranged;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.confluence.mod.common.entity.projectile.BaseBulletEntity;
import org.confluence.mod.common.item.BaseBullet;
import org.confluence.mod.common.item.gun.definition.BulletImpactEffect;

/**
 * 子弹实体更新和命中时发布的事件。客户端命中特效见 {@link ImpactEffectEvent}。
 */
public abstract class BulletEvent extends Event {
    private final BaseBulletEntity bulletEntity;
    private final BaseBullet bullet;

    public BulletEvent(BaseBulletEntity bulletEntity, BaseBullet bullet) {
        this.bulletEntity = bulletEntity;
        this.bullet = bullet;
    }

    public BaseBulletEntity getBulletEntity() {
        return bulletEntity;
    }

    public BaseBullet getBullet() {
        return bullet;
    }

    /** 订阅此类型可同时接收更新前和更新后的事件。 */
    public static class Tick extends BulletEvent {
        public Tick(BaseBulletEntity bulletEntity, BaseBullet bullet) {
            super(bulletEntity, bullet);
        }

        /**
         * 子弹开始本刻更新时触发。
         */
        public static class Pre extends Tick {
            public Pre(BaseBulletEntity bulletEntity, BaseBullet bullet) {
                super(bulletEntity, bullet);
            }
        }

        /**
         * 子弹结束本刻更新时触发，包括更新期间已被移除的情况。
         */
        public static class Post extends Tick {
            public Post(BaseBulletEntity bulletEntity, BaseBullet bullet) {
                super(bulletEntity, bullet);
            }
        }
    }

    /** 命中方块或实体时触发，取消会跳过对应的命中处理。 */
    public static class HitEvent extends BulletEvent implements ICancellableEvent {
        private final HitResult hitResult;

        public HitEvent(BaseBulletEntity bulletEntity, BaseBullet bullet, HitResult hitResult) {
            super(bulletEntity, bullet);
            this.hitResult = hitResult;
        }

        public HitResult getHitResult() {
            return hitResult;
        }

        /** 命中方块，命中位置和表面方向由碰撞结果提供。 */
        public static class Block extends HitEvent {
            public Block(BaseBulletEntity bulletEntity, BaseBullet bullet, BlockHitResult hitResult) {
                super(bulletEntity, bullet, hitResult);
            }
        }

        /** 在服务端伤害判定之前触发，命中结果包含被击中的实体。 */
        public static class Entity extends HitEvent {
            public Entity(BaseBulletEntity bulletEntity, BaseBullet bullet, EntityHitResult hitResult) {
                super(bulletEntity, bullet, hitResult);
            }
        }
    }

    /** 结算命中后检查剩余穿透次数。负值表示无限穿透，0 或 1 表示本次命中后停止。 */
    public static class PenetrateEvent extends BulletEvent {
        private int penetrate;

        public PenetrateEvent(BaseBulletEntity bulletEntity, BaseBullet bullet, int penetrate) {
            super(bulletEntity, bullet);
            this.penetrate = penetrate;
        }

        /** 设置本次命中时的剩余穿透次数。负值表示不限制次数。 */
        public void setPenetrate(int penetrate) {
            this.penetrate = penetrate;
        }

        public int getPenetrate() {
            return penetrate;
        }
    }

    /** 服务端施加击退前触发，可分别调整水平强度和垂直速度。 */
    public static class KnockbackEvent extends BulletEvent {
        private float scale;
        private float motionY;

        public KnockbackEvent(BaseBulletEntity bulletEntity, BaseBullet bullet, float scale, float motionY) {
            super(bulletEntity, bullet);
            this.scale = scale;
            this.motionY = motionY;
        }

        /** 设置本次击退的水平强度。 */
        public void setScale(float scale) {
            this.scale = scale;
        }

        public float getScale() {
            return scale;
        }

        /** 设置本次击退的垂直速度，单位为格/刻。 */
        public void setMotionY(float motionY) {
            this.motionY = motionY;
        }

        public float getMotionY() {
            return motionY;
        }
    }

    /** 服务端即将对目标造成伤害时触发。取消后同时跳过本次命中效果、击退和穿透结算。 */
    public static class DamageEntityEvent extends BulletEvent implements ICancellableEvent {
        private final Entity shooter;
        private final Entity target;

        public DamageEntityEvent(BaseBulletEntity bulletEntity, BaseBullet bullet, Entity shooter, Entity target) {
            super(bulletEntity, bullet);
            this.shooter = shooter;
            this.target = target;
        }

        public Entity getTarget() {
            return target;
        }

        public Entity getShooter() {
            return shooter;
        }
    }

    /** 客户端收到命中特效数据后触发，子弹实体此时可能已经移除。 */
    public static class ImpactEffectEvent extends Event {
        private final Vec3 position;
        private final BulletImpactEffect effect;

        public ImpactEffectEvent(Vec3 position, BulletImpactEffect effect) {
            this.position = position;
            this.effect = effect;
        }

        public Vec3 getPosition() {
            return position;
        }

        public BulletImpactEffect getEffect() {
            return effect;
        }
    }
}
