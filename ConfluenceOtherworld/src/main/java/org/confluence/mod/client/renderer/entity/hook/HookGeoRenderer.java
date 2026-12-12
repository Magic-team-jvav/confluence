package org.confluence.mod.client.renderer.entity.hook;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.model.entity.hook.HookGeoModel;
import org.confluence.mod.client.renderer.entity.ChainRenderHelper;
import org.confluence.mod.common.entity.hook.AbstractHookEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/// 钩爪头部的 GeckoLib 渲染器：头部走 geo 模型，链条继续用 {@link HookChainRenderer}。
///
/// 头部朝向只认掷出瞬间玩家的面朝方向（北方 = 模型正前方），掷出后固定不变；
/// 头部整体放大 1.5 倍并向上抬 3 像素。
public class HookGeoRenderer extends software.bernie.geckolib.renderer.GeoEntityRenderer<AbstractHookEntity> {
    /// 头部整体放大 1.5 倍。
    private static final float HEAD_SCALE = 1.5F;
    /// 头部向上偏移 3 像素（1 像素 = 1/16 格）。先平移再缩放，所以屏幕上的位移就是这 3 像素。
    private static final float HEAD_OFFSET_Y = 3.0F / 16.0F;

    public HookGeoRenderer(EntityRendererProvider.Context context) {
        super(context, new HookGeoModel());
        this.shadowRadius = 0.25F;
    }

    @Override
    public void render(AbstractHookEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        int skyLight = ChainRenderHelper.chainLight(packedLight);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, skyLight);
        HookAppearances.Appearance appearance = HookAppearances.resolve(entity);
        if (appearance != null && entity.getOwner() instanceof Player owner) {
            HookChainRenderer.render(entity, owner, partialTick, poseStack, buffers, skyLight, appearance.chainBlock(), appearance.chainModel());
        }
    }

    @Override
    public boolean shouldRender(AbstractHookEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        if (super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ)) {
            return true;
        }
        Entity owner = entity.getOwner();
        if (!(owner instanceof Player player)) {
            return false;
        }
        Vec3 handPos = owner.position().add(0.0, owner.getBbHeight() * 0.65, 0.0);
        Vec3 hookPos = entity.position().add(0.0, 0.25, 0.0);
        return frustum.isVisible(new AABB(hookPos.x, hookPos.y, hookPos.z, handPos.x, handPos.y, handPos.z));
    }

    @Override
    public void preRender(PoseStack poseStack, AbstractHookEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay,
                          float red, float green, float blue, float alpha) {
        if (!isReRender) {
            applyHeadTransform(poseStack);
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    /// 头部显示偏移：向上 3 像素、整体 1.5 倍。
    /// 注意顺序必须是「先平移后缩放」，否则平移会被一起放大。
    private static void applyHeadTransform(PoseStack poseStack) {
        poseStack.translate(0.0F, HEAD_OFFSET_Y, 0.0F);
        poseStack.scale(HEAD_SCALE, HEAD_SCALE, HEAD_SCALE);
    }

    @Override
    protected void applyRotations(AbstractHookEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        /// 朝向只认掷出瞬间玩家的面朝方向（北方 = 模型正前方），掷出后固定不变。
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - animatable.getFacingYaw()));
    }
}
