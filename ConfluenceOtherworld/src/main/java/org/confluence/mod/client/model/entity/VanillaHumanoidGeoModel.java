package org.confluence.mod.client.model.entity;

import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import org.confluence.mod.common.entity.monster.ArmoredBones;
import org.confluence.mod.common.item.gun.PirateWeaponItem;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.util.RenderUtils;

/// 给普通双足怪物复用原版人形模型的基础肢体动画。
/// 只有名称以约定前缀开头的骨骼会接收原版旋转，附加装饰骨骼保持资源里写好的姿态。
public class VanillaHumanoidGeoModel<T extends Mob & GeoEntity> extends GeoNormalModel<T> {
    private static final String HEAD = "Vhead";
    private static final String LEFT_ARM = "Vleft_arm";
    private static final String RIGHT_ARM = "Vright_arm";
    private static final String LEFT_LEG = "Vleft_leg";
    private static final String RIGHT_LEG = "Vright_leg";

    /// 长衣摆随步幅向后让开，给迈步的双腿留出空间。
    private static final float COAT_WALK_SWING = 0.45F;
    private final HumanoidModel<T> vanillaModel;
    private final @Nullable ResourceLocation explicitModel;
    private final @Nullable ResourceLocation explicitTexture;

    protected enum Posture {HUMANOID, ZOMBIE, SKELETON}

    private enum Bones {PREFIXED, ARMOR, STANDALONE, RANGED}

    private final Bones bones;
    private final Posture posture;
    private final boolean walks;

    public VanillaHumanoidGeoModel(EntityRendererProvider.Context context, ResourceLocation path) {
        this(context, path, Posture.HUMANOID);
    }

    protected VanillaHumanoidGeoModel(EntityRendererProvider.Context context, ResourceLocation path, Posture posture) {
        this(context, path, null, Bones.PREFIXED, posture, true);
    }

    protected VanillaHumanoidGeoModel(EntityRendererProvider.Context context, ResourceLocation model, ResourceLocation texture, boolean walks) {
        this(context, model, texture, Bones.ARMOR, Posture.HUMANOID, walks);
    }

    private VanillaHumanoidGeoModel(EntityRendererProvider.Context context, ResourceLocation path, @Nullable ResourceLocation texture,
                                    Bones bones, Posture posture, boolean walks) {
        super(path, false);
        vanillaModel = new HumanoidModel<>(context.bakeLayer(posture == Posture.SKELETON ? ModelLayers.SKELETON : ModelLayers.PLAYER));
        explicitModel = texture == null ? null : path;
        explicitTexture = texture;
        this.bones = bones;
        this.posture = posture;
        this.walks = walks;
    }

    public static <T extends Mob & GeoEntity> VanillaHumanoidGeoModel<T> armor(EntityRendererProvider.Context context, ResourceLocation model, ResourceLocation texture, boolean walks) {
        return new VanillaHumanoidGeoModel<>(context, model, texture, walks);
    }

    public static <T extends Mob & GeoEntity> VanillaHumanoidGeoModel<T> standalone(EntityRendererProvider.Context context, ResourceLocation model, ResourceLocation texture) {
        return new VanillaHumanoidGeoModel<>(context, model, texture, Bones.STANDALONE, Posture.HUMANOID, true);
    }

    /// 远程单位保留模型自带的移动和飞行动画，瞄准时由原版人形模型驱动双臂。
    public static <T extends Mob & GeoEntity> VanillaHumanoidGeoModel<T> ranged(EntityRendererProvider.Context context, ResourceLocation id) {
        return new VanillaHumanoidGeoModel<>(context, id, null, Bones.RANGED, Posture.HUMANOID, true);
    }

    public static <T extends Mob & GeoEntity> VanillaHumanoidGeoModel<T> skeleton(EntityRendererProvider.Context context, ResourceLocation id) {
        return new VanillaHumanoidGeoModel<>(context, id, Posture.SKELETON);
    }

