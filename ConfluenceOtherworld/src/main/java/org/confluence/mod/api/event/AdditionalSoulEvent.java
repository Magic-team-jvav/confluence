package org.confluence.mod.api.event;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;
import org.confluence.mod.common.attachment.SoulStorage;

/**
 * 玩家的灵魂上限在两端计算时触发。只调整属性提供的额外点数，取消后沿用属性原值。监听期间再次查询上限会返回修改前的值。
 */
@Cancelable
public class AdditionalSoulEvent extends PlayerEvent {
    private final SoulStorage soulStorage;
    private int neoValue;
    private final int original;

    public AdditionalSoulEvent(Player player, SoulStorage soulStorage, int neoValue, int original) {
        super(player);
        this.soulStorage = soulStorage;
        this.neoValue = neoValue;
        this.original = original;
    }

    public SoulStorage getSoulStorage() {
        return soulStorage;
    }

    /** 调整属性提供的额外灵魂点数。取消事件时该值不生效。 */
    public void setNeoValue(int neoValue) {
        this.neoValue = neoValue;
    }

    public int getNeoValue() {
        return neoValue;
    }

    /** @return 监听器修改前，额外灵魂属性向下取整后的点数 */
    public int getOriginal() {
        return original;
    }
}
