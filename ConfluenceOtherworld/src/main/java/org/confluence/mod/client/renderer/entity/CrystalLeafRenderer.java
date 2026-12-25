package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.client.DynamicLightDispatcher;
import org.confluence.mod.client.model.entity.CrystalLeafModel;
import org.confluence.mod.common.entity.projectile.CrystalLeafEntity;
import org.confluence.mod.common.init.entity.ModEntities;
import org.jetbrains.annotations.Nullable;

/// 叶状水晶的渲染器：实体只在服务端跟随玩家，这里按宿主与水晶的插值位置差补偿到宿主头顶。
public class CrystalLeafRenderer extends GeoNormalRenderer<CrystalLeafEntity> {
    /// 水晶视觉中心相对玩家脚底的高度（玩家身高 + 1 格）。
    private static final double TARGET_CENTER_HEIGHT = 1.0;
    /// 模型自身可见中心相对原点的偏移（见 geo 的 visible_bounds_offset）。
    private static final double MODEL_CENTER_HEIGHT = 0.75;
    private static final float LIGHT_STRENGTH = 0.45F;

    public CrystalLeafRenderer(EntityRendererProvider.Context context) {
        super(context, CrystalLeafModel.create(ModEntities.CRYSTAL_LEAF.getId()));
        this.shadowRadius = 0.0F;
    }

    @Override
    protected int getRenderLight(CrystalLeafEntity entity, float partialTick, int packedLight) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public void defaultRender(PoseStack poseStack, CrystalLeafEntity entity, MultiBufferSource bufferSource, @Nullable RenderType renderType, @Nullable VertexConsumer buffer, float entityYaw, float partialTick, int packedLight) {
        Player owner = entity.getFollowingPlayer();
        if (owner == null) return;
        Vec3 ownerPos = new Vec3(
                Mth.lerp(partialTick, owner.xOld, owner.getX()),
                Mth.lerp(partialTick, owner.yOld, owner.getY()),
                Mth.lerp(partialTick, owner.zOld, owner.getZ())
        );
        Vec3 entityPos = new Vec3(
                Mth.lerp(partialTick, entity.xOld, entity.getX()),
                Mth.lerp(partialTick, entity.yOld, entity.getY()),
                Mth.lerp(partialTick, entity.zOld, entity.getZ())
        );
        Vec3 offset = new Vec3(ownerPos.x - entityPos.x, ownerPos.y + owner.getBbHeight() + TARGET_CENTER_HEIGHT - MODEL_CENTER_HEIGHT - entityPos.y, ownerPos.z - entityPos.z);
        float bodyYaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
        Vec3 lightPos = ownerPos.add(0.0, owner.getBbHeight() + TARGET_CENTER_HEIGHT, 0.0);
        DynamicLightDispatcher.INSTANCE.addLightSource(lightPos, LIGHT_STRENGTH);
        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);
        super.defaultRender(poseStack, entity, bufferSource, renderType, buffer, bodyYaw, partialTick, packedLight);
        poseStack.popPose();
    }
}
