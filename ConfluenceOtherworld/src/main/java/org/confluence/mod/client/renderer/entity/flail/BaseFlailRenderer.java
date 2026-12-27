package org.confluence.mod.client.renderer.entity.flail;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.renderer.ColoredGeoRenderer;
import org.confluence.mod.client.renderer.entity.ChainRenderHelper;
import org.confluence.mod.common.entity.flail.BaseFlailEntity;
import org.confluence.mod.common.entity.flail.GuardianFlailEntity;
import org.confluence.mod.common.item.flail.BaseFlailItem.Parameters;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BaseFlailRenderer extends GeoEntityRenderer<BaseFlailEntity> implements ColoredGeoRenderer<BaseFlailEntity> {
    private static final ResourceLocation DEFAULT_BALL_MODEL = Confluence.asResource("geo/entity/flail/flail.geo.json");
    private static final ResourceLocation DEFAULT_BALL_TEXTURE = Confluence.asResource("textures/entity/projectile/default_ball.png");
    private static final ResourceLocation DEFAULT_CHAIN_TEXTURE = Confluence.asResource("textures/entity/projectile/flail_chain.png");

    public BaseFlailRenderer(EntityRendererProvider.Context context) {
        super(context, new FlailGeoModel());
    }

    @Override
    public boolean shouldRender(BaseFlailEntity entity, Frustum frustum, double cameraX, double cameraY, double cameraZ) {
        if (super.shouldRender(entity, frustum, cameraX, cameraY, cameraZ)) {
            return true;
        }
        Entity owner = entity.getOwner();
        if (!(owner instanceof LivingEntity wielder)) {
            return false;
        }
        Vec3 handPos = entity.handPosition(wielder, 1.0F, null);
        Vec3 ballPos = entity.getBoundingBox().getCenter();
        return frustum.isVisible(new AABB(ballPos.x, ballPos.y, ballPos.z, handPos.x, handPos.y, handPos.z));
    }

    @Override
    public ResourceLocation getTextureLocation(BaseFlailEntity entity) {
        return getGeoModel().getTextureResource(entity);
    }

    @Override
    public void render(BaseFlailEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        if (!(entity.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        Parameters parameters = entity.parameters();
        if (parameters == null) {
            return;
        }

        if (!entity.usesSpriteHead() && GeckoLibCache.getBakedModels().containsKey(getGeoModel().getModelResource(entity))) {
            renderGeoHead(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
        } else {
            renderSpriteHead(entity, poseStack, buffers, packedLight, partialTick);
        }

        renderChain(entity, owner, parameters, poseStack, buffers, partialTick);
        if (entity instanceof GuardianFlailEntity guardianFlail) {
            GuardianFlailBeamRenderer.render(guardianFlail, poseStack, buffers, partialTick);
        }
    }

    private void renderGeoHead(BaseFlailEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, 0.25F, 0.0F);
        applyHeadRotation(entity, poseStack, partialTick);
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
        poseStack.popPose();
    }

    private static void applyHeadRotation(BaseFlailEntity entity, PoseStack poseStack, float partialTick) {
        int phase = entity.getPhase();
        if (phase == BaseFlailEntity.PHASE_SPIN || phase == BaseFlailEntity.PHASE_THROWN) {
            poseStack.mulPose(new Quaternionf().rotateAxis(entity.getSpinAngle(partialTick), entity.getSpinAxis()));
            return;
        }

        Vec3 motion = entity.getDeltaMovement();
        if (motion.lengthSqr() <= 0.001) {
            return;
        }
        float yRot = (float) Mth.wrapDegrees(Math.toDegrees(Mth.atan2(motion.x, motion.z)));
        float xRot = (float) Mth.wrapDegrees(Math.toDegrees(Mth.atan2(-motion.y, Math.sqrt(motion.x * motion.x + motion.z * motion.z))));
        poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
        poseStack.mulPose(Axis.XP.rotationDegrees(xRot));
    }

    private void renderSpriteHead(BaseFlailEntity entity, PoseStack poseStack, MultiBufferSource buffers, int packedLight, float partialTick) {
        poseStack.pushPose();
        poseStack.translate(0.0, entity.getBbHeight() * 0.5, 0.0);
        poseStack.scale(0.55F, 0.55F, 0.55F);
        poseStack.mulPose(entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.ZP.rotation(
                entity.getPhase() == BaseFlailEntity.PHASE_SPIN
                        ? entity.getSpinAngle(partialTick)
                        : (entity.tickCount + partialTick) * 0.2F));

        PoseStack.Pose pose = poseStack.last();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(entity)));
        spriteVertex(consumer, pose, packedLight, -1.0F, -1.0F, 0.0F, 0.0F);
        spriteVertex(consumer, pose, packedLight, 1.0F, -1.0F, 1.0F, 0.0F);
        spriteVertex(consumer, pose, packedLight, 1.0F, 1.0F, 1.0F, 1.0F);
        spriteVertex(consumer, pose, packedLight, -1.0F, 1.0F, 0.0F, 1.0F);
        poseStack.popPose();
    }

    private static void spriteVertex(VertexConsumer consumer, PoseStack.Pose pose, int packedLight, float x, float y, float u, float v) {
        consumer.addVertex(pose.pose(), x, y, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private void renderChain(BaseFlailEntity entity, LivingEntity owner, Parameters parameters, PoseStack poseStack, MultiBufferSource buffers, float partialTick) {
        Vec3 renderPos = entity.getPosition(partialTick);
        Vec3 ballPos = renderPos.add(0, entity.getBbHeight() * 0.5, 0);
        Vec3 chainOffset = entity.getPhase() == BaseFlailEntity.PHASE_SPIN
                ? new Vec3(0.25, 0.25, -0.2)
                : new Vec3(0.0, 0.25, -0.2);
        Vec3 handPos = entity.handPosition(owner, partialTick, chainOffset);
        Vec3 diff = ballPos.subtract(handPos);
        double distance = diff.length();
        if (distance < 0.2) {
            return;
        }

        Vec3 direction = diff.normalize();
        ResourceLocation chainTexture = parameters.chainTexture() == null
                ? DEFAULT_CHAIN_TEXTURE
                : parameters.chainTexture();

        poseStack.pushPose();
        Vec3 renderOffset = handPos.subtract(renderPos);
        poseStack.translate(renderOffset.x, renderOffset.y, renderOffset.z);
        ChainRenderHelper.alignToChain(poseStack, direction);

        renderChainSegments(poseStack, buffers, chainTexture, entity.level(), handPos, direction, distance, entity.isBurningFlail());
        poseStack.popPose();
    }

    /// 纹理每格重复一次。热色的细分只增加采样点，不能改变每个链环的长度。
    private static void renderChainSegments(
            PoseStack poseStack, MultiBufferSource buffers, ResourceLocation texture, BlockAndTintGetter level,
            Vec3 hand, Vec3 direction, double distance, boolean heated
    ) {
        PoseStack.Pose pose = poseStack.last();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        pos.set(hand.x, hand.y, hand.z);
        int light = LevelRenderer.getLightColor(level, pos);
        for (int pass = 0; pass < (heated ? 2 : 1); pass++) {
            boolean glow = pass == 1;
            VertexConsumer consumer = buffers.getBuffer(glow ? RenderType.eyes(texture) : RenderType.entityCutout(texture));
            for (int i = 0; i < distance; i++) {
                float length = (float) Math.min(1.0, distance - i);
                int slices = heated ? Mth.ceil(length * 5) : 1;
                for (int slice = 0; slice < slices; slice++) {
                    float v0 = length * slice / slices;
                    float v1 = length * (slice + 1) / slices;
                    float start = i + v0;
                    float end = i + v1;
                    float heat0 = heated ? chainHeat(start, distance) : 0.0F;
                    float heat1 = heated ? chainHeat(end, distance) : 0.0F;
                    int light0 = glow ? LightTexture.FULL_BRIGHT : heatedChainLight(light, heat0);
                    if (!glow) {
                        long previous = pos.asLong();
                        pos.set(hand.x + direction.x * end, hand.y + direction.y * end, hand.z + direction.z * end);
                        if (pos.asLong() != previous) {
                            light = LevelRenderer.getLightColor(level, pos);
                        }
                    }
                    int light1 = glow ? LightTexture.FULL_BRIGHT : heatedChainLight(light, heat1);
                    renderChainSegment(
                            consumer, pose, start, end, v0, v1, light0, light1,
                            chainVertexColor(heat0, glow), chainVertexColor(heat1, glow)
                    );
                }
            }
        }
    }

    private static void renderChainSegment(
            VertexConsumer consumer, PoseStack.Pose pose, float start, float end, float v0, float v1,
            int startLight, int endLight, int startColor, int endColor
    ) {
        Matrix4f matrix = pose.pose();
        float halfWidth = 1.5F / 16.0F;
        float u0 = 3.0F / 16.0F;
        float u1 = 6.0F / 16.0F;
        for (int plane = 0; plane < 2; plane++) {
            float normalX = -Mth.SQRT_OF_TWO * 0.5F;
            float normalZ = plane == 0 ? -normalX : normalX;
            float x = normalZ * halfWidth;
            float z = -normalX * halfWidth;
            vertex(consumer, matrix, pose, startLight, startColor, -x, start, -z, u0, v0, normalX, normalZ);
            vertex(consumer, matrix, pose, startLight, startColor, x, start, z, u1, v0, normalX, normalZ);
            vertex(consumer, matrix, pose, endLight, endColor, x, end, z, u1, v1, normalX, normalZ);
            vertex(consumer, matrix, pose, endLight, endColor, -x, end, -z, u0, v1, normalX, normalZ);

            vertex(consumer, matrix, pose, startLight, startColor, x, start, z, u1, v0, -normalX, -normalZ);
            vertex(consumer, matrix, pose, startLight, startColor, -x, start, -z, u0, v0, -normalX, -normalZ);
            vertex(consumer, matrix, pose, endLight, endColor, -x, end, -z, u0, v1, -normalX, -normalZ);
            vertex(consumer, matrix, pose, endLight, endColor, x, end, z, u1, v1, -normalX, -normalZ);
        }
    }

    /// 手柄端保留铁色，沿链条向球头依次过渡到饱和橙红、熔橙和金橙。
    private static float chainHeat(float position, double distance) {
        float heat = Mth.clamp((float) (position / distance), 0.0F, 1.0F);
        return heat * heat * (3.0F - 2.0F * heat);
    }

    private static int chainColor(float heat) {
        if (heat < 0.35F) {
            return lerpChainColor(heat / 0.35F, 0xFFFFFF, 0xFF4A10);
        }
        if (heat < 0.7F) {
            return lerpChainColor((heat - 0.35F) / 0.35F, 0xFF4A10, 0xFF8612);
        }
        return lerpChainColor((heat - 0.7F) / 0.3F, 0xFF8612, 0xFFC13D);
    }

    private static int chainGlowAlpha(float heat) {
        float glow = Mth.clamp((heat - 0.12F) / 0.88F, 0.0F, 1.0F);
        // 限制加法叠亮，保留金橙色高光，避免高温端被冲成黄白。
        return Math.round(112.0F * glow * glow * (3.0F - 2.0F * glow));
    }

    private static int chainVertexColor(float heat, boolean glow) {
        int color = chainColor(heat);
        if (!glow) return color | 0xFF000000;
        int alpha = chainGlowAlpha(heat);
        // eyes 使用 ONE/ONE 混合，须把亮度乘进 RGB，才能平滑淡出发光层。
        int red = ((color >> 16) & 255) * alpha / 255;
        int green = ((color >> 8) & 255) * alpha / 255;
        int blue = (color & 255) * alpha / 255;
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private static int lerpChainColor(float amount, int from, int to) {
        int red = Math.round(Mth.lerp(amount, (from >> 16) & 255, (to >> 16) & 255));
        int green = Math.round(Mth.lerp(amount, (from >> 8) & 255, (to >> 8) & 255));
        int blue = Math.round(Mth.lerp(amount, from & 255, to & 255));
        return (red << 16) | (green << 8) | blue;
    }

    private static int heatedChainLight(int packedLight, float heat) {
        if (heat <= 0.0F) return packedLight;
        int blockLight = Math.round(Mth.lerp(heat, LightTexture.block(packedLight), 15));
        int skyLight = Math.round(Mth.lerp(heat, LightTexture.sky(packedLight), 15));
        return LightTexture.pack(blockLight, skyLight);
    }

    private static void vertex(VertexConsumer consumer, Matrix4f matrix, PoseStack.Pose normal, int packedLight, int color, float x, float y, float z, float u, float v, float normalX, float normalZ) {
        consumer.addVertex(matrix, x, y, z)
                .setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, (color >>> 24) & 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(packedLight)
                .setNormal(normal, normalX, 0, normalZ);
    }

    private static ResourceLocation resolveBallModel(Parameters parameters) {
        if (parameters.ballTexture() == null) {
            return DEFAULT_BALL_MODEL;
        }
        String path = parameters.ballTexture().getPath();
        int slash = path.lastIndexOf('/');
        int dot = path.lastIndexOf('.');
        if (dot <= slash) {
            return DEFAULT_BALL_MODEL;
        }
        String name = path.substring(slash + 1, dot);
        return Confluence.asResource("geo/entity/flail/" + name + ".geo.json");
    }

    private static final class FlailGeoModel extends GeoModel<BaseFlailEntity> {
        private final Reference2ObjectMap<Parameters, ResourceLocation> models = new Reference2ObjectOpenHashMap<>();

        @Override
        public ResourceLocation getModelResource(BaseFlailEntity animatable) {
            Parameters parameters = animatable.parameters();
            return parameters == null ? DEFAULT_BALL_MODEL : models.computeIfAbsent(parameters, BaseFlailRenderer::resolveBallModel);
        }

        @Override
        public ResourceLocation getTextureResource(BaseFlailEntity animatable) {
            ResourceLocation texture = animatable.getBallTexture();
            return texture == null ? DEFAULT_BALL_TEXTURE : texture;
        }

        @Override
        public @Nullable ResourceLocation getAnimationResource(BaseFlailEntity animatable) {
            return null;
        }
    }
}
