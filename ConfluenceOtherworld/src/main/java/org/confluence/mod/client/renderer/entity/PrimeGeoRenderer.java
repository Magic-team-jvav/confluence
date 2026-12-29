package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.mesdag.particlestorm.data.molang.MolangExp;
import org.mesdag.particlestorm.particle.MolangParticleEngine;
import org.mesdag.particlestorm.particle.ParticleEmitter;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.model.GeoModel;

import java.util.*;

/// 缓存跟随渲染器重建，资源重载后重新读取发光图和骨骼。
abstract class PrimeGeoRenderer<T extends Entity & GeoEntity> extends BossGeoRenderer<T> {
    private final Map<GeoBone, BoneMesh> solid = new IdentityHashMap<>();
    private final BoneMesh.GlowMask glow = BoneMesh.GlowMask.load(SkeletronPrimeBossRenderer.GLOW_TEXTURE);
    private final RenderType glowType = ModRenderTypes.entityUnshadedGlow(SkeletronPrimeBossRenderer.GLOW_TEXTURE);
    private boolean glowing;
    private final List<Part> parts = new ArrayList<>();
    private final Set<Entity> dispersed = Collections.newSetFromMap(new WeakHashMap<>());
    private boolean capturing;

    PrimeGeoRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
        addRenderLayer(new EntityGlowingGeoLayer<>(this, SkeletronPrimeBossRenderer.GLOW_TEXTURE, ModRenderTypes::entityUnshadedGlow));
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        SkeletronPrime boss = entity instanceof SkeletronPrime head ? head : ((SkeletronPrimeArm) entity).getOwner();
        if (boss == null || !boss.isTransitioning()) {
            dispersed.remove(entity);
            super.render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }

        // 记录各骨骼本帧的最终姿态，等基础层与发光层提交后再切换缓冲区。
        capturing = true;
        try {
            super.render(entity, yaw, partialTick, pose, buffers, light);
            if (!parts.isEmpty()) {
                drawTransition(entity, boss, partialTick, pose.last().pose(), buffers);
            }
        } finally {
            capturing = false;
            parts.clear();
        }
    }

    @Override
    public void renderRecursively(PoseStack poses, T entity, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        boolean previous = glowing;
        glowing = type == glowType;
        try {
            super.renderRecursively(poses, entity, bone, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha);
        } finally {
            glowing = previous;
        }
    }

    @Override
    public void renderCubesOfBone(PoseStack poses, GeoBone bone, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        if (bone.isHidden() || bone.getCubes().isEmpty()) return;
        Map<GeoBone, BoneMesh> cache = glowing ? glow.bones() : solid;
        BoneMesh mesh = cache.get(bone);
        if (mesh == null) {
            mesh = BoneMesh.bake(bone, glowing ? glow : null);
            cache.put(bone, mesh);
        }
        if (capturing && !glowing && mesh.cubes().length != 0) {
            parts.add(new Part(mesh, new Matrix4f(poses.last().pose())));
        }
        if (mesh.cubes().length != 0)
            mesh.draw(poses, buffer, light, overlay, red, green, blue, alpha);
    }

    private void drawTransition(T entity, SkeletronPrime boss, float frame, Matrix4f root, MultiBufferSource buffers) {
        float t = boss.transitionProgress(frame);
        Vec3 origin = entity.getPosition(frame);
        Vec3 offset = boss.getPosition(frame).add(0, boss.getBbHeight() * 0.5, 0).subtract(origin);
        Vector3f center = root.transformPosition(offset.toVector3f());
        float radius = boss.transitionRadius() * Math.min(1, t / 0.45F);
        float heat = Math.max(0, (t - 0.5F) * 8);
        int rgb = channel(heat) << 16 | channel(heat - 1) << 8 | channel(heat - 2);
        float burst = Math.max(0, (t - 0.84F) / 0.16F);
        float opacity = 1 - burst * burst;
        VertexConsumer buffer = buffers.getBuffer(ModRenderTypes.TRANSLUCENT_LASER);
        Matrix4f inverse = t >= 0.9F && dispersed.add(entity) ? new Matrix4f(root).invert() : null;
        int count = 0;
        for (Part part : parts) {
            count += part.mesh.cubes().length;
        }
        int emitters = Math.min(count, entity == boss ? 16 : 6);
        int index = 0;
        Vector3f pivot = new Vector3f();
        Vector3f delta = new Vector3f();
        for (Part part : parts) {
            part.mesh.transform(part.pose);
            for (GeoCube cube : part.mesh.cubes()) {
                pivot.zero();
                int vertices = 0;
                for (GeoQuad face : cube.quads()) {
                    for (GeoVertex vertex : face.vertices()) {
                        pivot.add(vertex.position());
                        vertices++;
                    }
                }
                pivot.div((float) vertices);
                // 每个方块围绕自己的中心膨胀，白热后沿径向分离，原模型保持不动。
                float variation = (index * 37 % 101) / 100.0F;
                float scale = 1.002F + heat * (0.06F + variation * 0.055F);
                delta.set(pivot).sub(center);
                if (delta.lengthSquared() > 1.0E-6F) {
                    delta.normalize(burst * (0.7F + variation * 1.6F) * boss.getScale());
                }
                for (GeoQuad face : cube.quads()) {
                    for (GeoVertex vertex : face.vertices()) {
                        Vector3f p = vertex.position();
                        float coverage = t >= 0.45F ? 1 : Mth.clamp((radius - p.distance(center)) * 2, 0.0F, 1.0F);
                        int color = channel(coverage * opacity) << 24 | rgb;
                        float x = pivot.x + (p.x - pivot.x) * scale + delta.x;
                        float y = pivot.y + (p.y - pivot.y) * scale + delta.y;
                        float z = pivot.z + (p.z - pivot.z) * scale + delta.z;
                        buffer.vertex(x, y, z).color(color).endVertex();
                    }
                }
                if (inverse != null && index * emitters / count != (index + 1) * emitters / count) {
                    Vector3f local = inverse.transformPosition(pivot.add(delta));
                    MolangParticleEngine.INSTANCE.addEmitter(new ParticleEmitter(
                            entity.level(), origin.add(local.x, local.y, local.z),
                            Confluence.asResource("skeletron_prime_transition_burst"),
                            new MolangExp("variable.radius", 0.3F * boss.getScale())
                    ));
                }
                index++;
            }
        }
    }

    private static int channel(float value) {
        return (int) (Mth.clamp(value, 0.0F, 1.0F) * 255);
    }

    private record Part(BoneMesh mesh, Matrix4f pose) {}
}
