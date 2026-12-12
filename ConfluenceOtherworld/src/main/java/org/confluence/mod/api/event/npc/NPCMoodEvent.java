package org.confluence.mod.api.event.npc;

import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.mood.MoodEnvironment;

import java.util.List;

/**
 * 服务端计算 NPC 心情后、同步给玩家前触发。原因列表可修改，最终心情值最低为 50。
 */
public final class NPCMoodEvent extends Event {
    private final BaseNPC npc;
    private final MoodEnvironment environment;
    private int value;
    private final List<Component> reasons;

    public NPCMoodEvent(BaseNPC npc, MoodEnvironment environment, int value, List<Component> reasons) {
        this.npc = npc;
        this.environment = environment;
        this.value = value;
        this.reasons = reasons;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public MoodEnvironment getEnvironment() {
        return environment;
    }

    public int getValue() {
        return value;
    }

    public List<Component> getReasons() {
        return reasons;
    }

    /**
     * 调整心情分值。若需同时更新界面说明，请修改 {@link #getReasons()}。
     */
    public void setValue(int value) {
        this.value = value;
    }
}
