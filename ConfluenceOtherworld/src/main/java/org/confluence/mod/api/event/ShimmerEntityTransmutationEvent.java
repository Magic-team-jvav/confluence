package org.confluence.mod.api.event;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.confluence.mod.common.data.GamePhase;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

import java.util.ArrayList;
import java.util.function.Predicate;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public abstract class ShimmerEntityTransmutationEvent<E extends org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent> extends PortEvent<E> {
    public static final ArrayList<org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.EntityTransmutation> ENTITY_TRANSMUTATION = org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.ENTITY_TRANSMUTATION;

    protected ShimmerEntityTransmutationEvent(E e) {
        super(e);
    }

    public Entity getSource() {
        return e.getSource();
    }

    public void setCoolDown(int coolDown) {
        e.setCoolDown(coolDown);
    }

    public int getCoolDown() {
        return e.getCoolDown();
    }

    public void setSpeedY(double speedY) {
        e.setSpeedY(speedY);
    }

    public double getSpeedY() {
        return e.getSpeedY();
    }

    public static class Pre extends ShimmerEntityTransmutationEvent<org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.Pre> implements IPortCancellableEvent {
        public Pre(org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.Pre e) {
            super(e);
        }

        public void setTransformTime(int transformTime) {
            e.setTransformTime(transformTime);
        }

        public int getTransformTime() {
            return e.getTransformTime();
        }

        static {
            PortEventHooks.register();
        }
    }

    public static class Post extends ShimmerEntityTransmutationEvent<org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.Post> {
        public Post(org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.Post e) {
            super(e);
        }

        public void setTarget(@Nullable Entity entity) {
            e.setTarget(entity);
        }

        public @Nullable Entity getTarget() {
            return e.getTarget();
        }

        static {
            PortEventHooks.register();
        }
    }

    public static void addEntity(EntityType<?> source, EntityType<?> target) {
        org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.addEntity(source, target);
    }

    public static void addEntity(Predicate<Entity> source, EntityType<?> target) {
        org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.addEntity(source, target);
    }

    public static void addEntity(EntityType<?> source, EntityType<?> target, GamePhase gamePhase) {
        org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.addEntity(source, target, gamePhase);
    }

    public static void addEntity(Predicate<Entity> source, EntityType<?> target, GamePhase gamePhase) {
        org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.addEntity(source, target, gamePhase);
    }

    public static void addEntity(TagKey<EntityType<?>> sourceTag, EntityType<?> target) {
        org.confluence.mod.api.event.world.ShimmerEntityTransmutationEvent.addEntity(sourceTag, target);
    }
}
