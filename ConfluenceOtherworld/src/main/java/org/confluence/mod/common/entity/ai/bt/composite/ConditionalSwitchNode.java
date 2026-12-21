package org.confluence.mod.common.entity.ai.bt.composite;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.confluence.mod.common.entity.ai.bt.BTNode;
import org.confluence.mod.common.entity.ai.bt.BTStatus;

import java.util.function.BooleanSupplier;

/// 根据实时条件在两个行为分支之间切换。
///
/// 优先级选择器通过节点返回状态决定抢占关系；昼夜、阶段、环境等明确的二元状态
/// 切换则使用本节点，直接根据条件选中唯一分支。条件结果改变后，旧分支会先收到
/// {@link BTNode#stop()}，新分支再收到 {@link BTNode#start()}，避免两个分支同时保留
/// 运行状态。
public final class ConditionalSwitchNode extends BTNode {
    private final BooleanSupplier condition;
    private final BTNode trueBranch;
    private final BTNode falseBranch;
    private final Mob owner;
    private LivingEntity target;
    private BTNode activeBranch;
    private BTNode prepared;

    public ConditionalSwitchNode(BooleanSupplier condition, BTNode trueBranch, BTNode falseBranch) {
        this(condition, trueBranch, falseBranch, null);
    }

    private ConditionalSwitchNode(BooleanSupplier condition, BTNode trueBranch, BTNode falseBranch, Mob owner) {
        this.condition = condition;
        this.trueBranch = trueBranch;
        this.falseBranch = falseBranch;
        this.owner = owner;
    }

    /// 目标改变时重新开始战斗分支。寻路暂不可用时观察目标，避免回退到随机漫游。
    ///
    /// @param mob    提供当前攻击目标的生物
    /// @param combat 追击、攻击与战斗等待行为
    /// @param idle   无有效目标时的日常行为
    public static ConditionalSwitchNode forTarget(Mob mob, BTNode combat, BTNode idle) {
        return new ConditionalSwitchNode(() -> {
            LivingEntity current = mob.getTarget();
            return current != null && current.isAlive() && mob.canAttack(current);
        }, combat, idle, mob);
    }

    @Override
    public boolean canStart() {
        // 战斗和空闲互斥。普通条件分支仍允许父选择器在不可启动时尝试其他动作。
        if (owner != null) return true;
        BTNode selected = selectBranch();
        prepared = selected.canStart() ? selected : null;
        return prepared != null;
    }

    @Override
    public BTStatus execute() {
        BTNode selected = selectBranch();
        LivingEntity current = owner != null && selected == trueBranch ? owner.getTarget() : null;
        if (activeBranch != null && (activeBranch != selected || current != target)) stop();
        if (activeBranch == null) {
            boolean ready = prepared == selected || selected.canStart();
            prepared = null;
            if (!ready) {
                if (current == null) return BTStatus.FAILURE;
                owner.getLookControl().setLookAt(current);
                return BTStatus.RUNNING;
            }
            target = current;
            activeBranch = selected;
            activeBranch.start();
        }
        return activeBranch.execute();
    }

    @Override
    public void stop() {
        if (activeBranch != null) activeBranch.stop();
        activeBranch = null;
        prepared = null;
        target = null;
    }

    private BTNode selectBranch() {
        return condition.getAsBoolean() ? trueBranch : falseBranch;
    }
}
