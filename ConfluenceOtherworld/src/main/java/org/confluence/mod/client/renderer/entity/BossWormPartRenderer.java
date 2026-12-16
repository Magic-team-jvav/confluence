package org.confluence.mod.client.renderer.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.WormPartGeoModel;
import org.confluence.mod.common.entity.boss.BossWormPart;

/// 世界吞噬者体节渲染器。
public final class BossWormPartRenderer extends BossGeoRenderer<BossWormPart> {
    public BossWormPartRenderer(EntityRendererProvider.Context context) {
        super(context, new WormPartGeoModel<>(
                Confluence.asResource("geo/entity/boss/eater_of_worlds_segment.geo.json"),
                Confluence.asResource("textures/entity/boss/eater_of_worlds_segment.png"),
                Confluence.asResource("geo/entity/boss/eater_of_worlds_tail.geo.json"),
                Confluence.asResource("textures/entity/boss/eater_of_worlds_tail.png")), true, 2.2F, 0.0F);
    }

    @Override
    public int getPackedOverlay(BossWormPart segment, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(segment.isHurtFlashing()));
    }
}
