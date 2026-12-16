package org.confluence.mod.common.entity.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.npc.ai.NPCCombatActions;
import org.confluence.mod.common.entity.npc.ai.NPCCombatProfile;
import org.confluence.mod.common.entity.npc.ai.NPCCombatTarget;
import org.jetbrains.annotations.Nullable;

public final class BurstGunNPC extends BaseNPC {
    private @Nullable NPCCombatTarget burstTarget;
    private @Nullable NPCCombatProfile.Values burstValues;
    private int shots;
    private int delay;

    public BurstGunNPC(EntityType<? extends BaseNPC> type, Level level, NPCCombatProfile profile) {
        super(type, level, profile);
    }

    public void startBurst(NPCCombatTarget target, NPCCombatProfile.Values values) {
        this.burstTarget = target;
        this.burstValues = values;
        NPCCombatActions.BULLET.perform(this, target, values);
        this.shots = 2;
        this.delay = 3;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || shots == 0) return;
        if (
                !isAlive() || isNoAi() || getInteractingPlayer() != null || burstTarget == null ||
                        !burstTarget.canStrike(this, burstValues.attackRange())
        ) {
            this.shots = 0;
            this.burstTarget = null;
        } else if (--delay <= 0) {
            NPCCombatActions.BULLET.perform(this, burstTarget, burstValues);
            shots--;
            this.delay = 3;
        }
    }
}
