package org.confluence.mod.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.Input;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.common.attachment.LihzahrdElixirState;

/** 石化只封锁游戏操作，保留下蹲释放、聊天和暂停入口。 */
public final class LihzahrdElixirClient {
    private LihzahrdElixirClient() {}

    public static void tick(Minecraft minecraft) {
        var player = minecraft.player;
        if (player == null || !LihzahrdElixirState.isPetrified(player)) return;
        player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
        player.stopUsingItem();
        if (minecraft.screen instanceof AbstractContainerScreen<?>) player.closeContainer();
        for (var key : minecraft.options.keyMappings) {
            if (key == minecraft.options.keyShift || key == minecraft.options.keyChat || key == minecraft.options.keyCommand) continue;
            // 保留移动键的原始按住状态，由 stopMovement 封锁石化期间的移动输出；
            // 解除时 KeyboardInput 会立即重新读取这些键，无需玩家松手重按。
            if (key != minecraft.options.keyUp && key != minecraft.options.keyDown
                    && key != minecraft.options.keyLeft && key != minecraft.options.keyRight
                    && key != minecraft.options.keyJump && key != minecraft.options.keySprint) key.setDown(false);
            while (key.consumeClick()) { /* 清空本 tick 的攻击、丢弃、换手、物品栏及模组技能按键。 */ }
        }
    }

    public static void stopMovement(Input input) {
        input.forwardImpulse = input.leftImpulse = 0;
        input.up = input.down = input.left = input.right = input.jumping = false;
        // 不清除 shiftKeyDown：服务端仍需接收松开下蹲，以便最短三秒后解除石化。
    }
}
