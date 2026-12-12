package org.confluence.mod.api.event;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.attachment.PlayerSpecialData;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class AfterFlushArmorSetBonusEvent extends PlayerEvent {
    private final org.confluence.mod.api.event.player.AfterFlushArmorSetBonusEvent e;

    public AfterFlushArmorSetBonusEvent(org.confluence.mod.api.event.player.AfterFlushArmorSetBonusEvent e) {
        super(e.getEntity());
        this.e = e;
    }

    public PlayerSpecialData getData() {
        return e.getData();
    }

    static {
        DeprecatedEventDispatch.register("player");
    }
}
