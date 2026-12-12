package org.confluence.mod.api.event;

import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.attachment.SoulStorage;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class AdditionalSoulEvent extends PlayerEvent implements ICancellableEvent {
    private final org.confluence.mod.api.event.soulcerer.AdditionalSoulEvent e;

    public AdditionalSoulEvent(org.confluence.mod.api.event.soulcerer.AdditionalSoulEvent e) {
        super(e.getEntity());
        this.e = e;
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
        DeprecatedEventDispatch.register("soulcerer");
    }
}
