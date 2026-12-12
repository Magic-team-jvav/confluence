package org.confluence.mod.api.event.bestiary;

import com.mojang.datafixers.util.Function6;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.client.handler.bestiary.FilterEntry;

/**
 * 在模组事件总线上注册图鉴筛选项及其图标区域。
 */
public class RegisterBestiaryFilterEvent extends Event implements IModBusEvent {
    private final Function6<String, Integer, Integer, Integer, Integer, Integer, FilterEntry> register;

    public RegisterBestiaryFilterEvent(Function6<String, Integer, Integer, Integer, Integer, Integer, FilterEntry> register) {
        this.register = register;
    }

    /** 按显示顺序注册筛选项。图标区域由左上角坐标 u、v 和尺寸 w、h 指定。 */
    public void register(String name, int order, int u, int v, int w, int h) {
        register.apply(name, order, u, v, w, h);
    }
}
