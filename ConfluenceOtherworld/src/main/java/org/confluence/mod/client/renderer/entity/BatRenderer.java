package org.confluence.mod.client.renderer.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.GeoNormalModel;
import org.confluence.mod.common.entity.monster.CaveBat;

public class BatRenderer extends GeoNormalRenderer<CaveBat> {
    private final boolean luminous;

    public BatRenderer(EntityRendererProvider.Context context, ResourceLocation model, boolean luminous) {
        this(context, model, luminous, Confluence.asResource("animations/entity/cave_bat.animation.json"));
    }

    /// @param animation 该蝙蝠使用的动画文件；没有自有动画的沿用 `cave_bat` 那份
    public BatRenderer(EntityRendererProvider.Context context, ResourceLocation model, boolean luminous, ResourceLocation animation) {
        super(context, new GeoNormalModel<CaveBat>(model, false) {
            @Override
            public ResourceLocation getAnimationResource(CaveBat bat) {
                return animation;
            }
        }, true, 1.0F, 0.0625F);
        this.luminous = luminous;
    }

    @Override
    protected int getBlockLightLevel(CaveBat bat, BlockPos pos) {
        return luminous ? 15 : super.getBlockLightLevel(bat, pos);
    }
}
