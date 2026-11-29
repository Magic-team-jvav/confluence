package org.confluence.mod.client.model.block;

import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.model.GeoModel;

public class PlanteraBulbBlockModel<T extends GeoBlockEntity> extends GeoModel<T> {
    public static final ResourceLocation MODEL = Confluence.asResource("geo/block/plantera_bulb.geo.json");
    public static final ResourceLocation TEXTURE = Confluence.asResource("textures/block/plantera_bulb.png");

    @Override
    public ResourceLocation getModelResource(T animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(T animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(T animatable) {
        return null;
    }
}
