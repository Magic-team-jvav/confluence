package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.confluence.mod.client.model.entity.CreatureModel;
import org.confluence.mod.common.entity.monster.WindyBalloon;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.init.entity.MonsterEntities;

public final class WindyBalloonRenderer extends GeoNormalRenderer<WindyBalloon> {
    public WindyBalloonRenderer(EntityRendererProvider.Context context) {
        super(context, new CreatureModel<>(MonsterEntities.WINDY_BALLOON.getId()), false, 1.0F, 0.0F);
    }

    @Override
    public void render(WindyBalloon entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        super.render(entity, yaw, partialTick, poseStack, buffers, packedLight);
        if (entity.isInvisible()) return;
        // 两条交叉的窄面从气球结延伸到吊挂物顶部。
        var rope = buffers.getBuffer(RenderType.leash());
        var pose = poseStack.last().pose();
        for (int i = 0; i < 2; i++) {
            float x = i == 0 ? 0.015625F : 0;
            float z = i == 0 ? 0 : 0.015625F;
            rope.addVertex(pose, -x, 0, -z).setColor(161, 132, 94, 255).setLight(packedLight);
            rope.addVertex(pose, x, 0, z).setColor(161, 132, 94, 255).setLight(packedLight);
            rope.addVertex(pose, -x, -0.55F, -z).setColor(161, 132, 94, 255).setLight(packedLight);
            rope.addVertex(pose, x, -0.55F, z).setColor(161, 132, 94, 255).setLight(packedLight);
        }
        if (entity.cargo() == WindyBalloon.Cargo.SLIME) return;
        var block = entity.cargo() == WindyBalloon.Cargo.CHEST ? Blocks.CHEST : FunctionalBlocks.NORMAL_BOULDER.get();
        poseStack.pushPose();
        poseStack.translate(-0.5, -1.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        poseStack.popPose();
    }
}
