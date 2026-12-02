package org.confluence.mod.common.summoner.minion.goal.enchanted_throwing_knives;

import net.minecraft.world.phys.Vec3;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityGoal;
import org.confluence.mod.common.summoner.minion.EnchantedThrowingKnives;

public class EnchantedThrowingKnivesAttackGoal extends AttachmentEntityGoal<EnchantedThrowingKnives> {
    private Vec3 startPos;
    private Vec3 endPos;
    private float progress;

    public EnchantedThrowingKnivesAttackGoal(EnchantedThrowingKnives minion) {
        super(minion);
    }

    @Override
    public boolean canUse() {
        return minion.getTarget() != null;
    }

    @Override
    public void start() {
        refreshTarget(LibEntityUtils.aimPoint(minion.getTarget(), minion.getPos()));
    }

    @Override
    public void tick() {
        Vec3 pos = minion.getPos();
        Vec3 aim = LibEntityUtils.aimPoint(minion.getTarget(), pos);
        if (minion.isTargetChange() || progress >= 1.0F) {
            refreshTarget(aim);
        }
        progress += 0.2F + minion.getRandom().nextFloat() * 0.1F;
        minion.setCurrentPathNode(minion.getEulerNode(startPos.lerp(endPos, progress), aim.subtract(pos), minion.getCurrentNormal()));
    }

    private void refreshTarget(Vec3 aim) {
        startPos = minion.getPos();
        Vec3 center = aim.offsetRandom(minion.getRandom(), 0.5F);
        endPos = center.add(center.subtract(startPos).normalize().scale(2));
        progress = 0;
    }
}
