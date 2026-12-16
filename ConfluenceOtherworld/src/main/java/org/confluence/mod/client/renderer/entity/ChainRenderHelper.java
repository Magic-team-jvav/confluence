package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/// 钩爪、链锤等「从手部拉向目标」的锁链共用绘制工具。
///
/// 链节几何来自 `assets/confluence/models/chain/*.json`（3 格 / 5 格两种通用模型 + 各颜色子模型），
/// 由 `ChainModelRegister` 登记为独立模型；每格一节沿 +Y 堆叠。
public final class ChainRenderHelper {
    /// 锁链统一压到 10 级方块光，天空光沿用实体所在位置。
    private static final int CHAIN_BLOCK_LIGHT = 10;
    /// 链条模型取自方块图集（`textures/block/decorative/*_chain.png` 会被图集目录源自动 stitch），走实体 cutout 通道采样。
    private static final RenderType CHAIN_MODEL_RENDER_TYPE = RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS);

    private ChainRenderHelper() {
    }

    /// 把当前渲染坐标系沿 +Y 对齐到 `direction`。
    ///
    /// @param direction 由手部指向目标的方向向量，需为归一化（或近似归一化）方向
    public static void alignToChain(PoseStack poseStack, Vec3 direction) {
        poseStack.mulPose(Axis.YP.rotation(Mth.HALF_PI - (float) Math.atan2(direction.z, direction.x)));
        poseStack.mulPose(Axis.XP.rotation((float) Math.acos(Mth.clamp(direction.y, -1.0, 1.0))));
    }

    /// 锁链统一受光：方块光固定 10 级，天空光跟随实体。
    public static int chainLight(int packedLight) {
        return LightTexture.pack(CHAIN_BLOCK_LIGHT, LightTexture.sky(packedLight));
    }

    /// 从当前坐标系原点沿 +Y 画一整条链：每格一节，最后不足一格的按比例压缩。
    ///
    /// @param modelLocation `models/chain` 下的链条模型路径，由 `ChainModelRegister` 登记
    public static void renderChain(PoseStack poseStack, MultiBufferSource buffers, ResourceLocation modelLocation, int packedLight, double distance) {
        if (distance < 0.05) return;
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(modelLocation));
        int fullLinks = (int) distance;
        for (int i = 0; i < fullLinks; i++) {
            renderLink(poseStack, buffers, model, packedLight);
            poseStack.translate(0.0, 1.0, 0.0);
        }
        float remainder = (float) (distance - fullLinks);
        if (remainder > 0.01F) {
            poseStack.pushPose();
            poseStack.scale(1.0F, remainder, 1.0F);
            renderLink(poseStack, buffers, model, packedLight);
            poseStack.popPose();
        }
    }

    private static void renderLink(PoseStack poseStack, MultiBufferSource buffers, BakedModel model, int packedLight) {
        Minecraft.getInstance().getItemRenderer().renderModelLists(model, ItemStack.EMPTY, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffers.getBuffer(CHAIN_MODEL_RENDER_TYPE));
    }
}
