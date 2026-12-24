package org.confluence.mod.client.renderer.entity.slime;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.client.effect.DivaSlimeVertexConsumer;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.effect.SlimeTintTexture;
import org.confluence.mod.client.renderer.entity.GeoNormalRenderer;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.RenderUtils;

/// 每个模型有一个根节点。内核、面部和装饰随骨架绘制，最后只补画 shell 叶节点。
public class GeoSlimeRenderer<T extends Entity & GeoEntity> extends GeoNormalRenderer<T> {
    private final @Nullable ResourceLocation crownTexture;
    private boolean rainbowGel;

    public GeoSlimeRenderer(EntityRendererProvider.Context context, ResourceLocation path) {
        this(context, path, false, 1);
    }

    public GeoSlimeRenderer(EntityRendererProvider.Context context, ResourceLocation path, boolean rotateAlongPitch, float scale) {
        super(context, path, rotateAlongPitch, scale, 0);
        this.crownTexture = null;
    }

    public GeoSlimeRenderer(EntityRendererProvider.Context context, GeoModel<T> model, float scale) {
        super(context, model, false, scale, 0);
        this.crownTexture = null;
    }

    protected GeoSlimeRenderer(EntityRendererProvider.Context context, GeoModel<T> model, ResourceLocation crownTexture) {
        super(context, model);
        this.crownTexture = crownTexture;
    }

    /// 天后史莱姆的内核和外壳共用局部渐变，五官与头饰保留原色。
    public GeoSlimeRenderer<T> withRainbowGel() {
        this.rainbowGel = true;
        return this;
    }

    @Override
    public void renderRecursively(PoseStack poses, T entity, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer vertices, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        String name = bone.getName();
        // 隐身可见、发光轮廓和附加层重绘沿用调用方给出的材质，不额外提交实体和外壳。
        boolean layered = !reRender && !entity.isInvisible() && type == RenderType.entityCutout(getTextureLocation(entity));
        if (layered && ("shell".equals(name) || rainbowGel && "core".equals(name))) return;
        if (crownTexture != null && "crown".equals(name)) {
            if (!reRender) {
                type = entity.isInvisible() ? getRenderType(entity, crownTexture, buffers, partialTick) : RenderType.entityCutout(crownTexture);
                if (type == null) return;
                vertices = buffers.getBuffer(type);
            }
            poses.pushPose();
            // 只读取壳顶变换后的坐标，王冠本身保持刚性。
            getGeoModel().getBone("outer").ifPresent(outer -> {
                PoseStack transform = new PoseStack();
                applyChain(transform, outer);
                float height = bone.getPivotY() / 16;
                Vector3f top = transform.last().pose().transformPosition(new Vector3f(0, height, 0));
                poses.translate(top.x, top.y - height, top.z);
            });
            super.renderRecursively(poses, entity, bone, type, buffers, vertices, reRender, partialTick, light, overlay, red, green, blue, alpha);
            poses.popPose();
            return;
        }

        super.renderRecursively(poses, entity, bone, type, buffers, vertices, reRender, partialTick, light, overlay, red, green, blue, alpha);
        if (!layered || bone.getParent() != null || bone.isHidingChildren()) return;

        ResourceLocation texture = getTextureLocation(entity);
        if (rainbowGel) {
            texture = SlimeTintTexture.VALUE.texture(texture);
            renderGel(poses, entity, "core", RenderType.entityCutout(texture), buffers, partialTick, light, overlay, red, green, blue, alpha);
        }
        renderGel(poses, entity, "shell", ModRenderTypes.entityTranslucentCullOverlay(texture), buffers, partialTick, light, overlay, red, green, blue, alpha);
    }

    @Override
    protected RenderType getVisibleRenderType(T entity, ResourceLocation texture, RenderType type, float partialTick) {
        return RenderType.entityCutout(texture);
    }

    private void renderGel(PoseStack poses, T entity, String name, RenderType type, MultiBufferSource buffers,
                           float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        GeoBone gel = getGeoModel().getBone(name).orElse(null);
        if (gel == null || gel.isHidden()) return;
        VertexConsumer vertices = buffers.getBuffer(type);
        if (rainbowGel) {
            float phase = (entity.level().getGameTime() % 240L + partialTick) / 240.0F;
            vertices = new DivaSlimeVertexConsumer(vertices, new Matrix4f(poses.last().pose()).invert(), phase);
        }
        poses.pushPose();
        if (applyChain(poses, gel.getParent())) {
            super.renderRecursively(poses, entity, gel, type, buffers, vertices, true, partialTick, light, overlay, red, green, blue, alpha);
        }
        poses.popPose();
    }

    /// 按当前动画恢复父节点的旋转、平移与缩放，隐藏的分支不参与补画。
    private static boolean applyChain(PoseStack poses, @Nullable GeoBone bone) {
        if (bone == null) return true;
        if (bone.isHidingChildren() || !applyChain(poses, bone.getParent())) return false;
        RenderUtils.prepMatrixForBone(poses, bone);
        return true;
    }
}
