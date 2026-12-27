package org.confluence.mod.client.handler;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.client.ModKeyBindings;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.entity.hook.AbstractHookEntity;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.item.hook.BaseHookItem;
import org.confluence.mod.mixed.ILocalPlayer;
import org.confluence.mod.network.c2s.HookThrowingPacketC2S;
import org.confluence.terra_curio.api.AccessoryMovementModifiers;
import org.confluence.terra_curio.client.handler.PlayerJumpHandler;
import org.confluence.terra_curio.network.c2s.PlayerJumpPacketC2S;

import static org.confluence.terra_curio.network.c2s.PlayerJumpPacketC2S.RESET_FALL_DISTANCE;

public final class HookThrowingHandler {
    public static void handle(LocalPlayer player) {
        if (player.hasEffect(ModEffects.SHIMMER)) return;
        if (!ILocalPlayer.of(player).confluence$isCanMove()) return;
        if (Minecraft.getInstance().isPaused()) return;
        boolean isDown = false;
        while (ModKeyBindings.HOOK.get().consumeClick()) isDown = true;
        if (isDown) HookThrowingPacketC2S.push();

        // 接管移动的坐骑会在本地预测和服务端各自计算牵引，不能再把同一份速度施加给乘客。
        if (player.isCrouching() || AccessoryMovementModifiers.getMovementTarget(player) != player) {
            return;
        }

        Input input = player.input;
        if (input.jumping || player.isPassenger()) {
            CompoundTag tag = LibUtils.getItemStackNbtIfPresent(ExtraInventory.of(player).getHook(false));
            if (tag == null) return;
            for (Tag entry : tag.getList("hooks", Tag.TAG_COMPOUND)) {
                AbstractHookEntity hook = BaseHookItem.getHookEntity(entry, player.level(), player);
                if (hook != null && hook.getHookState() == AbstractHookEntity.HookState.HOOKED) {
                    HookThrowingPacketC2S.pop(hook.getId());
                    PlayerJumpHandler.multiJump(player, 1.25F, PlayerJumpPacketC2S.JUMP_NONE);
                    return;
                }
            }
            return;
        }

        Vec3 pull = BaseHookItem.pull(player, player.getDeltaMovement(), input.leftImpulse, input.forwardImpulse);
        if (pull != null) {
            player.setDeltaMovement(pull);
            PlayerJumpHandler.reset(true);
            PacketDistributor.sendToServer(new PlayerJumpPacketC2S(RESET_FALL_DISTANCE, (float) pull.y, PlayerJumpPacketC2S.JUMP_NONE));
        }
    }
}
