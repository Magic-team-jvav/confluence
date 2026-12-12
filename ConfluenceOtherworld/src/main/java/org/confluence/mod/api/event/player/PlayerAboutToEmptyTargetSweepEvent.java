package org.confluence.mod.api.event.player;

import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 玩家未直接命中目标、即将执行横扫时触发。取消会阻止这次横扫。
 */
public class PlayerAboutToEmptyTargetSweepEvent extends PlayerEvent implements ICancellableEvent {
    private final float baseAttackDamage;
    private float attackDamage;
    public PlayerAboutToEmptyTargetSweepEvent(Player player, float baseAttackDamage) {
        super(player);
        this.baseAttackDamage = baseAttackDamage;
        this.attackDamage = baseAttackDamage;
    }

    public float getBaseAttackDamage() {
        return baseAttackDamage;
    }

    /** 设置本次横扫对候选目标使用的基础伤害。 */
    public void setAttackDamage(float attackDamage) {
        this.attackDamage = attackDamage;
    }

    public float getAttackDamage() {
        return attackDamage;
    }
}
