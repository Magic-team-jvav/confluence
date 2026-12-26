package org.confluence.mod.common.entity.npc.mood;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.mod.api.event.npc.NPCMoodEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.entity.npc.BaseNPC;

import java.util.ArrayList;
import java.util.List;


/// NPC 心情系统。100 为基准值；购买价格按 100 / 心情值计算，售回价格按心情值 / 100 计算。
public final class NPCMood {
    private static final int BASE_VALUE = 100;
    private static final int MIN_VALUE = 50;
    private static final float MIN_BUY_MULTIPLIER = 0.75F;
    private static final float MAX_BUY_MULTIPLIER = 1.5F;

    private static final Codec<Component> REASON_CODEC = ComponentSerialization.FLAT_CODEC;

    private final EntityType<?> ownerType;
    private int value = BASE_VALUE;
    private boolean pricesAffected = true;
    private List<Component> reasons = List.of();

    public NPCMood(EntityType<?> ownerType) {
        this.ownerType = ownerType;
    }

    /// 获取心情值。
    public int getValue() {
        return Math.max(value, MIN_VALUE);
    }

    public List<Component> getReasons() {
        return reasons;
    }

    /// 获取 NPC 向玩家出售商品时的价格系数。
    public float getBuyPriceMultiplier() {
        return pricesAffected ? Mth.clamp((float) BASE_VALUE / getValue(), MIN_BUY_MULTIPLIER, MAX_BUY_MULTIPLIER) : 1.0F;
    }

    /// 获取 NPC 回收玩家物品时的价格系数。
    public float getSellPriceMultiplier() {
        return 1.0F / getBuyPriceMultiplier();
    }

    /// 根据附近 NPC 重新计算心情值。
    public void evaluate(Iterable<? extends LivingEntity> nearbyEntities) {
        pricesAffected = ModCommonConfigs.NPC_HAPPINESS_AFFECTS_PRICES.get();
        List<BaseNPC> neighbors = new ArrayList<>();
        for (LivingEntity entity : nearbyEntities) {
            if (entity instanceof BaseNPC npc && npc.isTownResident()) neighbors.add(npc);
        }
        List<Component> factors = new ArrayList<>();
        value = calculateNeighbors(MoodData.getPreferences(this.ownerType), neighbors, 0, factors);
        reasons = List.copyOf(factors);
    }

    /// 将邻居、群系与聚居密度分别计算，并保留玩家可见的原因。
    public void evaluate(MoodEnvironment environment) {
        pricesAffected = ModCommonConfigs.NPC_HAPPINESS_AFFECTS_PRICES.get();
        List<Component> factors = new ArrayList<>();
        MoodData.Preferences preferences = MoodData.getPreferences(this.ownerType);
        MoodData.Population population = preferences.population();
        int total = calculateNeighbors(preferences, environment.neighbors(), environment.distantCount(), factors);
        Mood positiveBiome = Mood.NEUTRAL;
        Mood negativeBiome = Mood.NEUTRAL;
        for (MoodData.BiomeEntry preference : preferences.biomes()) {
            if (!environment.biome().is(preference.biome())) continue;
            int points = points(preference.mood());
            if (points > points(positiveBiome)) positiveBiome = preference.mood();
            if (points < points(negativeBiome)) negativeBiome = preference.mood();
        }
        Mood bestBiome = positiveBiome != Mood.NEUTRAL ? positiveBiome : negativeBiome;
        if (bestBiome != Mood.NEUTRAL) {
            int biomePoints = Integer.signum(points(bestBiome)) * (Math.abs(points(bestBiome)) == 20 ? 12 : 6);
            total += biomePoints;
            String biomeId = environment.biome().unwrapKey().map(key -> key.location().toLanguageKey("biome")).orElse("");
            factors.add(Component.translatable("gui.confluence.mood.biome." + bestBiome.getSerializedName(), Component.translatable(biomeId)));
        }
        int nearby = environment.neighbors().size();
        if (population.solitudeBonus() > 0 && nearby <= 2 && environment.distantCount() <= 3) {
            total += population.solitudeBonus();
            factors.add(Component.translatable("gui.confluence.mood.solitude"));
        } else if (population.crowdingPenalty() > 0 && nearby > 3) {
            total -= (nearby - 3) * population.crowdingPenalty();
            factors.add(Component.translatable("gui.confluence.mood.crowded", nearby - 3));
        }
        if (environment.housing() == MoodEnvironment.HousingStatus.HOMELESS) {
            factors.add(Component.translatable("gui.confluence.mood.homeless"));
        } else if (environment.housing() == MoodEnvironment.HousingStatus.FAR_FROM_HOME) {
            factors.add(Component.translatable("gui.confluence.mood.far_from_home"));
        }
        if (environment.evilBiome())
            factors.add(Component.translatable("gui.confluence.mood.evil_biome"));
        value = environment.housing() != MoodEnvironment.HousingStatus.HOUSED || environment.evilBiome() ? MIN_VALUE : total;
        reasons = List.copyOf(factors);
    }

