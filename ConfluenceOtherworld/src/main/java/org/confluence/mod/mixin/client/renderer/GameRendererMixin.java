package org.confluence.mod.mixin.client.renderer;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.client.effect.camera.EmpressOfLightCamera;
import org.confluence.mod.client.effect.camera.SceneCamera;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.worldgen.secret_seed.TheConstant;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    Minecraft minecraft;

    @Shadow
    @Nullable
    PostChain postEffect;

    @Inject(method = "checkEntityPostEffect", at = @At("HEAD"), cancellable = true)
    private void cancelReset(Entity entity, CallbackInfo ci) {
        if ((entity == null || entity == minecraft.player) && postEffect != null && TheConstant.POST_EFFECT.toString().equals(postEffect.getName())) {
            ci.cancel();
        }
    }

    @Inject(method = "togglePostEffect", at = @At("HEAD"), cancellable = true)
    private void cancelToggle(CallbackInfo ci) {
        if (ModSecretSeeds.THE_CONSTANT.match() && postEffect != null && TheConstant.POST_EFFECT.toString().equals(postEffect.getName())) {
            ci.cancel();
        }
    }

    @ModifyArg(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;resetProjectionMatrix(Lorg/joml/Matrix4f;)V"), index = 0)
    private Matrix4f confluence$worldProjection(Matrix4f original) {
        return EmpressOfLightCamera.projection(original, false);
    }

    @ModifyExpressionValue(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;getProjectionMatrix(D)Lorg/joml/Matrix4f;", ordinal = 1))
    private Matrix4f confluence$cullingProjection(Matrix4f original) {
        return EmpressOfLightCamera.projection(original, true);
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void confluence$hideHandInScene(PoseStack poseStack, Camera camera, float partialTick, CallbackInfo ci) {
        if (SceneCamera.controlsView()) ci.cancel();
    }
}
