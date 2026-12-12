package org.confluence.mod.api.event;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class CustomWorldIconRegisterEvent extends Event implements IModBusEvent {
    private final org.confluence.mod.api.event.client.CustomWorldIconRegisterEvent e;

    public CustomWorldIconRegisterEvent(org.confluence.mod.api.event.client.CustomWorldIconRegisterEvent e) {
        this.e = e;
    }

    public void register(long flag, ResourceLocation worldIcon) {
        e.register(flag, worldIcon);
    }

    @ApiStatus.Internal
    public Long2ObjectMap<ResourceLocation> getToAdd() {
        return e.getToAdd();
    }

    static {
        DeprecatedEventDispatch.register("client");
    }
}
