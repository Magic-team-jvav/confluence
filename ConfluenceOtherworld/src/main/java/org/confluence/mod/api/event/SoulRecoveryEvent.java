package org.confluence.mod.api.event;

import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulRecoveryEvent extends PlayerEvent implements ICancellableEvent {
    private final org.confluence.mod.api.event.soulcerer.SoulRecoveryEvent e;

    public SoulRecoveryEvent(org.confluence.mod.api.event.soulcerer.SoulRecoveryEvent e) {
        super(e.getEntity());
        this.e = e;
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

    static {
        DeprecatedEventDispatch.register("soulcerer");
    }
}
