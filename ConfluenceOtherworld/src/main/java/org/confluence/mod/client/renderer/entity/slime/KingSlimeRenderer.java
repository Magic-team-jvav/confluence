package org.confluence.mod.client.renderer.entity.slime;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.BaseSlimeModel;
import org.confluence.mod.client.model.entity.ExplicitGeoModel;
import org.confluence.mod.common.entity.boss.KingSlime;
import software.bernie.geckolib.cache.object.GeoBone;

public final class KingSlimeRenderer extends GeoSlimeRenderer<KingSlime> {
    public static final ResourceLocation MODEL = Confluence.asResource("geo/entity/boss/king_slime.geo.json");
    public static final ResourceLocation CROWN_TEXTURE = Confluence.asResource("textures/entity/model/crown_of_king_slime.png");
    /// 模型的胶体高 96 像素，视觉尺寸仍按 8 像素的基础史莱姆换算。
    private static final float BODY_SIZE = 96.0F / 8;

    public KingSlimeRenderer(EntityRendererProvider.Context context) {
        super(context, new ExplicitGeoModel<>(MODEL, Confluence.asResource("textures/entity/slime/slime_blue.png"), null), CROWN_TEXTURE);
    }

    @Override
    public void renderRecursively(PoseStack poses, KingSlime slime, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer vertices, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if (bone.getParent() == null && !reRender) {
            float size = slime.getVisualScale(partialTick);
            this.shadowRadius = size * 0.25F;
            float vertical = BaseSlimeModel.stretch(size, slime.getOldSquish(), slime.getSquish(), partialTick);
            float scale = Math.max(0.001F, size / BODY_SIZE);
            getGeoModel().getBone("body").ifPresent(body -> body.updateScale(scale / vertical, scale * vertical, scale / vertical));
        }
        super.renderRecursively(poses, slime, bone, type, buffers, vertices, reRender, partialTick, light, overlay, red, green, blue, alpha);
    }
}
