package org.confluence.mod.api.event.player;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.item.common.PermanentUpgrade;

/**
 * 服务端成功应用永久强化后触发。使用失败和读档恢复属性时不会触发。
 */
public final class PermanentUpgradeAppliedEvent extends PlayerEvent {
    private final PermanentUpgrade upgrade;

    public PermanentUpgradeAppliedEvent(ServerPlayer player, PermanentUpgrade upgrade) {
        super(player);
        this.upgrade = upgrade;
    }

    public PermanentUpgrade getUpgrade() {
        return upgrade;
    }
}
