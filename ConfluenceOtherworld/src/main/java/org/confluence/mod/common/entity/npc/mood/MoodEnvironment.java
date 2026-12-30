package org.confluence.mod.common.entity.npc.mood;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.ModDynamicBiomes;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.common.PortTags;

import java.util.*;

/// 一次交谈的环境。邻居以住宅为中心，群系和深度取交谈玩家的位置。
public record MoodEnvironment(
        List<Neighbor> nearby, int distantCount, ModDynamicBiomes.Sample environment,
        HousingStatus housing, boolean underground, boolean dungeon
) {
    private static final int NEIGHBOR_RADIUS = 25;
    private static final int TOWN_RADIUS = 120;

    public MoodEnvironment {
        nearby = List.copyOf(nearby);
    }

    /// 以本次交谈的居民住宅为中心统计邻居，按玩家位置判断所处环境。无房者取自身位置。
    public static MoodEnvironment around(BaseNPC owner, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos anchor = anchorOf(owner);
        HousingStatus housing = !owner.getHouse().isValid() ? HousingStatus.HOMELESS
                : owner.blockPosition().distSqr(anchor) > TOWN_RADIUS * TOWN_RADIUS ? HousingStatus.FAR_FROM_HOME
                : HousingStatus.HOUSED;

        // 住户出门或区块卸载时住宅仍有效。无房者只使用当前加载实体的位置。
        Map<UUID, BlockPos> homes = HouseHandler.INSTANCE.nearbyResidentHomes(level.dimension(), anchor, TOWN_RADIUS, TOWN_RADIUS);
        for (BaseNPC npc : level.getEntitiesOfClass(BaseNPC.class, new AABB(anchor).inflate(TOWN_RADIUS))) {
            if (npc.isAlive() && npc.isTownResident()) {
                homes.putIfAbsent(npc.getUUID(), anchorOf(npc));
            }
        }
        homes.remove(owner.getUUID());

        List<Neighbor> nearby = new ObjectArrayList<>();
        int distant = 0;
        for (var entry : homes.entrySet()) {
            double distance = anchor.distSqr(entry.getValue());
            if (distance >= TOWN_RADIUS * TOWN_RADIUS) continue;
            UUID id = entry.getKey();
            BaseNPC npc = level.getEntity(id) instanceof BaseNPC resident ? resident : null;
            if (npc != null && (!npc.isAlive() || !npc.isTownResident())) continue;
            EntityType<?> type = npc == null ? NPCSpawner.INSTANCE.getTownResidentType(level.dimension(), id) : npc.getType();
            if (type == null) continue;
            if (distance < NEIGHBOR_RADIUS * NEIGHBOR_RADIUS) {
                nearby.add(new Neighbor(id, type, distance, npc));
            } else {
                distant++;
            }
        }
        // 同职业有多名住户时，优先使用最近一人的变种和称呼。
        nearby.sort(Comparator.comparingDouble(Neighbor::distanceSqr).thenComparing(Neighbor::id));
        BlockPos pos = player.blockPosition();
        var environment = ModDynamicBiomes.sample(level, pos);
        return new MoodEnvironment(
                nearby, distant, environment, housing,
                OverworldUtils.belowSurface(pos.getY()), environment.is(ModDynamicBiomes.DUNGEON)
        );
    }

    /// 供需要访问实体的事件监听者使用。统计完整近邻人数请使用 nearby()，其中也包含卸载区块中的住户。
    public List<BaseNPC> neighbors() {
        return nearby.stream().map(Neighbor::entity).filter(Objects::nonNull).toList();
    }

    public Holder<Biome> biome() {
        return environment.biome();
    }

    public boolean evilBiome() {
        return environment.isEvil();
    }

    /// 地下与其他群系可以重叠。自定义标签继续匹配玩家所在的实际群系。
    public boolean matches(TagKey<Biome> tag) {
        if (tag.equals(PortTags.Biomes.IS_UNDERGROUND)) return underground;
        if (tag.equals(PortTags.Biomes.IS_FOREST)) {
            return !underground && environment.is(ModDynamicBiomes.FOREST);
        }
        if (tag.equals(PortTags.Biomes.IS_OCEAN)) {
            return OverworldUtils.isOcean(biome()) || biome().is(PortTags.Biomes.IS_BEACH);
        }
        return environment.matches(tag);
    }

    public Component biomeName(TagKey<Biome> tag) {
        if (tag.equals(PortTags.Biomes.IS_UNDERGROUND)) {
            return Component.translatable("bestiary.confluence.filter.underground.title");
        }
        if (!biome().is(tag)) {
            if (tag.equals(PortTags.Biomes.IS_DESERT)) {
                return Component.translatable("biome.minecraft.desert");
            }
            if (tag.equals(PortTags.Biomes.IS_SNOWY)) {
                return Component.translatable("biome.minecraft.snowy_plains");
            }
            if (tag.equals(PortTags.Biomes.IS_JUNGLE)) {
                return Component.translatable("biome.minecraft.jungle");
            }
            if (tag.equals(PortTags.Biomes.IS_MUSHROOM)) {
                return Component.translatable("biome.confluence.glowing_mushroom");
            }
            if (tag.equals(ModTags.Biomes.THE_HALLOW)) {
                return Component.translatable("biome.confluence.the_hallow");
            }
        }
        return biome().unwrapKey().map(key -> Component.translatable(key.location().toLanguageKey("biome")))
                .orElseGet(Component::empty);
    }

    private static BlockPos anchorOf(BaseNPC npc) {
        return npc.getHouse().isValid() ? npc.getHouse().center() : npc.blockPosition();
    }

    /// entity 仅在住户所在区块已加载时可用。
    public record Neighbor(UUID id, EntityType<?> type, double distanceSqr,
                           @Nullable BaseNPC entity) {
        public Component name() {
            return entity == null ? type.getDescription() : entity.getName();
        }
    }

    public enum HousingStatus {
        HOUSED,
        HOMELESS,
        FAR_FROM_HOME
    }
}
