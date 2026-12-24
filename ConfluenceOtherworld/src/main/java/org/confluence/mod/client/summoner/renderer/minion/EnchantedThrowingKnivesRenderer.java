package org.confluence.mod.client.summoner.renderer.minion;

import net.minecraft.client.renderer.LightTexture;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.summoner.AbstractAttachmentEntityGeoRenderer;
import org.confluence.mod.client.summoner.ModelContext;
import org.confluence.mod.client.summoner.RenderContext;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.EnchantedThrowingKnives;

public class EnchantedThrowingKnivesRenderer extends AbstractAttachmentEntityGeoRenderer<EnchantedThrowingKnives> {
    public EnchantedThrowingKnivesRenderer() {
        super(Confluence.asResource("entity/summon/enchanted_throwing_knives"));
    }

    @Override
    protected RenderContext<EnchantedThrowingKnives> createContext(EnchantedThrowingKnives minion, PathNode visualNode, float partialTick, int packedLight) {
        return super.createContext(minion, visualNode, partialTick, LightTexture.FULL_BRIGHT)
                .model(new ModelContext()
                        .rotationOffset(180, 0, 90)
                        .alphaDistanceFactor(1.5F));
    }
}
