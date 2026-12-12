package org.confluence.mod.client.renderer.entity.hook;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.renderer.entity.ChainRenderHelper;
import org.confluence.mod.common.entity.hook.AbstractHookEntity;
import org.jetbrains.annotations.Nullable;

/// 钩爪链条绘制：手部 -> 钩头的方向对齐、逐格堆叠、末端按余数压缩。
///
/// geo 头部渲染器与手写 `BaseHookRenderer` 共用这一段，避免两套实现走偏。
public final class HookChainRenderer {
    private HookChainRenderer() {
    }

    public static void render(AbstractHookEntity entity, Player owner, float partialTick, PoseStack poseStack,
                              MultiBufferSource buffers, int packedLight,
                              @Nullable BlockState chain, @Nullable ModelResourceLocation chainModel) {
        if (chain == null && chainModel == null) return;
        Vec3 ownerPos = position(owner, owner.getBbHeight() * 0.65, partialTick);
        Vec3 hookPos = position(entity, 0.25, partialTick);
        Vec3 direction = ownerPos.subtract(hookPos).normalize();

        poseStack.pushPose();
        ChainRenderHelper.alignToChain(poseStack, direction);
        poseStack.translate(-0.5, 0.0, -0.75);
        float distance = entity.distanceTo(owner);
        if (chainModel != null) {
            ChainRenderHelper.renderChain(poseStack, buffers, chainModel, packedLight, distance);
        } else {
            int floor = (int) distance;
            for (int i = 0; i < floor; i++) {
                renderBlock(chain, poseStack, buffers, packedLight);
                poseStack.translate(0.0, 1.0, 0.0);
            }
            float delta = distance - floor;
            if (entity.lastDelta - delta > 0.5F || entity.lastDelta == 0.0F) entity.lastDelta = delta;
            delta = Mth.lerp(partialTick, entity.lastDelta, delta);
            poseStack.scale(1.0F, delta, 1.0F);
            entity.lastDelta = delta;
            renderBlock(chain, poseStack, buffers, packedLight);
        }
        poseStack.popPose();
    }

    private static void renderBlock(BlockState chain, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(chain, poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
    }

    private static Vec3 position(Entity entity, double yOffset, float partialTick) {
        double x = Mth.lerp(partialTick, entity.xOld, entity.getX());
        double y = Mth.lerp(partialTick, entity.yOld, entity.getY()) + yOffset;
        double z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
        return new Vec3(x, y, z);
    }
}
