package org.confluence.mod.api.event;

import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulConsumeEvent extends PlayerEvent implements ICancellableEvent {
    private final org.confluence.mod.api.event.soulcerer.SoulConsumeEvent e;

    public SoulConsumeEvent(org.confluence.mod.api.event.soulcerer.SoulConsumeEvent e) {
        super(e.getEntity());
        this.e = e;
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
        DeprecatedEventDispatch.register("soulcerer");
    }
}
