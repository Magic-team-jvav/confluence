package org.confluence.mod.common.entity.npc;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathFinder;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.common.entity.npc.ai.NPCWalkNodeEvaluator;
import org.confluence.mod.common.entity.spawn.SpawnConditions;
import org.confluence.mod.common.init.entity.NpcEntities;

import java.util.*;
import java.util.function.Predicate;

/// 受缚期间按玩家记录最近听到的距离档位，靠近时允许提前听清下一档提示。
public final class RescueEncounter {
    static final byte CALL = 100;
    private static final int NEAR = 16;
    private static final int MIDDLE = 32;
    private static final int FAR = 48;
    private final BaseNPC npc;
    private final Map<UUID, Listener> listeners = new HashMap<>();
    private long highlightUntil;
    private int unattendedSeconds;

    RescueEncounter(BaseNPC npc) {
        this.npc = npc;
    }

    /// @param type 待救职业，固定地牢房间和海滩救援不参与随机地下刷新
    public static boolean isUndergroundVisitor(EntityType<?> type) {
        return Underground.CONDITIONS.containsKey(type);
    }

    public static boolean isUndergroundVisitorArea(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return player.getY() < level.getSeaLevel() - 8 && !level.canSeeSky(player.blockPosition());
    }

    /// 每名玩家每轮只判定一次，再从符合条件的待救职业中随机选一个。
    public static void trySpawn(ServerPlayer player) {
        if (player.getRandom().nextInt(5) != 0) return;
        NPCSpawner spawner = NPCSpawner.INSTANCE;
        List<EntityType<? extends BaseNPC>> candidates = new ObjectArrayList<>(Underground.CONDITIONS.size());
        Underground.CONDITIONS.forEach((type, condition) -> {
            if (
                    !spawner.isNPCUnlocked(type)
                            && !spawner.isNpcAliveAnywhere(type)
                            && condition.test(new SpawnConditions(
                            type, player.serverLevel(), MobSpawnType.NATURAL, player.blockPosition(), player.getRandom()
                    ))
            ) {
                candidates.add(type);
            }
        });
        if (candidates.isEmpty()) return;
        EntityType<? extends BaseNPC> type = candidates.get(player.getRandom().nextInt(candidates.size()));
        BaseNPC npc = type.create(player.serverLevel());
        if (npc == null || !placeRescue(player, type, npc)) return;
        npc.setShouldInteract(true);
        npc.setRegion(new NPCSpawner.Region(player.blockPosition()));
        player.serverLevel().addFreshEntity(npc);
    }

    /// 服务端每秒检查一次，各玩家独立接收提示。所有人远离超过一分钟才结束临时遭遇。
    void tick(ServerLevel level) {
        boolean visitor = isUndergroundVisitor(npc.getType());
        if (!visitor && npc.getType() != NpcEntities.MECHANIC.get()) return;
        long now = level.getGameTime();
        boolean attended = false;
        listeners.values().removeIf(listener -> now >= listener.nextCall);
        for (var player : level.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            double distance = npc.distanceToSqr(player);
            if (distance <= 96 * 96) attended = true;
            if (distance > FAR * FAR) continue;
            int range = distance <= NEAR * NEAR ? NEAR : distance <= MIDDLE * MIDDLE ? MIDDLE : FAR;
            Listener previous = listeners.get(player.getUUID());
            if (previous != null && range >= previous.range) continue;
            String key = range == FAR ? "distant" : range == MIDDLE ? "nearby" : BuiltInRegistries.ENTITY_TYPE.getKey(npc.getType()).getPath();
            player.sendSystemMessage(Component.translatableWithFallback("event.confluence.npc.rescue." + key,
                    "%s", Component.translatable("event.confluence.npc.rescue.nearby")));
            if (range == NEAR) {
                player.connection.send(new ClientboundSoundPacket(Holder.direct(SoundEvents.VILLAGER_AMBIENT),
                        SoundSource.NEUTRAL, npc.getX(), npc.getY(), npc.getZ(), 1.25F, 1, npc.getRandom().nextLong()));
                player.connection.send(new ClientboundEntityEventPacket(npc, CALL));
            }
            listeners.put(player.getUUID(), new Listener(range, now + npc.getRandom().nextInt(60, 121) * 20L));
        }
        if (attended) unattendedSeconds = 0;
        else if (visitor && ++unattendedSeconds >= 60) npc.discard();
    }

    void highlight() {
        highlightUntil = npc.level().getGameTime() + 5 * 20;
    }

    boolean isHighlighted(Player player) {
        return !player.isSpectator() && player.distanceToSqr(npc) <= NEAR * NEAR && npc.level().getGameTime() < highlightUntil;
    }

    /// 水平 12～32 格、上下 8 格内寻找能步行抵达玩家身边的位置。
    private static boolean placeRescue(ServerPlayer player, EntityType<? extends BaseNPC> type, BaseNPC npc) {
        Predicate<SpawnConditions> condition = Underground.CONDITIONS.get(type);
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();
        PathFinder finder = new PathFinder(new NPCWalkNodeEvaluator(), 512);
        PathNavigationRegion area = new PathNavigationRegion(level, origin.offset(-48, -16, -48), origin.offset(48, 16, 48));
        var random = player.getRandom();
        for (int attempt = 0; attempt < 32; attempt++) {
            int x = random.nextInt(-32, 33);
            int z = random.nextInt(-32, 33);
            if (x * x + z * z < 12 * 12 || x * x + z * z > 32 * 32) continue;
            if (!level.isLoaded(origin.offset(x, 0, z))) continue;
            for (int y = 8; y >= -8; y--) {
                BlockPos candidate = origin.offset(x, y, z);
                if (level.canSeeSky(candidate) || !NPCSpawner.isSafeSpawnLocation(level, candidate, npc)
                        || level.getBlockState(candidate.below()).is(Blocks.MAGMA_BLOCK)) continue;
                if (
                        !condition.test(new SpawnConditions(type, level, MobSpawnType.NATURAL, candidate, random))
                ) {
                    continue;
                }
                npc.setPos(candidate.getBottomCenter());
                npc.setOnGround(true);
                var path = finder.findPath(area, npc, Set.of(origin), 48, 1, 1);
                if (path != null && path.canReach()) return true;
            }
        }
        return false;
    }

    private static final class Underground {
        private static final Map<EntityType<? extends BaseNPC>, Predicate<SpawnConditions>> CONDITIONS = new Reference2ObjectLinkedOpenHashMap<>();

        static {
            CONDITIONS.put(NpcEntities.STYLIST.get(), StylistNPC::canBeRescued);
            CONDITIONS.put(NpcEntities.GOLFER.get(), GolferNPC::canBeRescued);
            CONDITIONS.put(NpcEntities.GOBLIN_TINKERER.get(), GoblinTinkererNPC::canBeRescued);
            CONDITIONS.put(NpcEntities.WIZARD.get(), WizardNPC::canBeRescued);
        }
    }

    private record Listener(int range, long nextCall) {}
}
