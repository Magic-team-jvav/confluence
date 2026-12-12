package org.confluence.mod.common.data.saved;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.objects.Object2BooleanMap;
import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.common.data.saved.IGlobalData;
import org.confluence.lib.util.LibStreamCodecUtils;
import org.confluence.mod.api.event.world.FirstDefeatEvent;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.gameevent.GameEvent;
import org.confluence.mod.common.gameevent.GameEventSystem;
import org.confluence.mod.common.gameevent.LanternNightGameEvent;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.network.s2c.KillBoardSyncPacketS2C;
import org.confluence.mod.util.ModUtils;

import java.util.Set;

public enum KillBoard implements IGlobalData {
    INSTANCE;
    public static final Codec<Object2BooleanMap<EntityType<?>>> DEFEATED_BOSSES_CODEC = ExtraCodecs.object2BooleanMap(BuiltInRegistries.ENTITY_TYPE.byNameCodec());
    public static final Codec<Object2BooleanMap<ResourceKey<? extends GameEvent>>> DEFEATED_EVENTS_CODEC = ExtraCodecs.object2BooleanMap(GameEvent.KEY_CODEC);
    public static final StreamCodec<RegistryFriendlyByteBuf, Object2BooleanMap<EntityType<?>>> DEFEATED_BOSSES_STREAM_CODEC = LibStreamCodecUtils.object2BooleanMap(ByteBufCodecs.registry(Registries.ENTITY_TYPE));
    public static final StreamCodec<ByteBuf, Object2BooleanMap<ResourceKey<? extends GameEvent>>> DEFEATED_EVENTS_STREAM_CODEC = LibStreamCodecUtils.object2BooleanMap(GameEvent.KEY_STREAM_CODEC);

    private Object2BooleanMap<EntityType<?>> defeatedBosses = new Object2BooleanOpenHashMap<>();
    private Object2BooleanMap<ResourceKey<? extends GameEvent>> defeatedEvents = new Object2BooleanOpenHashMap<>();
    private GamePhase gamePhase = GamePhase.BEFORE_SKELETRON;

    public boolean isDefeated(EntityType<?> type) {
        return defeatedBosses.getBoolean(type);
    }

    public boolean isDefeated(ResourceKey<? extends GameEvent> key) {
        return defeatedEvents.getBoolean(key);
    }

    public boolean isAnyDefeated(EntityType<?>... types) {
        for (EntityType<?> entityType : types) {
            if (isDefeated(entityType)) return true;
        }
        return false;
    }

    public boolean isKingSlimeDefeated() {
        return isDefeated(BossEntities.KING_SLIME.get());
    }

    public boolean isEyeOfCthulhuDefeated() {
        return isDefeated(BossEntities.EYE_OF_CTHULHU.get());
    }

    public boolean isDeerclopsDefeated() {
        return isDefeated(BossEntities.DEERCLOPS.get());
    }

    public boolean isQueenBeeDefeated() {
        return isDefeated(BossEntities.QUEEN_BEE.get());
    }

    public boolean isSkeletronDefeated() {
        return isDefeated(BossEntities.SKELETRON.get());
    }

    public boolean isQueenSlimeDefeated() {
        return isDefeated(BossEntities.QUEEN_SLIME.get());
    }

    public boolean isDestroyerDefeated() {
        return isDefeated(BossEntities.THE_DESTROYER.get());
    }

    public boolean isSkeletronPrimeDefeated() {
        return isDefeated(BossEntities.SKELETRON_PRIME.get());
    }

    public boolean isPlanteraDefeated() {
        return isDefeated(BossEntities.PLANTERA.get());
    }

    public boolean isDukeFishronDefeated() {
        return isDefeated(BossEntities.DUKE_FISHRON.get());
    }

    public boolean isLunaticCultistDefeated() {
        return isDefeated(BossEntities.LUNATIC_CULTIST.get());
    }

    public boolean isEvilDefeated() {
        return isAnyDefeated(BossEntities.EATER_OF_WORLDS.get(), BossEntities.BRAIN_OF_CTHULHU.get());
    }

    public boolean isFleshDefeated() {
        return isAnyDefeated(BossEntities.WALL_OF_FLESH.get(), BossEntities.HILL_OF_FLESH.get());
    }

    public boolean isTwinsDefeated() {
        return isDefeated(BossEntities.RETINAZER.get()) && isDefeated(BossEntities.SPAZMATISM.get());
    }

    public boolean isAnyMechBossDefeated() {
        return isTwinsDefeated() ||
                isDefeated(BossEntities.THE_DESTROYER.get()) ||
                isDefeated(BossEntities.SKELETRON_PRIME.get());
    }

    public boolean isAllMechBossDefeated() {
        return isTwinsDefeated() &&
                isDefeated(BossEntities.THE_DESTROYER.get()) &&
                isDefeated(BossEntities.SKELETRON_PRIME.get());
    }

