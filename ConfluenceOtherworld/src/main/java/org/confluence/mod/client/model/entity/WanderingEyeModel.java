package org.confluence.mod.client.model.entity;

import org.confluence.mod.common.entity.monster.WanderingEye;
import org.confluence.mod.common.init.entity.MonsterEntities;
import software.bernie.geckolib.core.animation.AnimationState;

/// 模型将瞳孔和上下颚放在同一位置，两个阶段只显示其中一套。
public final class WanderingEyeModel extends CreatureModel<WanderingEye> {
    public WanderingEyeModel() {
        super(MonsterEntities.WANDERING_EYE.getId());
    }

    @Override
    public void setCustomAnimations(WanderingEye eye, long instanceId, AnimationState<WanderingEye> state) {
        super.setCustomAnimations(eye, instanceId, state);
        boolean open = eye.isOpen();
        getBone("pupil").ifPresent(bone -> bone.setHidden(open));
        getBone("upper_jaw").ifPresent(bone -> bone.setHidden(!open));
        getBone("lower_jaw").ifPresent(bone -> bone.setHidden(!open));
        getBone("Tongue").ifPresent(bone -> bone.setHidden(!open));
    }
}
