package org.confluence.mod.common.entity.npc.dialog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public record NPCDialog(List<String> keys, List<ConditionalLine> conditional) {
    /// 旧数据包只有 dialogs，缺少 conditional 时仍使用原有随机池。
    public static final Codec<NPCDialog> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("dialogs").forGetter(NPCDialog::keys),
            ConditionalLine.CODEC.listOf().optionalFieldOf("conditional", List.of()).forGetter(NPCDialog::conditional)
    ).apply(instance, NPCDialog::new));
    public static final Codec<Map<EntityType<?>, NPCDialog>> MAP_CODEC = Codec.unboundedMap(BuiltInRegistries.ENTITY_TYPE.byNameCodec(), CODEC);

    public String randomKey(RandomSource random) {
        return Util.getRandom(keys, random);
    }

    public boolean isEmpty() {
        return keys.isEmpty();
    }

    /// 首次获救等专用台词优先于普通池。天气和邻居台词适量穿插在闲聊中。
    public @Nullable String select(RandomSource random, Predicate<String> matches) {
        List<ConditionalLine> eligible = conditional.stream()
                .filter(line -> !line.conditions().isEmpty() && line.conditions().stream().allMatch(matches)).toList();
        List<String> priority = eligible.stream().filter(ConditionalLine::priority).map(ConditionalLine::key).toList();
        if (!priority.isEmpty()) return Util.getRandom(priority, random);
        if (!eligible.isEmpty() && (keys.isEmpty() || random.nextInt(3) == 0))
            return Util.getRandom(eligible, random).key();
        return keys.isEmpty() ? null : randomKey(random);
    }

    /// 同一条台词的所有条件都成立时才允许抽取。
    public record ConditionalLine(String key, List<String> conditions, boolean priority) {
        public static final Codec<ConditionalLine> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("key").forGetter(ConditionalLine::key),
                Codec.STRING.listOf().fieldOf("conditions").forGetter(ConditionalLine::conditions),
                Codec.BOOL.optionalFieldOf("priority", false).forGetter(ConditionalLine::priority)
        ).apply(instance, ConditionalLine::new));
    }
}
