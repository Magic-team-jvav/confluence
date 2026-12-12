package org.confluence.mod.mixin.client.gui;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.confluence.mod.mixed.IDeathScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin extends Screen implements IDeathScreen {
    @Shadow
    private int delayTicker;
    @Shadow
    @Final
    private boolean hardcore;
    @Shadow
    private Component deathScore;

    @Shadow
    protected abstract void exitToTitleScreen();

    @Unique
    private Button confluence$respawnButton;
    @Unique
    private int confluence$respawnWaitTime;

    protected DeathScreenMixin(Component pTitle) {
        super(pTitle);
    }

    @Override
    public void confluence$setDelayTicker(int ticker) {
        this.delayTicker = ticker;
    }

    @Override
    public void confluence$setRespawnWaitTime(int time) {
        this.confluence$respawnWaitTime = time;
        if (confluence$respawnButton != null) confluence$respawnButton.active = time <= delayTicker;
    }

    @Override
    public void confluence$setDropsMoney(MutableComponent prefix) {
        this.deathScore = prefix.append(", ").append(deathScore);
    }

    @Inject(method = "render", at = @At("HEAD"))
    public void render(CallbackInfo ci, @Local(argsOnly = true) GuiGraphics guiGraphics) {
        int remaining = confluence$respawnWaitTime - delayTicker;
        if (remaining > 0) {
            Component countdown = Component.translatable("info.confluence.respawn_time", Math.ceilDiv(remaining, 20)).withStyle(ChatFormatting.GRAY);
            guiGraphics.drawCenteredString(font, countdown, width / 2, 120, 16777215);
        }
    }

    @ModifyExpressionValue(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/DeathScreen;addRenderableWidget(Lnet/minecraft/client/gui/components/events/GuiEventListener;)Lnet/minecraft/client/gui/components/events/GuiEventListener;", ordinal = 0))
    private GuiEventListener captureRespawnButton(GuiEventListener original) {
        if (!hardcore && original instanceof Button button) {
            this.confluence$respawnButton = button;
        }
        return original;
    }

    // 原版会在初始化和第 20 刻重置按钮，按服务端下发的等待时间恢复复活按钮状态。
    @Inject(method = {"init", "tick"}, at = @At("TAIL"))
    private void updateRespawnButton(CallbackInfo ci) {
        if (confluence$respawnButton != null)
            confluence$respawnButton.active = delayTicker >= confluence$respawnWaitTime;
    }

    @Inject(method = "handleExitToTitleScreen", at = @At("HEAD"), cancellable = true)
    private void confirmExit(CallbackInfo ci) {
        if (delayTicker < confluence$respawnWaitTime) {
            exitToTitleScreen();
            ci.cancel();
        }
    }
}
