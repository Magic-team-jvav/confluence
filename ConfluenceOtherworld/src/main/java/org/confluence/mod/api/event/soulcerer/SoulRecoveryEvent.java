package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 服务端按灵魂上限恢复灵魂前触发。取消后跳过本次恢复。
 */
public class SoulRecoveryEvent extends PlayerEvent implements ICancellableEvent {
    private final float originalRatio;
    private float recoveryRatio;

    public SoulRecoveryEvent(ServerPlayer player, float recoveryRatio) {
        super(player);
        this.originalRatio = recoveryRatio;
        this.recoveryRatio = recoveryRatio;
    }

    public float getOriginalRatio() {
        return originalRatio;
    }

    public float getRecoveryRatio() {
        return recoveryRatio;
    }

    /** @param recoveryRatio 本次恢复占灵魂上限的比例，恢复点数向上取整 */
    public void setRecoveryRatio(float recoveryRatio) {
        this.recoveryRatio = recoveryRatio;
    }
}
