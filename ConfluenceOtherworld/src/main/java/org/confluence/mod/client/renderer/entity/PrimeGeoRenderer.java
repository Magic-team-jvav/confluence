package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.client.effect.ModRenderTypes;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.IdentityHashMap;
import java.util.Map;

/// 缓存跟随渲染器重建，资源重载后重新读取发光图和骨骼。
abstract class PrimeGeoRenderer<T extends Entity & GeoEntity> extends BossGeoRenderer<T> {
    private final Map<GeoBone, BoneMesh> solid = new IdentityHashMap<>();
    private final BoneMesh.GlowMask glow = BoneMesh.GlowMask.load(SkeletronPrimeBossRenderer.GLOW_TEXTURE);
    private final RenderType glowType = ModRenderTypes.entityUnshadedGlow(SkeletronPrimeBossRenderer.GLOW_TEXTURE);
    private boolean glowing;

    PrimeGeoRenderer(EntityRendererProvider.Context context, GeoModel<T> model) {
        super(context, model);
        addRenderLayer(new EntityGlowingGeoLayer<>(this, SkeletronPrimeBossRenderer.GLOW_TEXTURE, ModRenderTypes::entityUnshadedGlow));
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
        if (mesh.cubes().length != 0)
            mesh.draw(poses, buffer, light, overlay, red, green, blue, alpha);
    }
}
