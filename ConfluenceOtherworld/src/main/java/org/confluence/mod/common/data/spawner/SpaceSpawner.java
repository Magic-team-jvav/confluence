package org.confluence.mod.common.data.spawner;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import org.confluence.lib.util.LibUtils;
import org.confluence.lib.util.NaturalSpawnerUtils;
import org.confluence.mod.common.entity.npc.TownPopulation;
import org.confluence.mod.common.init.entity.CreatureSpawnPlacements;
import org.confluence.mod.util.OverworldUtils;

public class SpaceSpawner implements CustomSpawner {
    private final String source;
    private final int minSeconds;
    private final int maxSeconds;
    private final int localLimit;
    private int nextTick;

    /// 每个太空生成池独立计时，附近数量上限受区块刷怪倍率影响。
    public SpaceSpawner(String pool, int minSeconds, int maxSeconds, int localLimit) {
        this.source = pool;
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
        this.localLimit = localLimit;
    }

    @Override
    public int tick(ServerLevel level, boolean spawnEnemies, boolean spawnFriendlies) {
        if (!spawnEnemies || --nextTick > 0) return 0;
        RandomSource random = level.random;
        nextTick = Mth.randomBetweenInclusive(random, minSeconds, maxSeconds) * 20;

        Long2ObjectMap<NaturalSpawnerUtils.ChunkSpawnData> map = NaturalSpawnerUtils.getDimensionChunkSpawnData(level.dimension());
        if (map == null) return 0;

        int count = 0;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || OverworldUtils.belowSpace(player.getY()) || TownPopulation.suppressesSpawn(player))
                continue;
            BlockPos pos = player.blockPosition();
            NaturalSpawnerUtils.ChunkSpawnData data = map.getOrDefault(player.chunkPosition().toLong(), NaturalSpawnerUtils.ChunkSpawnData.DEFAULT);
            var spawnerData = CreatureSpawnPlacements.INSTANCE.custom(level, pos, source);
            if (spawnerData.isEmpty()) continue;
            for (int i = 0; i < 4; i++) {
                var optional = spawnerData.getRandom(random);
                if (optional.isPresent()) {
                    int j = spawnGroup(level, pos, data, optional.get());
                    if (j > 0) {
                        count += j;
                        break;
                    }
                }
            }
        }

        return count;
    }

    private int spawnGroup(ServerLevel level, BlockPos pos, NaturalSpawnerUtils.ChunkSpawnData csd, MobSpawnSettings.SpawnerData sd) {
        RandomSource random = level.random;
        int i = 0;
        DifficultyInstance difficulty = level.getCurrentDifficultyAt(pos);
        if (LibUtils.getDifficultyId(level) * 0.75F * csd.speedMultiplier() > random.nextFloat() * 3) {
            BlockPos spawnPos = pos.offset(
                    -25 + random.nextInt(51),
                    15 + random.nextInt(15),
                    -25 + random.nextInt(51)
            );
            if (level.getEntities(sd.type, new AABB(spawnPos).inflate(36.0, 36.0, 36.0), EntitySelector.NO_SPECTATORS).size() < csd.getCount(localLimit)) {
                BlockState blockState = level.getBlockState(spawnPos);
                FluidState fluidState = level.getFluidState(spawnPos);
                if (SpawnPlacements.isSpawnPositionOk(sd.type, level, spawnPos) &&
                        NaturalSpawner.isValidEmptySpawnBlock(level, spawnPos, blockState, fluidState, sd.type) &&
                        SpawnPlacements.checkSpawnRules(sd.type, level, MobSpawnType.SPAWNER, spawnPos, random)
                ) {
                    SpawnGroupData spawnGroupData = null;
                    int amount = Mth.randomBetweenInclusive(random, sd.minCount, sd.maxCount);

                    for (int j = 0; j < amount; j++) {
                        Entity entity = sd.type.create(level);
                        if (entity != null) {
                            entity.moveTo(SpawnPlacements.getPlacementType(sd.type).adjustSpawnPosition(level, spawnPos), 0.0F, 0.0F);
                            if (entity instanceof Mob mob) {
                                spawnGroupData = mob.finalizeSpawn(level, difficulty, MobSpawnType.NATURAL, spawnGroupData);
                            }
                            level.addFreshEntityWithPassengers(entity);
                            i++;
                        }
                    }
                }
            }
        }
        return i;
    }
}