    public static <T extends Mob & GeoEntity> VanillaHumanoidGeoModel<T> zombie(EntityRendererProvider.Context context, ResourceLocation id) {
        return new VanillaHumanoidGeoModel<>(context, id.withPrefix("geo/entity/").withSuffix(".geo.json"),
                EntityTexturePaths.resolve(id.withPrefix("textures/entity/").withSuffix(".png")), Bones.STANDALONE, Posture.ZOMBIE, true);
    }

    @Override
    public ResourceLocation getModelResource(T entity) {
        return explicitModel == null ? super.getModelResource(entity) : explicitModel;
    }

    @Override
    public ResourceLocation getTextureResource(T entity) {
        if (bones == Bones.RANGED)
            return path.withPath("textures/entity/monster/" + path.getPath() + ".png");
        return explicitTexture == null ? super.getTextureResource(entity) : explicitTexture;
    }

    @Override
    public @Nullable ResourceLocation getAnimationResource(T entity) {
        return explicitModel == null ? super.getAnimationResource(entity) : null;
    }

    @Override
    public void setCustomAnimations(T entity, long instanceId, AnimationState<T> state) {
        float partialTick = state.getPartialTick();
        prepareModel(entity, partialTick);
        EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
        float limbSwing = walks ? state.getLimbSwing() : 0.0F;
        float limbSwingAmount = walks ? state.getLimbSwingAmount() : 0.0F;
        vanillaModel.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
        if (walks && posture != Posture.ZOMBIE) prepareBowPose(vanillaModel, entity);
        // GeckoLib 的模型数据已转换到骨骼坐标。原版模型需要原始角度，matchModelPartRot 会在输出时转换。
        vanillaModel.setupAnim(entity, limbSwing, limbSwingAmount, entity.tickCount + partialTick, -look.netHeadYaw(), -look.headPitch());
        if (posture == Posture.ZOMBIE) {
            AnimationUtils.animateZombieArms(vanillaModel.leftArm, vanillaModel.rightArm, entity.isAggressive() || entity.isSprinting(), vanillaModel.attackTime, entity.tickCount + partialTick);
        }
        if (posture == Posture.SKELETON && (entity.isAggressive() || vanillaModel.attackTime > 0) && !(entity.getUseItem().getItem() instanceof BowItem) && !(entity.getMainHandItem().getItem() instanceof BowItem)) {
            float swing = Mth.sin(vanillaModel.attackTime * Mth.PI);
            float recovery = Mth.sin((1 - (1 - vanillaModel.attackTime) * (1 - vanillaModel.attackTime)) * Mth.PI);
            vanillaModel.rightArm.zRot = 0;
            vanillaModel.leftArm.zRot = 0;
            vanillaModel.rightArm.yRot = -(0.1F - swing * 0.6F);
            vanillaModel.leftArm.yRot = 0.1F - swing * 0.6F;
            vanillaModel.rightArm.xRot = -Mth.HALF_PI - swing * 1.2F + recovery * 0.4F;
            vanillaModel.leftArm.xRot = vanillaModel.rightArm.xRot;
            AnimationUtils.bobArms(vanillaModel.rightArm, vanillaModel.leftArm, entity.tickCount + partialTick);
        }
        copyRegisteredBones(entity, partialTick);
    }

    private void prepareModel(T entity, float partialTick) {
        vanillaModel.attackTime = walks ? entity.getAttackAnim(partialTick) : 0.0F;
        vanillaModel.riding = entity.isPassenger();
        vanillaModel.young = entity.isBaby();
        vanillaModel.crouching = entity.isCrouching();
        vanillaModel.leftArmPose = HumanoidModel.ArmPose.EMPTY;
        vanillaModel.rightArmPose = HumanoidModel.ArmPose.EMPTY;
    }

