package org.confluence.mod.common.worldgen.biome.injector;

import com.google.common.base.Suppliers;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.worldgen.BannedBiomeNoiseBasedChunkGenerator;
import org.confluence.mod.common.worldgen.TheEndBiomeHolder;
import org.confluence.mod.common.worldgen.biome.*;
import org.confluence.mod.mixed.IInjectBiomeSource;
import org.confluence.mod.mixed.IInjectChunkGenerator;
import org.confluence.mod.util.OverworldUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

public final class ConfluenceBiomeInjector {
    private static final List<BiomeRegion> OVERWORLD_REGIONS = new ArrayList<>();
    private static final List<BiomeRegion> NETHER_REGIONS = new ArrayList<>();
    private static boolean bootstrapped;

    private ConfluenceBiomeInjector() {}

    /// 登记本模组的区域。区域顺序即区域表顺序，也决定同权重时的索引，必须保持稳定。
    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        bootstrapped = true;

        // 邪恶群系：两个区域始终登记，索引与布局完全一致；
        // 具体出现哪一个由 install() 按世界旗标做群系键重映射决定。
        OVERWORLD_REGIONS.add(new TheCorruptionRegion());
        OVERWORLD_REGIONS.add(new TheCrimsonRegion());
        OVERWORLD_REGIONS.add(new GlowingMushroomRegion());

        NETHER_REGIONS.add(new AshForestRegion());
        NETHER_REGIONS.add(new AshWastelandRegion());

