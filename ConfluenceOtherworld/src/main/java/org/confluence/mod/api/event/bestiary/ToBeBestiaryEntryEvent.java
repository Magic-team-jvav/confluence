package org.confluence.mod.api.event.bestiary;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * 检查生物是否可收录到图鉴时触发。取消会排除该生物，白名单内的类型直接收录。
 */
public class ToBeBestiaryEntryEvent extends LivingEvent implements ICancellableEvent {
    public ToBeBestiaryEntryEvent(LivingEntity entity) {
        super(entity);
    }
}
