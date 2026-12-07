package org.confluence.mod.common.attachment;

import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModEffects;
import org.jetbrains.annotations.Nullable;

/** 秘药计时随玩家存档保存；仅向客户端同步石化开关，不跨死亡保留状态。 */
public final class LihzahrdElixirState implements INBTSerializable<CompoundTag> {
    private static final ResourceLocation MODIFIER = Confluence.asResource("temple_rock_petrification");
    private boolean petrified;
    private int petrificationTicks;
    private boolean modifiersApplied;
    private int photosynthesisTicks;

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("photosynthesisTicks", photosynthesisTicks);
        tag.putBoolean("petrified", petrified);
        tag.putInt("petrificationTicks", petrificationTicks);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        photosynthesisTicks = Mth.clamp(tag.getInt("photosynthesisTicks"), 0, 1501);
        petrified = tag.getBoolean("petrified");
        petrificationTicks = petrified ? Mth.clamp(tag.getInt("petrificationTicks"), 0, 60) : 0;
        // 移速等属性使用瞬态修饰符，不在玩家属性存档内；重进后首次 tick 必须重新应用。
        modifiersApplied = false;
    }

    /** 连续高倍率超过 75 秒才触发；世界日照被冻结也仍按玩家实际经历的服务端 tick 计时。 */
    public void tickPhotosynthesis(ServerPlayer player, float multiplier) {
        if (multiplier < 1.247F) {
            photosynthesisTicks = 0;
            return;
        }
        boolean startedBurning = photosynthesisTicks == 1500;
        // 饱和计数避免长期锁定正午时溢出；1500 tick 恰好 75 秒，还不满足「大于」。
        photosynthesisTicks = Math.min(photosynthesisTicks + 1, 1501);
        if (photosynthesisTicks <= 1500) return;
        // 不逐 tick 重设火焰倒计时，以免改变原版按火焰剩余时间结算伤害的频率。
        if (!player.isOnFire()) player.igniteForTicks(40);
        if (startedBurning || player.tickCount % 5 == 0) {
            player.displayClientMessage(Component.translatable("message.confluence.photosynthesis_overexposure").withStyle(ChatFormatting.GOLD), true);
        }
    }

    public static boolean isPetrified(Player player) {
        return player.hasData(ModAttachmentTypes.LIHZAHRD_ELIXIR_STATE)
                && player.getData(ModAttachmentTypes.LIHZAHRD_ELIXIR_STATE).petrified;
    }

    public void tick(ServerPlayer player) {
        boolean canPetrify = player.isAlive() && !player.isSpectator() && player.hasEffect(ModEffects.TEMPLE_ROCK);
        if (!canPetrify) {
            petrificationTicks = 0;
            setPetrified(player, false);
            return;
        }
        if (!petrified && player.onGround() && player.isShiftKeyDown()) {
            petrificationTicks = 60;
            setPetrified(player, true);
        } else if (petrified) {
            // 保存剩余在线 tick，不依赖维度的绝对时间，退出或跨维度不能跳过最短石化时间。
            if (petrificationTicks > 0) petrificationTicks--;
            setPetrified(player, true);
        }
        // 提前松开也不能提前解除；满三秒仍按住时继续维持，不反复重置起算时刻。
        if (petrified && petrificationTicks == 0 && !player.isShiftKeyDown()) setPetrified(player, false);
        if (petrified) {
            player.setDeltaMovement(Vec3.ZERO);
            player.setSprinting(false);
            player.stopUsingItem();
        }
    }

    private void setPetrified(ServerPlayer player, boolean active) {
        if (petrified == active && modifiersApplied == active) return;
        petrified = active;
        modifiersApplied = active;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        var jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        var knockback = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (speed != null) speed.removeModifier(MODIFIER);
        if (jump != null) jump.removeModifier(MODIFIER);
        if (knockback != null) knockback.removeModifier(MODIFIER);
        if (active) {
            if (speed != null) speed.addTransientModifier(new AttributeModifier(MODIFIER, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            if (jump != null) jump.addTransientModifier(new AttributeModifier(MODIFIER, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            if (knockback != null) knockback.addTransientModifier(new AttributeModifier(MODIFIER, 1, AttributeModifier.Operation.ADD_VALUE));
            player.stopUsingItem();
        }
        player.syncData(ModAttachmentTypes.LIHZAHRD_ELIXIR_STATE.get());
    }

    public static final class SyncHandler implements AttachmentSyncHandler<LihzahrdElixirState> {
        @Override
        public void write(RegistryFriendlyByteBuf buffer, LihzahrdElixirState data, boolean initialSync) {
            buffer.writeBoolean(data.petrified);
        }

        @Override
        public LihzahrdElixirState read(IAttachmentHolder holder, RegistryFriendlyByteBuf buffer, @Nullable LihzahrdElixirState oldData) {
            var data = oldData == null ? new LihzahrdElixirState() : oldData;
            data.petrified = buffer.readBoolean();
            return data;
        }
    }
}
