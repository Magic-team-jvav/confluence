package org.confluence.mod.common.data.spawner;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.data.spawner.NPCSpawner.Region;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.RescueEncounter;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.util.OverworldUtils;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/// 居民按 UUID 登记。区块卸载时保留记录，搬家时替换同一条记录。
final class ResidentRegistry {
    private final Map<UUID, ResidentRecord> residents = new Object2ObjectOpenHashMap<>();

    void track(BaseNPC npc) {
        GlobalPos location = GlobalPos.of(npc.level().dimension(), npc.blockPosition());
        residents.put(npc.getUUID(), new ResidentRecord(npc.getType(), npc.getRegion(), location, !npc.requiresRescue()));
    }

    void remove(UUID id) {
        residents.remove(id);
    }

    @Nullable EntityType<?> type(UUID id) {
        ResidentRecord record = residents.get(id);
        return record == null ? null : record.type;
    }

    /// 未获救、跨维度及非居民记录不能作为已入住的邻居。
    @Nullable EntityType<?> townResidentType(ResourceKey<Level> dimension, UUID id) {
        ResidentRecord record = residents.get(id);
        if (
                record == null || !record.rescued || record.location.dimension() != dimension
                        || !NpcEntities.isResident(record.type)
        ) {
            return null;
        }
        return record.type;
    }

    @Nullable GlobalPos location(UUID id) {
        ResidentRecord record = residents.get(id);
        return record == null ? null : record.location;
    }

    /// 选房列表和分配都以玩家当前区域内的在册住户为准，区块是否加载不影响归属。
    Map<EntityType<?>, UUID> housingCandidates(ServerPlayer player) {
        Map<EntityType<?>, UUID> candidates = new Reference2ObjectOpenHashMap<>();
        Region region = new Region(player.chunkPosition());
        residents.forEach((id, record) -> {
            if (
                    !record.rescued
                            || record.location.dimension() != player.level().dimension()
                            || !region.equals(record.region)
                            || NpcEntities.isVisitor(record.type)
            ) {
                return;
            }
            EntityType<?> profession = NpcEntities.getProfession(record.type);
            UUID previous = candidates.get(profession);
            if (previous == null || preferForHousing(player, id, previous)) {
                candidates.put(profession, id);
            }
        });
        return candidates;
    }

    boolean contains(ResourceKey<Level> dimension, Region region, EntityType<?> type) {
        for (ResidentRecord record : residents.values()) {
            if (record.location.dimension() != dimension || !record.region.equals(region)) continue;
            if (NpcEntities.isSameProfession(record.type, type)) return true;
        }
        return false;
    }

    boolean containsAnywhere(EntityType<?> type) {
        return residents.values().stream().anyMatch(record -> NpcEntities.isSameProfession(record.type, type));
    }

    /// 不限区域时汇总整个主世界。已获救且仍在册的同一职业只计一次，卸载区块不扣人数。
    Set<EntityType<?>> professions(@Nullable Region region, Predicate<EntityType<?>> filter) {
        Set<EntityType<?>> professions = new ReferenceOpenHashSet<>();
        for (ResidentRecord record : residents.values()) {
            if (!record.rescued || record.location.dimension() != OverworldUtils.dimension()) {
                continue;
            }
            if (region != null && !region.equals(record.region)) continue;
            if (filter.test(record.type)) {
                professions.add(NpcEntities.getProfession(record.type));
            }
        }
        return professions;
    }

    void clear() {
        residents.clear();
    }

    void decode(CompoundTag tag) {
        residents.clear();
        for (Tag element : tag.getList("ResidentRecords", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            if (!entry.hasUUID("UUID")) continue;
            ResourceLocation typeId = ResourceLocation.tryParse(entry.getString("Type"));
            if (typeId == null) continue;
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(typeId).orElse(null);
            if (type == null || !entry.getBoolean("Rescued") && RescueEncounter.isUndergroundVisitor(type))
                continue;
            var location = GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry.get("Location")).result();
            if (location.isEmpty()) continue;
            Region region = new Region(entry.getLong("Region"));
            residents.put(entry.getUUID("UUID"), new ResidentRecord(type, region, location.get(), entry.getBoolean("Rescued")));
        }
    }

    void encode(CompoundTag tag) {
        ListTag records = new ListTag();
        residents.forEach((uuid, record) -> {
            if (!record.rescued && RescueEncounter.isUndergroundVisitor(record.type)) return;
            CompoundTag entry = new CompoundTag();
            entry.putUUID("UUID", uuid);
            entry.putString("Type", BuiltInRegistries.ENTITY_TYPE.getKey(record.type).toString());
            entry.putLong("Region", record.region.toLong());
            entry.putBoolean("Rescued", record.rescued);
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, record.location).result().ifPresent(value -> entry.put("Location", value));
            records.add(entry);
        });
        tag.put("ResidentRecords", records);
    }

    /// 旧存档同职业有多名居民时优先无房者，再比较距离。
    private boolean preferForHousing(ServerPlayer player, UUID id, UUID previous) {
        ResidentRecord current = residents.get(id);
        ResidentRecord other = residents.get(previous);
        var dimension = player.level().dimension();
        boolean housed = HouseHandler.INSTANCE.getHouse(dimension, current.region, id) != null;
        boolean otherHoused = HouseHandler.INSTANCE.getHouse(dimension, other.region, previous) != null;
        if (housed != otherHoused) return !housed;
        return current.location.pos().distSqr(player.blockPosition()) < other.location.pos().distSqr(player.blockPosition());
    }

    private record ResidentRecord(EntityType<?> type, Region region, GlobalPos location,
                                  boolean rescued) {}
}
