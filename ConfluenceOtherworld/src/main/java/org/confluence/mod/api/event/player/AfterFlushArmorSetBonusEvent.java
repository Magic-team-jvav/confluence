package org.confluence.mod.api.event.player;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.attachment.PlayerSpecialData;

/**
 * 玩家装备的套装效果刷新完成后触发。
 */
public class AfterFlushArmorSetBonusEvent extends PlayerEvent {
    private final PlayerSpecialData data;

    public AfterFlushArmorSetBonusEvent(Player player, PlayerSpecialData data) {
        super(player);
        this.data = data;
    }

    public PlayerSpecialData getData() {
        return data;
    }
}
