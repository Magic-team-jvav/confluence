package org.confluence.mod.api.event;

import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class AfterFlushArmorSetBonusEvent extends PortPlayerEvent<org.confluence.mod.api.event.player.AfterFlushArmorSetBonusEvent> {
    public AfterFlushArmorSetBonusEvent(org.confluence.mod.api.event.player.AfterFlushArmorSetBonusEvent e) {
        super(e);
    }

    public PlayerSpecialData getData() {
        return e.getData();
    }

    static {
        PortEventHooks.register();
    }
}
