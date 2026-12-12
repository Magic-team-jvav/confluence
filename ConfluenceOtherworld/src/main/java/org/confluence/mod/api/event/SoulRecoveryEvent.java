package org.confluence.mod.api.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/**
 * 服务端按灵魂上限恢复灵魂前触发。取消后跳过本次恢复。
 */
@Cancelable
public class SoulRecoveryEvent extends PlayerEvent {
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
