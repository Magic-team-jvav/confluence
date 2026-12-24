package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.model.entity.CreatureModel;
import org.confluence.mod.common.entity.monster.FloatyGross;
import org.confluence.mod.common.init.entity.MonsterEntities;
import software.bernie.geckolib.cache.object.GeoBone;

public final class FloatyGrossRenderer extends GeoNormalRenderer<FloatyGross> {
    public FloatyGrossRenderer(EntityRendererProvider.Context context) {
        super(context, new CreatureModel<>(MonsterEntities.FLOATY_GROSS.getId()));
    }

    /// 下腹泡泡的负尺寸内壳朝内，剔除背面后只透过外壳的开口可见。
    @Override
    public void renderRecursively(PoseStack poses, FloatyGross entity, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!reRender && bone.getName().equals("body_part")) {
            RenderType bubble = ModRenderTypes.entityNoShadeCull(getTextureLocation(entity));
            super.renderRecursively(poses, entity, bone, bubble, buffers, buffers.getBuffer(bubble), false, partialTick, light, overlay, red, green, blue, alpha);
            buffers.getBuffer(type);
            return;
        }
        super.renderRecursively(poses, entity, bone, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha);
    }
}
