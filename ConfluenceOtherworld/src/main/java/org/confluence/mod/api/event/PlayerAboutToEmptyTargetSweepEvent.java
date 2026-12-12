package org.confluence.mod.api.event;

import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortCancellableEvent;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class PlayerAboutToEmptyTargetSweepEvent extends PortPlayerEvent<org.confluence.mod.api.event.player.PlayerAboutToEmptyTargetSweepEvent> implements IPortCancellableEvent {
    public PlayerAboutToEmptyTargetSweepEvent(org.confluence.mod.api.event.player.PlayerAboutToEmptyTargetSweepEvent e) {
        super(e);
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
        PortEventHooks.register();
    }
}