    public void evaluate(BaseNPC npc, MoodEnvironment environment) {
        evaluate(environment);
        var event = NeoForge.EVENT_BUS.post(new NPCMoodEvent(npc, environment, value, new ArrayList<>(reasons)));
        value = event.getValue();
        reasons = List.copyOf(event.getReasons());
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Value", value);
        tag.putBoolean("PricesAffected", pricesAffected);
        ListTag descriptions = new ListTag();
        for (Component reason : reasons)
            REASON_CODEC.encodeStart(NbtOps.INSTANCE, reason).result().ifPresent(descriptions::add);
        tag.put("Reasons", descriptions);
        return tag;
    }

    public void loadTag(CompoundTag tag) {
        if (tag.isEmpty()) {
            this.value = BASE_VALUE;
            this.pricesAffected = false;
            this.reasons = List.of();
            return;
        }
        value = tag.getInt("Value");
        pricesAffected = !tag.contains("PricesAffected") || tag.getBoolean("PricesAffected");
        List<Component> descriptions = new ArrayList<>();
        for (Tag entry : tag.getList("Reasons", Tag.TAG_STRING)) {
            Component description = REASON_CODEC.parse(NbtOps.INSTANCE, entry).result().orElse(null);
            if (description != null) descriptions.add(description);
        }
        reasons = List.copyOf(descriptions);
    }

    private int calculateNeighbors(MoodData.Preferences preferences, List<BaseNPC> neighbors, int distantCount, List<Component> factors) {
        MoodData.Population population = preferences.population();
        if (Math.max(neighbors.size(), distantCount) < population.minimumNeighbors()) {
            factors.add(Component.translatable("gui.confluence.mood.lonely"));
            return MIN_VALUE;
        }
        int total = BASE_VALUE;
        int limit = Math.min(neighbors.size(), population.maxScoredNeighbors());
        for (int i = 0; i < limit; i++) {
            BaseNPC npc = neighbors.get(i);
            Mood mood = preferences.neighbors().getOrDefault(npc.getType(), Mood.NEUTRAL);
            total += points(mood);
            if (mood != Mood.NEUTRAL) {
                Component reason = Component.translatable("gui.confluence.mood.neighbor." + mood.getSerializedName(), npc.getName());
                String key = ownerType.getDescriptionId() + ".mood." + mood.getSerializedName() + "." + npc.getType().getDescriptionId();
                factors.add(Component.translatableWithFallback(key, "%s", reason));
            }
        }
        return total;
    }

    private static int points(Mood mood) {
        return switch (mood) {
            case LOVER -> 20;
            case LIKE -> 10;
            case NEUTRAL -> 0;
            case DISLIKE -> -10;
            case HATE -> -20;
        };
    }
}
