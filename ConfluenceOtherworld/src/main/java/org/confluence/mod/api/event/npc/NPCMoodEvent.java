package org.confluence.mod.api.event.npc;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.mood.MoodEnvironment;
import org.confluence.mod.common.entity.npc.mood.NPCMood;

import java.util.List;

/// 服务端在每次有效的居民交谈中计算完心情后触发一次，不可取消。
/// 可修改本次对话和交易使用的买价百分比及原因。交易开关仍由服务端配置决定。
public final class NPCMoodEvent extends Event {
    private final BaseNPC npc;
    private final MoodEnvironment environment;
    private final List<Component> reasons;
    private int pricePercent;

    public NPCMoodEvent(BaseNPC npc, MoodEnvironment environment, NPCMood result) {
        this.npc = npc;
        this.environment = environment;
        this.reasons = new ObjectArrayList<>(result.reasons());
        this.pricePercent = result.pricePercent();
    }

    public NPCMoodEvent(BaseNPC npc, MoodEnvironment environment, int value, List<Component> reasons) {
        this.npc = npc;
        this.environment = environment;
        this.reasons = reasons;
        setValue(value);
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public MoodEnvironment getEnvironment() {
        return environment;
    }

    public List<Component> getReasons() {
        return reasons;
    }

    public int getPricePercent() {
        return pricePercent;
    }

    /// 100 表示原价，限制在 75 至 150 之间。
    public void setPricePercent(int pricePercent) {
        this.pricePercent = Mth.clamp(pricePercent, NPCMood.MIN_PRICE, NPCMood.MAX_PRICE);
    }

    /// 保留原有事件的分值方向，分值越高买价越低。
    public int getValue() {
        return Math.round(10000.0F / pricePercent);
    }

    public void setValue(int value) {
        if (pricePercent > 0 && value == getValue()) return;
        setPricePercent(Math.round(10000.0F / Math.max(50, value)));
    }
}
