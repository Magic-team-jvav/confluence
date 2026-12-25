package org.confluence.mod.client.model.entity;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.common.entity.projectile.CrystalLeafEntity;
import software.bernie.geckolib.animatable.GeoEntity;

/// 叶状水晶的模型：整体走外部剔除 + 自发光的通道，保留负体积外壳的内侧。
public class CrystalLeafModel<T extends Entity & GeoEntity> extends GeoNormalModel<T> {
    public CrystalLeafModel(ResourceLocation path) {
        super(path, false, path.withPrefix("projectile/"));
    }

    @Override
    public RenderType getRenderType(T animatable, ResourceLocation texture) {
        return ModRenderTypes.entityEmissiveCull(getTextureResource(animatable));
    }

    public static GeoNormalModel<CrystalLeafEntity> create(ResourceLocation path) {
        return new CrystalLeafModel<>(path);
    }
}
