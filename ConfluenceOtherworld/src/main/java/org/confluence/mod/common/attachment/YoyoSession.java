package org.confluence.mod.common.attachment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.api.event.item.YoyoCastEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.entity.yoyo.YoyoEntity;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.item.yoyo.YoyoEquipment;
import org.confluence.mod.common.item.yoyo.YoyoItem;
import org.confluence.mod.mixed.Immunity;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.mod.util.PlayerUtils;
import org.confluence.terra_curio.common.init.TCItems;
import org.confluence.terra_curio.util.TCUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.PortEventHandler;

/// 玩家按键和跨次抛出共享的连击、命中间隔。松手后主球仍可继续收线。
public final class YoyoSession implements Immunity {
    private @Nullable YoyoEntity main;
    private ItemStack sourceStack = ItemStack.EMPTY;
    private int selectedSlot = -1;
    private boolean pendingPress;
    private boolean pendingRelease;
    private int specialHits;

    public static YoyoSession of(Player player) {
        return player.getData(ModAttachmentTypes.YOYO_SESSION);
    }

    /// 客户端按持有人记录仍连着绳子的主球，手部渲染不再逐帧查询周围实体。
    public void trackClient(YoyoEntity ball) {
        this.main = ball;
    }

    public void untrackClient(YoyoEntity ball) {
        if (main == ball) {
            this.main = null;
        }
    }

    public boolean hidesWeapon(Player player, ItemStack stack, HumanoidArm arm) {
        return arm == player.getMainArm() && main != null && main.isAlive() && !main.isDetached()
                && main.belongsTo(player) && main.represents(stack);
    }

    public void press(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof YoyoItem) || !PlayerUtils.canControlWeapon(player) || isSourceSelected(player)) {
            return;
        }
        if (main != null) {
            main.beginReturn();
        }
        this.selectedSlot = player.getInventory().selected;
        this.sourceStack = stack;
        // 玩家本刻更新主手修饰符后再取伤害、攻速和暴击快照。
        this.pendingPress = true;
        this.pendingRelease = false;
    }

    public void release(ServerPlayer player) {
        if (!PlayerUtils.canControlWeapon(player) || !isSourceSelected(player)) {
            cancel();
            return;
        }
        if (pendingPress && main == null) {
            this.pendingRelease = true;
            return;
        }
        if (main != null) {
            main.release();
        }
        stopInput();
    }

    /// 切槽、失焦和打开界面只收线，不触发魔法球线脱手。
    public void cancel() {
        if (main != null) {
            main.beginReturn();
        }
        stopInput();
    }

    public void adjustRange(ServerPlayer player, int amount) {
        if (main != null && main.isControlled() && isSourceSelected(player) && PlayerUtils.canControlWeapon(player)) {
            main.adjustRange(amount);
        }
    }

    public void tick(ServerPlayer player) {
        if (main == null && selectedSlot < 0) {
            return;
        }
        if (!player.isAlive() || player.isSpectator() || (main != null && main.level() != player.level())) {
            if (main != null) {
                main.discardGroup();
            }
            this.main = null;
            stopInput();
            return;
        }
        if (selectedSlot >= 0 && (!isSourceSelected(player) || !PlayerUtils.canControlWeapon(player))) {
            cancel();
        }
        if (main != null) {
            if (!main.tickGroup()) {
                return;
            }
            this.main = null;
        }
        if (sourceStack.isEmpty()) {
            return;
        }
        // 重新按下只补抛一次。原按键一直未松开时，收线结束才检查自动挥舞。
        if (pendingPress || canAutoSwing(player)) {
            cast(player);
            if (pendingRelease) {
                release(player);
            }
        } else {
            stopInput();
        }
    }

    public boolean owns(YoyoEntity candidate, ServerPlayer player) {
        return main != null && main.controls(candidate) && isSourceSelected(player);
    }

    public void onHit(ServerPlayer owner, YoyoEntity source) {
        if (owns(source, owner) && !source.isCounterweight()) {
            main.spawnNextCompanion(owner);
        }
    }

    public void onContact(ServerPlayer owner, YoyoEntity source, boolean obstructed) {
        if (!owns(source, owner) || source.isCounterweight()) {
            return;
        }
        main.consumeSpin(obstructed);
        main.spawnNextCompanion(owner);
    }

    /// 四种连击悠悠球共用玩家计数；收回、换球不会重置，平衡锤不参与。
    /// 伤害计算和命中特效都在递增前查询，因此判断即将发生的这次命中。
    public boolean isSpecialHit(int period) {
        return (specialHits + 1) % period == 0;
    }

    public void countSpecialHit() {
        ++specialHits;
    }

    @Override
    public Type confluence$getImmunityType() {
        return Type.LOCAL;
    }

    /// 默认由同一玩家的主球、副球和平衡锤共用命中间隔。泰拉悠悠球的球体单独使用静态免疫。
    @Override
    public int confluence$getImmunityDuration(DamageSource source) {
        return source.getDirectEntity() instanceof YoyoEntity yoyo ? yoyo.confluence$getImmunityDuration(source) : 5;
    }

    private boolean isSourceSelected(ServerPlayer player) {
        return selectedSlot == player.getInventory().selected && sourceStack == player.getMainHandItem() && !sourceStack.isEmpty();
    }

    private boolean canAutoSwing(ServerPlayer player) {
        if (sourceStack.is(ModTags.Items.AUTO_ATTACK_BLACKLIST)) {
            return false;
        }
        return ModCommonConfigs.AUTO_SWING_ALL_SWORDS.get() || sourceStack.is(ModTags.Items.AUTO_ATTACK_WHITELIST)
                || TCUtils.hasType(player, TCItems.AUTO$ATTACK);
    }

    private void cast(ServerPlayer player) {
        this.pendingPress = false;
        if (!(sourceStack.getItem() instanceof YoyoItem yoyo) || player.getCooldowns().isOnCooldown(yoyo)) {
            stopInput();
            return;
        }
        YoyoEquipment equipment = YoyoEquipment.of(player);
        int lifetime = equipment.lifetime(yoyo.lifetimeTicks());
        var event = PortEventHandler.postEventWithReturn(new YoyoCastEvent(player, sourceStack, equipment, lifetime));
        if (event.isCanceled() || !isSourceSelected(player)) {
            stopInput();
            return;
        }
        this.main = YoyoEntity.spawn(player, sourceStack, equipment, event.getLifetimeTicks());
        if (main == null) {
            stopInput();
        } else {
            AchievementUtils.awardAchievement(player, "throwing_lines");
        }
    }

    private void stopInput() {
        this.sourceStack = ItemStack.EMPTY;
        this.selectedSlot = -1;
        this.pendingPress = false;
        this.pendingRelease = false;
    }
}
