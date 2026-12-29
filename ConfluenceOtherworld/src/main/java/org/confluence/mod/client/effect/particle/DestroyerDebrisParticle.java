package org.confluence.mod.client.effect.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.client.renderer.entity.EntityLightSampler;

import java.util.*;

/// 纯客户端出土碎块：绘制来源方块的完整模型，不创建下落方块实体或改动地形。
public final class DestroyerDebrisParticle extends Particle {
    // 同一位置的方块飞散结束前，其他出土点也不能再次取用。
    private static final Map<ClientLevel, Map<BlockPos, Long>> ACTIVE_SOURCES = new WeakHashMap<>();
    private static final int LIFE = 40;
    // 方块模型的尺寸范围，相对一个完整方块。
    private static final float MIN_SCALE = 0.8F, MAX_SCALE = 1.0F;
    // 水平散射速度、初始上抛速度与重力，单位格/tick、格/tick²。
    private static final double SIDE_SPEED = 0.5, MIN_RISE = 0.3, MAX_RISE = 0.55, GRAVITY = 0.035;
    // 消失前缩小的时间，单位 tick。
    private static final int SHRINK_TICKS = 8;
    // 方块翻滚角速度，单位度/tick。
    private static final float SPIN = 9.0F;
    private final List<Fragment> fragments = new ArrayList<>();

    private record Fragment(BlockState state, Vec3 offset, Vec3 velocity, float scale,
                            float rotation) {}

    private DestroyerDebrisParticle(ClientLevel level, BlockPos origin) {
        super(level, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5);
        lifetime = LIFE;
        hasPhysics = false;
    }

    public static void spawn(BlockPos origin, double radius) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        if (level == null) return;

        long now = level.getGameTime();
        Map<BlockPos, Long> sources = ACTIVE_SOURCES.computeIfAbsent(level, key -> new HashMap<>());
        sources.values().removeIf(expiry -> expiry <= now);
        DestroyerDebrisParticle burst = new DestroyerDebrisParticle(level, origin);
        int reach = Mth.floor(radius);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-reach, -reach, -reach), origin.offset(reach, reach, reach))) {
            if (pos.distSqr(origin) > radius * radius || sources.containsKey(pos) || !LibUtils.hasChunkAt(level, pos))
                continue;
            BlockState state = level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL || state.getCollisionShape(level, pos).isEmpty())
                continue;
            if (!isExposed(level, pos)) continue;

            sources.put(pos.immutable(), now + LIFE);
            burst.addFragment(state, Vec3.atLowerCornerOf(pos.subtract(origin)));
        }
        if (!burst.fragments.isEmpty()) client.particleEngine.add(burst);
    }

    // 同时覆盖地面、斜坡和洞壁，未加载的相邻区块不能当作空气。
    private static boolean isExposed(ClientLevel level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbor = pos.relative(direction);
            if (LibUtils.hasChunkAt(level, neighbor) && level.getBlockState(neighbor).getCollisionShape(level, neighbor).isEmpty())
                return true;
        }
        return false;
    }

    private void addFragment(BlockState state, Vec3 offset) {
        double angle = offset.horizontalDistanceSqr() == 0 ? random.nextDouble() * Math.PI * 2 : Math.atan2(offset.z, offset.x);
        double speed = SIDE_SPEED * (0.5 + random.nextDouble());
        Vec3 velocity = new Vec3(Math.cos(angle) * speed, Mth.lerp(random.nextDouble(), MIN_RISE, MAX_RISE), Math.sin(angle) * speed);
        fragments.add(new Fragment(state, offset, velocity, Mth.lerp(random.nextFloat(), MIN_SCALE, MAX_SCALE), random.nextFloat() * SPIN));
    }

    @Override
    public ParticleRenderType getRenderType() {return ParticleRenderType.CUSTOM;}

    @Override
    public void render(VertexConsumer ignored, Camera camera, float partialTick) {
        Minecraft client = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = client.renderBuffers().bufferSource();
        Vec3 cameraPos = camera.getPosition();
        float time = age + partialTick;
        float shrink = Math.min(1, (LIFE - time) / SHRINK_TICKS);
        PoseStack pose = new PoseStack();
        for (Fragment fragment : fragments) {
            Vec3 velocity = fragment.velocity();
            double centerX = x + fragment.offset().x + velocity.x * time;
            double centerY = y + fragment.offset().y + velocity.y * time - GRAVITY * time * time / 2;
            double centerZ = z + fragment.offset().z + velocity.z * time;
            float scale = fragment.scale() * shrink;
            double half = scale * 0.5;
            AABB bounds = new AABB(centerX - half, centerY - half, centerZ - half, centerX + half, centerY + half, centerZ + half);
            int light = EntityLightSampler.sample(level, bounds, pos -> level.getBrightness(LightLayer.BLOCK, pos), pos -> level.getBrightness(LightLayer.SKY, pos));

            pose.pushPose();
            pose.translate(centerX - cameraPos.x, centerY - cameraPos.y, centerZ - cameraPos.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * (SPIN + fragment.rotation())));
            pose.mulPose(Axis.XP.rotationDegrees(time * SPIN));
            pose.scale(scale, scale, scale);
            pose.translate(-0.5, -0.5, -0.5);
            client.getBlockRenderer().renderSingleBlock(fragment.state(), pose, buffers, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
