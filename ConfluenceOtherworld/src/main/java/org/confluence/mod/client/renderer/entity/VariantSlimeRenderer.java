package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.BaseSlimeModel;
import org.confluence.mod.client.model.entity.VariantSlimeModel;
import org.confluence.mod.common.entity.monster.slime.VariantSlime;

/// 变体史莱姆的渲染器。
///
/// 只加载一张灰度纹理，实际颜色来自实体同步的 {@link VariantSlime#getTintColor()}；
/// 模型、挤压和半透明外壳与普通史莱姆共用。
public final class VariantSlimeRenderer extends MobRenderer<VariantSlime, BaseSlimeModel<VariantSlime>> {
    private static final ResourceLocation TEXTURE = Confluence.asResource("textures/entity/slime/slime_tinted.png");

    public VariantSlimeRenderer(EntityRendererProvider.Context context) {
        super(context, new VariantSlimeModel<>(context.bakeLayer(BaseSlimeModel.INNER_LAYER)), 0.25F);
        addLayer(new VariantSlimeItemLayer(this, context.getItemRenderer()));
        addLayer(new BaseSlimeOuterLayer<>(this, context.getModelSet()));
    }

    @Override
    public ResourceLocation getTextureLocation(VariantSlime slime) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(VariantSlime slime, BlockPos pos) {
        return slime.isFullBright() ? 15 : super.getBlockLightLevel(slime, pos);
    }

    @Override
    protected void scale(VariantSlime slime, PoseStack poseStack, float partialTick) {
        float size = slime.getVisualSize();
        shadowRadius = 0.25F * size;
        poseStack.scale(0.999F, 0.999F, 0.999F);
        poseStack.translate(0.0F, 0.001F, 0.0F);
        float squish = Mth.lerp(partialTick, slime.getOldSquish(), slime.getSquish())
                / (size * 0.5F + 1.0F);
        float inverse = 1.0F / (squish + 1.0F);
        poseStack.scale(inverse * size, size / inverse, inverse * size);
    }
}
