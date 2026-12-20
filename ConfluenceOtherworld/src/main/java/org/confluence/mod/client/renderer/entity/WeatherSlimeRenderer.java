package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.client.effect.DivaSlimeVertexConsumer;
import org.confluence.mod.client.model.entity.BaseSlimeModel;
import org.confluence.mod.client.model.entity.VariantSlimeModel;
import org.confluence.mod.common.entity.monster.slime.WeatherSlime;
import org.confluence.mod.common.init.item.SwordItems;
import org.joml.Matrix4f;

public class WeatherSlimeRenderer extends BaseSlimeRenderer<WeatherSlime> {
    private final ItemRenderer renderer;
    private final boolean rainbow;
    private final ItemStack umbrella;

    public WeatherSlimeRenderer(EntityRendererProvider.Context context, boolean rainbow) {
        super(context, rainbow ? "rainbow" : "blue");
        this.rainbow = rainbow;
        if (rainbow) {
            model = new VariantSlimeModel<>(context.bakeLayer(BaseSlimeModel.INNER_LAYER));
            // 五官由主体绘制，内核在半透明外壳之前单独着色。
            layers.add(0, new RenderLayer<>(this) {
                @Override
                public void render(PoseStack poses, MultiBufferSource buffers, int light, WeatherSlime slime, float swing, float amount,
                                   float partialTick, float age, float yaw, float pitch) {
                    if (slime.isInvisible()) return;
                    var buffer = buffers.getBuffer(RenderType.entityCutout(getTextureLocation(slime)));
                    getParentModel().root().getChild("cube").render(poses, buffer, light, LivingEntityRenderer.getOverlayCoords(slime, 0));
                }
            });
        }
        renderer = context.getItemRenderer();
        umbrella = rainbow ? ItemStack.EMPTY : SwordItems.UMBRELLA.toStack();
    }

    @Override
    public void render(WeatherSlime slime, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
        if (rainbow) {
            // 五官使用原贴图，半透明外壳与天后史莱姆共用局部坐标渐变。
            ResourceLocation texture = getTextureLocation(slime);
            RenderType shell = RenderType.entityTranslucent(texture);
            Matrix4f local = new Matrix4f(stack.last().pose()).scale(slime.getVisualSize()).invert();
            float time = (slime.level().getGameTime() % 240L + partialTick) / 240.0F;
            RenderType core = RenderType.entityCutout(texture);
            ResourceLocation gray = DivaSlimeVertexConsumer.texture(texture);
            MultiBufferSource tinted = type -> {
                if (type != shell && type != core) return buffers.getBuffer(type);
                RenderType pass = type == shell ? RenderType.entityTranslucent(gray) : RenderType.entityCutout(gray);
                return new DivaSlimeVertexConsumer(buffers.getBuffer(pass), local, time);
            };
            super.render(slime, yaw, partialTick, stack, tinted, light);
            return;
        }
        super.render(slime, yaw, partialTick, stack, buffers, light);
        if (slime.isInvisible()) return;
        stack.pushPose();
        // NONE 走手持伞的三维基础模型，不附加玩家手腕旋转。
        stack.translate(0, slime.getBbHeight(), 0);
        renderer.renderStatic(umbrella, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY, stack, buffers, slime.level(), slime.getId());
        stack.popPose();
    }
}
