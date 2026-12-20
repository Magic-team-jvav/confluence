package org.confluence.mod.common.data.gen;

import com.mojang.serialization.JsonOps;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.gameevent.EliteRaidRules;
import org.confluence.mod.common.init.entity.MonsterEntities;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/// 精锐劫掠的默认分值与各时期候选阵容。
public final class EliteRaidProvider implements DataProvider {
    private final PackOutput.PathProvider paths;

    public EliteRaidProvider(PackOutput output) {
        paths = output.createPathProvider(PackOutput.Target.DATA_PACK, EliteRaidRules.DIRECTORY);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        // TODO 确认各期预算、敌怪分值和挑战倍率后调整默认值。
        var stages = Map.ofEntries(
                stage(GamePhase.BEFORE_SKELETRON)
                        .budget(300)
                        .waves(3, 6)
                        .enemy(MonsterEntities.MOUNTAINEER, 10)
                        .enemy(MonsterEntities.USURPER, 15)
                        .enemy(MonsterEntities.MOUNTAINEER_GOLDEN, 20)
                        .enemy(MonsterEntities.VINDICATOR_GOLDEN, 25)
                        .enemy(MonsterEntities.PILLAGER_GOLDEN, 25)
                        .build(),
                stage(GamePhase.WALL_OF_FLESH)
                        .budget(600)
                        .waves(5, 8)
                        .enemy(MonsterEntities.USURPER, 15)
                        .enemy(MonsterEntities.MOUNTAINEER_GOLDEN, 20)
                        .enemy(MonsterEntities.VINDICATOR_GOLDEN, 25)
                        .enemy(MonsterEntities.PILLAGER_GOLDEN, 25)
                        .enemy(MonsterEntities.ICEOLOGER, 35)
                        .enemy(MonsterEntities.GEOMANCER, 35)
                        .enemy(MonsterEntities.ENCHANTER, 40)
                        .enemy(MonsterEntities.AIR_RAIDER, 40)
                        .build(),
                stage(GamePhase.PLANTERA)
                        .budget(900)
                        .waves(6, 9)
                        .enemy(MonsterEntities.VINDICATOR_GOLDEN, 25)
                        .enemy(MonsterEntities.PILLAGER_GOLDEN, 25)
                        .enemy(MonsterEntities.ICEOLOGER, 35)
                        .enemy(MonsterEntities.GEOMANCER, 35)
                        .enemy(MonsterEntities.ENCHANTER, 40)
                        .enemy(MonsterEntities.AIR_RAIDER, 40)
                        .enemy(MonsterEntities.MOUNTAINEER_DIAMOND, 35)
                        .enemy(MonsterEntities.VINDICATOR_DIAMOND, 45)
                        .enemy(MonsterEntities.PILLAGER_DIAMOND, 45)
                        .enemy(MonsterEntities.ROYAL_GUARD, 55)
                        .build(),
                stage(GamePhase.GOLEM)
                        .budget(1200)
                        .waves(7, 10)
                        .enemy(MonsterEntities.ICEOLOGER, 35)
                        .enemy(MonsterEntities.GEOMANCER, 35)
                        .enemy(MonsterEntities.ENCHANTER, 40)
                        .enemy(MonsterEntities.AIR_RAIDER, 40)
                        .enemy(MonsterEntities.MOUNTAINEER_DIAMOND, 35)
                        .enemy(MonsterEntities.VINDICATOR_DIAMOND, 45)
                        .enemy(MonsterEntities.PILLAGER_DIAMOND, 45)
                        .enemy(MonsterEntities.ROYAL_GUARD, 55)
                        .enemy(MonsterEntities.RAID_ILLUSIONER, 60)
                        .enemy(MonsterEntities.NAVIGATOR, 65)
                        .build()
        );
        // TODO 补充可用旗帜、奖励门槛与物品池。
        var rules = new EliteRaidRules(stages, Map.of(), List.of(), 100, 25);
        var json = EliteRaidRules.CODEC.encodeStart(JsonOps.INSTANCE, rules).getOrThrow(false, message -> {
            throw new IllegalStateException(message);
        });
        return DataProvider.saveStable(output, json, paths.json(EliteRaidRules.ID));
    }

    @Override
    public String getName() {
        return "Confluence Elite Raid";
    }

    private static StageBuilder stage(GamePhase phase) {
        return new StageBuilder(phase);
    }

    /// 每个时期单独声明候选敌怪及其分值，固定波次按添加顺序从第一波开始。
    private static final class StageBuilder {
        private final GamePhase phase;
        private final Map<EntityType<?>, Integer> enemies = new LinkedHashMap<>();
        private final List<EliteRaidRules.Wave> waves = new ArrayList<>();
        private int budget;
        private int minWaves;
        private int maxWaves;

        private StageBuilder(GamePhase phase) {
            this.phase = phase;
        }

        private StageBuilder budget(int points) {
            budget = points;
            return this;
        }

        private StageBuilder waves(int min, int max) {
            minWaves = min;
            maxWaves = max;
            return this;
        }

        private StageBuilder enemy(Supplier<? extends EntityType<?>> type, int points) {
            if (enemies.putIfAbsent(type.get(), points) != null)
                throw new IllegalArgumentException("Duplicate raid enemy in " + phase);
            return this;
        }

        private StageBuilder wave(int weight, Map<EntityType<?>, Integer> fixed) {
            waves.add(new EliteRaidRules.Wave(weight, fixed));
            return this;
        }

        private Map.Entry<GamePhase, EliteRaidRules.Stage> build() {
            return Map.entry(phase, new EliteRaidRules.Stage(budget, minWaves, maxWaves, enemies, waves));
        }
    }
}
