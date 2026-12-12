package org.confluence.mod.api.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 在模组事件总线上注册套装及其装备组合。
 */
public class RegisterArmorSetBonusEvent extends Event implements IModBusEvent {
    private final Registration registration;

    public RegisterArmorSetBonusEvent(Registration registration) {
        this.registration = registration;
    }

    /**
     * @param id 套装标识，不得与已注册套装重复。
     * @param tooltipCount 套装说明的行数。
     * @param head 头部装备。传入 {@code null} 表示该槽必须为空，其余槽位同理。
     * @param chest 胸部装备。
     * @param legs 腿部装备。
     * @param feet 足部装备。
     * @param consumer 在注册期间向套装键写入加成。回调结束后不能再写入。
     * @throws IllegalArgumentException 标识或装备组合重复，或四个槽位均为空时抛出。
     */
    public void register(
            ResourceLocation id,
            int tooltipCount,
            @Nullable ItemLike head,
            @Nullable ItemLike chest,
            @Nullable ItemLike legs,
            @Nullable ItemLike feet,
            Consumer<ArmorSetBonusKey> consumer
    ) {
        registration.register(
                id, tooltipCount,
                head == null ? Items.AIR : head,
                chest == null ? Items.AIR : chest,
                legs == null ? Items.AIR : legs,
                feet == null ? Items.AIR : feet,
                consumer
        );
    }

    /** 接收套装键、装备组合和注册完成后的回调。 */
    @FunctionalInterface
    public interface Registration {
        /** 接收已将空槽位转换为 {@link Items#AIR} 的装备组合。 */
        void register(
                ResourceLocation id,
                int tooltipCount,
                @Nullable ItemLike head,
                @Nullable ItemLike chest,
                @Nullable ItemLike legs,
                @Nullable ItemLike feet,
                Consumer<ArmorSetBonusKey> consumer
        );
    }
}
