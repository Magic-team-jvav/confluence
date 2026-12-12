package org.confluence.mod.common.attachment;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentSyncHandler;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.confluence.mod.api.event.summon.MinionRosterChangedEvent;
import org.confluence.mod.common.init.ModAttachmentEntityTypes;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.summoner.LyraStreamCodecs;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntity;
import org.confluence.mod.common.summoner.attachmentEntity.AttachmentEntityType;
import org.confluence.mod.common.summoner.attachmentEntity.PathNode;
import org.confluence.mod.common.summoner.minion.Minion;
import org.confluence.mod.common.summoner.minion.MinionSlotType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * 统一的世界级附件实体数据附件。
 * <p>
 * 使用 AttachmentEntityType 分组存储实体。
 * 移除通过 setRemove() 标记完成，添加通过延迟队列在 tick 后统一处理。
 * </p>
 */
public class AttachmentEntityData {

    private final Map<AttachmentEntityType<?>, List<AttachmentEntity>> pendingAdd = new HashMap<>();
    private final Map<AttachmentEntityType<?>, List<AttachmentEntity>> groups = new HashMap<>();
    private final Map<UUID, AttachmentEntity> entitiesById = new HashMap<>();
    private final List<Minion> addedMinions = new ArrayList<>();
    private final List<Minion> removedMinions = new ArrayList<>();
    private final List<AttachmentEntity> renderCache = new ArrayList<>();
    private final Map<MinionSlotType, Integer> slotLimits = new EnumMap<>(MinionSlotType.class);
    private final Object pendingPayloadLock = new Object();
    private final Player owner;
    private List<byte[]> pendingPayloads;
    private Level level = null;
    private boolean changed = false;
    private boolean slotCostChanged;

    public AttachmentEntityData(IAttachmentHolder owner) {
        if (owner instanceof Player player) {
            this.owner = player;
        } else {
            throw new IllegalArgumentException(owner + " is not a valid AttachmentEntityData");
        }
    }

    public void tick(Player player) {
        if (isClientSide()) {
            applyPendingSync();
            renderCache.clear();
            if (isRunning()) {
                for (List<AttachmentEntity> list : groups.values()) {
                    for (AttachmentEntity entity : list) {
                        entity.tickCurrentPathNode();
                        renderCache.add(entity);
                    }
                }
            }
        } else {
            if (isRunning()) {
                boolean levelChange = level != null && level != player.level();
                level = player.level();
                Long2IntOpenHashMap minionOrders = new Long2IntOpenHashMap();
                // tick实体
                for (List<AttachmentEntity> list : groups.values()) {
                    for (AttachmentEntity entity : list) {
                        if (entity instanceof Minion minion) {
                            minion.setOrder(minionOrders.addTo(minion.getSameHash(), 1));
                            minion.setSameSize(list.size());
                        }
                        if (levelChange) {
                            entity.onLevelChange();
                        }
                        entity.tick();
                        entity.tickCurrentPathNode();
                    }
                }
                // 将待添加队列合并到主分组
                if (!pendingAdd.isEmpty()) {
                    for (Map.Entry<AttachmentEntityType<?>, List<AttachmentEntity>> entry : pendingAdd.entrySet()) {
                        List<AttachmentEntity> entities = groups.computeIfAbsent(entry.getKey(), key -> new ArrayList<>());
                        for (AttachmentEntity attachmentEntity : entry.getValue()) {
                            if (!attachmentEntity.getCurrentPathNode().pos().equals(Vec3.ZERO)) {
                                attachmentEntity.setOwner(player);
                                entities.add(attachmentEntity);
                                entitiesById.put(attachmentEntity.getUuid(), attachmentEntity);
                                if (attachmentEntity instanceof Minion minion) {
                                    addedMinions.add(minion);
                                    slotCostChanged = true;
                                }
                            }
                        }
                    }
                    pendingAdd.clear();
                    changed = true;
                }
                for (MinionSlotType type : MinionSlotType.values()) {
                    int limit = type.getLimit(owner);
                    Integer previousLimit = slotLimits.put(type, limit);
                    slotCostChanged |= previousLimit == null || limit < previousLimit;
                }
                if (slotCostChanged) {
                    slotCostChanged = false;
                    Map<MinionSlotType, Integer> remaining = new EnumMap<>(slotLimits);
                    for (List<AttachmentEntity> group : groups.values()) {
                        for (AttachmentEntity entity : group) {
                            if (entity instanceof Minion minion && !minion.isRemove() && minion.getSlotCost() > 0) {
                                MinionSlotType type = minion.getSlotType();
                                int limit = remaining.get(type);
                                if (limit >= minion.getSlotCost()) {
                                    remaining.put(type, limit - minion.getSlotCost());
                                } else {
                                    minion.setRemove();
                                }
                            }
                        }
                    }
                }
                // 清理所有分组中标记移除的实体
                groups.values().removeIf(list -> {
                    while (true) {
                        list.removeIf(entity -> {
                            if (!entity.isAlive()) {
                                entity.setRemove();
                            }
                            if (entity.isRemove()) {
                                entitiesById.remove(entity.getUuid(), entity);
                                if (entity instanceof Minion minion && !addedMinions.remove(minion)) {
                                    removedMinions.add(minion);
                                }
                                entity.onRemove();
                                changed = true;
                                return true;
                            }
                            return false;
                        });
                        if (list.isEmpty()) {
                            break;
                        }
                        if (list.stream().noneMatch(AttachmentEntity::isRemove)) {
                            break;
                        }
                    }
                    return list.isEmpty();
                });
                if (!addedMinions.isEmpty() || !removedMinions.isEmpty()) {
                    var event = new MinionRosterChangedEvent(player, addedMinions, removedMinions);
                    addedMinions.clear();
                    removedMinions.clear();
                    NeoForge.EVENT_BUS.post(event);
                }
                if (!groups.isEmpty() || changed) {
                    changed = false;
                    player.syncData(ModAttachmentTypes.SUMMONER_ATTACHMENT_ENTITY_DATA.get());
                }
            }
        }
    }

