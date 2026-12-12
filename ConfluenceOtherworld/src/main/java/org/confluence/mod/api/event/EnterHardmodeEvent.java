package org.confluence.mod.api.event;

import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class EnterHardmodeEvent extends Event {
    private final org.confluence.mod.api.event.world.EnterHardmodeEvent e;

    public EnterHardmodeEvent(org.confluence.mod.api.event.world.EnterHardmodeEvent e) {
        this.e = e;
    }

    public MinecraftServer getServer() {
        return e.getServer();
    }

    static {
        DeprecatedEventDispatch.register("world");
    }
}
