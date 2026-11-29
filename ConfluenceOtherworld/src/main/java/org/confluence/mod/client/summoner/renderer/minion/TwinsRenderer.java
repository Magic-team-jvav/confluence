package org.confluence.mod.client.summoner.renderer.minion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityGeoRenderer.AttachmentEntityGeoModel;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityRenderer;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.client.summoner.ModelContext;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.Twins;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.core.object.Color;

public class TwinsRenderer extends AbstractAttachmentEntityRenderer<Twins> {

    private final GeoObjectRenderer<Twins> delegate;
    private boolean renderingGlow;

    public TwinsRenderer() {
        delegate = new GeoObjectRenderer<>(new AttachmentEntityGeoModel<Twins>(
                twins -> Confluence.asResource(twins.isLaserEye() ? "entity/summon/retanimini" : "entity/summon/spazmamini"))) {
            @Override
            public Color getRenderColor(Twins animatable, float partialTick, int packedLight) {
                return context.color;
            }

            @Override
            public RenderType getRenderType(Twins animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
                return RenderType.entityCutoutNoCull(texture);
            }

            @Override
            public void preRender(PoseStack poseStack, Twins animatable, BakedGeoModel model, MultiBufferSource buffers,
                                  VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
                this.objectRenderTranslations = new Matrix4f(poseStack.last().pose());
            }

            @Override
            public void renderCubesOfBone(PoseStack poseStack, GeoBone bone, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
                if (!getAnimatable().isLaserEye()) {
                    super.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
                } else if (!bone.isHidden()) {
                    var cubes = bone.getCubes();
                    for (int i = 0; i < cubes.size(); i++) {
                        GeoCube cube = cubes.get(i);
                        var size = cube.size();
                        boolean outline = size.x < 0 || size.y < 0 || size.z < 0;
                        // retanimini.geo.json 的炮口和红色方环面。
                        boolean emissiveSurface = switch (bone.getName()) {
                            case "head" -> i == 4;
                            case "bone2" -> i == 7;
                            default -> false;
                        };
                        if (renderingGlow ? outline || emissiveSurface : !outline) {
                            poseStack.pushPose();
                            renderCube(poseStack, cube, buffer, packedLight, packedOverlay, red, green, blue, alpha);
                            poseStack.popPose();
                        }
                    }
                }
            }
        };
        delegate.addRenderLayer(new GeoRenderLayer<>(delegate) {
            @Override
            public void render(PoseStack poseStack, Twins twins, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers,
                               VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
                if (twins.isLaserEye() && !AttachmentEntityRenderDispatcher.isShadowPass()) {
                    RenderType glow = ModRenderTypes.entityUnshadedGlow(getTextureResource(twins));
                    renderingGlow = true;
                    try {
                        Color color = context.color;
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
    protected void renderModel(PoseStack poseStack, MultiBufferSource bufferSource) {
        Twins twins = context.entity;
        RenderType type = delegate.getRenderType(twins, delegate.getTextureLocation(twins), bufferSource, context.partialTick);
        delegate.render(poseStack, twins, bufferSource, type, bufferSource.getBuffer(type), context.packedLight);
    }
}
