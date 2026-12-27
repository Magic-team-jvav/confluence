package org.confluence.mod.common.entity.npc.mood;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.entity.NpcEntities;

import java.util.List;
import java.util.Map;

/// 每个 NPC 的邻居、群系偏好与人口规则由同一份 data/confluence/npc/moods/<npc>.json 提供。
public final class MoodData {
    private static volatile Map<EntityType<?>, Preferences> preferences = Map.of();
    private static volatile int revision;

    private MoodData() {
    }

    /// 成功应用偏好数据后递增，已打开的服务不能继续使用重载前的报价。
    public static int getRevision() {
        return revision;
    }

    /// 按居民实体类型查询其明确配置的邻居偏好，未配置时返回空表。
    public static Map<EntityType<?>, Mood> getMoodsFor(EntityType<?> npcType) {
        return getPreferences(npcType).neighbors();
    }

    /// 按居民实体类型查询群系偏好，未配置时返回空列表。
    public static List<BiomeEntry> getBiomeMoodsFor(EntityType<?> npcType) {
        return getPreferences(npcType).biomes();
    }

    static Preferences getPreferences(EntityType<?> npcType) {
        return preferences.getOrDefault(npcType, Preferences.DEFAULT);
    }

    public record Entry(Mood mood, EntityType<?> target) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(b -> b.group(
                Mood.CODEC.fieldOf("mood").forGetter(Entry::mood),
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("target").forGetter(Entry::target)
        ).apply(b, Entry::new));
    }

    public record BiomeEntry(Mood mood, TagKey<Biome> biome) {
        public static final Codec<BiomeEntry> CODEC = RecordCodecBuilder.create(b -> b.group(
                Mood.CODEC.fieldOf("mood").forGetter(BiomeEntry::mood),
                TagKey.hashedCodec(Registries.BIOME).fieldOf("biome").forGetter(BiomeEntry::biome)
        ).apply(b, BiomeEntry::new));
    }

    /// 近邻或远邻任一组达到最低人数即可。偏好按职业去重，拥挤程度仍按实际人数计算。
    /// 独处优惠和每人拥挤加价的单位为百分比，0 表示不修正。
    public record Population(
            int minimumNeighbors, int maxScoredNeighbors, int solitudeBonus, int crowdingPenalty
    ) {
        public static final Population DEFAULT = new Population(0, Integer.MAX_VALUE, 5, 5);
        public static final Codec<Population> CODEC = RecordCodecBuilder.create(b -> b.group(
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("minimum_neighbors", DEFAULT.minimumNeighbors()).forGetter(Population::minimumNeighbors),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("max_scored_neighbors", DEFAULT.maxScoredNeighbors()).forGetter(Population::maxScoredNeighbors),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("solitude_bonus", DEFAULT.solitudeBonus()).forGetter(Population::solitudeBonus),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("crowding_penalty", DEFAULT.crowdingPenalty()).forGetter(Population::crowdingPenalty)
        ).apply(b, Population::new));
    }

    public record Profile(List<Entry> neighbors, List<BiomeEntry> biomes, Population population) {
        public static final Codec<Profile> CODEC = RecordCodecBuilder.create(b -> b.group(
                Entry.CODEC.listOf().optionalFieldOf("neighbors", List.of()).forGetter(Profile::neighbors),
                BiomeEntry.CODEC.listOf().optionalFieldOf("biomes", List.of()).forGetter(Profile::biomes),
                Population.CODEC.optionalFieldOf("population", Population.DEFAULT).forGetter(Profile::population)
        ).apply(b, Profile::new));

        public Profile(List<Entry> neighbors, List<BiomeEntry> biomes) {
            this(neighbors, biomes, Population.DEFAULT);
        }
    }

    record Preferences(
            Map<EntityType<?>, Mood> neighbors, List<BiomeEntry> biomes, Population population
    ) {
        private static final Preferences DEFAULT = new Preferences(Map.of(), List.of(), Population.DEFAULT);

        /// 变种有独立偏好时优先使用，否则继承该职业的关系。
        Mood neighborMood(EntityType<?> type) {
            Mood exact = neighbors.get(type);
            return exact != null ? exact : neighbors.getOrDefault(NpcEntities.getProfession(type), Mood.NEUTRAL);
        }
    }

    public static final class Loader extends SimpleJsonResourceReloadListener {
        public Loader() {
            super(new GsonBuilder().create(), "npc/moods");
        }

        @Override
        protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
            var loaded = new Reference2ObjectOpenHashMap<EntityType<?>, Preferences>();
            List<String> errors = new ObjectArrayList<>();
            for (var resource : resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
                ResourceLocation npcId = resource.getKey();
                EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(npcId).orElse(null);
                if (type == null) {
                    errors.add("Cannot load NPC mood " + npcId + ": entity type is not registered");
                    continue;
                }
                DataResult<Profile> decoded = Profile.CODEC.parse(JsonOps.INSTANCE, resource.getValue());
                if (decoded.result().isEmpty()) {
                    errors.add("Cannot load NPC mood " + npcId + ": "
                            + decoded.error().map(DataResult.PartialResult::message).orElse("unknown decode error"));
                    continue;
                }
                Profile profile = decoded.result().orElseThrow();
                var neighbors = new Reference2ObjectOpenHashMap<EntityType<?>, Mood>();
                for (Entry entry : profile.neighbors()) {
                    if (neighbors.putIfAbsent(entry.target(), entry.mood()) != null) {
                        errors.add("Cannot load NPC mood " + npcId + ": duplicate target " + BuiltInRegistries.ENTITY_TYPE.getKey(entry.target()));
                    }
                }
                loaded.put(type, new Preferences(Reference2ObjectMaps.unmodifiable(neighbors), List.copyOf(profile.biomes()), profile.population()));
            }
            if (!errors.isEmpty()) {
                errors.forEach(Confluence.LOGGER::error);
                Confluence.LOGGER.error("NPC mood reload was rejected; the previous valid table remains active");
                return;
            }
            preferences = Reference2ObjectMaps.unmodifiable(loaded);
            revision++;
        }
    }
}
