package org.confluence.mod.common.attachment;

import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.entity.PartEntity;
import org.confluence.lib.common.entity.PartHitTarget;
import org.confluence.lib.util.LibEntityUtils;
import org.confluence.lib.util.LibEntityUtils.TargetPolicy;
import org.confluence.lib.util.LibEntityUtils.WeaponTargeting;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntity;
import org.confluence.mod.common.summoner.minion.Minion;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

public class TargetCache {
    private final WeaponTargeting targeting = new WeaponTargeting(TargetPolicy.ATTACKABLE, false);
    private final Long2ByteOpenHashMap visibilityCache = new Long2ByteOpenHashMap();
    private final Object2IntOpenHashMap<UUID> hurterHistory = new Object2IntOpenHashMap<>();
    private final Int2BooleanOpenHashMap targetCache = new Int2BooleanOpenHashMap();
    private final Long2FloatOpenHashMap distanceCache = new Long2FloatOpenHashMap();
    private final Int2FloatOpenHashMap assignedDamage = new Int2FloatOpenHashMap();
    private final Long2ObjectOpenHashMap<List<Entity>> spatialGroups = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<LevelChunk> chunkCache = new Long2ObjectOpenHashMap<>();
    private final LineOfSight lineOfSight = new LineOfSight(this::getVisibilitySection);
    private final ServerPlayer owner;
    private ServerLevel serverLevel;
    private boolean assignmentsReady;

    public TargetCache(IAttachmentHolder owner) {
        if (owner instanceof ServerPlayer player) {
            this.owner = player;
        } else {
            throw new IllegalArgumentException(owner + " is not a valid TargetCache");
        }
    }

    public void tick() {
        serverLevel = owner.serverLevel();
        hurterHistory.replaceAll((key, value) -> value - 1);
        hurterHistory.values().removeIf(value -> value <= 0);
        visibilityCache.clear();
        targetCache.clear();
        distanceCache.clear();
        assignedDamage.clear();
        assignmentsReady = false;
        spatialGroups.clear();
        chunkCache.clear();
        lineOfSight.reset(serverLevel);
    }

    public void record(LivingEntity target, int time) {
        hurterHistory.put(target.getUUID(), time);
        targetCache.remove(target.getId());
    }

    public boolean canAcquire(@Nullable LivingEntity target) {
        return targeting.canAcquire(owner, target) && canKeep(target);
    }

    public boolean canKeep(@Nullable LivingEntity target) {
        if (!targeting.canKeep(owner, target)) {
            return false;
        }
        return targetCache.computeIfAbsent(target.getId(), key ->
                LibEntityUtils.isSummonThreat(owner, target, living -> hurterHistory.containsKey(living.getUUID())));
    }

    public boolean canKeep(@Nullable Entity target) {
        return targeting.canKeep(owner, target) && canKeep(LibEntityUtils.logicalLivingTarget(target));
    }

    /// 精确碰撞使用实际命中的部位。
    public List<Entity> getHitTargets(AABB bounds, Predicate<Entity> filter) {
        if (serverLevel == null) {
            return List.of();
        }
        return LibEntityUtils.queryHitCandidates(serverLevel, owner, bounds, target -> canKeep(target)
                && (target instanceof LivingEntity && !target.isMultipartEntity() || LibEntityUtils.canHit(owner, target))
                && filter.test(target));
    }

    public List<Entity> getHitTargets(Vec3 position, double radius, Predicate<Entity> filter) {
        if (serverLevel == null || radius <= 0) {
            return List.of();
        }
        AABB bounds = AABB.ofSize(position, radius * 2, radius * 2, radius * 2);
        return LibEntityUtils.areaTargets(serverLevel, owner, bounds,
                target -> canKeep(target) && filter.test(target)
                        && target.getBoundingBox().getCenter().distanceToSqr(position) <= radius * radius);
    }

