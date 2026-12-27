package org.confluence.mod.client.renderer.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.common.entity.projectile.GlowstickProjectile;
import org.confluence.mod.common.item.common.GlowstickItem;
import org.confluence.mod.common.item.common.GlowstickItem.Rainbow;
import org.joml.Matrix4f;

import java.util.List;

public final class GlowstickRenderer extends EntityRenderer<GlowstickProjectile> {
    private final ItemRenderer items;

    public GlowstickRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(GlowstickProjectile stick, float yaw, float partialTick, PoseStack poses, MultiBufferSource buffers, int light) {
        GlowstickItem item = stick.glowstick();
        float age = stick.tickCount + partialTick;
        if (item.rainbow != null && !stick.getTrail().isEmpty()) {
            renderTrail(stick, item.rainbow, partialTick, poses, buffers);
        }
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, stick.yRotO, stick.getYRot())));
        if (item.hover != null && stick.isNoGravity()) {
            poses.translate(0, 0.05F * Mth.sin(age * 0.15F), 0);
            poses.mulPose(Axis.YP.rotationDegrees(age * item.hover.spin()));
        } else if (stick.isNoGravity()) {
            poses.mulPose(Axis.ZP.rotationDegrees(90));
        } else {
            poses.mulPose(Axis.XP.rotationDegrees(24 * age));
        }
        // 棒身沿局部 Y 轴长 9 像素，将旋转中心移到棒身中点。
        poses.translate(0, -4.5F / 16, 0);
        items.renderStatic(
                stick.getItem(), ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poses, buffers, stick.level(), stick.getId()
        );
        poses.popPose();
        super.render(stick, yaw, partialTick, poses, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(GlowstickProjectile stick) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    private void renderTrail(GlowstickProjectile stick, Rainbow rainbow, float partialTick, PoseStack poses, MultiBufferSource buffers) {
        List<Vec3> points = stick.getTrail();
        Vec3 origin = stick.getPosition(partialTick);
        Vec3 camera = new Vec3(entityRenderDispatcher.camera.getLookVector());
        Matrix4f matrix = poses.last().pose();
        VertexConsumer buffer = buffers.getBuffer(ModRenderTypes.TRAIL_RENDER_TYPE);
        float time = stick.level().getGameTime() % rainbow.period() + partialTick;
        Vec3 start = Vec3.ZERO;
        for (int i = points.size() - 1; i >= 0; i--) {
            Vec3 end = points.get(i).subtract(origin);
            Vec3 side = end.subtract(start).cross(camera).normalize().scale(0.065);
            float strength = (i + 1F) / points.size();
            int color = ((int) (190 * strength) << 24) | rainbow.color(time - (points.size() - i) * rainbow.trailDelay());
            Vec3 offset = side.scale(strength);
            vertex(buffer, matrix, start.add(offset), color);
            vertex(buffer, matrix, start.subtract(offset), color);
            vertex(buffer, matrix, end.subtract(offset), color);
            vertex(buffer, matrix, end.add(offset), color);
            start = end;
        }
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, Vec3 pos, int color) {
        buffer.vertex(matrix, (float) pos.x, (float) pos.y, (float) pos.z).color(color).endVertex();
    }
}
