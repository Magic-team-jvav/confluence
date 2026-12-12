package org.confluence.mod.api.event;

import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class GetCustomDiggingPowerEvent extends PortEvent<org.confluence.mod.api.event.world.GetCustomDiggingPowerEvent> {
    public GetCustomDiggingPowerEvent(org.confluence.mod.api.event.world.GetCustomDiggingPowerEvent e) {
        super(e);
    }

    public ItemStack getItemStack() {
        return e.getItemStack();
    }

    public void setPower(int power) {
        e.setPower(power);
    }

    public int getPower() {
        return e.getPower();
    }

    static {
        PortEventHooks.register();
    }
}
