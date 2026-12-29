package org.confluence.mod.client.summoner.renderer.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.confluence.mod.Confluence;
import net.minecraft.client.renderer.MultiBufferSource;
import org.confluence.lib.client.DynamicLightDispatcher;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityRenderer;
import org.confluence.mod.client.summoner.ModelContext;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.client.summoner.RenderUtil;
import org.confluence.mod.client.summoner.model.json.JsonModelRenderer;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.projectile.Zenith;
import org.confluence.mod.integration.opallight.OpalLightIntegration;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public class ZenithRenderer extends AbstractAttachmentEntityRenderer<Zenith> {

    private static final Map<Zenith.PowerSource, ModelResourceLocation> models = new EnumMap<>(Zenith.PowerSource.class);

    public static ModelResourceLocation model(Zenith.PowerSource source) {
        return models.computeIfAbsent(source, key -> {
            String name = key.name().toLowerCase(Locale.ROOT);
            if (key == Zenith.PowerSource.LIGHTS_BANE || key == Zenith.PowerSource.BLOOD_BUTCHERER) {
                name += "_standalone";
            }
            return new ModelResourceLocation(Confluence.asResource(name), "inventory");
        });
    }

    @Override
    protected RenderContext<Zenith> createContext(Zenith zenith, PathNode visualNode, float partialTick, int packedLight) {
        if (zenith.getTickCount() >= 1) {
            context = super.createContext(zenith, visualNode, partialTick, packedLight);
            if (zenith.alpha > 0.3) {
                context = context.trail(new ZenithTrailContext()
                        .downOffset(-1.32575f)
                        .timer(1)
                        .colorRGB(zenith.powerSource.getColorRGB()));
            }
            return context.model(new ModelContext()
                    .scale(2)
                    .translateOffset(-1f, -1f, -0.5f)
                    .rotationOffset(0, 90, 45));
        } else {
            return null;
        }
    }

    @Override
    protected void renderModel(PoseStack poseStack, MultiBufferSource bufferSource) {
        JsonModelRenderer.render(model(context.entity.powerSource), poseStack, bufferSource, context.color.argbInt(), RenderUtil.FULL_LIGHT);
    }

    @Override
    protected void render(PoseStack poseStack, MultiBufferSource bufferSource) {
        Zenith zenith = context.entity;
        PathNode visualNode = context.visualNode;
        float light = zenith.alpha * 0.5f;
        if (zenith.getTickCount() < 2) {
            light *= context.partialTick;
        }
        if (!OpalLightIntegration.handlesAttachment(zenith.getType().location())) {
            DynamicLightDispatcher.INSTANCE.addLightSource(visualNode.pos(), light);
        }
    }

    @Override
    protected float getAlphaModify() {
        float alpha = 1;
        if (Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            alpha = super.getAlphaModify();
        } else {
            float fraction = context.entity.getFlightFraction(context.partialTick);
            if (fraction < 0.3F) {
                alpha = Math.max(0.21F, fraction / 0.3F);
            } else if (fraction > 0.7F) {
                alpha = Math.max(0.102F, (1.0F - fraction) / 0.3F);
            }
        }
        if (context.entity.alpha < alpha) {
            alpha = context.entity.alpha;
        }
        if (context.entity.getTickCount() < 2) {
            if (context.partialTick < alpha) {
                alpha = context.partialTick;
            }
        }
        return alpha;
    }

}