    public List<LivingEntity> getEntitiesInRadius(Vec3 pos, double radius, @Nullable Predicate<LivingEntity> filter) {
        if (radius <= 0 || serverLevel == null) {
            return List.of();
        }
        double radiusSq = radius * radius;
        int minX = Mth.floor(pos.x - radius) >> 4;
        int maxX = Mth.floor(pos.x + radius) >> 4;
        int minY = Mth.floor(pos.y - radius) >> 4;
        int maxY = Mth.floor(pos.y + radius) >> 4;
        int minZ = Mth.floor(pos.z - radius) >> 4;
        int maxZ = Mth.floor(pos.z + radius) >> 4;
        AABB searchBox = null;
        LongOpenHashSet missingCells = null;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    long key = SectionPos.asLong(x, y, z);
                    if (!spatialGroups.containsKey(key)) {
                        AABB cell = new AABB(x << 4, y << 4, z << 4, (x + 1) << 4, (y + 1) << 4, (z + 1) << 4);
                        if (missingCells == null) {
                            missingCells = new LongOpenHashSet();
                        }
                        missingCells.add(key);
                        spatialGroups.put(key, List.of());
                        searchBox = searchBox == null ? cell : searchBox.minmax(cell);
                    }
                }
            }
        }

        if (searchBox != null) {
            for (Entity entity : LibEntityUtils.queryHitCandidates(serverLevel, owner, searchBox,
                    candidate -> candidate instanceof LivingEntity || candidate instanceof PartHitTarget || candidate instanceof PartEntity<?>)) {
                Vec3 center = entity.getBoundingBox().getCenter();
                long key = SectionPos.asLong(Mth.floor(center.x) >> 4, Mth.floor(center.y) >> 4, Mth.floor(center.z) >> 4);
                if (missingCells.contains(key)) {
                    List<Entity> cell = spatialGroups.get(key);
                    if (cell.isEmpty()) {
                        cell = new ArrayList<>();
                        spatialGroups.put(key, cell);
                    }
                    cell.add(entity);
                }
            }
        }

        List<LivingEntity> result = new ArrayList<>();
        IntOpenHashSet seen = new IntOpenHashSet();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (Entity entity : spatialGroups.get(SectionPos.asLong(x, y, z))) {
                        if (!entity.isRemoved() && entity.getBoundingBox().getCenter().distanceToSqr(pos) <= radiusSq) {
                            Entity target = LibEntityUtils.encounterOwner(entity);
                            if (target instanceof LivingEntity living && living != owner && living.isAlive()
                                    && (entity == target || LibEntityUtils.acceptsDirectHit(entity)) && seen.add(living.getId())
                                    && (filter == null || filter.test(living))) {
                                result.add(living);
                            }
                        }
                    }
                }
            }
        }
        return result;
    }

    /// 用已分配仆从的单次伤害估算集火压力。
    public LivingEntity getNewTarget(Minion minion, List<LivingEntity> targets, float ownerWarningDistance, boolean selfCenter) {
        if (!assignmentsReady && !targets.isEmpty()) {
            assignmentsReady = true;
            for (List<AttachmentEntity> group : owner.getData(ModAttachmentTypes.SUMMONER_ATTACHMENT_ENTITY_DATA).getGroups().values()) {
                for (AttachmentEntity entity : group) {
                    if (entity instanceof Minion other && !other.isRemove() && other.isAlive()) {
                        updateAssignment(null, other.getTarget(), other.getDamage());
                    }
                }
            }
        }

        LivingEntity marked = owner.getData(ModAttachmentTypes.SUMMON_MARK_DATA).getMarkTarget();
        LivingEntity currentTarget = minion.getTarget();
        LivingEntity newTarget = null;
        int bestPriority = -1;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity entity : targets) {
            if (!entity.isAlive() || entity == owner || entity.level() != serverLevel) {
                continue;
            }
            if (entity == marked) {
                return entity;
            }

            float ownerDistance = getDistance(owner, entity);
            int priority = entity.hasEffect(ModEffects.HUNTER) ? 2 : 0;
            if (ownerDistance < ownerWarningDistance) {
                priority++;
            }
            if (priority < bestPriority) {
                continue;
            }

            double score = selfCenter ? getDistance(minion, entity) * 0.65 + ownerDistance * 0.35 : ownerDistance;
            float otherDamage = assignedDamage.get(entity.getId());
            if (entity == currentTarget) {
                otherDamage -= Math.max(1, minion.getDamage());
                score -= 3;
            }
            double armor = Mth.clamp(entity.getArmorValue() - minion.getArmorPierce(), 0, 20);
            double pressure = Math.max(0, otherDamage) * (1 - armor / 25) / Math.max(1, entity.getHealth() + entity.getAbsorptionAmount());
            score += 8 * pressure + 32 * Math.max(0, pressure - 0.75);
            if (priority > bestPriority || score < bestScore) {
                bestPriority = priority;
                bestScore = score;
                newTarget = entity;
            }
        }
        return newTarget;
    }

    public void updateAssignment(@Nullable LivingEntity previous, @Nullable LivingEntity next, float damage) {
        if (assignmentsReady) {
            float estimate = Math.max(1, damage);
            if (previous != null) {
                assignedDamage.addTo(previous.getId(), -estimate);
            }
            if (next != null) {
                assignedDamage.addTo(next.getId(), estimate);
            }
        }
    }

    public float getDistance(Minion minion, LivingEntity living) {
        Vec3 from = minion.getPos();
        return (float) from.distanceTo(LibEntityUtils.aimPoint(living, from));
    }

    public float getDistance(LivingEntity living1, LivingEntity living2) {
        long key = ChunkPos.asLong(living1.getId(), living2.getId());
        float distance = distanceCache.getOrDefault(key, -1);
        if (distance < 0) {
            Vec3 from = living1.getEyePosition();
            distance = (float) from.distanceTo(LibEntityUtils.aimPoint(living2, from));
            distanceCache.put(key, distance);
        }
        return distance;
    }

    public boolean isVisibility(AttachmentEntity attachmentEntity, LivingEntity living) {
        if (serverLevel == null || living.level() != serverLevel) {
            return false;
        }
        Vec3 from = attachmentEntity.getPos();
        return lineOfSight.hasLineOfSight(from, LibEntityUtils.aimPoint(living, from));
    }

    public boolean isVisibility(@Nullable LivingEntity living1, @Nullable LivingEntity living2) {
        if (serverLevel == null || living1 == null || living2 == null
                || living1.level() != serverLevel || living2.level() != serverLevel) {
            return false;
        }
        long key = ChunkPos.asLong(living1.getId(), living2.getId());
        byte visible = visibilityCache.get(key);
        if (visible == 0) {
            Vec3 from = living1.getEyePosition();
            visible = lineOfSight.hasLineOfSight(from, LibEntityUtils.aimPoint(living2, from)) ? (byte) 1 : (byte) -1;
            visibilityCache.put(key, visible);
        }
        return visible > 0;
    }

    private @Nullable LevelChunkSection getVisibilitySection(int x, int y, int z) {
        long key = ChunkPos.asLong(x, z);
        LevelChunk chunk = chunkCache.get(key);
        if (chunk == null && !chunkCache.containsKey(key)) {
            chunk = serverLevel.getChunkSource().getChunkNow(x, z);
            chunkCache.put(key, chunk);
        }
        return chunk == null ? null : chunk.getSection(y - chunk.getMinSection());
    }
}
