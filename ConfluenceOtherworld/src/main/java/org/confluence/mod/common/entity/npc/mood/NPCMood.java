package org.confluence.mod.common.entity.npc.mood;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.api.event.npc.NPCMoodEvent;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.terra_curio.util.TCUtils;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.chat.PortComponentSerialization;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.List;
import java.util.Set;

/// 一次交谈的心情报告。买价百分比是唯一结算依据，100 为原价，越低越高兴。
public record NPCMood(boolean active, int pricePercent, boolean pricesAffected,
                      List<Component> reasons) {
    public static final int MIN_PRICE = 75;
    public static final int MAX_PRICE = 150;
    public static final NPCMood NONE = new NPCMood(false, 100, false, List.of());
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, NPCMood> STREAM_CODEC = PortStreamCodec.composite(
            PortByteBufCodecs.BOOL, NPCMood::active,
            PortByteBufCodecs.VAR_INT, NPCMood::pricePercent,
            PortByteBufCodecs.BOOL, NPCMood::pricesAffected,
            PortComponentSerialization.STREAM_CODEC.apply(PortByteBufCodecs.list()), NPCMood::reasons,
            NPCMood::new
    );

    public NPCMood {
        pricePercent = Mth.clamp(pricePercent, MIN_PRICE, MAX_PRICE);
        reasons = List.copyOf(reasons);
    }

    /// 玩家开始交谈且完成救援状态切换后调用。访客、宠物和颠倒世界跳过常规心情。
    public static NPCMood evaluate(BaseNPC npc, ServerPlayer player) {
        boolean pricesAffected = ModCommonConfigs.NPC_HAPPINESS_AFFECTS_PRICES.get();
        boolean lovestruck = npc.hasEffect(ModEffects.LOVE.get());
        if (
                !npc.isTownResident()
                        || ModSecretSeeds.DONT_DIG_UP.match(player.serverLevel())
                        || ModSecretSeeds.GET_FIXED_BOI.match(player.serverLevel())
        ) {
            return lovestruck ? new NPCMood(false, 90, pricesAffected, List.of()) : NONE;
        }

        MoodEnvironment environment = MoodEnvironment.around(npc, player);
        NPCMood result = calculate(
                npc.getType(), MoodData.getPreferences(npc.getType()), environment,
                lovestruck, pricesAffected, npc.getRandom()
        );
        var event = PortEventHandler.postEventWithReturn(new NPCMoodEvent(npc, environment, result));
        return new NPCMood(true, event.getPricePercent(), pricesAffected, event.getReasons());
    }

    /// 供原有心情显示和按分值编写的交易条件使用。结算时不从此值反推价格。
    public int getValue() {
        return Math.round(10000.0F / pricePercent);
    }

    public List<Component> getReasons() {
        return reasons;
    }

    /// 实际结算百分比。关闭心情定价时按原价买卖，任务和成就仍读取 pricePercent。
    public int tradePercent() {
        return pricesAffected ? pricePercent : 100;
    }

    public float getBuyPriceMultiplier() {
        return tradePercent() / 100.0F;
    }

    public float getSellPriceMultiplier() {
        return 100.0F / tradePercent();
    }

    /// 治疗和重铸先应用优惠卡，再按本次交谈的价格结算。关闭心情定价不影响优惠卡。
    public long getServiceCost(Player player, long amount) {
        if (TCUtils.getValue(player, AccessoryItems.SPECIAL$PRICE) > 0) {
            amount = ValueComponent.scalePrice(amount, 4, 5);
        }
        return ValueComponent.scalePrice(amount, tradePercent(), 100);
    }

    static NPCMood calculate(
            EntityType<?> ownerType, MoodData.Preferences preferences, MoodEnvironment environment,
            boolean lovestruck, boolean pricesAffected, RandomSource random
    ) {
        MoodData.Population population = preferences.population();
        int near = environment.nearby().size();
        int far = environment.distantCount();
        List<Component> reasons = new ObjectArrayList<>();
        if (environment.housing() == MoodEnvironment.HousingStatus.HOMELESS) {
            reasons.add(Component.translatable("gui.confluence.mood.homeless"));
        } else if (environment.housing() == MoodEnvironment.HousingStatus.FAR_FROM_HOME) {
            reasons.add(Component.translatable("gui.confluence.mood.far_from_home"));
        } else if (environment.evilBiome()) {
            reasons.add(Component.translatable("gui.confluence.mood.evil_biome"));
        } else if (environment.dungeon()) {
            reasons.add(Component.translatable("gui.confluence.mood.biome.hate", Component.translatable("bestiary.confluence.filter.the_dungeon.title")));
        }
        // 两个范围各自判断，不能把一位近邻和一位远邻合并成两人。
        if (near < population.minimumNeighbors() && far < population.minimumNeighbors()) {
            reasons.add(Component.translatable("gui.confluence.mood.lonely"));
        }
        if (!reasons.isEmpty()) {
            return new NPCMood(true, MAX_PRICE, pricesAffected, reasons);
        }

        float price = lovestruck ? 0.90F : 1.0F;
        if (lovestruck) {
            reasons.add(ModEffects.LOVE.get().getDisplayName());
        }
        if (near <= 2 && far <= 3 && population.solitudeBonus() > 0) {
            price *= 1 - population.solitudeBonus() / 100.0F;
            reasons.add(Component.translatable("gui.confluence.mood.solitude"));
        } else if (near > 3 && population.crowdingPenalty() > 0) {
            for (int i = 3; i < near; i++) {
                price *= 1 + population.crowdingPenalty() / 100.0F;
            }
            reasons.add(Component.translatable("gui.confluence.mood.crowded", near - 3));
        }

        // 多个环境重叠时只取最有利的一项，即使所有匹配项都提高价格。
        MoodData.BiomeEntry best = null;
        for (var entry : preferences.biomes()) {
            if (entry.mood() == Mood.NEUTRAL || !environment.matches(entry.biome())) continue;
            if (best == null || entry.mood().priceMultiplier < best.mood().priceMultiplier) {
                best = entry;
            }
        }
        if (best != null) {
            price *= best.mood().priceMultiplier;
            reasons.add(Component.translatable("gui.confluence.mood.biome." + best.mood().getSerializedName(), environment.biomeName(best.biome())));
        }

        for (var neighbor : scoredNeighbors(environment, preferences, random)) {
            Mood mood = preferences.neighborMood(neighbor.type());
            price *= mood.priceMultiplier;
            String attitude = mood.getSerializedName();
            String key = ownerType.getDescriptionId() + ".mood." + attitude + "." + neighbor.type().getDescriptionId();
            Component reason = Component.translatable("gui.confluence.mood.neighbor." + attitude, neighbor.name());
            reasons.add(Component.translatableWithFallback(key, "%s", reason));
        }
        // 与泰拉的 Math.Round 保持一致，只在所有修正乘完后舍入百分比，恰好处于中点时取偶数。
        return new NPCMood(true, (int) Math.rint(price * 100.0F), pricesAffected, reasons);
    }

    private static List<MoodEnvironment.Neighbor> scoredNeighbors(
            MoodEnvironment environment, MoodData.Preferences preferences, RandomSource random
    ) {
        int limit = preferences.population().maxScoredNeighbors();
        if (limit == 0 || environment.nearby().isEmpty()) return List.of();

        Set<EntityType<?>> professions = new ReferenceOpenHashSet<>();
        var candidates = new ObjectArrayList<MoodEnvironment.Neighbor>();
        for (var neighbor : environment.nearby()) {
            if (
                    professions.add(NpcEntities.getProfession(neighbor.type()))
                            && preferences.neighborMood(neighbor.type()) != Mood.NEUTRAL
            ) {
                candidates.add(neighbor);
            }
        }
        if (candidates.size() <= limit) return candidates;
        Util.shuffle(candidates, random);
        return candidates.subList(0, limit);
    }
}
