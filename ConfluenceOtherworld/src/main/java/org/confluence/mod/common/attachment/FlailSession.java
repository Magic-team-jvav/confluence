package org.confluence.mod.common.attachment;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.entity.flail.BaseFlailEntity;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.item.flail.BaseFlailItem;
import org.confluence.mod.util.EnchantmentUtils;
import org.confluence.mod.util.PlayerUtils;

import java.util.List;

/// 每名玩家只控制一次起手。自动发射的多个球共用来源、间隔和风爆冷却，不随玩家存档。
public final class FlailSession {
    private final List<BaseFlailEntity> active = new ObjectArrayList<>();
    private ItemStack source = ItemStack.EMPTY;
    private int slot = -1;
    private boolean held;
    private boolean pending;
    private long nextWindBurst;

    public static FlailSession of(Player player) {
        return player.getData(ModAttachmentTypes.FLAIL_SESSION);
    }

    public void press(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof BaseFlailItem item) || !PlayerUtils.canControlWeapon(player)) {
            return;
        }
        if (!matches(player)) {
            cancel();
        }
        if (held) {
            return;
        }
        this.source = stack;
        this.slot = player.getInventory().selected;
        this.held = true;
        if (active.isEmpty() || item.isAutoSwing()) {
            // 等本刻装备属性生效再创建，避免换槽后用上一把武器的伤害。
            this.pending = true;
            return;
        }
        BaseFlailEntity ball = active.get(0);
        int phase = ball.getPhase();
        if (phase == BaseFlailEntity.PHASE_THROWN || phase == BaseFlailEntity.PHASE_RETRACT) {
            ball.playerDrop();
        }
    }

    public void release(ServerPlayer player) {
        if (!held) {
            return;
        }
        this.held = false;
        if (!matches(player) || !PlayerUtils.canControlWeapon(player)) {
            cancel();
        } else if (!active.isEmpty()) {
            releaseBall(player, active.get(0));
        }
    }

    public void cancel() {
        // discard 会从 active 注销，始终从末尾取出。
        while (!active.isEmpty()) {
            active.remove(active.size() - 1).discard();
        }
        this.source = ItemStack.EMPTY;
        this.slot = -1;
        this.held = false;
        this.pending = false;
    }

    public void switchMode(ServerPlayer player) {
        if (!held && active.isEmpty() && !pending && PlayerUtils.canControlWeapon(player)
                && player.getMainHandItem().getItem() instanceof BaseFlailItem item
        ) {
            item.switchMode(player.getMainHandItem());
        }
    }

    public void tick(ServerPlayer player) {
        if (slot < 0) {
            return;
        }
        if (!matches(player) || !PlayerUtils.canControlWeapon(player) || !(source.getItem() instanceof BaseFlailItem item)) {
            cancel();
            return;
        }
        // 区块卸载也可直接标记移除，不能让失效的实体继续占用连发上限。
        active.removeIf(BaseFlailEntity::isRemoved);
        if (!active.isEmpty() && active.get(0).level() != player.level()) {
            cancel();
            return;
        }
        if (!pending && (!held || !item.isAutoSwing())) {
            if (active.isEmpty()) {
                cancel();
            }
            return;
        }
        this.pending = false;
        int limit = item.isAutoSwing() ? item.parameters().behavior().autoSwingMaxActive() : 1;
        if (player.getCooldowns().isOnCooldown(item) || limit > 0 && active.size() >= limit) {
            return;
        }
        BaseFlailEntity ball = item.spawnFlail(player, source);
        if (ball == null) {
            return;
        }
        active.add(ball);
        if (ball.isLaunchMode()) {
            int interval = item.isAutoSwing() ? item.parameters().getAutoSwingInterval(player) : item.parameters().getCooldown(player);
            if (interval > 0) {
                player.getCooldowns().addCooldown(item, interval);
            }
        } else if (!held) {
            // 同一刻内按下又松开也应完整投出一次。
            releaseBall(player, ball);
        }
    }

    public boolean owns(Player player, BaseFlailEntity ball) {
        return matches(player) && player.level() == ball.level() && active.contains(ball);
    }

    public void trackClient(BaseFlailEntity ball) {
        if (!active.contains(ball)) {
            active.add(ball);
        }
    }

    public boolean showsHandle(Player player, ItemStack stack, HumanoidArm arm) {
        if (arm != player.getMainArm()) {
            return false;
        }
        for (BaseFlailEntity ball : active) {
            if (ball.isAlive() && ball.getPhase() == BaseFlailEntity.PHASE_SPIN && ItemStack.matches(ball.getWeapon(), stack)) {
                return true;
            }
        }
        return false;
    }

    public void onRemoved(BaseFlailEntity ball) {
        active.remove(ball);
    }

    public void tryWindBurst(ServerPlayer player, LivingEntity target, DamageSource damageSource) {
        long now = player.level().getGameTime();
        if (now >= nextWindBurst && EnchantmentUtils.processFlailWindBurst(player, target, damageSource)) {
            this.nextWindBurst = now + 60;
        }
    }

    private boolean matches(Player player) {
        return slot == player.getInventory().selected && source == player.getMainHandItem() && !source.isEmpty();
    }

    private void releaseBall(ServerPlayer player, BaseFlailEntity ball) {
        if (ball.getPhase() == BaseFlailEntity.PHASE_SPIN) {
            var parameters = ball.parameters();
            if (parameters != null) {
                ball.launch(player);
                player.getCooldowns().addCooldown(source.getItem(), parameters.getCooldown(player));
            }
        } else if (ball.getPhase() == BaseFlailEntity.PHASE_STAY) {
            ball.forceRetract();
        }
    }
}
