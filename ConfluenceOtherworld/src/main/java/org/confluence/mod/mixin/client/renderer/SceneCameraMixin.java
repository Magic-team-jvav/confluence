package org.confluence.mod.mixin.client.renderer;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.confluence.mod.client.effect.camera.SceneCamera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class SceneCameraMixin {
    @Shadow
    private boolean detached;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("RETURN"))
    private void confluence$applyScene(BlockGetter level, Entity entity, boolean detached, boolean mirror,
                                       float partialTick, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (level != minecraft.level || entity != minecraft.player) {
            SceneCamera.reset();
            return;
        }
        SceneCamera.View view = SceneCamera.update((Camera) (Object) this, partialTick);
        if (view != null) {
            this.detached = true;
            setRotation(view.yaw(), view.pitch());
            setPosition(view.position());
        }
    }
}
