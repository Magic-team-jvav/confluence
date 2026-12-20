package org.confluence.mod.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import org.confluence.mod.common.init.item.SwordItems;
import org.confluence.terra_curio.client.model.accessory.AccessoryGeoModel;
import org.confluence.terra_curio.client.renderer.accessory.AccessoryGeoRenderer;
import org.jetbrains.annotations.Nullable;

public class ClawWeaponLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ClawRenderer GLOVE = new ClawRenderer(new AccessoryGeoModel(SwordItems.BLADED_GLOVE.getId()), 0);
    private static final ClawRenderer CLAWS = new ClawRenderer(new AccessoryGeoModel(SwordItems.FETID_BAGHNAKHS.getId()), -90);

    public ClawWeaponLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        if (player.isInvisible()) return;
        renderArm(player, player.getMainArm(), getParentModel(), pose, buffers, light);
        renderArm(player, player.getMainArm().getOpposite(), getParentModel(), pose, buffers, light);
    }

    public static void renderHand(RenderArmEvent event) {
        renderArm(event.getPlayer(), event.getArm(), null, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    private static void renderArm(AbstractClientPlayer player, HumanoidArm arm, @Nullable PlayerModel<?> model, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack stack = player.getMainArm() == arm ? player.getMainHandItem() : player.getOffhandItem();
        ClawRenderer renderer;
        if (stack.is(SwordItems.BLADED_GLOVE)) renderer = GLOVE;
        else if (stack.is(SwordItems.FETID_BAGHNAKHS)) renderer = CLAWS;
        else return;
        // RenderArmEvent 在原版设置手臂姿态之前触发，先按 PlayerRenderer 的第一人称参数计算姿态。
        boolean firstPerson = model == null;
        if (firstPerson) {
            PlayerRenderer playerRenderer = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
            playerRenderer.setModelProperties(player);
            PlayerModel<AbstractClientPlayer> firstPersonModel = playerRenderer.getModel();
            firstPersonModel.attackTime = 0;
            firstPersonModel.crouching = false;
            firstPersonModel.swimAmount = 0;
            firstPersonModel.setupAnim(player, 0, 0, 0, 0, 0);
            model = firstPersonModel;
        }
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        if (firstPerson) part.xRot = 0;
        renderer.draw(arm, player.getSkin().model() == PlayerSkin.Model.SLIM, part, pose, buffers, light);
    }

    private static final class ClawRenderer extends AccessoryGeoRenderer {
        private final float wristAngle;

        private ClawRenderer(AccessoryGeoModel model, float wristAngle) {
            super(model);
            this.wristAngle = wristAngle;
        }

        private void draw(HumanoidArm arm, boolean slim, ModelPart part, PoseStack pose, MultiBufferSource buffers, int light) {
            var baked = geoModel.getBakedModel();
            if (baked == null) return;
            var bone = baked.getBone(arm == HumanoidArm.RIGHT ? "armorRightArm" : "armorLeftArm").orElse(null);
            if (bone == null) return;
            pose.pushPose();
            part.translateAndRotate(pose);
            // 手腕在肩关节下方 10 像素，窄臂的中心向内偏半个像素。
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            pose.translate(-side * (slim ? 0.5F : 1) / 16, 10.0F / 16, 0);
            pose.scale(-1, -1, 1);
            pose.scale(slim ? 0.62F : 0.78F, 0.8F, 0.78F);
            pose.mulPose(Axis.YP.rotationDegrees(side * wristAngle));
            pose.translate(-side * 6.0F / 16, -12.0F / 16, 0);
            var buffer = buffers.getBuffer(currentRenderType());
            renderCubesOfBone(pose, bone, buffer, light);
            renderChildBones(pose, bone, buffer, light);
            pose.popPose();
        }
    }
}
