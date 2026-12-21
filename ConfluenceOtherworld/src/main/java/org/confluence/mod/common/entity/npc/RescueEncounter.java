package org.confluence.mod.common.entity.npc;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import org.confluence.mod.common.init.entity.NpcEntities;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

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
        return type == NpcEntities.GOBLIN_TINKERER.get() || type == NpcEntities.WIZARD.get() || type == NpcEntities.GOLFER.get();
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
            player.sendSystemMessage(Component.translatable("event.confluence.npc.rescue." + key));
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

    private record Listener(int range, long nextCall) {}
}
