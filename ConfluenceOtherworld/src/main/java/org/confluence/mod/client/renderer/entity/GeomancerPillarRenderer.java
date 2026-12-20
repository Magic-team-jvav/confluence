package org.confluence.mod.client.renderer.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.GeoNormalModel;
import org.confluence.mod.common.entity.projectile.GeomancerPillar;

public final class GeomancerPillarRenderer extends GeoNormalRenderer<GeomancerPillar> {
    private static final ResourceLocation WALL = Confluence.asResource("textures/entity/projectile/geomancer_pillar_wall.png");
    private static final ResourceLocation BOMB = Confluence.asResource("textures/entity/projectile/geomancer_pillar_wall_bomb.png");

    public GeomancerPillarRenderer(EntityRendererProvider.Context context) {
        super(context, new GeoNormalModel<GeomancerPillar>(Confluence.asResource("geomancer_pillar_wall"), false) {
            @Override
            public ResourceLocation getTextureResource(GeomancerPillar pillar) {
                return pillar.isArmed() ? BOMB : WALL;
            }
        });
    }
}
