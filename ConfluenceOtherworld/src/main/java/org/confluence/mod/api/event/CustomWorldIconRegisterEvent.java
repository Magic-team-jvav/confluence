package org.confluence.mod.api.event;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * 在模组事件总线上为特殊世界标记注册世界图标。
 */
public class CustomWorldIconRegisterEvent extends Event implements IModBusEvent {
    private final LongSet exists;
    private final Long2ObjectMap<ResourceLocation> toAdd = new Long2ObjectOpenHashMap<>();

    public CustomWorldIconRegisterEvent(Long2ObjectMap<ResourceLocation> exists) {
        this.exists = new LongOpenHashSet(exists.keySet());
    }

    /** 为世界标记指定图标。已有的内置图标优先，同一新标记使用最后一次注册的图标。 */
    public void register(long flag, ResourceLocation worldIcon) {
        if (!exists.contains(flag)) {
            toAdd.put(flag, worldIcon);
        }
    }

    @ApiStatus.Internal
    public Long2ObjectMap<ResourceLocation> getToAdd() {
        return toAdd;
    }
}
