package org.confluence.mod.client.renderer.item;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.item.flail.BaseFlailItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

/// 连枷物品手持渲染器。
///
/// 1.21 侧会优先使用单个连枷自己的 Geo 模型，缺失时才回退到公共手柄。1.20
/// 现在暂时只有公共手柄资源，但这里仍保留同样的解析流程，避免以后补资源时还要改代码。
public final class BaseFlailItemRenderer extends GeoItemRenderer<BaseFlailItem> {
    private static final ResourceLocation HANDLE_MODEL = Confluence.asResource("geo/item/flail/handle.geo.json");
    private static final ResourceLocation FALLBACK_TEXTURE = Confluence.asResource("textures/entity/projectile/default_ball.png");

    public BaseFlailItemRenderer(BaseFlailItem item) {
        super(new FlailItemModel(BuiltInRegistries.ITEM.getKey(item).getPath()));
    }

    /// 每种物品只解析一次路径。资源包重载后仍按当前烘焙结果选用专用模型或通用手柄。
    private static final class FlailItemModel extends GeoModel<BaseFlailItem> {
        private final ResourceLocation model;
        private final ResourceLocation texture;

        private FlailItemModel(String name) {
            this.model = Confluence.asResource("geo/item/flail/" + name + ".geo.json");
            this.texture = Confluence.asResource("textures/item/weapon/melee/" + name + ".png");
        }

        @Override
        public ResourceLocation getModelResource(BaseFlailItem animatable) {
            return GeckoLibCache.getBakedModels().containsKey(model) ? model : HANDLE_MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(BaseFlailItem animatable) {
            return Minecraft.getInstance().getResourceManager().getResource(texture).isPresent() ? texture : FALLBACK_TEXTURE;
        }

        @Override
        public @Nullable ResourceLocation getAnimationResource(BaseFlailItem animatable) {
            return null;
        }
    }
}
