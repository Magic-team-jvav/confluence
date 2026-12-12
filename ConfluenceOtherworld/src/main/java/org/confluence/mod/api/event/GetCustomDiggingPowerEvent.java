package org.confluence.mod.api.event;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class GetCustomDiggingPowerEvent extends Event {
    private final org.confluence.mod.api.event.world.GetCustomDiggingPowerEvent e;

    public GetCustomDiggingPowerEvent(org.confluence.mod.api.event.world.GetCustomDiggingPowerEvent e) {
        this.e = e;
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
        DeprecatedEventDispatch.register("world");
    }
}
