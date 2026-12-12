package org.confluence.mod.api.event;

import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.soulcerer.skill.SoulSkillStack;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class SoulSkillDamageEvent extends PlayerEvent {
    private final org.confluence.mod.api.event.soulcerer.SoulSkillDamageEvent e;

    public SoulSkillDamageEvent(org.confluence.mod.api.event.soulcerer.SoulSkillDamageEvent e) {
        super(e.getEntity());
        this.e = e;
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
        DeprecatedEventDispatch.register("soulcerer");
    }
}
