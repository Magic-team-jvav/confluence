package org.confluence.mod.common.item.common;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.mod.api.event.item.BossSummonCheckEvent;
import org.confluence.mod.api.event.item.BossSummonConsumeEvent;
import org.confluence.mod.common.entity.boss.BossSummons;
import org.confluence.mod.common.gameevent.LanternNightGameEvent;
import org.confluence.mod.util.ModUtils;
import org.mesdag.portlib.event.PortEventHandler;

import java.util.function.Function;
import java.util.function.Predicate;

public class BossSummoningItem extends CustomRarityItem {
    private final Predicate<Player> condition;
    private final Function<Level, Mob> factory;

    public BossSummoningItem(Predicate<Player> condition, Function<Level, Mob> factory) {
        super(new Properties(), ModRarity.BLUE);
        this.condition = condition;
        this.factory = factory;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack itemStack = player.getItemInHand(usedHand);
        if (!(level instanceof ServerLevel serverLevel))
            return InteractionResultHolder.success(itemStack);
        var check = new BossSummonCheckEvent(player, usedHand, itemStack, condition.test(player));
        if (!PortEventHandler.postEventWithReturn(check).isAllowed())
            return InteractionResultHolder.fail(itemStack);
        Mob mob = factory.apply(level);
        if (mob == null || ModUtils.hasBossPresent(serverLevel, mob.getType()))
            return InteractionResultHolder.fail(itemStack);
        mob.setPos(getSpawnPosition(serverLevel, player));
        if (!BossSummons.summon(serverLevel, mob, MobSpawnType.SPAWN_EGG, player))
            return InteractionResultHolder.fail(itemStack);
        if (!player.hasInfiniteMaterials() && !PortEventHandler.postEventWithReturn(new BossSummonConsumeEvent(player, usedHand, itemStack, mob)).isCanceled()) {
            itemStack.shrink(1);
        }
        LanternNightGameEvent.INSTANCE.forceEnd();
        onSummoned(serverLevel, player, mob);
        return InteractionResultHolder.consume(itemStack);
    }

    /// 返回生成检查使用的世界坐标。
    protected Vec3 getSpawnPosition(ServerLevel level, Player player) {
        return new Vec3(
                player.getX() + Mth.randomBetweenInclusive(level.random, -50, 50),
                player.getY(),
                player.getZ() + Mth.randomBetweenInclusive(level.random, -50, 50)
        );
    }

    /// 召唤成功后调用。免消耗时也会触发。
    protected void onSummoned(ServerLevel level, Player player, Mob boss) {}
}
