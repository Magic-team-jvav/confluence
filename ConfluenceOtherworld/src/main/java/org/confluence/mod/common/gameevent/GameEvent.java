package org.confluence.mod.common.gameevent;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.confluence.mod.Confluence;
import org.mesdag.portlib.network.codec.PortStreamCodec;
import org.mesdag.portlib.wrapper.common.extensions.IPortResourceKeyExtension;

@SuppressWarnings({"unchecked", "rawtypes"})
public interface GameEvent {
    ResourceKey<Registry<GameEvent>> REGISTRY_KEY = ResourceKey.createRegistryKey(Confluence.asResource("game_event"));
    Codec<ResourceKey<? extends GameEvent>> KEY_CODEC = (Codec<ResourceKey<? extends GameEvent>>) (Codec) ResourceKey.codec(REGISTRY_KEY);
    PortStreamCodec<ByteBuf, ResourceKey<? extends GameEvent>> KEY_STREAM_CODEC = (PortStreamCodec<ByteBuf, ResourceKey<? extends GameEvent>>) (PortStreamCodec) IPortResourceKeyExtension.streamCodec(REGISTRY_KEY);

    static <E extends GameEvent> ResourceKey<E> createKey(ResourceLocation key) {
        return (ResourceKey<E>) ResourceKey.create(REGISTRY_KEY, key);
    }

    void open(MinecraftServer server);

    void close(MinecraftServer server);

    void tick();

    default void countKilled(LivingEntity living) {}

    default boolean canSpawnEntity(ServerLevel level, EntityType<?> type) {
        return true;
    }

    boolean canStart();

    boolean canEnd();

    void onStart();

    void onEnd();

    /// 事件结束后是否计入世界击败记录。存在失败结局的事件应返回本次结算结果。
    default boolean completedSuccessfully() {
        return true;
    }

    boolean started();

    boolean forceStart();

    void forceEnd();

    void decode(CompoundTag tag);

    void encode(CompoundTag tag);

    ResourceKey<? extends GameEvent> key();

    /// 入侵事件参与入侵互斥、城镇安全判定和击败记录。注册后此值应保持不变。
    default boolean isInvasion() {
        return false;
    }

    /// 环境事件返回 `false`，不阻止按非环境事件数量判断的 Boss 生成。
    default boolean isNonEnvEvent() {
        return true;
    }
}
