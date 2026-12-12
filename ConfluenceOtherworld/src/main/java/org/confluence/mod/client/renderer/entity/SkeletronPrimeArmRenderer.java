package org.confluence.mod.client.renderer.entity;

import PortLib.extensions.java.util.List.PortListExtension;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.model.entity.ExplicitGeoModel;
import org.confluence.mod.common.entity.boss.SkeletronPrime;
import org.confluence.mod.common.entity.boss.SkeletronPrimeArm;
import org.joml.Quaternionf;
import software.bernie.geckolib.cache.object.GeoBone;

import static org.confluence.mod.common.entity.boss.SkeletronPrimeArmPose.*;

/// 内臂、外臂和武器头分别悬浮，武器头单独转向。
public class SkeletronPrimeArmRenderer extends PrimeGeoRenderer<SkeletronPrimeArm> {
    private static final ResourceLocation LOWER_ARM = Confluence.asResource("geo/entity/boss/skeletron_prime_arm_down.geo.json");
    private static final ResourceLocation UPPER_ARM = Confluence.asResource("geo/entity/boss/skeletron_prime_arm_up.geo.json");
    private static final ResourceLocation LASER_HEAD = Confluence.asResource("geo/entity/boss/skeletron_prime_weapon_laser.geo.json");
    private static final ResourceLocation SAW_HEAD = Confluence.asResource("geo/entity/boss/skeletron_prime_weapon_saw.geo.json");
    private static final ResourceLocation VORTEX_HEAD = Confluence.asResource("geo/entity/boss/skeletron_prime_weapon_vortex.geo.json");
    private static final ResourceLocation CANNON_HEAD = Confluence.asResource("geo/entity/boss/skeletron_prime_weapon_cannon.geo.json");

    // 只在一次实体绘制内共享，发光层复用底层解出的关节和腕部位置。
    private Frame framePose;

    public SkeletronPrimeArmRenderer(EntityRendererProvider.Context context) {
        super(context, new ExplicitGeoModel<>(LOWER_ARM, SkeletronPrimeBossRenderer.texture(null), null) {
            @Override
            public ResourceLocation getTextureResource(SkeletronPrimeArm arm) {
                return SkeletronPrimeBossRenderer.texture(arm.getOwner());
            }
        });
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(SkeletronPrimeArm arm, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        framePose = null;
        try {
            super.render(arm, yaw, partialTick, pose, buffers, light);
        } finally {
            framePose = null;
        }
    }

    @Override
    public RenderType getRenderType(SkeletronPrimeArm arm, ResourceLocation texture, MultiBufferSource buffers, float partialTick) {
        return ModRenderTypes.entityNoShadeCull(texture);
    }

    @Override
    public int getPackedOverlay(SkeletronPrimeArm arm, float u, float partialTick) {
        return OverlayTexture.NO_OVERLAY;
    }

    @Override
    public void renderRecursively(PoseStack pose, SkeletronPrimeArm arm, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if (!bone.getName().equals("arm_down")) {
            super.renderRecursively(pose, arm, bone, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha);
            return;
        }

        SkeletronPrime owner = arm.getOwner();
        float scale = owner == null ? arm.getScale() : owner.getScale();
        if (owner == null) {
            Vec3 hand = new Vec3(0, arm.getBbHeight() * 0.5 / scale, 0);
            drawWeapon(pose, arm, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha, hand, weaponFacing(arm.aimDirection(partialTick)));
            return;
        }
        if (framePose == null) {
            Vec3 center = owner.getPosition(partialTick).subtract(arm.getPosition(partialTick))
                    .add(0, owner.getBbHeight() * 0.5, 0).scale(1.0 / scale);
            float yaw = Mth.rotLerp(partialTick, owner.yBodyRotO, owner.yBodyRot);
            framePose = arm.renderFrame(center, yaw, partialTick);
        }
        Frame points = framePose;
        // 姿态坐标相对手臂实体原点。把每一段的中点还原到世界空间，再插值天空光和方块光。
        Vec3 origin = arm.getPosition(partialTick);
        int upperLight = reRender ? light : sampleLight(arm, origin.add(points.shoulder().lerp(points.elbow(), 0.5).scale(scale)));
        int lowerLight = reRender ? light : sampleLight(arm, origin.add(points.wrist().lerp(points.lowerStart(), 0.5).scale(scale)));
        for (GeoBone upper : getGeoModel().getBakedModel(UPPER_ARM).topLevelBones()) {
            drawSegment(pose, arm, upper, type, buffers, buffer, reRender, partialTick, upperLight, overlay, red, green, blue, alpha,
                    UPPER_INNER, points.shoulder(), points.upperRotation());
        }
        drawSegment(pose, arm, bone, type, buffers, buffer, reRender, partialTick, lowerLight, overlay, red, green, blue, alpha,
                LOWER_HAND, points.wrist(), points.lowerRotation());
        WeaponPose weapon = points.weapon();
        drawWeapon(pose, arm, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha,
                weapon.center(), weapon.orientation());
    }

    /// 各零件在世界坐标系内独立旋转。
    @Override
    protected void applyRotations(SkeletronPrimeArm arm, PoseStack pose, float age, float yaw, float partialTick) {}

    private int sampleLight(SkeletronPrimeArm arm, Vec3 position) {
        return EntityLightSampler.sample(position, pos -> getBlockLightLevel(arm, pos), pos -> getSkyLightLevel(arm, pos));
    }

    private void drawWeapon(PoseStack pose, SkeletronPrimeArm arm, RenderType type, MultiBufferSource buffers,
                            VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha,
                            Vec3 center, Quaternionf orientation) {
        if (!reRender) {
            float scale = arm.getOwner() == null ? arm.getScale() : arm.getOwner().getScale();
            light = sampleLight(arm, arm.getPosition(partialTick).add(center.scale(scale)));
        }
        ResourceLocation model = switch (arm.getArmType()) {
            case SkeletronPrimeArm.SAW -> SAW_HEAD;
            case SkeletronPrimeArm.VICE -> VORTEX_HEAD;
            case SkeletronPrimeArm.CANNON -> CANNON_HEAD;
            default -> LASER_HEAD;
        };
        GeoBone weapon = PortListExtension.getFirst(getGeoModel().getBakedModel(model).topLevelBones());
        pose.pushPose();
        pose.translate(center.x, center.y, center.z);
        pose.mulPose(orientation);
        pose.translate(0, 0, WEAPON_MODEL_BACK_OFFSET);
        super.renderRecursively(pose, arm, weapon, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }

    private void drawSegment(PoseStack pose, SkeletronPrimeArm arm, GeoBone bone, RenderType type, MultiBufferSource buffers,
                             VertexConsumer buffer, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha,
                             Vec3 modelStart, Vec3 start, Quaternionf rotation) {
        pose.pushPose();
        pose.translate(start.x, start.y, start.z);
        pose.mulPose(rotation);
        pose.translate(-modelStart.x, -modelStart.y, -modelStart.z);
        super.renderRecursively(pose, arm, bone, type, buffers, buffer, reRender, partialTick, light, overlay, red, green, blue, alpha);
        pose.popPose();
    }
}
