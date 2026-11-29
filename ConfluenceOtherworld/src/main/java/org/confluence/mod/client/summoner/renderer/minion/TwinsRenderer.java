package org.confluence.mod.client.summoner.renderer.minion;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityGeoRenderer;
import org.confluence.mod.client.summoner.ModelContext;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.client.summoner.trail.ConeTrailContext;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.Twins;

public class TwinsRenderer extends AbstractAttachmentEntityGeoRenderer<Twins> {

    public TwinsRenderer() {
        super(twins -> Confluence.asResource(twins.isLaserEye() ? "entity/summon/retanimini" : "entity/summon/spazmamini"));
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
        return ModRenderTypes.entityTranslucentCullOverlay(texture);
    }
}
