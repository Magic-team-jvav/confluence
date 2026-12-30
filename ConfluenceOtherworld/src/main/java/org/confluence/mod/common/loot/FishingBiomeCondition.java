package org.confluence.mod.common.loot;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModLootTables;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.mixed.IFishingHook;
import org.confluence.mod.util.OverworldUtils;
import org.mesdag.portlib.wrapper.common.PortTags;

/// 只用于汇流渔获和宝匣，保留原版位置条件的语义。
public record FishingBiomeCondition(TagKey<Biome> biome) implements LootItemCondition {
    public static final MapCodec<FishingBiomeCondition> CODEC = TagKey.hashedCodec(Registries.BIOME)
            .fieldOf("biome").xmap(FishingBiomeCondition::new, FishingBiomeCondition::biome);

    public static Builder in(TagKey<Biome> biome) {
        return () -> new FishingBiomeCondition(biome);
    }

    @Override
    public LootItemConditionType getType() {
        return ModLootTables.ItemConditions.FISHING_BIOME.get();
    }

    @Override
    public boolean test(LootContext context) {
        if (
                !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof FishingHook hook)
        ) {
            return false;
        }
        var environment = IFishingHook.fishingBiomes(hook);
        if (!environment.matches(biome)) return false;
        var table = context.getQueriedLootTableId();
        if (
                ModLootTables.CRATE.equals(table) || ModLootTables.CRATE_HARDMODE.equals(table)
        ) {
            return matchesCrate(environment, hook);
        }
        return true;
    }

    /// 普通鱼保留分档权重；专属宝匣优先地牢、海洋、邪恶、神圣、丛林、雪地、沙漠。
    private boolean matchesCrate(ModDynamicBiomes.Sample environment, FishingHook hook) {
        var water = hook.level().getBiome(hook.blockPosition());
        if (
                ModDynamicBiomes.DUNGEON.matches(hook.level(), hook.blockPosition()) || OverworldUtils.isOcean(water) || water.is(PortTags.Biomes.IS_BEACH)
        ) {
            return false;
        }
        if (environment.isEvil()) {
            return biome.equals(ModTags.Biomes.THE_CORRUPTION) || biome.equals(ModTags.Biomes.THE_CRIMSON);
        }
        if (environment.is(ModDynamicBiomes.HALLOW)) {
            return biome.equals(ModTags.Biomes.THE_HALLOW);
        }
        if (environment.is(ModDynamicBiomes.JUNGLE)) {
            return biome.equals(PortTags.Biomes.IS_JUNGLE);
        }
        if (environment.is(ModDynamicBiomes.SNOW)) {
            return biome.equals(PortTags.Biomes.IS_SNOWY);
        }
        return biome.equals(PortTags.Biomes.IS_DESERT);
    }
}
