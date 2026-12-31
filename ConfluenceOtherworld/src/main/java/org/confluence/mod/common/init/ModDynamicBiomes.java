package org.confluence.mod.common.init;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.confluence.lib.common.worldgen.biome.*;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.TownPopulation;
import org.confluence.mod.common.worldgen.structure.DungeonStructure;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.common.PortTags;

import java.util.Map;
import java.util.function.Predicate;

/// Confluence 的动态群系规则与优先级。
///
/// 计数机制与传播逻辑在 magiclib（{@link DynamicBiomeUtils}），这里只注册 Confluence 自己的语义：
/// 哪些方块算腐化/猩红/神圣、阈值多少、哪个群系优先。
public final class ModDynamicBiomes {
    /// 判定阈值：4096 个方块里有多少个才算这个群系
    public static final int BIOME_THRESHOLD = 256;
    /// 退出低于进入阈值，替换现有覆盖还需超过竞争差值，避免边界反复切换。
    public static final int EXIT_THRESHOLD = 204;
    public static final int REPLACEMENT_ADVANTAGE = 64;

    /// 常规环境仅在主世界按方块数量补充，真实群系命中时无需统计。
    public static final MiniBiomeType DESERT = MiniBiomeType.builder(Confluence.asResource("desert"))
            .biome(OverworldUtils::isDesert)
            .condition("commands.confluence.environment.requires.land", (level, pos) -> inOverworld(level) && !OverworldUtils.isOcean(level.getBiome(pos)))
            .threshold(ModDynamicBiomes::terrainThreshold)
            .count(ModBlockCounters.SAND, 1)
            .build();
    public static final MiniBiomeType SNOW = MiniBiomeType.builder(Confluence.asResource("snow"))
            .biome(OverworldUtils::isSnowy)
            .condition("commands.confluence.environment.requires.overworld", (level, pos) -> inOverworld(level))
            .threshold(ModDynamicBiomes::terrainThreshold)
            .count(ModBlockCounters.SNOW, 1)
            .build();
    public static final MiniBiomeType JUNGLE = MiniBiomeType.builder(Confluence.asResource("jungle"))
            .biome(OverworldUtils::isJungle)
            .condition("commands.confluence.environment.requires.overworld", (level, pos) -> inOverworld(level))
            .threshold(140)
            .count(ModBlockCounters.JUNGLE, 1)
            .build();
    public static final MiniBiomeType GLOWING_MUSHROOM = MiniBiomeType.builder(Confluence.asResource("glowing_mushroom"))
            .biome(OverworldUtils::isMushroom)
            .condition("commands.confluence.environment.requires.overworld", (level, pos) -> inOverworld(level))
            .threshold(100)
            .count(ModBlockCounters.GLOWING_MUSHROOM, 1)
            .build();
    public static final MiniBiomeType CORRUPTION = MiniBiomeType.builder(Confluence.asResource("corruption"))
            .biome(OverworldUtils::isCorruption)
            .condition("commands.confluence.environment.requires.overworld", (level, pos) -> inOverworld(level))
            .threshold(300)
            .score(query -> opposed(ModDynamicBiomes.CORRUPTION, query.biome()) ? 0 : infection(query).corruption())
            .build();
    public static final MiniBiomeType CRIMSON = MiniBiomeType.builder(Confluence.asResource("crimson"))
            .biome(OverworldUtils::isCrimson)
            .condition("commands.confluence.environment.requires.overworld", (level, pos) -> inOverworld(level))
            .threshold(300)
            .score(query -> opposed(ModDynamicBiomes.CRIMSON, query.biome()) ? 0 : infection(query).crimson())
            .build();
    public static final MiniBiomeType HALLOW = MiniBiomeType.builder(Confluence.asResource("hallow"))
            .biome(OverworldUtils::isHallow)
            .condition("commands.confluence.environment.requires.overworld", (level, pos) -> inOverworld(level))
            .threshold(125)
            .score(query -> opposed(ModDynamicBiomes.HALLOW, query.biome()) ? 0 : infection(query).hallow())
            .build();
    public static final MiniBiomeType FOREST = MiniBiomeType.builder(Confluence.asResource("forest"))
            .score(query -> OverworldUtils.isForest(query.biome()) && allowsForest(query) ? 1 : 0)
            .build();
    public static final MiniBiomeType DUNGEON = MiniBiomeType.builder(Confluence.asResource("dungeon"))
            .window(32, 24)
            .condition("commands.confluence.environment.requires.dungeon", (level, pos) ->
                    level instanceof ServerLevel server && inOverworld(server)
                            && pos.getY() < DungeonStructure.getUpperBoundsFloor1() && DungeonStructure.isInLoadedRoom(server, pos))
            .threshold(250)
            .count(ModBlockCounters.DUNGEON, 1)
            .build();

