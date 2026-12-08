package org.confluence.mod.mixin.world.level.levelgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.confluence.lib.common.worldgen.biome.DynamicBiomeUtils;
import org.confluence.lib.mixed.ILevelChunkSection;
import org.confluence.lib.mixed.SelfGetter;
import org.confluence.mod.mixed.IInjectChunkGenerator;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.UnaryOperator;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class NoiseBasedChunkGeneratorMixin implements IInjectChunkGenerator, SelfGetter<NoiseBasedChunkGenerator> {
    @Shadow
    public abstract Holder<NoiseGeneratorSettings> generatorSettings();

    /// 由 [org.confluence.mod.common.worldgen.biome.injector.ConfluenceBiomeInjector#install] 在服务器启动时写入，之后只读。
    ///
    /// 存的是**转换函数**而不是拼好的规则源：`NoiseGeneratorSettings#surfaceRule` 会被
    /// lithostitched（`AddSurfaceRuleModifier`，在 `initServer` 内、`ServerAboutToStartEvent`
    /// 之后）和 Enderscape（`createLevels` TAIL mixin）等晚于 install 的代码改写，
    /// 提前烘焙成固定对象就等于把这些改写全部丢弃。
    @Unique
    @Nullable
    private volatile UnaryOperator<SurfaceRules.RuleSource> confluence$surfaceRulesTransform;

    @Override
    public SurfaceRules.RuleSource confluence$getOriginalSurfaceRules() {
        return generatorSettings().value().surfaceRule();
    }

    @Override
    public void confluence$setSurfaceRulesTransform(@Nullable UnaryOperator<SurfaceRules.RuleSource> transform) {
        this.confluence$surfaceRulesTransform = transform;
    }

    @Override
    public BiomeSource confluence$getGenerationBiomeSource() {
        return confluence$self().getBiomeSource();
    }

    @Inject(method = "doCreateBiomes", at = @At("RETURN"))
    private void doCreateBiomes(CallbackInfo ci, @Local(argsOnly = true) StructureManager structureManager, @Local(argsOnly = true) ChunkAccess chunk) {
        HolderLookup.RegistryLookup<Biome> lookup = structureManager.registryAccess().lookupOrThrow(Registries.BIOME);
        for (LevelChunkSection section : chunk.getSections()) {
            ILevelChunkSection.of(section).confluence$setBackupBiome(DynamicBiomeUtils.judgeBackupBiome(section, lookup));
        }
    }

    /// 建面时的规则替换点：原版 7 参 `buildSurface` 里唯一一处 `settings.surfaceRule()`。
    ///
    /// 注意 `original.call(instance)` 是**读取现场**的调用，不是构造时的快照：
    /// 别的模组在 `ServerAboutToStartEvent` 之后改写 `NoiseGeneratorSettings` 注入的规则
    /// 因此能被读到，它们与本模组的规则前后拼接，谁先谁后都不丢。
    @WrapOperation(method = "buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/levelgen/WorldGenerationContext;Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/core/Registry;Lnet/minecraft/world/level/levelgen/blending/Blender;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;surfaceRule()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;"))
    private SurfaceRules.RuleSource confluence$replaceBuildSurfaceRules(NoiseGeneratorSettings instance, Operation<SurfaceRules.RuleSource> original) {
        return confluence$resolveRules(instance, original);
    }

    /// 挖洞时的规则替换点：`applyCarvers` 会把同一份 `surfaceRule()` 塞进 `CarvingContext`，
    /// 供 `SurfaceSystem#topMaterial` 使用。一并替换，保证挖洞与建面的表层材料判定一致。
    @WrapOperation(method = "applyCarvers", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;surfaceRule()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;"))
    private SurfaceRules.RuleSource confluence$replaceCarverRules(NoiseGeneratorSettings instance, Operation<SurfaceRules.RuleSource> original) {
        return confluence$resolveRules(instance, original);
    }

    @Unique
    private SurfaceRules.RuleSource confluence$resolveRules(NoiseGeneratorSettings instance, Operation<SurfaceRules.RuleSource> original) {
        SurfaceRules.RuleSource live = original.call(instance);
        UnaryOperator<SurfaceRules.RuleSource> transform = this.confluence$surfaceRulesTransform;
        return transform == null ? live : transform.apply(live);
    }
}
