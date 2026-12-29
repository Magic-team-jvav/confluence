package org.confluence.mod.client.effect.particle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.renderer.entity.slime.KingSlimeRenderer;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.util.RenderUtil;

/// 传送后留在旧位置的王冠。原版粒子负责重力、地形碰撞、寿命和切换世界时的清理。
public final class KingSlimeCrownParticle extends Particle {
    /// 底圈半径，单位为格。倾斜时抬高圆心，使着地点停在圈沿。
    private static final float RADIUS = 1.5F;
    private static final RenderType MATERIAL = RenderType.entityCutout(KingSlimeRenderer.CROWN_TEXTURE);

    private float tilt = Mth.PI / 3;
    private float tiltOld = tilt;
    private float precession;
    private float precessionOld;
    private float spin;
    private float spinOld;

    public KingSlimeCrownParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz) {
        super(level, x, y, z);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = 2;
        this.friction = 1;
        this.lifetime = 200;
        this.precession = (float) Math.atan2(vx, vz);
        this.precessionOld = precession;
    }

    @Override
    public void tick() {
        super.tick();
        this.tiltOld = tilt;
        this.precessionOld = precession;
        this.spinOld = spin;
        if (!onGround) return;

        // 圈沿沿地面滚动，倾角逐渐衰减。自转与进动方向相反，接近平放时相互抵消。
        float sin = Mth.sin(tilt);
        float cos = Mth.cos(tilt);
        float beta = (float) Math.atan2(cos, 2 - sin);
        float contact = Mth.cos(tilt - beta);
        float omega = Mth.sqrt(4 * 0.08F * sin * cos / (RADIUS * Mth.sin(beta) * (contact + 5 * cos * Mth.cos(beta))));
        this.spin += omega * contact / cos;
        this.precession += omega * Mth.sin(beta) / cos;
        this.tilt *= 0.96F;
        if (tilt < 0.05F) remove();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }

    @Override
    public AABB getRenderBoundingBox(float partialTick) {
        return getBoundingBox().inflate(3);
    }

    @Override
    public void render(VertexConsumer ignored, Camera camera, float partialTick) {
        var model = GeckoLibCache.getBakedModels().get(KingSlimeRenderer.MODEL);
        if (model == null) return;
        GeoBone crown = model.getBone("crown").orElse(null);
        if (crown == null) return;

        Vec3 eye = camera.getPosition();
        float angle = Mth.lerp(partialTick, tiltOld, tilt);
        PoseStack poses = new PoseStack();
        poses.translate(
                Mth.lerp(partialTick, xo, x) - eye.x,
                Mth.lerp(partialTick, yo, y) - eye.y + RADIUS * Mth.sin(angle),
                Mth.lerp(partialTick, zo, z) - eye.z
        );
        poses.mulPose(Axis.YP.rotation(Mth.lerp(partialTick, precessionOld, precession)));
        poses.mulPose(Axis.XP.rotation(angle));
        poses.mulPose(Axis.YN.rotation(Mth.lerp(partialTick, spinOld, spin)));
        // 王冠的枢轴在胶体顶部，抛出后以自身底圈为旋转原点。
        poses.translate(0, -crown.getPivotY() / 16, 0);
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        renderBone(poses, crown, buffers.getBuffer(MATERIAL), getLightColor(partialTick));
        buffers.endBatch(MATERIAL);
    }

    private static void renderBone(PoseStack poses, GeoBone bone, VertexConsumer buffer, int light) {
        poses.pushPose();
        RenderUtil.prepMatrixForBone(poses, bone);
        for (var cube : bone.getCubes()) {
            poses.pushPose();
            RenderUtil.translateToPivotPoint(poses, cube);
            RenderUtil.rotateMatrixAroundCube(poses, cube);
            RenderUtil.translateAwayFromPivotPoint(poses, cube);
            for (var quad : cube.quads()) {
                if (quad == null) continue;
                var normal = quad.normal();
                for (var vertex : quad.vertices()) {
                    var point = vertex.position();
                    buffer.addVertex(poses.last().pose(), point.x, point.y, point.z).setColor(-1)
                            .setUv(vertex.texU(), vertex.texV()).setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(light).setNormal(poses.last(), normal.x, normal.y, normal.z);
                }
            }
            poses.popPose();
        }
        for (var child : bone.getChildBones()) renderBone(poses, child, buffer, light);
        poses.popPose();
    }
}
