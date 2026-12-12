package org.confluence.mod.api.event;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulCollectionEvent extends PlayerEvent implements ICancellableEvent {
    private final org.confluence.mod.api.event.soulcerer.SoulCollectionEvent e;

    public SoulCollectionEvent(org.confluence.mod.api.event.soulcerer.SoulCollectionEvent e) {
        super(e.getEntity());
        this.e = e;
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
        DeprecatedEventDispatch.register("soulcerer");
    }
}
