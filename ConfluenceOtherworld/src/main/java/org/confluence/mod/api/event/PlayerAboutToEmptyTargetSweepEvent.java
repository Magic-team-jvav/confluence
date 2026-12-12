package org.confluence.mod.api.event;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 玩家未直接命中目标、即将执行横扫时触发。取消会阻止这次横扫。
 */
@Cancelable
public class PlayerAboutToEmptyTargetSweepEvent extends PlayerEvent {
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
