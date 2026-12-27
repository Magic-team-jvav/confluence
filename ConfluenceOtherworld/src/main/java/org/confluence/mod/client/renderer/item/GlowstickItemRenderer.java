package org.confluence.mod.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.common.item.common.GlowstickItem;
import software.bernie.geckolib.core.object.Color;
import software.bernie.geckolib.model.DefaultedItemGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class GlowstickItemRenderer extends GeoItemRenderer<GlowstickItem> implements IClientItemExtensions {
    public GlowstickItemRenderer(ResourceLocation id, GlowstickItem stick) {
        super(
                new DefaultedItemGeoModel<GlowstickItem>(Confluence.asResource(stick.hover != null ? "fairy_glowstick" : "glowstick"))
                        .withAltTexture(stick.rainbow != null ? Confluence.asResource("glowstick_tint") : id)
        );
    }

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        return this;
    }

    @Override
    public RenderType getRenderType(GlowstickItem item, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        // 模型用反向外壳勾边，需剔除背面以免遮住棒身。
        return ModRenderTypes.entityNoShadeCull(texture);
    }

    @Override
    public Color getRenderColor(GlowstickItem item, float partialTick, int packedLight) {
        if (item.rainbow == null) return Color.WHITE;
        var level = Minecraft.getInstance().level;
        float time = level == null ? 0 : level.getGameTime() % item.rainbow.period() + partialTick;
        return Color.ofOpaque(item.rainbow.color(time));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        super.renderByItem(stack, context, poses, buffers, LightTexture.FULL_BRIGHT, overlay);
    }
}
