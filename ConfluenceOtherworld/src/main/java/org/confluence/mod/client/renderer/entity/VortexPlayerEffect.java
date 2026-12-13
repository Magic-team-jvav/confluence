package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.confluence.mod.client.summoner.AttachmentEntityRenderDispatcher;
import org.confluence.mod.common.entity.projectile.PrimeVortexProjectile;
import org.confluence.mod.mixin.client.renderer.entity.LivingEntityRendererAccessor;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.WeakHashMap;

import static org.confluence.mod.client.renderer.entity.PrimeVortexRenderer.DISK_NORMAL;

/// 记录进入吸积盘时的方向，玩家到达球心后仍能沿原来的轨道收拢。
public record VortexPlayerEffect(Vec3 shift, Vec3 previous, float height, float pull,
                                 float absorbed) {
    private static final Map<AbstractClientPlayer, Orbit> ORBITS = new WeakHashMap<>();

    public static @Nullable VortexPlayerEffect find(AbstractClientPlayer player, float partial) {
        if (AttachmentEntityRenderDispatcher.isShadowPass()) return null;
        Orbit orbit = ORBITS.get(player);
        if (orbit == null) return null;
        if (!(player.level().getEntity(orbit.id) instanceof PrimeVortexProjectile hole))
            return null;
        float height = player.getBbHeight() * 0.5F;
        Vec3 offset = hole.getPosition(partial).subtract(player.getPosition(partial)).subtract(0, height, 0);
        float distance = (float) offset.length() / orbit.radius;
        float capture = smooth((2.25F - distance) / 1.55F);
        float age = player.tickCount - orbit.start + partial;
        float duration = 30 + orbit.radius * 5;
        float progress = Math.min(capture, smooth(age / duration));
        float blend = smooth(age / 6) * smooth((2.25F - distance) / 0.6F);
        float release = 1 - smooth(hole.implosionAge(partial) / hole.collapse().burstTick());
        float pull = blend * release;
        if (pull <= 0) return null;
        Vec3 shift = offset.add(orbit.position(progress)).scale(pull);
        float past = Math.min(capture, smooth((age - 1.5F) / duration));
        Vec3 previous = offset.add(orbit.position(past)).scale(pull);
        float absorbed = smooth((progress - 0.58F) / 0.42F) * pull;
        return new VortexPlayerEffect(shift, previous, height, pull, absorbed);
    }

    public static void tick(AbstractClientPlayer player) {
        if (player.isInvisible() || player.isSpectator()) {
            ORBITS.remove(player);
            return;
        }
        Vec3 center = player.getBoundingBox().getCenter();
        Orbit orbit = ORBITS.get(player);
        if (orbit != null && player.level().getEntity(orbit.id) instanceof PrimeVortexProjectile hole
                && hole.position().distanceTo(center) < orbit.radius * 2.25 && hole.implosionScale(0) > 0) {
            if ((player.tickCount + player.getId()) % 5 == 0) {
                var effect = find(player, 1);
                if (effect != null && effect.absorbed < 0.8F) effect.emit(player, center);
            }
            return;
        }
        ORBITS.remove(player);
        for (var hole : player.level().getEntitiesOfClass(PrimeVortexProjectile.class, player.getBoundingBox().inflate(8))) {
            if (hole.kind() != PrimeVortexProjectile.Kind.ARM_VORTEX && hole.kind() != PrimeVortexProjectile.Kind.SPLIT_SINGULARITY)
                continue;
            if (hole.forming() || hole.implosionAge(0) > 0) continue;
            float radius = hole.renderRadius() * PrimeVortexProjectileRenderer.CORE_RATIO;
            Vec3 entry = center.subtract(hole.position());
            if (entry.length() >= radius * 2.25) continue;
            Vec3 radial = entry.subtract(DISK_NORMAL.scale(entry.dot(DISK_NORMAL)));
            if (radial.lengthSqr() < 0.001) radial = DISK_NORMAL.cross(new Vec3(0, 0, 1));
            ORBITS.put(player, new Orbit(hole.getId(), player.tickCount, radial.normalize(), radius));
            return;
        }
    }

    public void transform(PoseStack poses, double x, double y, double z) {
        transformAt(poses, shift, x, y, z);
    }

    public MultiBufferSource tint(MultiBufferSource buffers) {
        float red = 1 - absorbed;
        float green = red * (1 - pull * 0.78F);
        float blue = red * (1 - pull * 0.9F);
        return type -> new VertexConsumerWrapper(buffers.getBuffer(type)) {
            @Override
            public VertexConsumer setColor(int r, int g, int b, int a) {
                return super.setColor((int) (r * red), (int) (g * green), (int) (b * blue), a);
            }
        };
    }

    /// 复用本帧已经摆好姿态的模型，残像只绘制皮肤。
    public void drawEcho(AbstractClientPlayer player, PoseStack poses, MultiBufferSource buffers, double x, double y, double z, float partial) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer))
            return;
        float alpha = pull * (1 - absorbed) * (float) Math.min(0.18, shift.distanceTo(previous) * 0.4);
        if (alpha < 0.01F) return;
        var access = (LivingEntityRendererAccessor) renderer;
        poses.pushPose();
        try {
            transformAt(poses, previous, x, y, z);
            poses.translate(x, y, z);
            access.callSetupRotations(
                    player, poses, access.callGetBob(player, partial),
                    Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot), partial, player.getScale()
            );
            poses.scale(-1, -1, 1);
            access.callScale(player, poses, partial);
            poses.translate(0, -1.501, 0);
            var buffer = buffers.getBuffer(RenderType.entityTranslucent(renderer.getTextureLocation(player)));
            renderer.getModel().renderToBuffer(
                    poses, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (int) (alpha * 255) << 24 | 0xEF5034
            );
        } finally {
            poses.popPose();
        }
    }

    private void transformAt(PoseStack poses, Vec3 position, double x, double y, double z) {
        float scale = 1 - 0.98F * absorbed;
        Vec3 motion = shift.subtract(previous);
        poses.translate(x + position.x, y + height + position.y, z + position.z);
        float stretch = smooth((float) motion.length() / 0.65F) * pull;
        if (stretch > 0.0001F) {
            // 沿螺旋切线拉长，另外两个方向同步收窄。
            Vec3 tangent = motion.normalize();
            Quaternionf rotation = new Quaternionf().rotationTo(0, 1, 0, (float) tangent.x, (float) tangent.y, (float) tangent.z);
            float length = 1 + 1.35F * stretch;
            float width = scale / Mth.sqrt(length);
            poses.mulPose(rotation);
            poses.scale(width, scale * length, width);
            poses.mulPose(rotation.conjugate());
        } else {
            poses.scale(scale, scale, scale);
        }
        poses.mulPose(new Quaternionf().rotationXYZ((float) motion.z * 0.32F, 0, (float) -motion.x * 0.32F));
        poses.translate(-x, -y - height, -z);
    }

    private void emit(AbstractClientPlayer player, Vec3 center) {
        Vec3 pos = center.add(shift);
        Vec3 velocity = shift.subtract(previous).scale(0.35);
        player.level().addParticle(ParticleTypes.CRIT, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    private static float smooth(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private record Orbit(int id, int start, Vec3 radial, float radius) {
        Vec3 position(float progress) {
            // 外圈先缓慢绕行，越靠近黑核，半径收缩得越快。
            float angle = Mth.TWO_PI * (0.65F * progress + 0.6F * progress * progress);
            double distance = radius * 1.85 * (1 - progress * progress);
            Vec3 tangent = DISK_NORMAL.cross(radial);
            return radial.scale(distance * Mth.cos(angle)).add(tangent.scale(distance * Mth.sin(angle)));
        }
    }
}
