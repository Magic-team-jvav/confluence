package org.confluence.mod.api.event.boss;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.eventbus.api.Event;

/**
 * 服务端首次计算 Boss 的人数生命倍率时，在写入永久属性修饰符前触发。
 * 已有人数倍率的实体不会因读档或配置重载重新计算。难度和服务器配置的倍率单独结算。
 */
public final class BossHealthScalingEvent extends Event {
    private final LivingEntity boss;
    private final int playerCount;
    private double multiplier;

    public BossHealthScalingEvent(LivingEntity boss, int playerCount, double multiplier) {
        this.boss = boss;
        this.playerCount = playerCount;
        this.multiplier = multiplier;
    }

    /**
     * 返回本次计算生命上限的实体。
     */
    public LivingEntity getBoss() {
        return boss;
    }

    /**
     * 返回参与计算的维度玩家数，已限制在 1 到 8 之间。
     */
    public int getPlayerCount() {
        return playerCount;
    }

    /**
     * 返回当前倍率，初值由 Boss 的人数曲线决定。
     */
    public double getMultiplier() {
        return multiplier;
    }

    /**
     * @param multiplier 人数倍率应为有限正数，传入 1 可取消人数对生命上限的影响。
     */
    public void setMultiplier(double multiplier) {
        this.multiplier = multiplier;
    }
}
