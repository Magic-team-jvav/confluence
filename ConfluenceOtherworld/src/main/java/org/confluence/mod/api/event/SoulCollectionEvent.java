package org.confluence.mod.api.event;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulCollectionEvent extends PortPlayerEvent<org.confluence.mod.api.event.soulcerer.SoulCollectionEvent> implements IPortCancellableEvent {
    public SoulCollectionEvent(org.confluence.mod.api.event.soulcerer.SoulCollectionEvent e) {
        super(e);
    }

    public LivingEntity getVictim() {
        return e.getVictim();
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

    static {
        PortEventHooks.register();
    }
}
