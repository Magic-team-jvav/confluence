package org.confluence.mod.common.block.common;

import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.Map;

/** 保留 GeckoLib 的动画切换流程，只在正式播放阶段对齐服务器的开门时间。 */
public class LihzahrdDoorAnimationController extends AnimationController<LihzahrdDoorBlock.BEntity> {
    private static final RawAnimation OPENING = RawAnimation.begin().thenPlayAndHold(LihzahrdDoorBlock.OPENING_ANIMATION);
    private static final RawAnimation CLOSING = RawAnimation.begin().thenPlayAndHold("closed");
    private float partialTick;

    public LihzahrdDoorAnimationController(LihzahrdDoorBlock.BEntity animatable) {
        super(animatable, "door", 0, state -> {
            var block = state.getAnimatable().getBlockState();
            if (!block.getValue(LihzahrdDoorBlock.UNLOCKED)) return PlayState.STOP;
            if (block.getValue(LihzahrdDoorBlock.MOVING)) {
                return state.setAndContinue(block.getValue(LihzahrdDoorBlock.OPEN) ? CLOSING : OPENING);
            }
            return block.getValue(LihzahrdDoorBlock.OPEN) ? state.setAndContinue(OPENING) : PlayState.STOP;
        });
    }

    @Override
    public void process(GeoModel<LihzahrdDoorBlock.BEntity> model, AnimationState<LihzahrdDoorBlock.BEntity> state,
                        Map<String, GeoBone> bones, Map<String, BoneSnapshot> snapshots, double seekTime, boolean crashWhenCantFindBone) {
        // seekTime 是 GeckoLib 自身的累计时间，其小数部分不等于世界 tick 的插值。
        partialTick = state.getPartialTick();
        super.process(model, state, bones, snapshots, seekTime, crashWhenCantFindBone);
    }

    @Override
    protected double adjustTick(double tick) {
        boolean resetting = shouldResetTick;
        double adjustedTick = super.adjustTick(tick);
        // 切换时必须保留归零，否则新动画不能从等待队列进入 currentAnimation。
        if (resetting || getAnimationState() == State.TRANSITIONING) return adjustedTick;
        var state = animatable.getBlockState();
        if (!state.getValue(LihzahrdDoorBlock.UNLOCKED)) return 0;
        if (!state.getValue(LihzahrdDoorBlock.MOVING)) return state.getValue(LihzahrdDoorBlock.OPEN) ? LihzahrdDoorBlock.OPENING_TICKS : 0;
        return animatable.getBlockState().getValue(LihzahrdDoorBlock.OPEN)
                ? animatable.transitionAnimationTime(partialTick) : animatable.openingAnimationTime(partialTick);
    }
}
