package org.confluence.mod.common.entity.ai.bt;

import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/// 行为树根节点，包装为 Forge Goal 注册到 goalSelector。
public abstract class BTRoot extends Goal {
    private final BTNode rootNode;
    private boolean running;

    public BTRoot() {
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        this.rootNode = createTree();
    }

    protected abstract BTNode createTree();

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // 在实际执行的游戏刻启动，避免提前选择下一刻的目标或消耗 Goal 的启动检查。
        if (!running) {
            rootNode.start();
            running = true;
        }
        if (rootNode.execute() != BTStatus.RUNNING) stop();
    }

    @Override
    public void stop() {
        if (!running) return;
        rootNode.stop();
        running = false;
    }
}