    public Level getLevel() {
        return owner.level();
    }

    public boolean isClientSide() {
        return owner.level().isClientSide();
    }

    public boolean isRunning() {
        if (isClientSide()) {
            return !groups.isEmpty();
        } else {
            return !groups.isEmpty() || !pendingAdd.isEmpty() || changed;
        }
    }

    /// for summoner, use [org.confluence.mod.common.summoner.SummonerHelper#add] instead
    public void add(AttachmentEntity entity) {
        pendingAdd.computeIfAbsent(entity.getType(), key -> new ArrayList<>()).add(entity);
    }

    public @Nullable AttachmentEntity getEntity(UUID uuid) {
        return entitiesById.get(uuid);
    }

    public void markSlotCostChanged(Minion minion) {
        if (entitiesById.get(minion.getUuid()) == minion && !minion.isRemove()) {
            slotCostChanged = true;
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends AttachmentEntity> List<T> get(AttachmentEntityType<T> attachmentEntityType) {
        List<T> result = new ArrayList<>();
        groups.getOrDefault(attachmentEntityType, new ArrayList<>())
                .stream()
                .filter(entity -> !entity.isRemove())
                .map(entity -> (T) entity)
                .forEach(result::add);
        return result;
    }

    @SuppressWarnings("unchecked")
    public <T extends AttachmentEntity> List<T> get(Class<T> classType) {
        List<T> result = new ArrayList<>();
        groups.values().stream()
                .flatMap(Collection::stream)
                .filter(entity -> !entity.isRemove())
                .filter(classType::isInstance)
                .map(entity -> (T) entity)
                .forEach(result::add);
        return result;
    }

    public void remove(AttachmentEntityType<?> entityType) {
        getGroups().getOrDefault(entityType, new ArrayList<>()).forEach(AttachmentEntity::setRemove);
    }

    public Map<AttachmentEntityType<?>, List<AttachmentEntity>> getGroups() {
        return groups;
    }

    public List<AttachmentEntity> getRenderCache() {
        return renderCache;
    }

    /**
     * 网络包到达时只暂存载荷，在客户端 tick 起点执行真实解码。
     */
    private void applyPendingSync() {
        Level level = getLevel();
        List<byte[]> snapshot;
        synchronized (pendingPayloadLock) {
            snapshot = pendingPayloads == null ? List.of() : pendingPayloads;
            pendingPayloads = null;
        }
        Map<UUID, AttachmentEntity> existing = snapshot.isEmpty() ? Map.of() : new HashMap<>();
        for (byte[] payload : snapshot) {
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(payload), level.registryAccess(), ConnectionType.NEOFORGE);
            try {
                existing.clear();
                existing.putAll(entitiesById);
                entitiesById.clear();
                groups.clear();
                int typeCount = buf.readVarInt();
                for (int i = 0; i < typeCount; i++) {
                    AttachmentEntityType<?> entityType = level.registryAccess().registryOrThrow(ModAttachmentEntityTypes.ATTACHMENT_ENTITY_TYPE_KEY).get(buf.readResourceLocation());
                    assert entityType != null;
                    List<AttachmentEntity> list = groups.computeIfAbsent(entityType, k -> new ArrayList<>());
                    int listSize = buf.readVarInt();
                    for (int k = 0; k < listSize; k++) {
                        UUID uuid = buf.readUUID();
                        AttachmentEntity entity = existing.get(uuid);
                        if (entity == null || entity.getType() != entityType) {
                            entity = entityType.factory().get();
                            entity.setUuid(uuid);
                        }
                        entity.setOwner(owner);
                        entity.getSyncFieldDispatcher().decode(buf, level);
                        if (!buf.readBoolean()) {
                            PathNode pathNode = LyraStreamCodecs.PATH_NODE.decode(buf);
                            ArrayList<PathNode> historyNodes = entity.getHistoryNodes();
                            historyNodes.clear();
                            historyNodes.add(pathNode);
                            historyNodes.add(pathNode);
                        }
                        list.add(entity);
                        entitiesById.put(uuid, entity);
                    }
                }
            } finally {
                buf.release();
            }
        }
    }

    // ===================== 网络同步 =====================
    public static final class SyncHandler implements AttachmentSyncHandler<AttachmentEntityData> {

        @Override
        public void write(RegistryFriendlyByteBuf buf, AttachmentEntityData data, boolean initialSync) {
            // 初始同步会合并多个附件，载荷长度限定本附件的读取边界。
            int lengthIndex = buf.writerIndex();
            buf.writeInt(0);
            int start = buf.writerIndex();
            buf.writeVarInt(data.groups.size());
            for (Map.Entry<AttachmentEntityType<?>, List<AttachmentEntity>> entityEntry : data.groups.entrySet()) {
                buf.writeResourceLocation(entityEntry.getKey().location());
                List<AttachmentEntity> list = entityEntry.getValue();
                buf.writeVarInt(list.size());
                for (AttachmentEntity entity : list) {
                    buf.writeUUID(entity.getUuid());
                    entity.getSyncFieldDispatcher().encode(buf, entity.getLevel(), initialSync);
                    boolean clientInit = !initialSync && entity.isClientInit();
                    buf.writeBoolean(clientInit);
                    if (!clientInit) {
                        if (!initialSync) {
                            entity.setClientInit(true);
                        }
                        LyraStreamCodecs.PATH_NODE.encode(buf, entity.getHistoryNodes().get(0));
                    }
                }
            }
            buf.setInt(lengthIndex, buf.writerIndex() - start);
        }

        @Override
        public AttachmentEntityData read(@NotNull IAttachmentHolder holder, @NotNull RegistryFriendlyByteBuf buf, @Nullable AttachmentEntityData oldData) {
            AttachmentEntityData data = oldData != null ? oldData : new AttachmentEntityData(holder);
            byte[] payload = new byte[buf.readInt()];
            buf.readBytes(payload);
            if (payload.length != 0) {
                synchronized (data.pendingPayloadLock) {
                    if (data.pendingPayloads == null) {
                        data.pendingPayloads = new ArrayList<>();
                    }
                    data.pendingPayloads.add(payload);
                }
            }
            return data;
        }
    }
}