        Confluence.LOGGER.info("Registered {} overworld biome regions and {} nether biome regions", OVERWORLD_REGIONS.size(), NETHER_REGIONS.size());
    }

    public static List<BiomeRegion> regionsOf(BiomeRegionType type) {
        bootstrap();
        return switch (type) {
            case OVERWORLD -> List.copyOf(OVERWORLD_REGIONS);
            case NETHER -> List.copyOf(NETHER_REGIONS);
        };
    }

    /// 在 `ServerAboutToStartEvent` 里调用。
    ///
    /// 时序依据：NeoForge 在 `DedicatedServer#initServer` / `IntegratedServer#initServer` 里
    /// 于 `loadLevel()` **之前**触发该事件，而 `possibleBiomes()` 的首次求值发生在
    /// `loadLevel() -> createLevels()` 之后，因此这里改 `collectPossibleBiomes` 一定生效。
    public static void install(MinecraftServer server) {
        bootstrap();
        RegistryAccess access = server.registryAccess();
        Registry<Biome> biomeRegistry = access.registryOrThrow(Registries.BIOME);
        long seed = server.getWorldData().worldGenOptions().seed();
        // 「不是蜜蜂」世界里不做邪恶群系互换，保留腐化与猩红同时存在 ——
        // 这是替换 TerraBlender 之前的既有行为（原 OverworldUtils#replaceBiome 只在 else 分支里取互换对）。
        boolean allowEvilRemap = !ModSecretSeeds.NOT_THE_BEES.match(server);
        Map<BiomeSource, BiomeSourceHandler> handlers = new Reference2ObjectOpenHashMap<>();

        for (Map.Entry<ResourceKey<LevelStem>, LevelStem> stemEntry : access.registryOrThrow(Registries.LEVEL_STEM).entrySet()) {
            LevelStem stem = stemEntry.getValue();
            Holder<DimensionType> dimensionType = stem.type();

            // 地表规则：只给生成器登记「用哪一类规则」，**不在这里拼**。
            //
            // `NoiseGeneratorSettings#surfaceRule` 是可变字段，lithostitched 的
            // `AddSurfaceRuleModifier`（在 initServer 内、本事件之后）和 Enderscape 的
            // `createLevels` TAIL mixin 都会往里注入，而且都晚于 install。若在这里把
            // `compose(category, 当前值)` 烘焙成固定对象，那些晚到的注入会被整个丢掉
            // —— 表现就是依赖 lithostitched 的模组的末地地表规则失效。
            //
            // 所以拼接延迟到 `NoiseBasedChunkGeneratorMixin` 每次读取 `surfaceRule()` 时进行，
            // 参数就是当场读到的那份规则（已含别人的注入）。详见 `SurfaceRuleRegistry` 类文档。
            if (stem.generator() instanceof IInjectChunkGenerator injectGenerator) {
                SurfaceRuleRegistry.Category category = SurfaceRuleRegistry.categoryOf(dimensionType);
                if (category != null) {
                    injectGenerator.confluence$setSurfaceRulesTransform(rules -> SurfaceRuleRegistry.compose(category, rules));
                }
                BiomeSource source = injectGenerator.confluence$getGenerationBiomeSource();
                if (source instanceof IInjectBiomeSource injectSource) {
                    BiomeRegionType type = BiomeRegionType.byDimensionType(dimensionType);
                    if (type == null) {
                        continue;
                    }
                    BiomeSourceHandler handler = createRegionHandler(type, seed, biomeRegistry, injectSource, injectGenerator, allowEvilRemap);
                    handlers.put(source, handler);
                    // TerraBlender 的 MixinNoiseBasedChunkGenerator 会 clone 这个 source 再拿去
                    // `fillBiomesFromNoise`（见 BiomeSourceInjector 的注释）。clone 在按实例身份
                    // 索引的注册表里查不到处理器，会把原版群系写进区块；而建面时
                    // `SurfaceRules#isBiome` 读的就是区块里存下来的群系。
                    // 把处理器再写一份到实例字段上，`Object.clone()` 会连带复制，
                    // clone 因此仍能命中，地表规则不会因为装了 TerraBlender 而失效。
                    injectSource.confluence$setHandler(handler);
                } else if (source instanceof TheEndBiomeSource) {
                    handlers.put(source, TheEndBiomeHolder.handler());
                }
            }
        }

        BiomeSourceInjector.setHandlers(handlers);
    }

    public static void uninstall() {
        BiomeSourceInjector.uninstall();
    }

    private static BiomeSourceHandler createRegionHandler(BiomeRegionType type, long seed, Registry<Biome> biomeRegistry, IInjectBiomeSource injectSource, IInjectChunkGenerator injectGenerator, boolean allowEvilRemap) {
        ResourceKey<Biome> from = null;
        ResourceKey<Biome> to = null;

        BannedBiomeNoiseBasedChunkGenerator bannedGenerator = injectGenerator.confluence$getBannedGenerator();
        if (bannedGenerator == null) {
            if (type == BiomeRegionType.OVERWORLD && allowEvilRemap) {
                Pair<Holder<Biome>, Holder<Biome>> pair = injectSource.confluence$getBiomePair();
                if (pair != null && pair.getFirst() != null && pair.getSecond() != null) {
                    from = pair.getFirst().unwrapKey().orElse(null);
                    to = pair.getSecond().unwrapKey().orElse(null);
                }
            }
        } else {
            // 自建世界预设里显式声明了「禁止哪个、换成哪个」，直接用它，
            // 不需要再靠 BannedBiomeMultiNoiseBiomeSource 在查询时换。
            from = bannedGenerator.bannedBiome;
            to = bannedGenerator.targetBiome;
        }

        UnaryOperator<ResourceKey<Biome>> remap = UnaryOperator.identity();
        if (from != null && to != null) {
            ResourceKey<Biome> unwanted = from;
            ResourceKey<Biome> wanted = to;
            remap = key -> key.equals(unwanted) ? wanted : key;
            // 一个世界只会存在两种邪恶群系中的一种（醉酒世界与「不是蜜蜂」例外），
            // 所以「被换掉」的那个用 /locate biome 一定找不到 —— 这是设计如此，不是 bug。
        }

        RegionBiomeHandler.PostProcessor post = type == BiomeRegionType.OVERWORLD ? new OverworldPostProcessor(Suppliers.memoize(injectSource::confluence$getJungleBiomes)) : null;
        return new RegionBiomeHandler(BiomeRegionTable.build(type, seed, biomeRegistry, regionsOf(type), remap), post);
    }

    // ── 地表规则 ────────────────────────────────────────────────────────────

    public static void addSurfaceRules(SurfaceRuleRegistry.Category category, SurfaceRuleRegistry.Stage stage, int priority, SurfaceRules.RuleSource source) {
        addSurfaceRules(category, Confluence.MODID, stage, priority, source);
    }

    public static void addSurfaceRules(SurfaceRuleRegistry.Category category, String owner, SurfaceRuleRegistry.Stage stage, int priority, SurfaceRules.RuleSource source) {
        SurfaceRuleRegistry.add(category, owner, stage, priority, source);
    }

    public static void removeSurfaceRules(SurfaceRuleRegistry.Category category, String owner) {
        SurfaceRuleRegistry.remove(category, owner);
    }

    /// 主世界的收尾替换：「不是蜜蜂」密种把非特定群系换成丛林群系，以及出生点附近的
    /// 邪恶群系保护。原先这些逻辑散在 `OverworldUtils#replaceBiome` 与 TB 的注入里。
    private static final class OverworldPostProcessor implements RegionBiomeHandler.PostProcessor {
        private final Supplier<List<Holder<Biome>>> jungleGetter;
        private volatile List<Holder<Biome>> jungle;

        OverworldPostProcessor(Supplier<List<Holder<Biome>>> jungleGetter) {
            this.jungleGetter = jungleGetter;
        }

        @Override
        public Holder<Biome> apply(int x, int y, int z, Holder<Biome> biome) {
            return OverworldUtils.postProcess(x, y, z, biome, this::jungle);
        }

        private List<Holder<Biome>> jungle() {
            return jungleGetter.get();
        }
    }
}
