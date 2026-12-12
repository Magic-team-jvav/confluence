package org.confluence.mod.client.model.entity;

import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.minecart.BaseMinecartEntity;
import org.confluence.mod.common.entity.minecart.DemonicHellcartEntity;
import org.confluence.mod.common.entity.minecart.DiggingMolecartEntity;
import org.confluence.mod.common.entity.minecart.GenericMinecartEntity;
import org.confluence.mod.common.entity.minecart.MinecarpEntity;
import org.jetbrains.annotations.Nullable;

/// 矿车的 GeckoLib 模型。
///
/// 一个渲染器要同时服务全部矿车，所以模型、贴图与动画都按实体类型（以及
/// {@link GenericMinecartEntity.Variant}）逐个解析：
/// `geo/entity/minecart/<model>.geo.json`、`textures/entity/minecart/<texture>.png`、
/// `animations/entity/minecart/<model>.animation.json`。
///
/// 这些资源由 `tools/bbmodel2gecko.py` 从 Blockbench 工程（12.5/矿车）导出。
public class MinecartGeoModel<T extends BaseMinecartEntity> extends GeoNormalModel<T> {
    public static final String DEFAULT_MODEL = "minecart";
    public static final String DEFAULT_TEXTURE = "wooden_minecart";
    public static final String MINE_CARP_MODEL = "minecarp";

    public MinecartGeoModel() {
        /// 默认路径只用于兜底，实际资源由下面三个方法逐个解析。
        super(Confluence.asResource("minecart/" + DEFAULT_MODEL), false);
    }

    @Override
    public ResourceLocation getModelResource(T cart) {
        return Confluence.asResource("geo/entity/minecart/" + model(cart) + ".geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(T cart) {
        return Confluence.asResource("textures/entity/minecart/" + texture(cart) + ".png");
    }

    @Override
    public @Nullable ResourceLocation getAnimationResource(T cart) {
        String animation = animation(cart);
        return animation == null ? null : Confluence.asResource("animations/entity/minecart/" + animation + ".animation.json");
    }

    public static String model(BaseMinecartEntity cart) {
        if (cart instanceof MinecarpEntity) return MINE_CARP_MODEL;
        if (cart instanceof DemonicHellcartEntity) return "demonic_hellcart";
        if (cart instanceof DiggingMolecartEntity) return "digging_molecart";
        if (cart instanceof GenericMinecartEntity generic) {
            return switch (generic.getVariant().getSerializedName()) {
                case "desert" -> DEFAULT_MODEL;
                case "amber", "amethyst", "jade", "ruby", "sapphire", "topaz", "diamond" -> "diamond_minecart";
                case "bee" -> "bee_minecart";
                case "ladybug" -> "ladybug_minecart";
                case "pigron" -> "pigron_minecart";
                case "sunflower" -> "sunflower_minecart";
                case "party" -> "party_minecart";
                case "fart" -> "fart_kart";
                case "terra_fart" -> "terra_fart_kart";
                default -> DEFAULT_MODEL;
            };
        }
        return DEFAULT_MODEL;
    }

    public static String texture(BaseMinecartEntity cart) {
        if (cart instanceof MinecarpEntity) return MINE_CARP_MODEL;
        if (cart instanceof DemonicHellcartEntity) return "demonic_hellcart";
        if (cart instanceof DiggingMolecartEntity) return "digging_molecart";
        if (cart instanceof GenericMinecartEntity generic) {
            String variant = generic.getVariant().getSerializedName();
            return switch (variant) {
                case "desert" -> "desert_minecart";
                case "amber", "amethyst", "jade", "ruby", "sapphire", "topaz", "diamond" -> variant + "_minecart";
                case "bee", "ladybug", "pigron", "sunflower" -> variant + "_minecart";
                case "party" -> "party_minecart";
                case "fart" -> "fart_kart";
                case "terra_fart" -> "terra_fart_kart";
                default -> DEFAULT_TEXTURE;
            };
        }
        return DEFAULT_TEXTURE;
    }

    public static @Nullable String animation(BaseMinecartEntity cart) {
        return cart instanceof MinecarpEntity ? MINE_CARP_MODEL : null;
    }
}
