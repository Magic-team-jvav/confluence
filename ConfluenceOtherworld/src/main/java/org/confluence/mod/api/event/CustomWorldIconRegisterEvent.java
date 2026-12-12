package org.confluence.mod.api.event;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class CustomWorldIconRegisterEvent extends PortEvent<org.confluence.mod.api.event.client.CustomWorldIconRegisterEvent> implements IPortModBusEvent {
    public CustomWorldIconRegisterEvent(org.confluence.mod.api.event.client.CustomWorldIconRegisterEvent e) {
        super(e);
    }

    public void register(long flag, ResourceLocation worldIcon) {
        e.register(flag, worldIcon);
    }

    @ApiStatus.Internal
    public Long2ObjectMap<ResourceLocation> getToAdd() {
        return e.getToAdd();
    }

    static {
        PortEventHooks.register();
    }
}
