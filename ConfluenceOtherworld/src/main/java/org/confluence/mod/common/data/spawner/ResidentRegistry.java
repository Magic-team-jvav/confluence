package org.confluence.mod.common.data.spawner;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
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

    /// 同职业的不同外观和旧存档中的重复居民只计一次。
    int count(Region region, Predicate<EntityType<?>> filter, boolean includePets) {
        Set<EntityType<?>> professions = new ReferenceOpenHashSet<>();
        for (ResidentRecord record : residents.values()) {
            if (record.location.dimension() != OverworldUtils.dimension() || !record.region.equals(region))
                continue;
            if (record.type == NpcEntities.SKELETON_MERCHANT.get() || !filter.test(record.type))
                continue;
            if (!includePets && NpcEntities.TOWN_SLIMES.stream().anyMatch(pet -> pet.get() == record.type))
                continue;
            professions.add(NpcEntities.getProfession(record.type));
        }
        return professions.size();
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

    private record ResidentRecord(EntityType<?> type, Region region, GlobalPos location,
                                  boolean rescued) {}
}
