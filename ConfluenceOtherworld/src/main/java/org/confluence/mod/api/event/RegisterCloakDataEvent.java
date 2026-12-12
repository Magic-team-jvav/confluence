package org.confluence.mod.api.event;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

import java.util.function.BiConsumer;

/**
 * 在模组事件总线上注册方块伪装时使用的源方块状态和目标状态。
 */
public class RegisterCloakDataEvent extends Event implements IModBusEvent {
    private final BiConsumer<BlockState, BlockState> consumer;

    public RegisterCloakDataEvent(BiConsumer<BlockState, BlockState> consumer) {
        this.consumer = consumer;
    }

    /** 指定源方块状态在伪装时显示的目标状态。 */
    public void register(BlockState source, BlockState target) {
        consumer.accept(source, target);
    }
}
