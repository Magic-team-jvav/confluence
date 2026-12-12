package org.confluence.mod.api.event;

import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulOverdraftEvent extends PortPlayerEvent<org.confluence.mod.api.event.soulcerer.SoulOverdraftEvent> implements IPortCancellableEvent {
    public SoulOverdraftEvent(org.confluence.mod.api.event.soulcerer.SoulOverdraftEvent e) {
        super(e);
    }

    public float getAmount() {
        return e.getAmount();
    }

    public void setAmount(float amount) {
        e.setAmount(amount);
    }

    static {
        PortEventHooks.register();
    }
}
