package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.monster.CreatureAttributeBuilder;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.confluence.mod.common.entity.npc.ai.NPCCombatValues;
import org.confluence.mod.common.entity.projectile.NPCProjectileEffects;

import java.util.EnumSet;

public class GolferNPC extends BaseNPC {
    public GolferNPC(EntityType<? extends BaseNPC> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(-1, new Goal() {
            {setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));}

            @Override
            public boolean canUse() {return shouldInteract();}

            @Override
            public void start() {
                getNavigation().stop();
                setTarget(null);
                setSpeed(0);
                setXxa(0);
                setZza(0);
            }
        });
    }

    @Override
    public boolean canDefendSelf() {
        return !shouldInteract();
    }

    @Override
    protected void customServerAiStep() {
        if (!shouldInteract()) super.customServerAiStep();
    }

    /// @param lifetime 弹体寿命（刻）
    public record Balance(int lifetime) implements CreatureAttributeBuilder.NpcBalance {}

    @Override
    public void performAttack(NPCCombatTarget target, NPCCombatValues values) {
        Balance balance = npcBalance(Balance.class);
        throwWeapon(target, values, new ItemStack(Items.SNOWBALL), NPCProjectileEffects.NONE, balance.lifetime());
    }
}
