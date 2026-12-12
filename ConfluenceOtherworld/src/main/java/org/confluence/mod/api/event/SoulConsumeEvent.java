package org.confluence.mod.api.event;

import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulConsumeEvent extends PortPlayerEvent<org.confluence.mod.api.event.soulcerer.SoulConsumeEvent> implements IPortCancellableEvent {
    public SoulConsumeEvent(org.confluence.mod.api.event.soulcerer.SoulConsumeEvent e) {
        super(e);
    }

    public float getOriginalAmount() {
        return e.getOriginalAmount();
    }

    public float getAmount() {
        return e.getAmount();
    }

    public void setAmount(float amount) {
        e.setAmount(amount);
    }

    public float getHealthPerSoul() {
        return e.getHealthPerSoul();
    }

    public void setHealthPerSoul(float healthPerSoul) {
        e.setHealthPerSoul(healthPerSoul);
    }

    static {
        PortEventHooks.register();
    }
}
