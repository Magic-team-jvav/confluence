package org.confluence.mod.api.event;

import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.data.GamePhase;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.function.Predicate;

/**
 * 服务端处理实体的微光转化时触发。掉落物转化见 {@link ShimmerItemTransmutationEvent}。
 */
public abstract class ShimmerEntityTransmutationEvent extends Event {
    public static final ArrayList<EntityTransmutation> ENTITY_TRANSMUTATION = new ArrayList<>();
    protected final Entity sourceEntity;
    protected int coolDown;
    protected double speedY;

    public ShimmerEntityTransmutationEvent(Entity source) {
        this.sourceEntity = source;
        this.coolDown = 200;
        this.speedY = 0.6;
    }

    public Entity getSource() {
        return sourceEntity;
    }

    /** 设置下一次尝试转化前的等待刻数。 */
    public void setCoolDown(int coolDown) {
        this.coolDown = coolDown;
    }

    public int getCoolDown() {
        return coolDown;
    }

    /** 设置本次处理结束时的垂直速度，单位为格/刻。 */
    public void setSpeedY(double speedY) {
        this.speedY = speedY;
    }

    public double getSpeedY() {
        return speedY;
    }

    /** 实体在微光中等待转化时每刻触发。取消会跳过转化并应用冷却与垂直速度。 */
    @Cancelable
    public static class Pre extends ShimmerEntityTransmutationEvent {
        private int transformTime = 20;

        public Pre(Entity source) {
            super(source);
        }

        /** 设置在微光中等待转化的刻数。 */
        public void setTransformTime(int transformTime) {
            this.transformTime = transformTime;
        }

        public int getTransformTime() {
            return transformTime;
        }
    }

    /** 已计算默认转化目标，尚未替换原实体。可通过 {@link #setTarget} 修改结果。 */
    public static class Post extends ShimmerEntityTransmutationEvent {
        private @Nullable Entity target;

        public Post(Entity source) {
            super(source);
        }

        /**
         * @param entity 传入原 NPC 时只切换微光外观，传入 {@code null} 可阻止本次替换。
         */
        public void setTarget(@Nullable Entity entity) {
            this.target = entity;
        }

        public @Nullable Entity getTarget() {
            return target;
        }
    }

    /** 按来源注册微光转化规则。未指定进度时从初始阶段生效。 */
    public static void addEntity(EntityType<?> source, EntityType<?> target) {
        ENTITY_TRANSMUTATION.add(new EntityTransmutation(entity -> entity.getType() == source, target, GamePhase.BEFORE_SKELETRON));
    }

    /** 按来源注册微光转化规则。未指定进度时从初始阶段生效。 */
    public static void addEntity(Predicate<Entity> source, EntityType<?> target) {
        ENTITY_TRANSMUTATION.add(new EntityTransmutation(source, target, GamePhase.BEFORE_SKELETRON));
    }

    /** 按来源注册微光转化规则。未指定进度时从初始阶段生效。 */
    public static void addEntity(EntityType<?> source, EntityType<?> target, GamePhase gamePhase) {
        ENTITY_TRANSMUTATION.add(new EntityTransmutation(entity -> entity.getType() == source, target, gamePhase));
    }

    /** 按来源注册微光转化规则。未指定进度时从初始阶段生效。 */
    public static void addEntity(Predicate<Entity> source, EntityType<?> target, GamePhase gamePhase) {
        ENTITY_TRANSMUTATION.add(new EntityTransmutation(source, target, gamePhase));
    }

    /** 按来源注册微光转化规则。未指定进度时从初始阶段生效。 */
    public static void addEntity(TagKey<EntityType<?>> sourceTag, EntityType<?> target) {
        ENTITY_TRANSMUTATION.add(new EntityTransmutation(
                entity -> entity.getType().is(sourceTag),
                target,
                GamePhase.BEFORE_SKELETRON
        ));
    }

    /**
     * 实体转化规则，包含来源判定、目标类型和所需世界阶段。
     */
    public record EntityTransmutation(Predicate<Entity> source, EntityType<?> target, GamePhase gamePhase) {}
}
