package org.confluence.mod.common.gameevent;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.GamePhase;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/// @param stages        各时期的起始进度及其独立的波次规则。
/// @param banners       旗帜物品对应的敌怪强化与结算加分百分比。
/// @param rewards       每个达到门槛的奖励池独立抽取一次或多次。
/// @param pointsPerCoin 每枚绿宝石币所需的结算分数。
/// @param omenBonus     不祥之兆挑战的结算加分百分比。
public record EliteRaidRules(Map<GamePhase, Stage> stages, Map<Item, Integer> banners,
                             List<Reward> rewards, int pointsPerCoin, int omenBonus) {
    public static final String DIRECTORY = "elite_raid";
    public static final ResourceLocation ID = Confluence.asResource("rules");
    private static final Codec<Item> ITEM = BuiltInRegistries.ITEM.byNameCodec();
    private static final Codec<Integer> POINTS = Codec.intRange(1, 100000);

    /// @param budget   初始总分，按波次权重分配。
    /// @param minWaves 最少波数，含下限。
    /// @param maxWaves 最多波数，含上限。
    /// @param enemies  可选敌怪及每只的分值。
    /// @param waves    从第一波开始的预设，未指定的波次以序号为权重。
    public record Stage(int budget, int minWaves, int maxWaves, Map<EntityType<?>, Integer> enemies,
                        List<Wave> waves) {
        static final Codec<Stage> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.intRange(1, 100000).fieldOf("budget").forGetter(Stage::budget),
                Codec.intRange(1, 128).fieldOf("min_waves").forGetter(Stage::minWaves),
                Codec.intRange(1, 128).fieldOf("max_waves").forGetter(Stage::maxWaves),
                Codec.unboundedMap(BuiltInRegistries.ENTITY_TYPE.byNameCodec(), Codec.intRange(1, 100000)).fieldOf("enemies").forGetter(Stage::enemies),
                Wave.CODEC.listOf().optionalFieldOf("waves", List.of()).forGetter(Stage::waves)
        ).apply(b, Stage::new));

        public Stage {
            if (budget <= 0 || minWaves <= 0 || minWaves > maxWaves || waves.size() > maxWaves)
                throw new IllegalArgumentException("Invalid raid budget or wave range");
            if (enemies.isEmpty()) throw new IllegalArgumentException("Empty raid enemy pool");
            enemies = Collections.unmodifiableMap(new LinkedHashMap<>(enemies));
            waves = List.copyOf(waves);
            enemies.forEach((type, points) -> {
                if (points <= 0 || type.getCategory() != MobCategory.MONSTER || !type.canSummon())
                    throw new IllegalArgumentException("Invalid raid enemy " + type);
            });
            for (Wave wave : waves) {
                if (!enemies.keySet().containsAll(wave.fixed.keySet()))
                    throw new IllegalArgumentException("Missing fixed mob costs");
            }
        }

        /// 按累计权重划分预算。固定阵容超分时全部保留，不足时补怪，尾差向上取整。
        public List<List<EntityType<?>>> plan(RandomSource random) {
            int count = random.nextIntBetweenInclusive(minWaves, maxWaves);
            var pool = List.copyOf(enemies.keySet());
            List<Wave> batches = new ObjectArrayList<>();
            for (int i = 0; i < count; i++)
                batches.add(i < waves.size() ? waves.get(i) : new Wave(i + 1, Map.of()));
            int totalWeight = batches.stream().mapToInt(Wave::weight).sum();
            List<List<EntityType<?>>> plan = new ObjectArrayList<>();
            int allocated = 0;
            long weight = 0;
            var cheapest = pool.stream().min(Comparator.comparingInt(enemies::get)).orElseThrow();
            for (Wave wave : batches) {
                weight += wave.weight;
                int end = (int) (budget * weight / totalWeight);
                long remaining = end - allocated;
                allocated = end;
                ObjectArrayList<EntityType<?>> batch = new ObjectArrayList<>();
                for (var entry : wave.fixed.entrySet()) {
                    for (int i = 0; i < entry.getValue(); i++) batch.add(entry.getKey());
                    remaining -= entry.getValue() * enemies.get(entry.getKey());
                }
                while (remaining > 0 || batch.isEmpty()) {
                    var type = Util.getRandom(pool, random);
                    if (enemies.get(type) > remaining) type = cheapest;
                    batch.add(type);
                    remaining -= enemies.get(type);
                }
                Util.shuffle(batch, random);
                plan.add(batch);
            }
            return plan;
        }
    }

    /// @param weight 本波占总分的相对权重。
    /// @param fixed  优先安排的敌怪及数量。
    public record Wave(int weight, Map<EntityType<?>, Integer> fixed) {
        static final Codec<Wave> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.intRange(1, 100000).fieldOf("weight").forGetter(Wave::weight),
                Codec.unboundedMap(BuiltInRegistries.ENTITY_TYPE.byNameCodec(), Codec.intRange(1, 128)).optionalFieldOf("fixed", Map.of()).forGetter(Wave::fixed)
        ).apply(b, Wave::new));
    }

    public record Reward(int threshold, int rolls, List<Item> items) {
        static final Codec<Reward> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("threshold").forGetter(Reward::threshold),
                Codec.intRange(1, 26).fieldOf("rolls").forGetter(Reward::rolls),
                BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("items").forGetter(Reward::items)
        ).apply(b, Reward::new));
    }

    public static final Codec<EliteRaidRules> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.unboundedMap(GamePhase.CODEC, Stage.CODEC).fieldOf("stages").forGetter(EliteRaidRules::stages),
            Codec.unboundedMap(ITEM, Codec.intRange(1, 100)).fieldOf("banners").forGetter(EliteRaidRules::banners),
            Reward.CODEC.listOf().fieldOf("rewards").forGetter(EliteRaidRules::rewards),
            POINTS.fieldOf("points_per_coin").forGetter(EliteRaidRules::pointsPerCoin),
            Codec.intRange(0, 100).fieldOf("omen_bonus").forGetter(EliteRaidRules::omenBonus)
    ).apply(b, EliteRaidRules::new));

    public EliteRaidRules {
        stages = Map.copyOf(stages);
        if (!stages.containsKey(GamePhase.BEFORE_SKELETRON))
            throw new IllegalArgumentException("Missing initial raid stage");
        if (rewards.stream().anyMatch(r -> r.items.isEmpty()) || rewards.stream().mapToInt(Reward::rolls).sum() > 26)
            throw new IllegalArgumentException("Invalid raid reward slots");
    }

    /// 未单独配置的进度沿用最近已解锁的时期。
    public Stage stage(GamePhase progress) {
        return stages.entrySet().stream()
                .filter(entry -> progress.isAtLeast(entry.getKey()))
                .max(Map.Entry.comparingByKey(Comparator.comparingInt(GamePhase::getOrder)))
                .orElseThrow().getValue();
    }

    /// 波次已在开战时确定，存档只需保留本场击杀和结算所需的数值。
    public record Settlement(Map<EntityType<?>, Integer> costs, List<Reward> rewards,
                             int pointsPerCoin, int omenBonus) {
        static final Codec<Settlement> CODEC = RecordCodecBuilder.create(b -> b.group(
                Codec.unboundedMap(BuiltInRegistries.ENTITY_TYPE.byNameCodec(), Codec.intRange(1, 100000)).fieldOf("costs").forGetter(Settlement::costs),
                Reward.CODEC.listOf().fieldOf("rewards").forGetter(Settlement::rewards),
                Codec.intRange(1, 100000).fieldOf("points_per_coin").forGetter(Settlement::pointsPerCoin),
                Codec.intRange(0, 100).fieldOf("omen_bonus").forGetter(Settlement::omenBonus)
        ).apply(b, Settlement::new));
    }

    public static final class Loader extends SimpleJsonResourceReloadListener {
        @Nullable
        private static EliteRaidRules current;

        public Loader() {
            super(new Gson(), DIRECTORY);
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> map, ResourceManager manager, ProfilerFiller profiler) {
            try {
                current = CODEC.parse(JsonOps.INSTANCE, map.get(ID)).getOrThrow(false, message -> {
                    throw new IllegalStateException(message);
                });
            } catch (RuntimeException error) {
                Confluence.LOGGER.error("Invalid elite raid rules, retaining previous settings", error);
            }
        }
    }

    @Nullable
    public static EliteRaidRules current() {
        return Loader.current;
    }
}
