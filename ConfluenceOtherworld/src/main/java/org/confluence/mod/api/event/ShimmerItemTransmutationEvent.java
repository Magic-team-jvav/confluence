package org.confluence.mod.api.event;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.item.PortItemEvent;

import java.util.List;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public abstract class ShimmerItemTransmutationEvent<E extends org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent> extends PortItemEvent<E> {
    protected ShimmerItemTransmutationEvent(E e) {
        super(e);
    }

    public ItemEntity getSource() {
        return e.getSource();
    }

    public void setShrink(int count) {
        e.setShrink(count);
    }

    public int getShrink() {
        return e.getShrink();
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

    public static class Pre extends ShimmerItemTransmutationEvent<org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent.Pre> implements IPortCancellableEvent {
        public Pre(org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent.Pre e) {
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

    public static class Post extends ShimmerItemTransmutationEvent<org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent.Post> {
        public Post(org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent.Post e) {
            super(e);
        }

        public void setTargets(@Nullable List<ItemStack> targets) {
            e.setTargets(targets);
        }

        public @Nullable List<ItemStack> getTargets() {
            return e.getTargets();
        }

        static {
            PortEventHooks.register();
        }
    }
}
