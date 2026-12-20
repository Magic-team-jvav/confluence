package org.confluence.mod.common.gameevent;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import org.confluence.mod.Confluence;

/// 雪人军团。TODO 实装入侵波次和胜利结算后再开放自然与指令启动。
public enum FrostLegionGameEvent implements GameEvent {
    INSTANCE;
    public static final ResourceKey<FrostLegionGameEvent> KEY = GameEvent.createKey(Confluence.asResource("frost_legion"));

    @Override
    public void open(MinecraftServer server) {

    }

    @Override
    public void close(MinecraftServer server) {

    }

    @Override
    public void tick() {

    }

    @Override
    public boolean canStart() {
        return false;
    }

    @Override
    public boolean canEnd() {
        return false;
    }

    @Override
    public void onStart() {

    }

    @Override
    public void onEnd() {

    }

    @Override
    public boolean started() {
        return false;
    }

    @Override
    public boolean forceStart() {
        return false;
    }

    @Override
    public void forceEnd() {

    }

    @Override
    public void decode(CompoundTag tag) {

    }

    @Override
    public void encode(CompoundTag tag) {

    }

    @Override
    public boolean isInvasion() {
        return true;
    }

    @Override
    public ResourceKey<FrostLegionGameEvent> key() {
        return KEY;
    }
}
