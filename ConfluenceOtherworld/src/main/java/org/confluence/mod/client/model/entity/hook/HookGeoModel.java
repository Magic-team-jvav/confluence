package org.confluence.mod.client.model.entity.hook;

import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.renderer.entity.hook.HookAppearances;
import org.confluence.mod.common.entity.hook.AbstractHookEntity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.GeoModel;

/// 钩爪头部的 GeckoLib 模型：模型与贴图都由 {@link HookAppearances} 按实体类型（含变体）解析。
public class HookGeoModel extends GeoModel<AbstractHookEntity> {
    private static final ResourceLocation FALLBACK_MODEL = Confluence.asResource("geo/entity/hook/slime_hook.geo.json");
    private static final ResourceLocation FALLBACK_TEXTURE = Confluence.asResource("textures/entity/hook/slime_hook.png");

    @Override
    public ResourceLocation getModelResource(AbstractHookEntity animatable) {
        HookAppearances.Appearance appearance = HookAppearances.resolve(animatable);
        return appearance == null ? FALLBACK_MODEL : appearance.model();
    }

    @Override
    public ResourceLocation getTextureResource(AbstractHookEntity animatable) {
        HookAppearances.Appearance appearance = HookAppearances.resolve(animatable);
        return appearance == null ? FALLBACK_TEXTURE : appearance.texture();
    }

    @Override
    public @Nullable ResourceLocation getAnimationResource(AbstractHookEntity animatable) {
        return null;
    }
}