    public int countDefeated(EntityType<?>... types) {
        int count = 0;
        for (EntityType<?> entityType : types) {
            if (isDefeated(entityType)) count++;
        }
        return count;
    }

    @SafeVarargs
    public final int countDefeated(ResourceKey<? extends GameEvent>... keys) {
        int count = 0;
        for (ResourceKey<? extends GameEvent> key : keys) {
            if (isDefeated(key)) count++;
        }
        return count;
    }

    public Set<EntityType<?>> getDefeatedBosses() {
        return defeatedBosses.keySet();
    }

    public Set<ResourceKey<? extends GameEvent>> getDefeatedEvents() {
        return defeatedEvents.keySet();
    }

    public void defeat(EntityType<?> type) {
        if (defeatedBosses.put(type, true)) return;
        LanternNightGameEvent.INSTANCE.schedule();
        updateProgressFromKills();
        KillBoardSyncPacketS2C.sendToAll();
        NeoForge.EVENT_BUS.post(new FirstDefeatEvent.Boss(type));
    }

    /// 首杀和读档时都按已有击杀推进进度，兼容已击败肉墙但尚未进入困难模式的世界。
    public void updateProgressFromKills() {
        if (isDefeated(BossEntities.SKELETRON.get())) setGamePhase(GamePhase.AFTER_SKELETRON);
        if (isFleshDefeated()) {
            setGamePhase(GamePhase.WALL_OF_FLESH);
            if (!ModUtils.isHardmode()) ModUtils.prepareHardmode();
        }
        if (isAnyMechBossDefeated()) setGamePhase(GamePhase.MECHANICAL_BOSSES);
        if (isDefeated(BossEntities.PLANTERA.get())) setGamePhase(GamePhase.PLANTERA);
        // todo GOLEM MOON_LORD
    }

    public void defeat(ResourceKey<? extends GameEvent> key) {
        if (!defeatedEvents.put(key, true)) {
            if (GameEventSystem.isInvasionEvent(key)) {
                LanternNightGameEvent.INSTANCE.schedule();
            }
            KillBoardSyncPacketS2C.sendToAll();
            NeoForge.EVENT_BUS.post(new FirstDefeatEvent.WorldEvent(key));
        }
    }

    public GamePhase getGamePhase() {
        return gamePhase;
    }

    private void setGamePhase(GamePhase gamePhase) {
        if (gamePhase.isAboveThan(this.gamePhase)) {
            this.gamePhase = gamePhase;
        }
    }

    public void networkEncode(RegistryFriendlyByteBuf buffer) {
        DEFEATED_BOSSES_STREAM_CODEC.encode(buffer, defeatedBosses);
        DEFEATED_EVENTS_STREAM_CODEC.encode(buffer, defeatedEvents);
        GamePhase.STREAM_CODEC.encode(buffer, gamePhase);
    }

    public void networkDecode(RegistryFriendlyByteBuf buffer) {
        this.defeatedBosses = DEFEATED_BOSSES_STREAM_CODEC.decode(buffer);
        this.defeatedEvents = DEFEATED_EVENTS_STREAM_CODEC.decode(buffer);
        this.gamePhase = GamePhase.STREAM_CODEC.decode(buffer);
    }

    @Override
    public void decode(CompoundTag tag) {
        DEFEATED_BOSSES_CODEC.parse(NbtOps.INSTANCE, tag.getCompound("defeated_bosses")).ifSuccess(result -> this.defeatedBosses = new Object2BooleanOpenHashMap<>(result));
        DEFEATED_EVENTS_CODEC.parse(NbtOps.INSTANCE, tag.get("defeated_events")).ifSuccess(result -> this.defeatedEvents = new Object2BooleanOpenHashMap<>(result));
        this.gamePhase = GamePhase.getByOrder(tag.getInt("game_phase"));
    }

    @Override
    public void encode(CompoundTag tag) {
        DEFEATED_BOSSES_CODEC.encodeStart(NbtOps.INSTANCE, defeatedBosses).ifSuccess(nbt -> tag.put("defeated_bosses", nbt));
        DEFEATED_EVENTS_CODEC.encodeStart(NbtOps.INSTANCE, defeatedEvents).ifSuccess(nbt -> tag.put("defeated_events", nbt));
        tag.putInt("game_phase", gamePhase.getOrder());
    }

    @Override
    public String serializeKey() {
        return "confluence:kill_board";
    }

    @Override
    public void clear() {
        this.defeatedBosses = new Object2BooleanOpenHashMap<>();
        this.defeatedEvents = new Object2BooleanOpenHashMap<>();
        this.gamePhase = GamePhase.BEFORE_SKELETRON;
    }
}
