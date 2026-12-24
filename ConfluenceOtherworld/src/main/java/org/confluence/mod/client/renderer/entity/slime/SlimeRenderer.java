package org.confluence.mod.client.renderer.entity.slime;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.BaseSlimeModel;
import org.confluence.mod.common.entity.monster.slime.BaseSlime;
import org.confluence.mod.common.entity.monster.slime.VariantSlime;
import org.confluence.mod.common.entity.monster.slime.WeatherSlime;
import org.confluence.mod.common.init.item.SwordItems;

/// 方块史莱姆共用体型、挤压和光照，注册时确定五官、内容物与外壳的绘制顺序。
public final class SlimeRenderer<T extends BaseSlime> extends MobRenderer<T, BaseSlimeModel<T>> {
    /// 方块图集默认延后提交，会被已写入深度的外壳挡住。内容物单独提交，不清空场景的共用缓冲。
    private static final MultiBufferSource.BufferSource CONTENTS = MultiBufferSource.immediate(new ByteBufferBuilder(4096));

    private final ResourceLocation texture;

    public SlimeRenderer(EntityRendererProvider.Context context, String textureName) {
        this(context, textureName, true);
        addLayer(new SlimeOuterLayer<>(this, context.getModelSet()));
    }

    private SlimeRenderer(EntityRendererProvider.Context context, String textureName, boolean withCore) {
        super(context, new BaseSlimeModel<>(context.bakeLayer(BaseSlimeModel.INNER_LAYER), withCore), 0.25F);
        this.texture = Confluence.asResource("textures/entity/slime/slime_" + textureName + ".png");
    }

    public static SlimeRenderer<VariantSlime> variant(EntityRendererProvider.Context context) {
        SlimeRenderer<VariantSlime> renderer = new SlimeRenderer<>(context, "tinted", false);
        var items = context.getItemRenderer();
        renderer.addLayer(new RenderLayer<>(renderer) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, VariantSlime slime,
                               float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                               float netHeadYaw, float headPitch) {
                ItemStack carried = slime.getCarriedStack();
                if (carried.isEmpty() || slime.isInvisible()) return;
                poseStack.pushPose();
                // 胶体中心位于模型 Y = 20 像素处，物品随身体一起挤压。
                poseStack.translate(0, 1.25F, 0);
                poseStack.mulPose(Axis.ZP.rotation(Mth.PI));
                poseStack.scale(0.38F, 0.38F, 0.38F);
                poseStack.mulPose(Axis.YP.rotationDegrees((slime.tickCount + partialTick) * 6.0F));
                items.renderStatic(carried, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, CONTENTS, slime.level(), slime.getId());
                CONTENTS.endBatch();
                poseStack.popPose();
            }
        });
        renderer.addLayer(new SlimeOuterLayer<>(renderer, context.getModelSet()));
        return renderer;
    }

    public static SlimeRenderer<WeatherSlime> umbrella(EntityRendererProvider.Context context) {
        SlimeRenderer<WeatherSlime> renderer = new SlimeRenderer<>(context, "blue");
        ItemStack umbrella = SwordItems.UMBRELLA.toStack();
        var items = context.getItemRenderer();
        renderer.addLayer(new RenderLayer<>(renderer) {
            @Override
            public void render(PoseStack poses, MultiBufferSource buffers, int light, WeatherSlime slime, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
                if (slime.isInvisible()) return;
                poses.pushPose();
                getParentModel().moveToTop(poses);
                poses.mulPose(Axis.ZP.rotationDegrees(180));
                items.renderStatic(umbrella, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, poses, buffers, slime.level(), slime.getId());
                poses.popPose();
            }
        });
        return renderer;
    }

    public static SlimeRenderer<WeatherSlime> rainbow(EntityRendererProvider.Context context) {
        SlimeRenderer<WeatherSlime> renderer = new SlimeRenderer<>(context, "rainbow", false);
        renderer.addLayer(new SlimeOuterLayer.Rainbow(renderer, context.getModelSet()));
        return renderer;
    }

    @Override
    public ResourceLocation getTextureLocation(T slime) {
        return texture;
    }

    @Override
    protected int getBlockLightLevel(T slime, BlockPos pos) {
        return slime.isFullBright() ? 15 : super.getBlockLightLevel(slime, pos);
    }

    @Override
    protected void scale(T slime, PoseStack poses, float partialTick) {
        float size = slime.getVisualSize();
        this.shadowRadius = 0.25F * size;
        poses.scale(0.999F, 0.999F, 0.999F);
        poses.translate(0, 0.001F, 0);
        model.scaleBody(poses, size, slime.getOldSquish(), slime.getSquish(), partialTick);
    }
}
