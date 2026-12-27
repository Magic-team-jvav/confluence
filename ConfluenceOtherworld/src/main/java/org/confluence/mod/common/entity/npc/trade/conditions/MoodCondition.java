package org.confluence.mod.common.entity.npc.trade.conditions;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.mood.NPCMood;
import org.confluence.mod.common.entity.npc.trade.TradeCondition;
import org.confluence.mod.common.init.ModTradeConditions;

/// price_percent 按买价百分比比较，value 保留旧心情分值的方向。less 表示小于等于。
public record MoodCondition(int value, boolean less,
                            boolean pricePercent) implements TradeCondition {
    public static final MapCodec<MoodCondition> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            Codec.mapEither(Codec.intRange(NPCMood.MIN_PRICE, NPCMood.MAX_PRICE).fieldOf("price_percent"), Codec.INT.fieldOf("value"))
                    .forGetter(MoodCondition::threshold),
            Codec.BOOL.optionalFieldOf("less", false).forGetter(MoodCondition::less)
    ).apply(b, (threshold, less) -> threshold.map(
            percent -> new MoodCondition(percent, less, true),
            score -> new MoodCondition(score, less)
    )));

    public MoodCondition(int value, boolean less) {
        this(value, less, false);
    }

    @Override
    public boolean test(ServerPlayer player, BaseNPC npc) {
        NPCMood mood = npc.getMood();
        if (!mood.active()) return false;
        int actual = pricePercent ? mood.pricePercent() : mood.getValue();
        return less ? actual <= value : actual >= value;
    }

    @Override
    public MapCodec<? extends TradeCondition> codec() {
        return ModTradeConditions.MOOD.get();
    }

    private Either<Integer, Integer> threshold() {
        return pricePercent ? Either.left(value) : Either.right(value);
    }
}
