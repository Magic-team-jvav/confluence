package org.confluence.mod.client.summoner.renderer.minion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityGeoRenderer;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.client.summoner.ModelContext;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.Twins;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class TwinsRenderer extends AbstractAttachmentEntityGeoRenderer<Twins> {

    private boolean renderingGlow;

    public TwinsRenderer() {
        super(twins -> Confluence.asResource(twins.isLaserEye() ? "entity/summon/retanimini" : "entity/summon/spazmamini"));
        delegate.addRenderLayer(new GeoRenderLayer<>(delegate) {
            @Override
            public void render(PoseStack poseStack, Twins twins, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers,
                               VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
                if (twins.isLaserEye() && !AttachmentEntityRenderDispatcher.isShadowPass()) {
                    RenderType glow = ModRenderTypes.entityUnshadedGlow(getTextureResource(twins));
                    renderingGlow = true;
                    try {
                        var color = getRenderColor(twins, partialTick, packedLight);
                        delegate.reRender(model, poseStack, buffers, twins, glow, buffers.getBuffer(glow), partialTick,
                                LightTexture.FULL_BRIGHT, packedOverlay, color.getRedFloat(), color.getGreenFloat(), color.getBlueFloat(), color.getAlphaFloat());
                    } finally {
                        renderingGlow = false;
                    }
                }
            }
        });
    }

    @Override
    protected RenderContext<Twins> createContext(Twins twins, PathNode visualNode, float partialTick, int packedLight) {
        return new RenderContext<>(twins, visualNode, partialTick, packedLight)
                .model(new ModelContext()
                        .translateOffset(0, -0.25f, 0.125f)
                        .rotationOffset(180, 0, 0)
                        .alphaDistanceFactor(1.5F));
    }

    @Override
    public RenderType getRenderType(Twins animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }

    @Override
    protected boolean shouldRenderCube(Twins twins, GeoCube cube) {
        var size = cube.size();
        boolean negative = size.x < 0 || size.y < 0 || size.z < 0;
        return !twins.isLaserEye() || negative == renderingGlow;
    }
}
