package org.confluence.mod.common.entity.npc;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.common.init.item.GunItems;
import org.confluence.mod.util.ModUtils;

import java.util.function.Predicate;

/// 军火商。
public final class ArmsDealerNPC extends BaseNPC {
    public ArmsDealerNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    public static boolean canMoveIn(ServerPlayer player) {
        Predicate<ItemStack> weapon = stack -> stack.is(ModTags.Items.BULLET) || stack.is(ModTags.Items.GUN);
        return player.getInventory().hasAnyMatching(weapon) || ExtraInventory.of(player).hasAnyMatching(weapon);
    }

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        float damage = ModUtils.isHardmode() ? values.damage() * balance.hardmodeScale() : values.damage();
        shootBullet(target, damage, values.projectileSpeed());
    }

    @Override
    protected Item defenseWeapon() {
        return ModUtils.isHardmode() ? GunItems.MINISHARK.get() : GunItems.FLINTLOCK_PISTOL.get();
    }

    /// @param hardmodeScale 困难模式伤害倍率
    public record Balance(float hardmodeScale) implements CreatureAttributeBuilder.NpcBalance {}
}
