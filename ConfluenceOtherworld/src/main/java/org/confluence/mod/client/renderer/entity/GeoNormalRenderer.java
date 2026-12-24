package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.OutlineBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.entity.PartHitTarget;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.model.entity.GeoNormalModel;
import org.confluence.mod.client.summoner.AfterimageContext;
import org.confluence.mod.client.summoner.AfterimageManager;
import org.confluence.mod.common.entity.boss.BaseWormBoss;
import org.confluence.mod.common.entity.monster.BaseWormMonster;
import org.confluence.mod.common.entity.monster.WormSegment;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.mesdag.opallight.light.render.ColoredLightBufferSource;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.function.Predicate;

public class GeoNormalRenderer<T extends Entity & GeoEntity> extends GeoEntityRenderer<T> {

    protected final boolean rotateAlongPitch;
    protected final float modelScale;
    protected final float modelOffsetY;
    protected float motionAnimThreshold = 0.01F;
    private BakedGeoModel cullingModel;
    private boolean needsFaceCulling;
    private boolean emissiveCull;
    private @Nullable Trail<T> afterimages;

    private record Trail<T>(Predicate<T> enabled, AfterimageManager.Trail path,
                            AfterimageContext settings) {}
    public GeoNormalRenderer(EntityRendererProvider.Context context, ResourceLocation path) {
        this(context, path, false, 1.0F, 0.0F);
    }

    public GeoNormalRenderer(EntityRendererProvider.Context context, ResourceLocation path, boolean rotateAlongPitch, float modelScale, float modelOffsetY) {
        this(context, new GeoNormalModel<>(path), rotateAlongPitch, modelScale, modelOffsetY);
    }

