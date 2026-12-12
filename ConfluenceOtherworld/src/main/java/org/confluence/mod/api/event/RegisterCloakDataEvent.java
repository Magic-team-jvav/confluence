package org.confluence.mod.api.event;

import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class RegisterCloakDataEvent extends Event implements IModBusEvent {
    private final org.confluence.mod.api.event.player.RegisterCloakDataEvent e;

    public RegisterCloakDataEvent(org.confluence.mod.api.event.player.RegisterCloakDataEvent e) {
        this.e = e;
    }

    public void register(BlockState source, BlockState target) {
        e.register(source, target);
    }

    static {
        DeprecatedEventDispatch.register("player");
    }
}
