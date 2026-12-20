package org.confluence.mod.mixin.client.renderer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import org.confluence.mod.client.effect.ModRenderTypes;
import org.confluence.mod.client.handler.ClientPacketHandler;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/// 1.20.1 的标识贴图来自一张共用图集，这里用 TARGET_X 作为闪耀探险家地图的专用标记类型。
@Mixin(targets = "net.minecraft.client.gui.MapRenderer$MapInstance")
public abstract class MapRenderer$MapInstanceMixin {
    @Unique
    private int confluence$id;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void saveMapId(CallbackInfo ci, @Local(argsOnly = true) int id) {
        this.confluence$id = id;
    }

    @ModifyExpressionValue(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/saveddata/maps/MapDecoration;render(I)Z", remap = false))
    private boolean confluence$skipVanillaSparklingExplorerMarker(
            boolean original,
            @Local(argsOnly = true) PoseStack poseStack,
            @Local(argsOnly = true) MultiBufferSource bufferSource,
            @Local(argsOnly = true) int packedLight,
            @Local(ordinal = 3) int k,
            @Local MapDecoration mapdecoration
    ) {
        if (mapdecoration.getType() == MapDecoration.Type.TARGET_X && ClientPacketHandler.isShimmerLakeMap(confluence$id)) {
            confluence$renderMarker(poseStack, bufferSource, mapdecoration, packedLight, k);
            return true;
        }
        return original;
    }

    @Unique
    private void confluence$renderMarker(PoseStack poseStack, MultiBufferSource bufferSource, MapDecoration decoration, int packedLight, int index) {
        poseStack.pushPose();
        poseStack.translate((float) decoration.getX() / 2.0F + 64.0F, (float) decoration.getY() / 2.0F + 64.0F, -0.02F);
        poseStack.mulPose(Axis.ZP.rotationDegrees((float) (decoration.getRot() * 360) / 16.0F));
        poseStack.scale(4.0F, 4.0F, 3.0F);
        poseStack.translate(-0.125F, 0.125F, 0.0F);
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer vertexConsumer = bufferSource.getBuffer(ModRenderTypes.MAP_DECORATION_SPARKLING_EXPLORER);
        float z = (float) index * -0.001F;
        vertexConsumer.vertex(matrix, -1.0F, 1.0F, z).color(255, 255, 255, 255).uv(0.0F, 0.0F).uv2(packedLight).endVertex();
        vertexConsumer.vertex(matrix, 1.0F, 1.0F, z).color(255, 255, 255, 255).uv(1.0F, 0.0F).uv2(packedLight).endVertex();
        vertexConsumer.vertex(matrix, 1.0F, -1.0F, z).color(255, 255, 255, 255).uv(1.0F, 1.0F).uv2(packedLight).endVertex();
        vertexConsumer.vertex(matrix, -1.0F, -1.0F, z).color(255, 255, 255, 255).uv(0.0F, 1.0F).uv2(packedLight).endVertex();
        poseStack.popPose();
    }
}
