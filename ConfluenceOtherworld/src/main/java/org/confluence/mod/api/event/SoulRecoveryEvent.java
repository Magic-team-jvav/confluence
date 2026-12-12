package org.confluence.mod.api.event;

import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulRecoveryEvent extends PortPlayerEvent<org.confluence.mod.api.event.soulcerer.SoulRecoveryEvent> implements IPortCancellableEvent {
    public SoulRecoveryEvent(org.confluence.mod.api.event.soulcerer.SoulRecoveryEvent e) {
        super(e);
    }

    public float getOriginalRatio() {
        return e.getOriginalRatio();
    }

    public float getRecoveryRatio() {
        return e.getRecoveryRatio();
    }

    public void setRecoveryRatio(float recoveryRatio) {
        e.setRecoveryRatio(recoveryRatio);
    }
}
