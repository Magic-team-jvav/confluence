package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.model.entity.MinecartGeoModel;
import org.confluence.mod.common.entity.minecart.BaseMinecartEntity;
import org.confluence.mod.common.item.common.BaseMinecartItem;
import software.bernie.geckolib.model.GeoModel;

/// 矿车的 GeckoLib 渲染器。
///
/// GeckoLib 的 `GeoEntityRenderer` 只在实体是 {@link net.minecraft.world.entity.LivingEntity}
/// 时取 `yBodyRot` 作为朝向，非生命实体一律按 0 处理，矿车模型就会永远朝同一个方向。
/// 这里改为读取矿车实体自己的 `yRot`：
/// * 放置时由 {@link BaseMinecartItem#applyPlacementYaw} 写成放置者面朝的方向；
/// * 行进中原版 `AbstractMinecart#tick` 会按位移不断更新它。
///
/// 矿车的 `yRot` 是 `atan2(-dz, -dx)`，与实体朝向（南 0°、西 90°）差 90°，
/// 所以最终偏航用 `90 - yRot` 换算回实体朝向再套标准的 `180 - yaw`。
public final class MinecartGeoRenderer<T extends BaseMinecartEntity> extends GeoNormalRenderer<T> {
    /// 原版矿车的轨道取样距离，用来求坡度。
    private static final double RAIL_SAMPLE_OFFSET = 0.3;
    /// 原版矿车把轨道的垂直方向放大成侧倾角所用的系数。
    private static final float SLOPE_FACTOR = 73.0F;
    /// 低于该速度就当静止，静止时沿用实体朝向（即放置时的朝向）。
    private static final double MOVING_THRESHOLD = 1.0E-4;

    public MinecartGeoRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
        this.shadowRadius = 0.7F;
    }

    @Override
    protected void applyRotations(T cart, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float scale) {
        /// 静止（刚放下、停住）时用实体朝向，也就是放置者当时面朝的方向。
        float yaw = Mth.rotLerp(partialTick, cart.yRotO, cart.getYRot());
        Vec3 motion = cart.getDeltaMovement();
        if (motion.horizontalDistanceSqr() > MOVING_THRESHOLD) {
            /// 行进时直接跟速度方向：原版 `AbstractMinecart#tick` 的 `flipped` 逻辑会把 yRot
            /// 逆着行进方向钉住 180°，只看 `yRot` 会出现"倒着开"。
            yaw = (float) (Mth.atan2(-motion.z, -motion.x) * Mth.RAD_TO_DEG);
        }
        float pitch = 0.0F;
        double x = Mth.lerp(partialTick, cart.xOld, cart.getX());
        double y = Mth.lerp(partialTick, cart.yOld, cart.getY());
        double z = Mth.lerp(partialTick, cart.zOld, cart.getZ());
        Vec3 center = cart.getPos(x, y, z);
        if (center != null) {
            Vec3 front = cart.getPosOffs(x, y, z, RAIL_SAMPLE_OFFSET);
            Vec3 back = cart.getPosOffs(x, y, z, -RAIL_SAMPLE_OFFSET);
            double centerY = center.y;
            double frontY = front == null ? centerY : front.y;
            double backY = back == null ? centerY : back.y;
            /// 让车体吸附到轨道中心线上，过弯和上下坡时不会偏离铁轨。
            poseStack.translate(center.x - x, (frontY + backY) * 0.5 - y, center.z - z);
            if (front != null && back != null) {
                Vec3 rail = back.subtract(front);
                if (rail.lengthSqr() > 1.0E-7) pitch = (float) (Math.atan(rail.normalize().y) * SLOPE_FACTOR);
            }
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(90.0F - yaw));
        /// 原版矿车模型长轴沿 X，坡度侧倾绕 Z；本项目模型长轴沿 Z，所以要绕本地 X 轴才是抬头/低头。
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
    }

    public static <T extends BaseMinecartEntity> MinecartGeoRenderer<T> create(EntityRendererProvider.Context context) {
        return new MinecartGeoRenderer<>(context, new MinecartGeoModel<>());
    }
}
