package org.confluence.mod.mixed;

import net.minecraft.world.entity.player.Player;
import org.confluence.lib.mixed.SelfGetter;
import org.confluence.mod.common.entity.flail.BaseFlailEntity;

public interface IPlayer extends SelfGetter<Player> {
    /** @deprecated 使用新的 {@link BaseFlailEntity} 系统，通过实体查找代替直接引用 */
    @Deprecated
    void confluence$setFlailBall(BaseFlailEntity entity);

    /** @deprecated 使用新的 {@link BaseFlailEntity} 系统，通过实体查找代替直接引用 */
    @Deprecated
    BaseFlailEntity confluence$getFlailBall();

    boolean confluence$isVoidSeaSwimming();

    boolean confluence$isZenithActive();

    void confluence$setZenithActive(boolean active);

    static IPlayer of(Player player) {
        return (IPlayer) player;
    }
}
