package org.confluence.mod.api.event.summon;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;
import org.confluence.mod.common.summoner.summonMark.SummonMarkInstance;

/**
 * 服务端准备添加或刷新召唤标记时触发。可调整标记持续时间，取消会保留当前目标和已有标记。
 */
@Cancelable
public final class SummonMarkApplyEvent extends PlayerEvent {
    private final LivingEntity target;
    private final SummonMarkInstance mark;

    public SummonMarkApplyEvent(Player player, LivingEntity target, SummonMarkInstance mark) {
        super(player);
        this.target = target;
        this.mark = mark;
    }

    public LivingEntity getTarget() {
        return target;
    }

    public SummonMarkInstance getMark() {
        return mark;
    }
}
