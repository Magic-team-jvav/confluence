package org.confluence.mod.api.event.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.confluence.mod.client.gui.hud.BossBarStyles.BarStyle;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * 客户端每次重载资源时，在内置血条注册后、读取资源包前通过 Forge 模组事件总线发送。
 * 同名样式由后注册的覆盖，资源包中的有效定义优先。注册仅对本次重载生效。
 */
public final class RegisterBossBarStyleEvent extends Event implements IModBusEvent {
    private final Map<ResourceLocation, BarStyle> styles;

    public RegisterBossBarStyleEvent(Map<ResourceLocation, BarStyle> styles) {
        this.styles = styles;
    }

    /**
     * 返回本轮已注册的样式，尚未注册时返回 {@code null}。
     */
    public @Nullable BarStyle get(ResourceLocation id) {
        return styles.get(id);
    }

    /**
     * @param id    血条同步数据使用的样式标识。
     * @param style 本次重载使用的默认布局。
     */
    public void register(ResourceLocation id, BarStyle style) {
        styles.put(id, style);
    }
}
