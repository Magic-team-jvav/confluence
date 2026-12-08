package org.confluence.mod.mixed;

import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.confluence.mod.common.worldgen.BannedBiomeNoiseBasedChunkGenerator;
import org.jetbrains.annotations.Nullable;

import java.util.function.UnaryOperator;

public interface IInjectChunkGenerator {
    /// 生成器**当前**的地表规则源，等价于 `generatorSettings().value().surfaceRule()`。
    ///
    /// 注意这是读取现场的值，不是构造时的值：lithostitched / Enderscape 之类的模组会在
    /// `ServerAboutToStartEvent` 之后改写 `NoiseGeneratorSettings` 的这个字段。
    SurfaceRules.RuleSource confluence$getOriginalSurfaceRules();

    /// 登记一个「读取时转换」而不是一个固定规则源。
    ///
    /// 为什么是 `UnaryOperator` 而不是 `RuleSource`：本模组的规则必须拼在**别人可能已经改过的**
    /// 原版规则前后。如果提前拼好并缓存成一个对象，之后才改写 `NoiseGeneratorSettings` 的模组
    /// （例如依赖 lithostitched 的末地地表规则）就会被覆盖掉。传转换函数则每次读取都用
    /// 当场的值重新拼，谁先谁后都不影响结果。
    ///
    /// 传 `null` 表示撤销覆盖，恢复成原版行为。
    void confluence$setSurfaceRulesTransform(@Nullable UnaryOperator<SurfaceRules.RuleSource> transform);

    BiomeSource confluence$getGenerationBiomeSource();

    default @Nullable BannedBiomeNoiseBasedChunkGenerator confluence$getBannedGenerator() {
        return this instanceof BannedBiomeNoiseBasedChunkGenerator generator ? generator : null;
    }
}
