package org.confluence.mod.client.handler;

import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.confluence.mod.client.ModKeyBindings;
import org.confluence.mod.common.init.armor.ModArmorBonus;
import org.confluence.terra_curio.mixed.ITCLivingEntity;

/// 水晶刺客套装的猛冲：按下按键时沿当前移动输入方向冲刺；无移动输入则朝玩家朝向冲刺。
/// 冲刺速度、冷却和风痕持续时长与分趾厚底袜保持一致。
public final class CrystalAssassinDashHandler {
    private static final int DASH_COOLDOWN_TICKS = 32;
    private static boolean keyDown = false;
    private static int cooldown = 0;

    private CrystalAssassinDashHandler() {}

    public static void handle(LocalPlayer player, Input input) {
        if (cooldown > 0) cooldown--;
        boolean down = ModKeyBindings.CRYSTAL_ASSASSIN_DASH.get().isDown();
        if (!down) {
            keyDown = false;
            return;
        }
        if (keyDown) return;
        keyDown = true;
        if (cooldown > 0 || player.isFallFlying() || !ModArmorBonus.isArmorSet(player, ModArmorBonus.CRYSTAL_ASSASSIN_SET)) return;
        double x = input.leftImpulse;
        double z = input.forwardImpulse;
        if (x == 0.0 && z == 0.0) z = 1.0;
        float rad = player.getYRot() * Mth.DEG_TO_RAD;
        float cos = Mth.cos(rad);
        float sin = Mth.sin(rad);
        double mx = x * cos + z * -sin;
        double mz = x * sin + z * cos;
        double factor = player.onGround() ? 1.5 : 1.1;
        player.setDeltaMovement(player.getDeltaMovement().add(factor * mx, 0.0, factor * mz));
        ITCLivingEntity.of(player).terra_curio$getJumpParticleState().sprintDashTicks = 3;
        cooldown = DASH_COOLDOWN_TICKS;
    }

    public static void reset() {
        keyDown = false;
        cooldown = 0;
    }
}
