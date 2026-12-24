package org.confluence.mod.common.entity.monster.slime;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.init.entity.MonsterEntities;

public class WeatherSlime extends BaseSlime {
    /// 彩虹史莱姆的体色与环境光共用一个周期，单位为游戏刻。
    public static final int RAINBOW_PERIOD = 72;
    public static final int RAINBOW_LIGHT_LEVEL = 9;

    public WeatherSlime(EntityType<? extends WeatherSlime> type, Level level) {
        super(type, level, type == MonsterEntities.UMBRELLA_SLIME.get(), type == MonsterEntities.RAINBOW_SLIME.get() ? 5 : 2, false, true);
    }

    /// 将一轮中的进度（0 至 1）转换为胶体与光源共用的 ARGB 颜色。
    public static int rainbowColor(float phase) {
        return 0xFF000000 | Mth.hsvToRgb(phase, 0.86F, 1);
    }

    @Override
    public float getVisualScale() {
        return getType() == MonsterEntities.UMBRELLA_SLIME.get() ? 1.5F : super.getVisualScale();
    }

    @Override
    public void tick() {
        super.tick();
        if (getType() == MonsterEntities.UMBRELLA_SLIME.get() && getDeltaMovement().y < -0.1) {
            setDeltaMovement(getDeltaMovement().multiply(1, 0, 1).add(0, -0.1, 0));
            resetFallDistance();
        }
    }

    @Override
    public boolean isFullBright() {
        return getType() == MonsterEntities.RAINBOW_SLIME.get();
    }

    @Override
    protected int getJumpDelay() {
        return getType() == MonsterEntities.RAINBOW_SLIME.get() ? super.getJumpDelay() / 2 : super.getJumpDelay();
    }
}