    /// 花岗岩洞按专属材料计数，保留人工构建的可能。
    public static final MiniBiomeType GRANITE_CAVE = MiniBiomeType
            .builder(Confluence.asResource("granite_cave"))
            .priority(500)
            .window(48, 32)
            .condition("commands.confluence.environment.requires.underground", (level, pos) -> OverworldUtils.belowSurface(pos.getY()))
            .threshold(60000, 126000)
            .count(ModBlockCounters.GRANITE, 1)
            .build();

    /// 方解石也存在于紫水晶洞，阈值仍需区分零散外壳与大理石区域。
    public static final MiniBiomeType MARBLE_CAVE = MiniBiomeType
            .builder(Confluence.asResource("marble_cave"))
            .priority(600)
            .window(32, 24)
            .condition("commands.confluence.environment.requires.underground", (level, pos) -> OverworldUtils.belowSurface(pos.getY()))
            .threshold(6000, 20000)
            .count(ModBlockCounters.MARBLE, 1)
            .build();

    public static final MiniBiomeType SPIDER_NEST = MiniBiomeType
            .builder(Confluence.asResource("spider_nest"))
            .priority(400)
            .window(16, 12)
            .condition("commands.confluence.environment.requires.underground", (level, pos) -> OverworldUtils.belowSurface(pos.getY()))
            .threshold(150, 600)
            .count(ModBlockCounters.SPIDER_NEST, 1)
            .build();

    public static final MiniBiomeType BEE_HIVE = MiniBiomeType
            .builder(Confluence.asResource("bee_hive"))
            .priority(300)
            .window(24, 16)
            .threshold(400, 2000)
            .count(ModBlockCounters.HIVE, 1)
            .count(ModBlockCounters.HONEY, 1)
            .build();

    public static final MiniBiomeType SHIMMER = MiniBiomeType
            .builder(Confluence.asResource("shimmer"))
            .priority(100)
            .window(32, 16)
            .condition("commands.confluence.environment.requires.shimmer", (level, pos) ->
                    inOverworld(level) && OverworldUtils.belowSurface(pos.getY())
                            && (!(level instanceof ServerLevel server) || !DungeonStructure.isInLoadedRoom(server, pos)))
            .threshold(40, 400)
            .count(ModBlockCounters.SHIMMER, 1)
            .build();

    /// 陨石存在与音乐优先级分开；挖除矿物后不再满足计数即退出。
    public static final MiniBiomeType METEORITE = MiniBiomeType
            .builder(Confluence.asResource("meteorite"))
            .priority(250)
            .window(32, 24)
            .threshold(3000, 12000)
            .count(ModBlockCounters.METEORITE, 1)
            .build();

    public static final MiniBiomeType GRAVEYARD = MiniBiomeType
            .builder(Confluence.asResource("graveyard"))
            .priority(800)
            .window(16, 12)
            .threshold(7, 32)
            .count(ModBlockCounters.TOMB, 1)
            .offset(ModBlockCounters.SUNFLOWER, 1)
            .build();

    /// 服务端统计附近活动的城镇 NPC，包含老人、旅商和宠物。
    public static final MiniBiomeType TOWN = MiniBiomeType
            .builder(Confluence.asResource("town"))
            .priority(200)
            .window(64, 32)
            .condition("commands.confluence.environment.requires.server", (level, pos) -> level instanceof ServerLevel)
            .threshold(NPCSpawner.TOWN_NPC_THRESHOLD, 8)
            .provider((level, pos) -> level instanceof ServerLevel serverLevel
                    ? TownPopulation.count(serverLevel, pos) : 0)
            .build();

    private static final Map<TagKey<Biome>, MiniBiomeType> TAGS = new Object2ObjectOpenHashMap<>();
    private static final Map<ResourceKey<Biome>, Predicate<Sample>> VARIANTS = new Reference2ObjectOpenHashMap<>();

    private ModDynamicBiomes() {
    }

