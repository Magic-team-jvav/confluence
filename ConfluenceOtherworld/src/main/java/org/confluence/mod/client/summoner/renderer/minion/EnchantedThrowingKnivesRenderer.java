package org.confluence.mod.client.summoner.renderer.minion;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityRenderer;
import org.confluence.mod.client.summoner.ModelContext;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.client.summoner.model.json.JsonModelRenderer;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.EnchantedThrowingKnives;

public class EnchantedThrowingKnivesRenderer extends AbstractAttachmentEntityRenderer<EnchantedThrowingKnives> {
    public static final ModelResourceLocation MODEL = new ModelResourceLocation(Confluence.asResource("enchanted_throwing_knives_standalone"), "inventory");

    @Override
    protected RenderContext<EnchantedThrowingKnives> createContext(EnchantedThrowingKnives minion, PathNode visualNode, float partialTick, int packedLight) {
        return super.createContext(minion, visualNode, partialTick, packedLight)
                .model(new ModelContext().scale(0.5F).translateOffset(-0.5F, -0.5F, -0.5F).rotationOffset(0, 90, 0));
    }

    @Override
    protected void renderModel(PoseStack poseStack, MultiBufferSource bufferSource) {
        JsonModelRenderer.render(MODEL, poseStack, bufferSource, context.color.argbInt(), context.packedLight);
    }
}
