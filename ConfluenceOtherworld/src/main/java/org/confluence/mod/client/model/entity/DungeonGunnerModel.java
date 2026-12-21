package org.confluence.mod.client.model.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.confluence.mod.common.entity.monster.DungeonGunner;
import software.bernie.geckolib.core.animation.AnimationState;

public final class DungeonGunnerModel extends VanillaHumanoidGeoModel<DungeonGunner> {
    public DungeonGunnerModel(EntityRendererProvider.Context context, ResourceLocation id) {
        super(context, id.withPrefix("geo/entity/").withSuffix(".geo.json"), id.withPrefix("textures/entity/monster/").withSuffix(".png"), true);
    }

    @Override
    public void setCustomAnimations(DungeonGunner entity, long instanceId, AnimationState<DungeonGunner> state) {
        super.setCustomAnimations(entity, instanceId, state);
        var head = getAnimationProcessor().getBone("Head");
        var weapon = getAnimationProcessor().getBone("weapon");
        float recoil = Mth.sin(entity.getAttackAnim(state.getPartialTick()) * Mth.PI) * 0.14F;
        // 突击手的屈臂姿势由模型提供，持炮臂随发射器旋转，空手继续参与行走。
        boolean shoulderLauncher = getAnimationProcessor().getBone("launcher_arm") != null;
        float pitch = entity.isAggressive() ? head.getRotX() + recoil : shoulderLauncher ? 0 : -0.55F;
        float yaw = entity.isAggressive() ? head.getRotY() : 0;
        weapon.setRotX(pitch);
        weapon.setRotY(yaw);
        if (shoulderLauncher) return;

        var left = getAnimationProcessor().getBone("LeftArm");
        var right = getAnimationProcessor().getBone("RightArm");
        right.setRotX(1.22F + pitch);
        right.setRotY(yaw);
        left.setRotX(1.4F + pitch);
        left.setRotY(yaw + 0.65F);
    }
}
