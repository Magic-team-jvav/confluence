package org.confluence.mod.api.event.mana;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * 服务端增减或重置魔力星数后触发。星数包含初始的一颗，恢复存档中的属性时不会触发。
 */
public final class ManaStarCountChangedEvent extends LivingEvent {
    private final int previousCount;
    private final int currentCount;

    public ManaStarCountChangedEvent(LivingEntity entity, int previousCount, int currentCount) {
        super(entity);
        this.previousCount = previousCount;
        this.currentCount = currentCount;
    }

    public int getPreviousCount() {
        return previousCount;
    }

    public int getCurrentCount() {
        return currentCount;
    }
}