    public GeoNormalRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        this(context, model, false, 1.0F, 0.0F);
    }

    public GeoNormalRenderer(EntityRendererProvider.Context context, GeoModel<T> model, boolean rotateAlongPitch, float modelScale, float modelOffsetY) {
        super(context, model);
        this.rotateAlongPitch = rotateAlongPitch;
        if (rotateAlongPitch && model instanceof GeoNormalModel<?> normalModel) {
            normalModel.setHeadPitchEnabled(false);
        }
        this.modelScale = modelScale;
        this.modelOffsetY = modelOffsetY;
        this.shadowRadius = 0.25F;
    }

    @Override
    public void renderRecursively(PoseStack poseStack, T animatable, GeoBone bone, RenderType renderType,
                                  MultiBufferSource source, VertexConsumer buffer, boolean isReRender, float partialTick,
                                  int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        // 子骨骼的持物层可能切换共享缓冲区，在骨骼边界恢复模型渲染层。
        if (!isReRender && (source instanceof ColoredLightBufferSource || source instanceof OutlineBufferSource))
            buffer = source.getBuffer(renderType);
        super.renderRecursively(poseStack, animatable, bone, renderType, source, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    @Override
    public void defaultRender(PoseStack poseStack, T entity, MultiBufferSource buffers, @Nullable RenderType renderType, @Nullable VertexConsumer buffer, float yaw, float partialTick, int packedLight) {
        int light = getRenderLight(entity, partialTick, packedLight);
        if (afterimages == null || buffer != null || !AfterimageManager.shouldCapture(entity, afterimages.enabled.test(entity), afterimages.path, partialTick)) {
            super.defaultRender(poseStack, entity, buffers, renderType, buffer, yaw, partialTick, light);
            return;
        }
        RenderType body = renderType == null ? getRenderType(entity, getTextureLocation(entity), buffers, partialTick) : renderType;
        AfterimageManager.renderEntity(entity, poseStack, buffers, body, partialTick, afterimages.path, afterimages.settings,
                source -> super.defaultRender(poseStack, entity, source, body, null, yaw, partialTick, light));
    }

    /// 仅场景中的实体按体积采光。界面预览和离线模型沿用调用方指定的光照。
    protected int getRenderLight(T entity, float partialTick, int packedLight) {
        if (!entity.isAddedToWorld()) return packedLight;
        Vec3 center = entity.getPosition(partialTick).add(0, entity.getBbHeight() * 0.5, 0);
        double width = Math.max(1, entity.getBbWidth());
        return sampleLight(entity, AABB.ofSize(center, width, Math.max(1, entity.getBbHeight()), width));
    }

    /// GeckoLib 决定实体是否可见，以及隐身时显示半透明本体还是仅显示轮廓。
    @Override
    public final @Nullable RenderType getRenderType(T entity, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
        RenderType type = super.getRenderType(entity, texture, buffers, partialTick);
        if (type == null || entity.isInvisible()) return type;
        if (type != RenderType.entityCutoutNoCull(texture) && type != RenderType.entityTranslucent(texture))
            return type;
        if (emissiveCull) return ModRenderTypes.entityEmissiveCull(texture);
        return getVisibleRenderType(entity, texture, type, partialTick);
    }

    /// 仅调整普通可见实体的基础材质，保留模型自定义的特殊渲染类型。
    ///
    /// @param entity      当前渲染的实体
    /// @param texture     本次渲染使用的纹理
    /// @param type        模型指定的双面裁切或半透明材质
    /// @param partialTick 当前游戏刻内的渲染插值进度
    protected RenderType getVisibleRenderType(T entity, ResourceLocation texture, RenderType type, float partialTick) {
        if (!hasNegativeCubes(entity)) return type;
        return type == RenderType.entityTranslucent(texture)
                ? ModRenderTypes.entityTranslucentCullOverlay(texture)
                : RenderType.entityCutout(texture);
    }

    /// 在实体满足条件时记录本体网格，历史残影独立于后续动画淡出。
    ///
    /// @param enabled  当前是否产生新残影
    /// @param spacing  相邻残影沿移动路径的间距，单位为格
    /// @param count    每个实体最多同时显示的残影数量
    /// @param lifetime 残影持续时间，单位为游戏刻
    /// @param alpha    初始不透明度，范围为 0 到 1
    public GeoNormalRenderer<T> withAfterimages(Predicate<T> enabled, double spacing, int count, int lifetime, float alpha) {
        if (lifetime < 1 || !(alpha > 0 && alpha <= 1)) {
            throw new IllegalArgumentException("Invalid entity afterimage settings");
        }
        afterimages = new Trail<>(enabled, new AfterimageManager.Trail(spacing, count),
                new AfterimageContext().lifetime(lifetime).alpha(alpha).fade(AfterimageContext.Fade.QUADRATIC));
        return this;
    }

    /// 使用不受环境光和方向光影响的自发光材质，保留背面剔除。
    public GeoNormalRenderer<T> withEmissiveCull() {
        emissiveCull = true;
        return this;
    }

    /// 按烘焙模型缓存负尺寸检测；模型变体切换或资源重载后重新检查。
    protected final boolean hasNegativeCubes(T entity) {
        BakedGeoModel model = getGeoModel().getBakedModel(getGeoModel().getModelResource(entity));
        if (model != cullingModel) {
            cullingModel = model;
            needsFaceCulling = model.topLevelBones().stream().anyMatch(GeoNormalRenderer::needsFaceCulling);
        }
        return needsFaceCulling;
    }

    protected final int sampleLight(T entity, Vec3 center) {
        return sampleLight(entity, AABB.ofSize(center, 1, 1, 1));
    }

    protected final int sampleLight(T entity, AABB bounds) {
        return EntityLightSampler.sample(
                entity.level(), bounds,
                pos -> getBlockLightLevel(entity, pos), pos -> getSkyLightLevel(entity, pos)
        );
    }

    private static boolean needsFaceCulling(GeoBone bone) {
        return bone.getCubes().stream().anyMatch(GeoNormalRenderer::needsFaceCulling) || bone.getChildBones().stream().anyMatch(GeoNormalRenderer::needsFaceCulling);
    }

    private static boolean needsFaceCulling(GeoCube cube) {
        var size = cube.size();
        return size.x < 0 || size.y < 0 || size.z < 0;
    }

    /// 应用通用 Geo 渲染参数。
    ///
    /// 这里仅处理模型缩放、垂直偏移和沿俯仰方向旋转。它们只影响客户端显示，
    /// 不参与服务端实体碰撞箱、移动路径或伤害判定。
    @Override
    public void preRender(
            PoseStack poseStack,
            T animatable,
            BakedGeoModel model,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            boolean isReRender,
            float partialTick,
            int packedLight,
            int packedOverlay,
            float red,
            float green,
            float blue,
            float alpha) {
        // reRender 接收到的矩阵已包含本体的缩放、偏移和附加姿态，不能重复应用。
        if (!isReRender) {
            float effectiveScale = getEffectiveModelScale(animatable) * getEncounterScale(animatable);
            poseStack.scale(effectiveScale, effectiveScale, effectiveScale);
            poseStack.translate(0.0F, modelOffsetY, 0.0F);
            if (shouldRotateAlongPitch(animatable) && getWormModelCenter(animatable) == null) {
                // 实体渲染原点位于碰撞箱脚底。直接在此处俯仰会把长模型绕脚底甩出链条，
                // 接近 90° 时尤其明显；先移到实际碰撞箱中心，旋转后再移回。
                float pivotY = animatable.getBbHeight() * 0.5F / effectiveScale - modelOffsetY;
                poseStack.translate(0.0F, pivotY, 0.0F);
                double yaw = getRenderYaw(animatable, partialTick) * Mth.DEG_TO_RAD;
                Vector3f axis = new Vector3f((float) Math.cos(yaw), 0.0F, (float) Math.sin(yaw));
                poseStack.mulPose(Axis.of(axis).rotationDegrees(getRenderPitch(animatable, partialTick)));
                poseStack.translate(0.0F, -pivotY, 0.0F);
            }
            adjustPose(poseStack, animatable, model, partialTick);
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }

    protected void adjustPose(PoseStack poseStack, T animatable, BakedGeoModel model, float partialTick) {}

    protected boolean shouldRotateAlongPitch(T animatable) {
        return rotateAlongPitch;
    }

    /// 模型主干中心，单位为方块；与碰撞箱大小无关。
    protected @Nullable Vector3f getWormModelCenter(T animatable) {
        return null;
    }

    protected float getRenderPitch(T animatable, float partialTick) {
        if (animatable instanceof WormSegment segment) {
            var tangent = segment.interpolatedChainTangent(partialTick);
            if (tangent.lengthSqr() > 1.0E-7)
                return (float) (-Mth.atan2(tangent.y, tangent.horizontalDistance()) * Mth.RAD_TO_DEG);
        }
        return Mth.rotLerp(partialTick, animatable.xRotO, animatable.getXRot());
    }

    protected float getRenderYaw(T animatable, float partialTick) {
        if (animatable instanceof WormSegment segment) {
            var tangent = segment.interpolatedChainTangent(partialTick);
            if (tangent.horizontalDistanceSqr() > 1.0E-10)
                return (float) (Mth.atan2(tangent.z, tangent.x) * Mth.RAD_TO_DEG) - 90.0F;
        }
        return Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
    }

    /// 返回当前实体实际使用的模型缩放。共用渲染器可按资源家族覆盖，旋转中心必须读取同一值。
    protected float getEffectiveModelScale(T animatable) {
        return modelScale;
    }

    /// 非生物部件没有自己的 scale 属性，渲染时继承遭遇主体的同步倍率。
    private float getEncounterScale(T animatable) {
        if (animatable instanceof PartHitTarget part && part.encounterOwner() instanceof LivingEntity owner)
            return owner.getScale();
        return animatable instanceof LivingEntity living ? living.getScale() : 1.0F;
    }

    @Override
    protected void applyRotations(T animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
        Vector3f center = getWormModelCenter(animatable);
        if (center != null) {
            // 将主干中心放到统一链节点，再在同一个局部坐标系内执行偏航和俯仰。
            // 不能在 preRender 中按不同碰撞箱旋转后，又在这里分别绕模型原点偏航。
            poseStack.translate(0, center.y, 0);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - getRenderYaw(animatable, partialTick)));
            poseStack.mulPose(Axis.XP.rotationDegrees(-getRenderPitch(animatable, partialTick)));
            poseStack.translate(-center.x, -center.y - 0.01F, -center.z);
            return;
        }
        if (!(animatable instanceof LivingEntity) || animatable instanceof WormSegment) {
            rotationYaw = getRenderYaw(animatable, partialTick);
        }
        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick);
    }

    @Override
    protected float getDeathMaxRotation(T animatable) {
        // 分段蠕虫不能只让头部执行原版侧翻，否则会与保留原姿态的体节断开。
        return animatable instanceof BaseWormMonster || animatable instanceof BaseWormBoss ? 0.0F : super.getDeathMaxRotation(animatable);
    }

    @Override
    public float getMotionAnimThreshold(T animatable) {
        return motionAnimThreshold;
    }

    @Override
    public GeoNormalRenderer<T> withScale(float scale) {
        super.withScale(scale);
        return this;
    }

    public GeoNormalRenderer<T> setMotionAnimThreshold(float threshold) {
        this.motionAnimThreshold = threshold;
        return this;
    }

    public GeoNormalRenderer<T> setShadowRadius(float shadowRadius) {
        this.shadowRadius = shadowRadius;
        return this;
    }
}