    /// 强制触发本类的静态初始化，完成规则与优先级注册。
    ///
    /// 必须在**任何世界加载之前**调用（与 {@link ModBlockCounters#init()} 一起）。
    public static void init() {
        ModBlockCounters.init(); // 计数器先注册：计数数组长度在第一个 section 创建时固化

        // 可蔓延（邪恶 / 神圣）群系：区块净化时回滚到备份的纯净群系
        DynamicBiomeUtils.registerSpreadable(biome -> biome.is(ModTags.Biomes.SPREADABLE));

        // 优先级，数字小的优先
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_HALLOW_TUNDRA, 100);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_CORRUPTION_TUNDRA, 200);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_CRIMSON_TUNDRA, 300);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_HALLOW_DESERT, 400);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_CORRUPTION_DESERT, 500);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_CRIMSON_DESERT, 600);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_HALLOW, 700);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_CORRUPTION, 800);
        DynamicBiomeUtils.registerPriority(ModBiomes.THE_CRIMSON, 900);
        DynamicBiomeUtils.registerPriority(ModBiomes.GLOWING_MUSHROOM, 1000);

        DynamicBiomeUtils.registerRule(ModDynamicBiomes::judge);

        DynamicBiomeUtils.registerCounter(ModBlockCounters.CORRUPT, true);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.CRIMSON, true);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.HALLOW, true);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.GLOWING_MUSHROOM, true);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.CORRUPT_SAND, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.CORRUPT_ICE, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.CRIMSON_SAND, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.CRIMSON_ICE, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.HALLOW_SAND, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.HALLOW_ICE, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.SUNFLOWER, false);
        DynamicBiomeUtils.registerCounter(ModBlockCounters.WATER, false);

        // 天然感染区域的净化底图；后续动态感染使用生成时保存的逐点底图。
        DynamicBiomeUtils.registerPureBiome(ModBiomes.THE_HALLOW_DESERT, Biomes.DESERT);
        DynamicBiomeUtils.registerPureBiome(ModBiomes.THE_CORRUPTION_DESERT, Biomes.DESERT);
        DynamicBiomeUtils.registerPureBiome(ModBiomes.THE_CRIMSON_DESERT, Biomes.DESERT);
        DynamicBiomeUtils.registerPureBiome(ModBiomes.THE_HALLOW_TUNDRA, Biomes.SNOWY_PLAINS);
        DynamicBiomeUtils.registerPureBiome(ModBiomes.THE_CORRUPTION_TUNDRA, Biomes.SNOWY_PLAINS);
        DynamicBiomeUtils.registerPureBiome(ModBiomes.THE_CRIMSON_TUNDRA, Biomes.SNOWY_PLAINS);

        MiniBiome.register(SHIMMER);
        MiniBiome.register(TOWN);
        MiniBiome.register(BEE_HIVE);
        MiniBiome.register(SPIDER_NEST);
        MiniBiome.register(GRANITE_CAVE);
        MiniBiome.register(MARBLE_CAVE);
        MiniBiome.register(METEORITE);
        MiniBiome.register(GRAVEYARD);
        MiniBiome.register(DUNGEON);
        MiniBiome.register(FOREST);
        register(DESERT, PortTags.Biomes.IS_DESERT);
        register(SNOW, PortTags.Biomes.IS_SNOWY);
        register(JUNGLE, PortTags.Biomes.IS_JUNGLE);
        register(GLOWING_MUSHROOM, PortTags.Biomes.IS_MUSHROOM);
        register(CORRUPTION, ModTags.Biomes.THE_CORRUPTION);
        register(CRIMSON, ModTags.Biomes.THE_CRIMSON);
        register(HALLOW, ModTags.Biomes.THE_HALLOW);
        registerFamily(CORRUPTION, ModBiomes.THE_CORRUPTION, ModBiomes.THE_CORRUPTION_DESERT, ModBiomes.THE_CORRUPTION_TUNDRA);
        registerFamily(CRIMSON, ModBiomes.THE_CRIMSON, ModBiomes.THE_CRIMSON_DESERT, ModBiomes.THE_CRIMSON_TUNDRA);
        registerFamily(HALLOW, ModBiomes.THE_HALLOW, ModBiomes.THE_HALLOW_DESERT, ModBiomes.THE_HALLOW_TUNDRA);
        VARIANTS.put(ModBiomes.GLOWING_MUSHROOM, sample -> sample.is(GLOWING_MUSHROOM));
    }

    /// 输入为同一窗口内的计数。神圣与两种邪恶分别抵消，腐化、猩红互不抵消。
    public static Influence influence(int corruption, int crimson, int hallow, int sunflowers) {
        int reduction = sunflowers * 64;
        corruption = Math.max(0, corruption - reduction);
        crimson = Math.max(0, crimson - reduction);
        return new Influence(
                Math.max(0, corruption - hallow), Math.max(0, crimson - hallow),
                Math.max(0, hallow - corruption - crimson)
        );
    }

    /// 同一位置的多个判定共用窗口与感染结果，只在当前调用期间持有。
    public static Sample sample(LevelReader level, BlockPos pos) {
        return new Sample(level, pos, null);
    }

    /// 使用调用方已取得的实际群系创建当前位置的短期查询，避免重复读取群系。
    public static Sample sample(LevelReader level, BlockPos pos, Holder<Biome> biome) {
        return new Sample(level, pos, biome);
    }

    /// 实际群系已属于对立阵营时，不允许指定感染环境通过方块计数生效。
    static boolean opposed(MiniBiomeType type, Holder<Biome> biome) {
        return type == HALLOW && OverworldUtils.isEvil(biome)
                || (type == CORRUPTION || type == CRIMSON) && OverworldUtils.isHallow(biome);
    }

    private static boolean inOverworld(LevelReader level) {
        return level instanceof Level world && world.dimension() == OverworldUtils.dimension();
    }

    private static int terrainThreshold() {
        return ModSecretSeeds.SKYBLOCK.match() ? 300 : 1500;
    }

    private static boolean allowsForest(MiniBiome.Query query) {
        return !inOverworld(query.level()) || !(query.is(DESERT) || query.is(SNOW) || query.is(JUNGLE)
                || query.is(GLOWING_MUSHROOM) || query.is(HALLOW) || query.is(CORRUPTION) || query.is(CRIMSON));
    }

    private static Influence infection(MiniBiome.Query query) {
        if (query instanceof Sample sample && sample.infection != null) {
            return sample.infection;
        }
        int[] counts = query.counts(MiniBiome.WINDOW_RADIUS, MiniBiome.WINDOW_HALF_HEIGHT);
        Influence result = influence(
                counts[ModBlockCounters.CORRUPT.index()], counts[ModBlockCounters.CRIMSON.index()],
                counts[ModBlockCounters.HALLOW.index()], counts[ModBlockCounters.SUNFLOWER.index()]
        );
        if (query instanceof Sample sample) {
            sample.infection = result;
        }
        return result;
    }

    private static void register(MiniBiomeType type, TagKey<Biome> tag) {
        MiniBiome.register(type);
        TAGS.put(tag, type);
    }

    private static void registerFamily(
            MiniBiomeType family, ResourceKey<Biome> normal, ResourceKey<Biome> desert, ResourceKey<Biome> snow
    ) {
        VARIANTS.put(normal, sample -> sample.is(family));
        VARIANTS.put(desert, sample -> sample.is(family) && sample.is(DESERT));
        VARIANTS.put(snow, sample -> sample.is(family) && sample.is(SNOW));
    }

    /// Confluence 的判定规则。返回 null 表示这个 section 保持原版群系。
    private static @Nullable Holder<Biome> judge(SectionContext context) {
        BlockCounts counts = context.counts();
        Influence influence = influence(
                ModBlockCounters.CORRUPT.get(counts), ModBlockCounters.CRIMSON.get(counts),
                ModBlockCounters.HALLOW.get(counts), ModBlockCounters.SUNFLOWER.get(counts)
        );
        int corrupt = influence.corruption();
        int crimson = influence.crimson();
        int hallow = influence.hallow();
        int water = ModBlockCounters.WATER.get(counts);
        int mushroom = ModBlockCounters.GLOWING_MUSHROOM.get(counts);
        Holder<Biome> current = context.currentBiome();
        Family previous = OverworldUtils.isCorruption(current) ? Family.CORRUPTION
                : OverworldUtils.isCrimson(current) ? Family.CRIMSON
                : OverworldUtils.isHallow(current) ? Family.HALLOW
                : OverworldUtils.isMushroom(current) ? Family.MUSHROOM : Family.NONE;
        Family winner = Family.NONE;
        int strongest = BIOME_THRESHOLD - 1;
        // 相同强度使用固定次序；已有覆盖在退出阈值以上时享有替换差值。
        if (hallow > strongest) {
            winner = Family.HALLOW;
            strongest = hallow;
        }
        if (corrupt > strongest) {
            winner = Family.CORRUPTION;
            strongest = corrupt;
        }
        if (crimson > strongest) {
            winner = Family.CRIMSON;
            strongest = crimson;
        }
        if (mushroom > strongest) {
            winner = Family.MUSHROOM;
            strongest = mushroom;
        }
        int previousStrength = switch (previous) {
            case CORRUPTION -> corrupt;
            case CRIMSON -> crimson;
            case HALLOW -> hallow;
            case MUSHROOM -> mushroom;
            case NONE -> -1;
        };
        if (
                previous != Family.NONE && previousStrength >= EXIT_THRESHOLD
                        && (winner == Family.NONE || strongest < previousStrength + REPLACEMENT_ADVANTAGE)
        ) {
            winner = previous;
        }
        if (winner == Family.NONE) return null;

        HolderLookup.RegistryLookup<Biome> lookup = context.lookup();
        if (winner == Family.MUSHROOM) {
            return lookup.getOrThrow(ModBiomes.GLOWING_MUSHROOM);
        }
        ResourceKey<Biome> normal;
        ResourceKey<Biome> desert;
        ResourceKey<Biome> snow;
        int sand;
        int ice;
        switch (winner) {
            case CORRUPTION -> {
                normal = ModBiomes.THE_CORRUPTION;
                desert = ModBiomes.THE_CORRUPTION_DESERT;
                snow = ModBiomes.THE_CORRUPTION_TUNDRA;
                sand = ModBlockCounters.CORRUPT_SAND.get(counts);
                ice = ModBlockCounters.CORRUPT_ICE.get(counts);
            }
            case CRIMSON -> {
                normal = ModBiomes.THE_CRIMSON;
                desert = ModBiomes.THE_CRIMSON_DESERT;
                snow = ModBiomes.THE_CRIMSON_TUNDRA;
                sand = ModBlockCounters.CRIMSON_SAND.get(counts);
                ice = ModBlockCounters.CRIMSON_ICE.get(counts);
            }
            default -> {
                normal = ModBiomes.THE_HALLOW;
                desert = ModBiomes.THE_HALLOW_DESERT;
                snow = ModBiomes.THE_HALLOW_TUNDRA;
                sand = ModBlockCounters.HALLOW_SAND.get(counts);
                ice = ModBlockCounters.HALLOW_ICE.get(counts);
            }
        }
        if (
                context.originalBiomeIs(biome -> biome.is(Biomes.DESERT))
                        || sand - water >= (current.is(desert) ? EXIT_THRESHOLD : BIOME_THRESHOLD)
        ) {
            return lookup.getOrThrow(desert);
        }
        if (
                context.originalBiomeIs(biome -> biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.ICE_SPIKES)
                        || biome.is(BiomeTags.SPAWNS_SNOW_FOXES))
                        || ice >= (current.is(snow) ? EXIT_THRESHOLD : BIOME_THRESHOLD)
        ) {
            return lookup.getOrThrow(snow);
        }
        return lookup.getOrThrow(normal);
    }

    public record Influence(int corruption, int crimson, int hallow) {}

    public static class Sample extends MiniBiome.Query {
        private @Nullable Influence infection;

        /// 子类可复用环境判定并提供批量窗口统计，biome 为空时按位置延迟读取。
        protected Sample(LevelReader level, BlockPos pos, @Nullable Holder<Biome> biome) {
            super(level, pos, biome);
        }

        public boolean isEvil() {
            return is(CORRUPTION) || is(CRIMSON);
        }

        public boolean isUndergroundDesert() {
            return OverworldUtils.belowSurface(pos().getY()) && is(DESERT) && !is(DUNGEON);
        }

        /// 实际群系标签优先，主世界中仅已登记的标签参与环境判定，森林还需排除覆盖环境。
        public boolean matches(TagKey<Biome> tag) {
            if (!inOverworld(level()) || !BlockCounters.isEnabled()) {
                return biome().is(tag);
            }
            if (tag.equals(ModTags.Biomes.IS_FOREST) || tag.equals(PortTags.Biomes.IS_FOREST)) {
                return biome().is(tag) && allowsForest(this);
            }
            MiniBiomeType type = TAGS.get(tag);
            return biome().is(tag) || type != null && is(type);
        }

        /// 实际群系键直接命中，主世界额外匹配已登记的组合群系。
        public boolean matches(ResourceKey<Biome> key) {
            if (biome().is(key)) return true;
            Predicate<Sample> rule = VARIANTS.get(key);
            return rule != null && inOverworld(level()) && BlockCounters.isEnabled() && rule.test(this);
        }
    }

    private enum Family {
        NONE,
        CORRUPTION,
        CRIMSON,
        HALLOW,
        MUSHROOM
    }
}
