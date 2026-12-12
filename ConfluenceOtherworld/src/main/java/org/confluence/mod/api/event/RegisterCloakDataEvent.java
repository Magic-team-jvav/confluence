package org.confluence.mod.api.event;

import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class RegisterCloakDataEvent extends PortEvent<org.confluence.mod.api.event.player.RegisterCloakDataEvent> implements IPortModBusEvent {
    public RegisterCloakDataEvent(org.confluence.mod.api.event.player.RegisterCloakDataEvent e) {
        super(e);
    }

    public void register(BlockState source, BlockState target) {
        e.register(source, target);
    }

    static {
        PortEventHooks.register();
    }
}
