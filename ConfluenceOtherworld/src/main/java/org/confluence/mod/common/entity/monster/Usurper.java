package org.confluence.mod.common.entity.monster;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.PlayerUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;

public final class Usurper extends CombatMonster {
    /// 跨掉落堆累计不足一次治疗的铜币，始终少于 30。
    private int copper;
    @Nullable
    private ItemEntity coinTarget;
    private int nextSearch;

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Copper", copper);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        copper = Math.clamp(tag.getInt("Copper"), 0, 29);
    }

    public Usurper(EntityType<? extends Usurper> type, Level level) {
        super(type, level);
        equipWeapon(random.nextBoolean() ? Items.CROSSBOW : Items.IRON_SWORD);
    }

    @Override
    protected void fight(LivingEntity target) {
        if (getHealth() < getMaxHealth() && collectCoins()) {
            lowerWeapon();
            return;
        }
        if (!getMainHandItem().is(Items.CROSSBOW)) {
            melee(target);
            return;
        }
        keepDistance(target, 5, 12);
        if (!prepareShot(target, 20)) return;
        launch(target, 0, false);
        cooldown = 40;
    }

    @Override
    protected Arrow createArrow() {
        return new Arrow(level(), this, Items.ARROW.getDefaultInstance(), null) {
            @Override
            protected void doPostHurtEffects(LivingEntity victim) {
                super.doPostHurtEffects(victim);
                scatterCoins(victim);
            }
        };
    }

    @Override
    public boolean doHurtTarget(Entity victim) {
        if (!super.doHurtTarget(victim)) return false;
        scatterCoins(victim);
        return true;
    }

    private void scatterCoins(Entity victim) {
        if (!(victim instanceof Player player) || player.isCreative() || player.level().isClientSide)
            return;
        long money = PlayerUtils.getMoney(player, false);
        long amount = money * LibUtils.switchByDifficulty(level(), 2, 4, 6) / 100;
        if (amount > 0 && PlayerUtils.tryCostMoney(money, player, amount, false)) {
            ModUtils.dropMoney(amount, player.getX(), player.getY(), player.getZ(), player.level());
        }
    }

    /// 每 10 刻重新找一次可达的钱币。大面额钱币按实际治疗消耗找零。
    private boolean collectCoins() {
        if (coinTarget != null && (!coinTarget.isAlive() || distanceToSqr(coinTarget) > 64 || !hasLineOfSight(coinTarget)))
            coinTarget = null;
        if (tickCount >= nextSearch) {
            nextSearch = tickCount + 10;
            coinTarget = null;
            var drops = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(6), item -> CoinItem.valueOf(item.getItem().getItem()) > 0);
            drops.sort(Comparator.comparingDouble(this::distanceToSqr));
            for (ItemEntity drop : drops) {
                if (!hasLineOfSight(drop)) continue;
                if (distanceToSqr(drop) > 2 && !getNavigation().moveTo(drop, 1.1)) continue;
                coinTarget = drop;
                break;
            }
        }
        if (coinTarget == null) return false;
        if (distanceToSqr(coinTarget) > 2) return !getNavigation().isDone();
        ItemEntity drop = coinTarget;
        coinTarget = null;
        var stack = drop.getItem();
        long unit = CoinItem.valueOf(stack.getItem());
        if (unit <= 0) return false;
        long needed = (long) Math.ceil(getMaxHealth() - getHealth()) * 30 - copper;
        int count = (int) Math.min(stack.getCount(), Math.ceilDiv(needed, unit));
        long payment = Math.min(needed, unit * count);
        if (count == stack.getCount()) drop.discard();
        else drop.setItem(stack.copyWithCount(stack.getCount() - count));
        if (unit * count > payment)
            ModUtils.dropMoney(unit * count - payment, drop.getX(), drop.getY(), drop.getZ(), level());
        copper += (int) payment;
        if (copper >= 30) heal(copper / 30);
        copper %= 30;
        getNavigation().stop();
        return true;
    }
}