    private void copyRegisteredBones(T entity, float partialTick) {
        for (CoreGeoBone bone : getAnimationProcessor().getRegisteredBones()) {
            if (bones == Bones.STANDALONE && bone.getName().equals("CoatTail")) {
                float stride = Math.abs(vanillaModel.rightLeg.xRot - vanillaModel.leftLeg.xRot) * 0.5F;
                bone.setRotX(-stride * COAT_WALK_SWING);
                continue;
            }
            if (bones == Bones.RANGED) {
                switch (bone.getName()) {
                    case "arms" -> bone.setHidden(true);
                    case "head", "Head" -> RenderUtils.matchModelPartRot(vanillaModel.head, bone);
                    case "RightArm", "LeftArm" -> {
                        bone.setHidden(false);
                        if (vanillaModel.rightArmPose.isTwoHanded() || vanillaModel.leftArmPose.isTwoHanded()) {
                            RenderUtils.matchModelPartRot(bone.getName().equals("RightArm") ? vanillaModel.rightArm : vanillaModel.leftArm, bone);
                        }
                    }
                }
                continue;
            }
            if (entity instanceof ArmoredBones skeleton && skeleton.carriesFlail() && bone.getName().equals("RightArm")) {
                bone.setRotX(skeleton.flailArmAngle(partialTick));
                bone.setRotY(0);
                bone.setRotZ(0);
                continue;
            }
            ModelPart source = sourcePart(bone.getName());
            if (source != null) {
                RenderUtils.matchModelPartRot(source, bone);
            }
        }
    }

    private ModelPart sourcePart(String name) {
        if (bones == Bones.STANDALONE) {
            return switch (name) {
                case "Head", "Vhead" -> vanillaModel.head;
                case "Body", "Body3" -> vanillaModel.body;
                case "LeftArm", "Left Arm", "Vleft_arm" -> vanillaModel.leftArm;
                case "RightArm", "Right Arm", "Vright_arm" -> vanillaModel.rightArm;
                case "LeftLeg", "Left Leg", "Vleft_leg" -> vanillaModel.leftLeg;
                case "RightLeg", "Right Leg", "RightBoot", "Vright_leg" -> vanillaModel.rightLeg;
                default -> null;
            };
        }
        if (bones == Bones.ARMOR) {
            if (name.startsWith("Head")) return vanillaModel.head;
            if (name.startsWith("Body") || name.equals("Belt")) return vanillaModel.body;
            if (name.startsWith("LeftArm")) return vanillaModel.leftArm;
            if (name.startsWith("RightArm")) return vanillaModel.rightArm;
            if (name.startsWith("LeftLeg") || name.equals("LeftBoot")) return vanillaModel.leftLeg;
            if (name.startsWith("RightLeg") || name.equals("RightBoot"))
                return vanillaModel.rightLeg;
            return null;
        }
        if (name.startsWith(HEAD)) return vanillaModel.head;
        if (name.startsWith(LEFT_ARM)) return vanillaModel.leftArm;
        if (name.startsWith(RIGHT_ARM)) return vanillaModel.rightArm;
        if (name.startsWith(LEFT_LEG)) return vanillaModel.leftLeg;
        if (name.startsWith(RIGHT_LEG)) return vanillaModel.rightLeg;
        return null;
    }

    private static <T extends Mob> void prepareBowPose(HumanoidModel<T> model, T entity) {
        boolean aiming = entity.isAggressive();
        if (aiming && (entity.getMainHandItem().getItem() instanceof CrossbowItem
                || entity.getMainHandItem().getItem() instanceof PirateWeaponItem)) {
            HumanoidModel.ArmPose pose = entity.isUsingItem() ? HumanoidModel.ArmPose.CROSSBOW_CHARGE : HumanoidModel.ArmPose.CROSSBOW_HOLD;
            if (entity.getMainArm() == HumanoidArm.RIGHT) model.rightArmPose = pose;
            else model.leftArmPose = pose;
            return;
        }
        if (!(entity.getUseItem().getItem() instanceof BowItem)) return;
        HumanoidArm arm = entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
        if (arm == HumanoidArm.RIGHT) model.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
        else model.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
    }

}
