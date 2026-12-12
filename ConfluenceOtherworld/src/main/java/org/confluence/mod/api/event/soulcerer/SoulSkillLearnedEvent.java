package org.confluence.mod.api.event.soulcerer;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.soulcerer.skill.SoulSkill;

/**
 * 服务端永久学会一项灵魂技能后触发。临时装备和重复学习不会触发。
 */
public final class SoulSkillLearnedEvent extends PlayerEvent {
    private final SoulSkill skill;

    public SoulSkillLearnedEvent(ServerPlayer player, SoulSkill skill) {
        super(player);
        this.skill = skill;
    }

    public SoulSkill getSkill() {
        return skill;
    }
}
