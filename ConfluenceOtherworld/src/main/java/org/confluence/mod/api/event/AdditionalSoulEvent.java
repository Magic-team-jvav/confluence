package org.confluence.mod.api.event;

import org.confluence.mod.common.attachment.SoulStorage;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class AdditionalSoulEvent extends PortPlayerEvent<org.confluence.mod.api.event.soulcerer.AdditionalSoulEvent> implements IPortCancellableEvent {
    public AdditionalSoulEvent(org.confluence.mod.api.event.soulcerer.AdditionalSoulEvent e) {
        super(e);
    }

    public SoulStorage getSoulStorage() {
        return e.getSoulStorage();
    }

    public void setNeoValue(int neoValue) {
        e.setNeoValue(neoValue);
    }

    public int getNeoValue() {
        return e.getNeoValue();
    }

    public int getOriginal() {
        return e.getOriginal();
    }

    static {
        PortEventHooks.register();
    }
}
