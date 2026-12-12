package org.confluence.mod.api.event;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.item.ItemEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public abstract class ShimmerItemTransmutationEvent<E extends org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent> extends ItemEvent {
    protected final E e;

    protected ShimmerItemTransmutationEvent(E e) {
        super(e.getEntity());
        this.e = e;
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

    public static class Pre extends ShimmerItemTransmutationEvent<org.confluence.mod.api.event.world.ShimmerItemTransmutationEvent.Pre> implements ICancellableEvent {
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
            DeprecatedEventDispatch.register("world");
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
            DeprecatedEventDispatch.register("world");
        }
    }
}
