package org.confluence.mod.common.entity.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.ForgeEventFactory;
import org.confluence.mod.common.gameevent.LanternNightGameEvent;
import org.jetbrains.annotations.Nullable;

/// 处理 Boss 的生成检查和参战登记。调用前由召唤来源确定落点和使用条件。
public final class BossSummons {
    private BossSummons() {}

    /// @param level    召唤所在的维度。
    /// @param boss     已设置坐标、尚未初始化或加入世界的实体。
    /// @param reason   传给生成事件的来源。
    /// @param summoner 召唤者，环境触发时可为 `null`。
    /// @return 本体成功加入世界时为 `true`，调用方此时才应消耗召唤物。
    public static boolean summon(ServerLevel level, Mob boss, MobSpawnType reason, @Nullable Player summoner) {
        if (!prepare(level, boss, reason) || !level.addFreshEntity(boss)) {
            boss.discard();
            return false;
        }
        if (summoner != null && boss instanceof BaseBoss baseBoss) {
            baseBoss.initializeSummonedCombat(summoner);
        }
        boss.getIndirectPassengers().forEach(level::addFreshEntity);
        LanternNightGameEvent.INSTANCE.forceEnd();
        return true;
    }

    // 双子魔眼需要两只都通过生成检查后才能加入世界。
    static boolean prepare(ServerLevel level, Mob boss, MobSpawnType reason) {
        ForgeEventFactory.onFinalizeSpawn(boss, level, level.getCurrentDifficultyAt(boss.blockPosition()), reason, null, null);
        return !boss.isSpawnCancelled() && !boss.isRemoved();
    }
}
