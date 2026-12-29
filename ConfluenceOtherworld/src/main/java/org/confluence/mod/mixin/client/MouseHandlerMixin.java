package org.confluence.mod.mixin.client;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.confluence.mod.client.effect.camera.EmpressOfLightCamera;
import org.confluence.mod.client.gui.AskForSoftcoreScreen;
import org.confluence.mod.mixed.ILocalPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapWithCondition(method = "onMove", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;turnPlayer()V"))
    private boolean canTurn(MouseHandler instance) {
        if (minecraft.player != null) {
            return ILocalPlayer.of(minecraft.player).confluence$isCanMove();
        }
        return true;
    }

    @WrapWithCondition(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private boolean confluence$aimOnPlane(LocalPlayer player, double dx, double dy) {
        return !EmpressOfLightCamera.aim(player, dx, dy);
    }

    @WrapWithCondition(method = "onPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;grabMouse()V"))
    private boolean cancelGrab(MouseHandler instance) {
        return !AskForSoftcoreScreen.isAskForSoftcoreScreen();
    }
}
