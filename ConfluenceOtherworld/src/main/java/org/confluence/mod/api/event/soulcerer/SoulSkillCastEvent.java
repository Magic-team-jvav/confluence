package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.soulcerer.skill.SoulSkill;

/**
 * 服务端每次施放单项魂师技能时触发。
 */
public abstract class SoulSkillCastEvent extends PlayerEvent {
    private final SoulSkill skill;
    private final boolean triggered;

    protected SoulSkillCastEvent(ServerPlayer player, SoulSkill skill, boolean triggered) {
        super(player);
        this.skill = skill;
        this.triggered = triggered;
    }

    public SoulSkill getSkill() {
        return skill;
    }

    /**
     * @return 由其他技能或饰品联动施放时为 true，玩家主动施放时为 false
     */
    public boolean isTriggered() {
        return triggered;
    }

    /**
     * 已通过冷却和技能可用性检查。取消后不会扣除资源或进入冷却。
     */
    public static final class Pre extends SoulSkillCastEvent implements ICancellableEvent {
        public Pre(ServerPlayer player, SoulSkill skill, boolean triggered) {
            super(player, skill, triggered);
        }
    }

    /**
     * 技能施放成功且生命代偿已处理。主动施放时，此事件先于后续联动触发。
     */
    public static final class Post extends SoulSkillCastEvent {
        public Post(ServerPlayer player, SoulSkill skill, boolean triggered) {
            super(player, skill, triggered);
        }
    }
}
