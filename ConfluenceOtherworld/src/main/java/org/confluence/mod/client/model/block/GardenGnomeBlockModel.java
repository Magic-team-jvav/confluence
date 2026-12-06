package org.confluence.mod.client.model.block;

import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.natural.GardenGnomeBlock;
import software.bernie.geckolib.model.GeoModel;

public class GardenGnomeBlockModel extends GeoModel<GardenGnomeBlock.BEntity> {
    private static final ResourceLocation MODEL = Confluence.asResource("geo/block/garden_gnome.geo.json");
    private static final ResourceLocation TEXTURE = Confluence.asResource("textures/block/garden_gnome.png");

    @Override
    public ResourceLocation getModelResource(GardenGnomeBlock.BEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(GardenGnomeBlock.BEntity animatable) {
        return TEXTURE;
    }

    /// 方块没有独立动画，静止即可。
    @Override
    public ResourceLocation getAnimationResource(GardenGnomeBlock.BEntity animatable) {
        return null;
    }
}
