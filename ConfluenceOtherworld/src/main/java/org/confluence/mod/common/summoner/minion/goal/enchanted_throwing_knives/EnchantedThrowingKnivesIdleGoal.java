package org.confluence.mod.common.summoner.minion.goal.enchanted_throwing_knives;

import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityGoal;
import org.confluence.mod.common.summoner.minion.EnchantedThrowingKnives;

public class EnchantedThrowingKnivesIdleGoal extends AttachmentEntityGoal<EnchantedThrowingKnives> {
    public EnchantedThrowingKnivesIdleGoal(EnchantedThrowingKnives minion) {
        super(minion);
    }

    @Override
    public boolean canUse() {
        return minion.getTarget() == null;
    }

    @Override
    public void tick() {
        minion.setCurrentPathNode(minion.getCurrentPathNode().lerp(minion.getInterpolatedIdleState(1.0F), 0.25F));
    }
}
