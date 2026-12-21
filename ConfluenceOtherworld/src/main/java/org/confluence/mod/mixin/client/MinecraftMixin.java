package org.confluence.mod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.server.WorldStem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import org.confluence.mod.api.summon.OwnedSummon;
import org.confluence.mod.client.ModClientConfigs;
import org.confluence.mod.client.effect.GlowingHelper;
import org.confluence.mod.client.handler.soulcerer.ClientSoulHandler;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.mixed.ILevelLoadingScreen;
import org.confluence.mod.mixed.IWorldOptions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.List;

import static org.confluence.mod.client.ModKeyBindings.SHOW_DETAIL_SPECULAR;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Unique
    private static @Nullable String confluence$currentTitle;

    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    @Nullable
    public Screen screen;

    /// 数字键完成快捷栏选择后尝试使用前三格中的法器。
    @Inject(method = "handleKeybinds", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Inventory;selected:I", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void confluence$useQuickSoulArtifact(CallbackInfo ci) {
        ClientSoulHandler.useQuickSoulArtifact();
    }

    @Inject(method = "doWorldLoad", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private void setSecretFlag(CallbackInfo ci, @Local(argsOnly = true) WorldStem worldStem, @Local LevelLoadingScreen screen) {
        IWorldOptions options = IWorldOptions.of(worldStem.worldData().worldGenOptions());
        long flag = ModSecretSeeds.fixWorldOptions(options.confluence$getSecretFlag(), options.confluence$getVersion());
        ILevelLoadingScreen.of(screen).confluence$setSecretFlag(flag);
    }

    @Inject(method = "shouldEntityAppearGlowing", at = @At(value = "HEAD"), cancellable = true)
    public void changeGlowOutline(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (player == null) return;
        if (entity instanceof BaseNPC npc && npc.showsRescueOutline(player)) {
            cir.setReturnValue(true);
            return;
        }
        if (entity instanceof OwnedSummon) return;
        GlowingHelper helper = GlowingHelper.INSTANCE;
        // 狩猎药水
        if (player.hasEffect(ModEffects.HUNTER)) {
            // 自定义类别 中立生物不计入其中
            for (Class<? extends Entity> n : helper.hunterCatalog) {
                if (n.isAssignableFrom(entity.getClass())) {
                    if (SHOW_DETAIL_SPECULAR.get().isDown()) {
                        cir.setReturnValue(true);
                        return;
                    }
                    cir.setReturnValue(helper.colorMap.get(n).alwaysShow());
                    return;
                }
            }
            // 敌人
            if (entity instanceof Enemy) {
                cir.setReturnValue(true);
                return;
            }
            // 中立生物
            if (entity instanceof NeutralMob) {
                if (SHOW_DETAIL_SPECULAR.get().isDown()) {
                    cir.setReturnValue(true);
                    return;
                }
                if (helper.alwaysShowNeutral) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }

        // 危险感知药水
        if (player.hasEffect(ModEffects.DANGER_SENSE)) {
            for (Class<? extends Entity> n : helper.dangerCatalog) {
                if (n.isAssignableFrom(entity.getClass())) {
                    if (SHOW_DETAIL_SPECULAR.get().isDown()) {
                        cir.setReturnValue(true);
                        return;
                    }
                    cir.setReturnValue(helper.colorMap.get(n).alwaysShow());
                    return;
                }
            }
        }
    }

    @WrapOperation(method = "createTitle", at = @At(value = "INVOKE", target = "Ljava/lang/StringBuilder;toString()Ljava/lang/String;"))
    private String customTitle(StringBuilder instance, Operation<String> original) {
        if (ModClientConfigs.CUSTOM_TITLE != null && confluence$currentTitle == null && screen instanceof TitleScreen) {
            List<? extends String> customTitle = ModClientConfigs.CUSTOM_TITLE.get();
            confluence$currentTitle = customTitle.isEmpty()
                    ? I18n.get("title.confluence.window." + (int) (Math.random() * 71))
                    : customTitle.get((int) (Math.random() * customTitle.size()));
        }
        if (confluence$currentTitle != null) {
            instance.append(" #").append(confluence$currentTitle);
        }
        return original.call(instance);
    }
}
