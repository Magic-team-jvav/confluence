package org.confluence.mod.api.event.bestiary;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingEvent;

/**
 * 服务端图鉴条目首次解锁、击杀数或进度变化时触发。进度取值为 0 到 1，更新前为负数表示尚未解锁。
 */
public final class BestiaryProgressEvent extends LivingEvent {
    private final String key;
    private final int kills;
    private final float previousProgress;
    private final float progress;

    public BestiaryProgressEvent(LivingEntity entity, String key, int kills, float previousProgress, float progress) {
        super(entity);
        this.key = key;
        this.kills = kills;
        this.previousProgress = previousProgress;
        this.progress = progress;
    }

    public String getKey() {
        return key;
    }

    public int getKills() {
        return kills;
    }

    public float getPreviousProgress() {
        return previousProgress;
    }

    public float getProgress() {
        return progress;
    }
}
