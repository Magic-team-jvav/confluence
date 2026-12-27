package org.confluence.mod.common.entity.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.lib.util.LibUtils;
import org.confluence.mod.api.event.npc.NurseTreatmentEvent;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.npc.ai.NPCHealGoal;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.util.AchievementUtils;
import org.confluence.mod.util.ModUtils;
import org.confluence.mod.util.PlayerUtils;
import org.mesdag.portlib.event.PortEventHandler;

import java.util.List;

/// 护士 —— 向 5 格范围内的低生命 NPC 投掷治疗药水，并为玩家提供付费治疗。
public class NurseNPC extends BaseNPC {
    public NurseNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn(ServerPlayer player, NPCSpawner.Region region) {
        return NPCSpawner.INSTANCE.hasNPCAlive(region, NpcEntities.MERCHANT.get()) && player.getMaxHealth() > 20;
    }

    /// 只允许当前对话玩家主动购买治疗，扣款成功后才恢复生命并清除可治疗的减益。
    public void healPlayer(ServerPlayer player) {
        if (!canTradeWith(player) || player.containerMenu != player.inventoryMenu) return;
        boolean injured = player.getHealth() < player.getMaxHealth();
        boolean hasDebuff = player.getActiveEffects().stream().anyMatch(ModUtils::isDebuff);
        if (!injured && !hasDebuff) return;
        long cost = (long) (player.getMaxHealth() - player.getHealth() + 1) * 5L;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (ModUtils.isDebuff(effect)) cost += 500L;
        }
        if (LibUtils.isAtLeastExpert(player.level())) cost *= 2L;

        KillBoard killBoard = KillBoard.INSTANCE;
        if (ModUtils.isHardmode()) {
            cost *= 60L;
        } else if (
                killBoard.isAnyDefeated(BossEntities.SKELETRON.get(), BossEntities.QUEEN_BEE.get())
        ) {
            cost *= 25L;
        } else if (killBoard.isEvilDefeated()) {
            cost *= 10L;
        } else if (killBoard.isDefeated(BossEntities.EYE_OF_CTHULHU.get())) {
            cost *= 3L;
        }
        cost = getMood().getServiceCost(player, cost);
        var treatment = PortEventHandler.postEventWithReturn(new NurseTreatmentEvent(player, this, cost));
        if (treatment.isCanceled()) return;
        cost = treatment.getCost();
        if (cost > 0 && !PlayerUtils.debit(player, cost, true)) {
            player.displayClientMessage(Component.translatable("message.confluence.nurse.insufficient_funds"), true);
            return;
        }

        player.setHealth(player.getMaxHealth());
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) {
            if (ModUtils.isDebuff(effect)) player.removeEffect(effect.getEffect());
        }
        player.containerMenu.broadcastChanges();
        AchievementUtils.theFrequentFlyer(player, cost);
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        throwWeapon(target, values, new ItemStack(Items.SPLASH_POTION), NPCProjectileEffects.POISON);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(3, new NPCHealGoal(this, 5));
    }

    @Override
    protected Item defenseWeapon() {
        return Items.SPLASH_POTION;
    }
}
