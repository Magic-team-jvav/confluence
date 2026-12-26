package org.confluence.mod.common.entity.npc.trade.conditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.trade.TradeCondition;
import org.confluence.mod.common.gameevent.GameEvent;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.init.ModTradeConditions;

/// 默认判断事件是否正在进行，defeated 为真时改为检查世界的事件胜利记录。
public record GameEventCondition(ResourceKey<? extends GameEvent> event,
                                 boolean defeated) implements TradeCondition {
    public static final MapCodec<GameEventCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            GameEvent.KEY_CODEC.fieldOf("event").forGetter(GameEventCondition::event),
            Codec.BOOL.optionalFieldOf("defeated", false).forGetter(GameEventCondition::defeated)
    ).apply(instance, GameEventCondition::new));

    public GameEventCondition(ResourceKey<? extends GameEvent> event) {
        this(event, false);
    }

    @Override
    public boolean test(ServerPlayer player, BaseNPC npc) {
        return defeated ? KillBoard.INSTANCE.isDefeated(event) : GameEventSystem.INSTANCE.isEventStarted(event);
    }

    @Override
    public MapCodec<? extends TradeCondition> codec() {
        return ModTradeConditions.GAME_EVENT.get();
    }
}
