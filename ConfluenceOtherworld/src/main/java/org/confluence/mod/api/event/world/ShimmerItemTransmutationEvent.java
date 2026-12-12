package org.confluence.mod.api.event.world;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.item.ItemEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 物品在微光中转化时，仅在服务端触发。
 */
public abstract class ShimmerItemTransmutationEvent extends ItemEvent {
    protected int coolDown;
    protected int shrink = 0;
    protected double speedY;

    public ShimmerItemTransmutationEvent(ItemEntity source) {
        super(source);
        this.coolDown = source.lifespan;
        this.speedY = 0.1;
    }

    public ItemEntity getSource() {
        return getEntity();
    }

    /** @param count 从原物品堆叠中扣除的数量，默认值为 0 */
    public void setShrink(int count) {
        this.shrink = count;
    }

    public int getShrink() {
        return shrink;
    }

    /** @param coolDown 再次允许转化前的等待刻数，默认为原物品实体的寿命 */
    public void setCoolDown(int coolDown) {
        this.coolDown = coolDown;
    }

    public int getCoolDown() {
        return coolDown;
    }

    /** 设置本次处理结束时物品的垂直速度，单位为格/刻。 */
    public void setSpeedY(double speedY) {
        this.speedY = speedY;
    }

    public double getSpeedY() {
        return speedY;
    }

    /**
     * 物品处于微光中且冷却结束后，每刻触发一次。
     * 取消事件会跳过后续转化，仍会按本事件设置的数量扣除物品并开始冷却。
     */
    public static class Pre extends ShimmerItemTransmutationEvent implements ICancellableEvent {
        private int transformTime = 20;

        public Pre(ItemEntity source) {
            super(source);
        }

        /** @param transformTime 转化前需要累积的刻数，默认为 20 刻 */
        public void setTransformTime(int transformTime) {
            this.transformTime = transformTime;
        }

        public int getTransformTime() {
            return transformTime;
        }
    }

    /** 默认产物已计算完毕，原物品尚未扣除，产物尚未生成。 */
    public static class Post extends ShimmerItemTransmutationEvent {
        private @Nullable List<ItemStack> targets;

        public Post(ItemEntity source) {
            super(source);
        }

        /** 替换转化产物。传入 {@code null} 时仍会扣除 {@link #getShrink()} 指定的数量。 */
        public void setTargets(@Nullable List<ItemStack> targets) {
            this.targets = targets;
        }

        /**
         * @return 待生成的产物。返回 {@code null} 时原物品进入冷却，仍按 {@link #getShrink()} 扣除数量。
         */
        public @Nullable List<ItemStack> getTargets() {
            return targets;
        }
    }
}
