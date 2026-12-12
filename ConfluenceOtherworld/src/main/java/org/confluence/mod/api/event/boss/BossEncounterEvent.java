package org.confluence.mod.api.event.boss;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * 服务端在 Boss 的战斗状态发生变化后通过 Forge 游戏事件总线发送。事件不可取消。
 * 多个本体各自发送事件，可通过 {@link BaseBoss#isMainBody()} 判断是否为主实体。
 */
public abstract class BossEncounterEvent extends Event {
    private final BaseBoss boss;

    protected BossEncounterEvent(BaseBoss boss) {
        this.boss = boss;
    }

    /**
     * 返回发生状态变化的实体。
     */
    public BaseBoss getBoss() {
        return boss;
    }

    /**
     * 玩家首次直接登记到该实体的参战名单时触发。维持战斗现场的创造玩家也可能被登记。
     * 读取存档、合并名单和阶段继承不会逐个触发此事件。
     */
    public static final class ParticipantAdded extends BossEncounterEvent {
        private final Player player;

        public ParticipantAdded(BaseBoss boss, Player player) {
            super(boss);
            this.player = player;
        }

        /**
         * 返回本次登记的玩家。
         */
        public Player getPlayer() {
            return player;
        }
    }

    /**
     * Boss 同步战斗目标后触发。目标的 UUID 未改变时不会重复触发。
     */
    public static final class TargetChanged extends BossEncounterEvent {
        private final @Nullable UUID previousId;
        private final @Nullable LivingEntity target;

        public TargetChanged(BaseBoss boss, @Nullable UUID previousId, @Nullable LivingEntity target) {
            super(boss);
            this.previousId = previousId;
            this.target = target;
        }

        /**
         * 返回上一个目标的 UUID，首次锁定时为 {@code null}。
         */
        public @Nullable UUID getPreviousId() {
            return previousId;
        }

        /**
         * 返回新目标，失去目标时为 {@code null}。
         */
        public @Nullable LivingEntity getTarget() {
            return target;
        }
    }

    /**
     * Boss 因失去目标开始撤离或中途停止撤离时触发。撤离完成后直接移除实体，不再发送停止通知。
     */
    public static final class RetreatChanged extends BossEncounterEvent {
        private final boolean retreating;

        public RetreatChanged(BaseBoss boss, boolean retreating) {
            super(boss);
            this.retreating = retreating;
        }

        /**
         * 开始撤离时为 {@code true}，中止撤离时为 {@code false}。
         */
        public boolean isRetreating() {
            return retreating;
        }
    }

    /**
     * 无目标撤离完成并移除实体后触发。死亡和区块卸载不会触发。
     */
    public static final class Retreated extends BossEncounterEvent {
        public Retreated(BaseBoss boss) {
            super(boss);
        }
    }

    /**
     * 分裂或换头产生的新实体成功加入世界并继承战斗状态后触发。{@link #getBoss()} 返回接收状态的实体。
     */
    public static final class Inherited extends BossEncounterEvent {
        private final BaseBoss source;

        public Inherited(BaseBoss boss, BaseBoss source) {
            super(boss);
            this.source = source;
        }

        /**
         * 返回交出战斗状态的实体。
         */
        public BaseBoss getSource() {
            return source;
        }
    }
}
