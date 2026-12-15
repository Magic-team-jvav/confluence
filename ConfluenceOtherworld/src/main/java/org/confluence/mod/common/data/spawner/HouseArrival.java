package org.confluence.mod.common.data.spawner;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import org.confluence.mod.common.data.saved.HouseHandler;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.entity.npc.house.House;
import org.confluence.mod.common.entity.npc.house.HouseValidater;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

public record HouseArrival(House house, BlockPos position) {
    public static Optional<HouseArrival> find(ServerLevel level, BlockPos origin, BaseNPC npc) {
        Set<BlockPos> candidates = new LinkedHashSet<>();
        candidates.add(origin);
        NPCSpawner.Region region = new NPCSpawner.Region(origin);
        for (var player : level.players()) {
            if (region.isOnRegion(player.blockPosition())) candidates.add(player.blockPosition());
        }
        level.getPoiManager().getInSquare(type -> type.is(PoiTypes.HOME), origin, 48, PoiManager.Occupancy.ANY).map(PoiRecord::getPos).filter(region::isOnRegion).forEach(candidates::add);
        for (BlockPos candidate : candidates) {
            if (!level.isLoaded(candidate)) continue;
            House found = HouseValidater.scan(level, candidate).make(npc.getUUID());
            if (!found.isValid() || !region.isOnRegion(found.center())) continue;
            if (!npc.canLiveAt(found.center())) continue;
            if (HouseHandler.INSTANCE.isOccupiedByOther(level.dimension(), found, npc.getUUID(), npc.isTownPet())) {
                continue;
            }
            Optional<BlockPos> position = findHouseSpawnLocation(level, found, npc);
            if (position.isPresent()) return Optional.of(new HouseArrival(found, position.get()));
        }
        return Optional.empty();
    }

    public void assignTo(BaseNPC npc) {
        npc.setHouse(house);
    }

    private static Optional<BlockPos> findHouseSpawnLocation(ServerLevel level, House house, BaseNPC npc) {
        for (BlockPos candidate : BlockPos.betweenClosed(house.min(), house.max())) {
            if (house.contains(candidate.above()) && NPCSpawner.isSafeSpawnLocation(level, candidate, npc)) {
                return Optional.of(candidate.immutable());
            }
        }
        return Optional.empty();
    }
}
