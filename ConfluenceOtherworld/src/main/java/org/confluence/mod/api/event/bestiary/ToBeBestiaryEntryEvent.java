package org.confluence.mod.api.event.bestiary;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 检查生物是否可收录到图鉴时触发。取消会排除该生物，白名单内的类型直接收录。
 */
@Cancelable
public class ToBeBestiaryEntryEvent extends LivingEvent {
    public ToBeBestiaryEntryEvent(LivingEntity entity) {
        super(entity);
    }
}
