package org.confluence.mod.api.event;

import org.confluence.mod.common.soulcerer.skill.SoulSkillStack;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulSkillDamageEvent extends PortPlayerEvent<org.confluence.mod.api.event.soulcerer.SoulSkillDamageEvent> {
    public SoulSkillDamageEvent(org.confluence.mod.api.event.soulcerer.SoulSkillDamageEvent e) {
        super(e);
    }

    public SoulSkillStack getSkillStack() {
        return e.getSkillStack();
    }

    public float getSkillDamage() {
        return e.getSkillDamage();
    }

    public float getWeaponDamage() {
        return e.getWeaponDamage();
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
