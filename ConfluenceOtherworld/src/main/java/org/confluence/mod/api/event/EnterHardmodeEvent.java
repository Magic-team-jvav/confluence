package org.confluence.mod.api.event;

import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class EnterHardmodeEvent extends PortEvent<org.confluence.mod.api.event.world.EnterHardmodeEvent> {
    public EnterHardmodeEvent(org.confluence.mod.api.event.world.EnterHardmodeEvent e) {
        super(e);
    }

    public MinecraftServer getServer() {
        return e.getServer();
    }

    static {
        PortEventHooks.register();
    }
}
