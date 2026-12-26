package org.confluence.mod.common.entity.npc.trade.conditions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.common.data.saved.Bestiary;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.trade.TradeCondition;
import org.confluence.mod.common.init.ModTradeConditions;

import java.util.List;

/// 可按已收录总数或图鉴键限制商品。变种按各自的图鉴条目检查。
public record BestiaryCondition(int count, List<String> entries) implements TradeCondition {
    public static final MapCodec<BestiaryCondition> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            Codec.INT.optionalFieldOf("count", 0).forGetter(BestiaryCondition::count),
            Codec.STRING.listOf().optionalFieldOf("entries", List.of()).forGetter(BestiaryCondition::entries)
    ).apply(b, BestiaryCondition::new));

    public BestiaryCondition(int count) {
        this(count, List.of());
    }

    @Override
    public boolean test(ServerPlayer player, BaseNPC npc) {
        if (Bestiary.INSTANCE.getUnlockedCount() < count) return false;
        for (String key : entries) {
            Bestiary.Entry entry = Bestiary.INSTANCE.getEntries().get(key);
            if (entry == null || entry.isLocked()) return false;
        }
        return true;
    }

    @Override
    public MapCodec<? extends TradeCondition> codec() {
        return ModTradeConditions.BESTIARY.get();
    }
}
