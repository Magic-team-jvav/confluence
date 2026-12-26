package org.confluence.mod.common.effect.beneficial;

import net.minecraft.world.effect.MobEffectCategory;
import org.confluence.lib.common.effect.PublicMobEffect;

/// 洞穴探险和危险感知各自在注册时指定方块探测半径，单位为格。
public final class DetectionEffect extends PublicMobEffect {
    public final int range;

    public DetectionEffect(int color, int range) {
        super(MobEffectCategory.BENEFICIAL, color);
        this.range = range;
    }
}
