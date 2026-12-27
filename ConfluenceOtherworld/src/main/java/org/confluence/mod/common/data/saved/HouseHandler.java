package org.confluence.mod.common.data.saved;

import PortLib.extensions.com.mojang.serialization.DataResult.PortDataResultExtension;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.confluence.lib.common.data.saved.IGlobalData;
import org.confluence.lib.util.LibCodecUtils;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public enum HouseHandler implements IGlobalData {
    INSTANCE;
    private static final Codec<Map<ResourceKey<Level>, Map<NPCSpawner.Region, Map<UUID, House>>>> DATA_CODEC = LibCodecUtils.notStringKeyMap(
            "dimension", ResourceKey.codec(Registries.DIMENSION),
            "regions", LibCodecUtils.notStringKeyMap(
                    "region", NPCSpawner.Region.CODEC,
                    "houses", LibCodecUtils.notStringKeyMap(
                            "uuid", UUIDUtil.CODEC, "house", House.CODEC)));

    private final Set<UUID> townPets = new ObjectOpenHashSet<>();
    private Map<ResourceKey<Level>, Map<NPCSpawner.Region, Map<UUID, House>>> data = new Reference2ObjectOpenHashMap<>();

    public Map<NPCSpawner.Region, Map<UUID, House>> getOrCreateRegions(ResourceKey<Level> dimension) {
        return data.computeIfAbsent(dimension, d -> new Object2ObjectOpenHashMap<>());
    }

    public Map<UUID, House> getOrCreateHouses(ResourceKey<Level> dimension, NPCSpawner.Region region) {
        return getOrCreateRegions(dimension).computeIfAbsent(region, r -> new Object2ObjectOpenHashMap<>());
    }

    /// 查询同维度内的有效住宅中心，水平和垂直半径单位为格。按住户 UUID 去重，排除同屋宠物，不加载区块。
    public Map<UUID, BlockPos> nearbyResidentHomes(ResourceKey<Level> dimension, BlockPos pos, int horizontalRadius, int verticalRadius) {
        Map<UUID, BlockPos> homes = new Object2ObjectOpenHashMap<>();
        var regions = data.get(dimension);
        if (regions == null) return homes;

        NPCSpawner.Region first = new NPCSpawner.Region(pos.offset(-horizontalRadius, 0, -horizontalRadius));
        NPCSpawner.Region last = new NPCSpawner.Region(pos.offset(horizontalRadius, 0, horizontalRadius));
        for (int x = first.x(); x <= last.x(); x += NPCSpawner.Region.SIZE_IN_CHUNKS) {
            for (int z = first.z(); z <= last.z(); z += NPCSpawner.Region.SIZE_IN_CHUNKS) {
                var houses = regions.get(new NPCSpawner.Region(x, z));
                if (houses == null) continue;
                for (var entry : houses.entrySet()) {
                    House house = entry.getValue();
                    if (!house.isValid() || townPets.contains(entry.getKey())) continue;
                    BlockPos center = house.center();
                    if (Math.abs(center.getY() - pos.getY()) > verticalRadius) continue;
                    long dx = center.getX() - pos.getX();
                    long dz = center.getZ() - pos.getZ();
                    if (dx * dx + dz * dz <= (long) horizontalRadius * horizontalRadius) {
                        homes.put(entry.getKey(), center);
                    }
                }
            }
        }
        return homes;
    }

    /// 城镇检测只统计当前加载且存活的住户，心情另按住宅间的三维距离判定。
    public int countNearbyResidents(ServerLevel level, BlockPos pos, int horizontalRadius, int verticalRadius) {
        int count = 0;
        for (UUID id : nearbyResidentHomes(level.dimension(), pos, horizontalRadius, verticalRadius).keySet()) {
            if (level.getEntity(id) instanceof BaseNPC npc && npc.isAlive()) {
                count++;
            }
        }
        return count;
    }

    public void setHouse(ResourceKey<Level> dimension, NPCSpawner.Region region, UUID uuid, House house) {
        removeHouse(dimension, uuid);
        getOrCreateHouses(dimension, region).put(uuid, house);
    }

    public @Nullable House getHouse(ResourceKey<Level> dimension, NPCSpawner.Region region, UUID uuid) {
        Map<NPCSpawner.Region, Map<UUID, House>> map = data.get(dimension);
        if (map == null) return null;
        Map<UUID, House> map1 = map.get(region);
        if (map1 == null) return null;
        return map1.get(uuid);
    }

    public void setHouse(BaseNPC npc, House house) {
        if (npc.isTownPet()) townPets.add(npc.getUUID());
        else townPets.remove(npc.getUUID());
        ResourceKey<Level> dimension = npc.level().dimension();
        NPCSpawner.Region region = new NPCSpawner.Region(house.center());
        UUID uuid = npc.getUUID();
        if (house == House.EMPTY) {
            removeHouse(dimension, uuid);
        } else {
            setHouse(dimension, region, uuid, house);
        }
    }

    public @Nullable House getHouse(BaseNPC npc) {
        return getHouse(npc.level().dimension(), npc.getRegion(), npc.getUUID());
    }

    public void removeHouse(ResourceKey<Level> dimension, NPCSpawner.Region region, UUID uuid) {
        Map<NPCSpawner.Region, Map<UUID, House>> map = data.get(dimension);
        if (map == null) return;
        Map<UUID, House> map1 = map.get(region);
        if (map1 == null) return;
        map1.remove(uuid);
        if (map1.isEmpty()) map.remove(region);
        if (map.isEmpty()) data.remove(dimension);
    }

    /// 搬家可能跨区，按房主 UUID 清除旧住所。
    public void removeHouse(ResourceKey<Level> dimension, UUID uuid) {
        Map<NPCSpawner.Region, Map<UUID, House>> regions = data.get(dimension);
        if (regions == null) return;
        regions.values().forEach(houses -> houses.remove(uuid));
        regions.entrySet().removeIf(entry -> entry.getValue().isEmpty());
        if (regions.isEmpty()) data.remove(dimension);
    }

    public @Nullable House findHouseAt(ResourceKey<Level> dimension, BlockPos pos) {
        return findHouseAt(dimension, pos, null);
    }

    /// 居民和城镇宠物各有一个独立名额。未指定类别时查任意住户。
    public @Nullable House findHouseAt(ResourceKey<Level> dimension, BlockPos pos, @Nullable Boolean townPet) {
        Map<NPCSpawner.Region, Map<UUID, House>> regions = data.get(dimension);
        if (regions == null) return null;
        for (Map<UUID, House> houses : regions.values()) {
            for (var entry : houses.entrySet()) {
                if (townPet != null && townPets.contains(entry.getKey()) != townPet) continue;
                if (entry.getValue().contains(pos)) return entry.getValue();
            }
        }
        return null;
    }

    public boolean isOccupiedByOther(ResourceKey<Level> dimension, House candidate, UUID uuid) {
        return isOccupiedByOther(dimension, candidate, uuid, false);
    }

    public boolean isOccupiedByOther(ResourceKey<Level> dimension, House candidate, UUID uuid, boolean townPet) {
        Map<NPCSpawner.Region, Map<UUID, House>> regions = data.get(dimension);
        if (regions == null) return false;
        for (Map<UUID, House> houses : regions.values()) {
            for (Map.Entry<UUID, House> entry : houses.entrySet()) {
                if (
                        !entry.getKey().equals(uuid)
                                && townPets.contains(entry.getKey()) == townPet
                                && intersects(candidate, entry.getValue())
                ) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void decode(CompoundTag tag) {
        townPets.clear();
        if (tag.contains("townPets")) {
            UUIDUtil.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("townPets")).result().ifPresent(townPets::addAll);
        }
        PortDataResultExtension.ifSuccess(DATA_CODEC.parse(NbtOps.INSTANCE, tag.get("data")), decoded -> {
            var mutableData = new Reference2ObjectOpenHashMap<ResourceKey<Level>, Map<NPCSpawner.Region, Map<UUID, House>>>();
            decoded.forEach((dimension, regions) -> {
                Object2ObjectOpenHashMap<NPCSpawner.Region, Map<UUID, House>> mutableRegions = new Object2ObjectOpenHashMap<>();
                regions.forEach((region, houses) -> mutableRegions.put(region, new Object2ObjectOpenHashMap<>(houses)));
                mutableData.put(dimension, mutableRegions);
            });
            // Codec 可能返回不可变的嵌套映射；住房数据在运行期需要增删，三层都必须复制。
            this.data = mutableData;
        });
    }

    @Override
    public void encode(CompoundTag tag) {
        townPets.removeIf(uuid -> data.values().stream().flatMap(regions -> regions.values().stream()).noneMatch(houses -> houses.containsKey(uuid)));
        UUIDUtil.CODEC.listOf().encodeStart(NbtOps.INSTANCE, List.copyOf(townPets)).result().ifPresent(nbt -> tag.put("townPets", nbt));
        PortDataResultExtension.ifSuccess(DATA_CODEC.encodeStart(NbtOps.INSTANCE, data),
                nbt -> tag.put("data", nbt));
    }

    @Override
    public String serializeKey() {
        return "confluence:house_handler";
    }

    @Override
    public void clear() {
        data.clear();
        townPets.clear();
    }

    private static boolean intersects(House first, House second) {
        return first.min().getX() <= second.max().getX() && first.max().getX() >= second.min().getX()
                && first.min().getY() <= second.max().getY() && first.max().getY() >= second.min().getY()
                && first.min().getZ() <= second.max().getZ() && first.max().getZ() >= second.min().getZ();
    }
}
