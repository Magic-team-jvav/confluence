package org.confluence.mod.client.renderer.entity.slime;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import org.confluence.mod.client.effect.SlimeTintTexture;
import org.confluence.mod.client.model.entity.BaseSlimeModel;
import org.confluence.mod.common.entity.monster.slime.BaseSlime;
import org.confluence.mod.common.entity.monster.slime.WeatherSlime;

/// 内部物品和五官先于透明胶体绘制，外壳沿用父模型的姿态。
class SlimeOuterLayer<T extends BaseSlime> extends RenderLayer<T, BaseSlimeModel<T>> {
    protected final ModelPart shell;

    SlimeOuterLayer(RenderLayerParent<T, BaseSlimeModel<T>> parent, EntityModelSet models) {
        super(parent);
        this.shell = models.bakeLayer(BaseSlimeModel.OUTER_LAYER);
    }

    @Override
    public final void render(PoseStack poses, MultiBufferSource buffers, int light, T slime, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        ResourceLocation texture = getTextureLocation(slime);
        int overlay = LivingEntityRenderer.getOverlayCoords(slime, 0);
        if (slime.isInvisible()) {
            if (Minecraft.getInstance().shouldEntityAppearGlowing(slime)) {
                shell.render(poses, buffers.getBuffer(RenderType.outline(texture)), light, overlay);
            }
            return;
        }
        renderGel(poses, buffers, light, overlay, slime, texture, partialTick);
    }

    protected void renderGel(PoseStack poses, MultiBufferSource buffers, int light, int overlay, T slime, ResourceLocation texture, float partialTick) {
        int tint = slime.getTintColor();
        shell.render(poses, buffers.getBuffer(RenderType.entityTranslucent(texture)), light, overlay, FastColor.ARGB32.red(tint) / 255.0F,
                FastColor.ARGB32.green(tint) / 255.0F, FastColor.ARGB32.blue(tint) / 255.0F, 1);
    }

    /// 外壳和内核以相同相位换色，五官由父模型保留原色。
    static final class Rainbow extends SlimeOuterLayer<WeatherSlime> {
        Rainbow(RenderLayerParent<WeatherSlime, BaseSlimeModel<WeatherSlime>> parent, EntityModelSet models) {
            super(parent, models);
        }

        @Override
        protected void renderGel(PoseStack poses, MultiBufferSource buffers, int light, int overlay, WeatherSlime slime, ResourceLocation texture, float partialTick) {
            ResourceLocation gray = SlimeTintTexture.LUMINANCE.texture(texture);
            float phase = (slime.level().getGameTime() % WeatherSlime.RAINBOW_PERIOD + partialTick) / WeatherSlime.RAINBOW_PERIOD;
            int color = WeatherSlime.rainbowColor(phase);
            float red = FastColor.ARGB32.red(color) / 255.0F;
            float green = FastColor.ARGB32.green(color) / 255.0F;
            float blue = FastColor.ARGB32.blue(color) / 255.0F;
            getParentModel().root().getChild("cube").render(poses, buffers.getBuffer(RenderType.entityCutout(gray)), light, overlay, red, green, blue, 1);
            shell.render(poses, buffers.getBuffer(RenderType.entityTranslucent(gray)), light, overlay, red, green, blue, 1);
        }
    }
}
