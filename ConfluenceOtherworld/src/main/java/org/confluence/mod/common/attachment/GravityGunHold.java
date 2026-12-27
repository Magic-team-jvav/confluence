package org.confluence.mod.common.attachment;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.jetbrains.annotations.Nullable;

/// 仅在服务端保存重力枪当前抓取的方块/物品实体。
public final class GravityGunHold {
    private @Nullable Entity target;

    public static GravityGunHold of(Player player) {
        return player.getData(ModAttachmentTypes.GRAVITY_GUN_HOLD);
    }

    public @Nullable Entity getTarget() {
        return target;
    }

    public void setTarget(@Nullable Entity target) {
        this.target = target;
    }
}
