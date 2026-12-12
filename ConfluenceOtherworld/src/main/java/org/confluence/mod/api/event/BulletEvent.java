package org.confluence.mod.api.event;

import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;
import org.confluence.mod.common.entity.projectile.BaseBulletEntity;
import org.confluence.mod.common.item.BaseBullet;
import org.confluence.mod.common.item.gun.definition.BulletImpactEffect;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public abstract class BulletEvent<E extends org.confluence.mod.api.event.ranged.BulletEvent> extends Event {
    protected final E e;

    public BulletEvent(E e) {
        this.e = e;
    }

    public BaseBulletEntity getBulletEntity() {
        return e.getBulletEntity();
    }

    public BaseBullet getBullet() {
        return e.getBullet();
    }

    public static class Tick<E extends org.confluence.mod.api.event.ranged.BulletEvent.Tick> extends BulletEvent<E> {
        public Tick(E e) {
            super(e);
        }

        public static class Pre extends Tick<org.confluence.mod.api.event.ranged.BulletEvent.Tick.Pre> {
            public Pre(org.confluence.mod.api.event.ranged.BulletEvent.Tick.Pre e) {
                super(e);
            }

            static {
                DeprecatedEventDispatch.register("ranged");
            }
        }

        public static class Post extends Tick<org.confluence.mod.api.event.ranged.BulletEvent.Tick.Post> {
            public Post(org.confluence.mod.api.event.ranged.BulletEvent.Tick.Post e) {
                super(e);
            }

            static {
                DeprecatedEventDispatch.register("ranged");
            }
        }
    }

    public static class HitEvent<E extends org.confluence.mod.api.event.ranged.BulletEvent.HitEvent> extends BulletEvent<E> implements ICancellableEvent {
        public HitEvent(E e) {
            super(e);
        }

        public HitResult getHitResult() {
            return e.getHitResult();
        }

        public static class Block extends HitEvent<org.confluence.mod.api.event.ranged.BulletEvent.HitEvent.Block> {
            public Block(org.confluence.mod.api.event.ranged.BulletEvent.HitEvent.Block e) {
                super(e);
            }

            static {
                DeprecatedEventDispatch.register("ranged");
            }
        }

        public static class Entity extends HitEvent<org.confluence.mod.api.event.ranged.BulletEvent.HitEvent.Entity> {
            public Entity(org.confluence.mod.api.event.ranged.BulletEvent.HitEvent.Entity e) {
                super(e);
            }

            static {
                DeprecatedEventDispatch.register("ranged");
            }
        }
    }

    public static class PenetrateEvent extends BulletEvent<org.confluence.mod.api.event.ranged.BulletEvent.PenetrateEvent> {
        public PenetrateEvent(org.confluence.mod.api.event.ranged.BulletEvent.PenetrateEvent e) {
            super(e);
        }

        public void setPenetrate(int penetrate) {
            e.setPenetrate(penetrate);
        }

        public int getPenetrate() {
            return e.getPenetrate();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class KnockbackEvent extends BulletEvent<org.confluence.mod.api.event.ranged.BulletEvent.KnockbackEvent> {
        public KnockbackEvent(org.confluence.mod.api.event.ranged.BulletEvent.KnockbackEvent e) {
            super(e);
        }

        public void setScale(float scale) {
            e.setScale(scale);
        }

        public float getScale() {
            return e.getScale();
        }

        public void setMotionY(float motionY) {
            e.setMotionY(motionY);
        }

        public float getMotionY() {
            return e.getMotionY();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class DamageEntityEvent extends BulletEvent<org.confluence.mod.api.event.ranged.BulletEvent.DamageEntityEvent> implements ICancellableEvent {
        public DamageEntityEvent(org.confluence.mod.api.event.ranged.BulletEvent.DamageEntityEvent e) {
            super(e);
        }

        public net.minecraft.world.entity.Entity getTarget() {
            return e.getTarget();
        }

        public net.minecraft.world.entity.Entity getShooter() {
            return e.getShooter();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }

    public static class ImpactEffectEvent extends Event {
        private final org.confluence.mod.api.event.ranged.BulletEvent.ImpactEffectEvent e;

        public ImpactEffectEvent(org.confluence.mod.api.event.ranged.BulletEvent.ImpactEffectEvent e) {
            this.e = e;
        }

        public Vec3 getPosition() {
            return e.getPosition();
        }

        public BulletImpactEffect getEffect() {
            return e.getEffect();
        }

        static {
            DeprecatedEventDispatch.register("ranged");
        }
    }
}
