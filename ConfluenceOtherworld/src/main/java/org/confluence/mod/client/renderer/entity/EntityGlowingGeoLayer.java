package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.client.effect.ModRenderTypes;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

import java.util.function.Function;

/// 生物发光层沿用自动发光纹理解析，但不丢弃本体传来的受击叠色。
public class EntityGlowingGeoLayer<T extends Entity & GeoEntity> extends AutoGlowingGeoLayer<T> {
    private final ResourceLocation texture;
    private final Function<ResourceLocation, RenderType> renderType;

    public EntityGlowingGeoLayer(GeoRenderer<T> renderer) {
        this(renderer, null, ModRenderTypes::entityGlow);
    }

    public EntityGlowingGeoLayer(GeoRenderer<T> renderer, ResourceLocation texture,
                                 Function<ResourceLocation, RenderType> renderType) {
        super(renderer);
        this.texture = texture;
        this.renderType = renderType;
    }

    @Override
    protected ResourceLocation getTextureResource(T entity) {
        return texture == null ? super.getTextureResource(entity) : texture;
    }

    @Override
    @SuppressWarnings("removal")
    protected RenderType getRenderType(T entity) {
        return renderType.apply(getTextureResource(entity));
    }

    @Override
    public void render(PoseStack poses, T entity, BakedGeoModel model, RenderType type, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int light, int overlay) {
        RenderType glow = getRenderType(entity);
        getRenderer().reRender(model, poses, buffers, entity, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT, overlay, 0xFFFFFFFF);
    }
}
