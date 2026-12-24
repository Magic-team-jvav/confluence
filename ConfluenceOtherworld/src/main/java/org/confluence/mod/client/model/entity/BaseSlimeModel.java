package org.confluence.mod.client.model.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.monster.slime.BaseSlime;

/// 方块史莱姆共用五官和半透明外壳。变体和虹彩的内部由对应图层绘制。
public final class BaseSlimeModel<T extends BaseSlime> extends HierarchicalModel<T> {
    public static final ModelLayerLocation INNER_LAYER = new ModelLayerLocation(Confluence.asResource("base_slime"), "inner");
    public static final ModelLayerLocation OUTER_LAYER = new ModelLayerLocation(Confluence.asResource("base_slime"), "outer");

    private final ModelPart root;
    private final ModelPart body;
    private int tint = -1;
    private float horizontalScale = 1;
    private float verticalScale = 1;

    public BaseSlimeModel(ModelPart root, boolean withCore) {
        this.root = root;
        this.body = withCore ? root : root.getChild("face");
    }

    public static LayerDefinition createInnerBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("cube",
                CubeListBuilder.create().texOffs(0, 16)
                        .addBox(-3.0F, 17.0F, -3.0F, 6.0F, 6.0F, 6.0F),
                PartPose.ZERO);
        PartDefinition face = root.addOrReplaceChild("face", CubeListBuilder.create(), PartPose.ZERO);
        face.addOrReplaceChild("right_eye",
                CubeListBuilder.create().texOffs(32, 0)
                        .addBox(-3.25F, 18.0F, -3.5F, 2.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        face.addOrReplaceChild("left_eye",
                CubeListBuilder.create().texOffs(32, 4)
                        .addBox(1.25F, 18.0F, -3.5F, 2.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        face.addOrReplaceChild("mouth",
                CubeListBuilder.create().texOffs(32, 8)
                        .addBox(0.0F, 21.0F, -3.5F, 1.0F, 1.0F, 1.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    public static LayerDefinition createOuterBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("cube",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4.0F, 16.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /// 纵向拉伸倍率。横向使用倒数，使普通史莱姆和史莱姆王的起跳与落地形变一致。
    public static float stretch(float size, float previous, float current, float partialTick) {
        return 1 + Mth.lerp(partialTick, previous, current) / (size * 0.5F + 1);
    }

    public void scaleBody(PoseStack poses, float size, float lastSquish, float squish, float partialTick) {
        float stretch = stretch(size, lastSquish, squish, partialTick);
        this.horizontalScale = Math.max(0.001F, size / stretch);
        this.verticalScale = Math.max(0.001F, size * stretch);
        poses.scale(horizontalScale, verticalScale, horizontalScale);
    }

    /// 史莱姆壳顶位于模型 Y = 16 像素处。挂件跟随壳顶移动，自身不随胶体拉伸。
    public void moveToTop(PoseStack poses) {
        poses.translate(0, 1, 0);
        poses.scale(1 / horizontalScale, 1 / verticalScale, 1 / horizontalScale);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.tint = entity.getTintColor();
    }

    @Override
    public void renderToBuffer(PoseStack poses, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        body.render(poses, buffer, light, overlay, red * FastColor.ARGB32.red(tint) / 255.0F,
                green * FastColor.ARGB32.green(tint) / 255.0F, blue * FastColor.ARGB32.blue(tint) / 255.0F, alpha);
    }
}
