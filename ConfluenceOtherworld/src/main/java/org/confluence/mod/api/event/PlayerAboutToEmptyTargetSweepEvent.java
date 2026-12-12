package org.confluence.mod.api.event;

import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class PlayerAboutToEmptyTargetSweepEvent extends PlayerEvent implements ICancellableEvent {
    private final org.confluence.mod.api.event.player.PlayerAboutToEmptyTargetSweepEvent e;

    public PlayerAboutToEmptyTargetSweepEvent(org.confluence.mod.api.event.player.PlayerAboutToEmptyTargetSweepEvent e) {
        super(e.getEntity());
        this.e = e;
    }

    public float getBaseAttackDamage() {
        return e.getBaseAttackDamage();
    }

    public void setAttackDamage(float attackDamage) {
        e.setAttackDamage(attackDamage);
    }

    public float getAttackDamage() {
        return e.getAttackDamage();
    }

    static {
        DeprecatedEventDispatch.register("player");
    }
}
