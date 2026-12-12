package org.confluence.mod.api.event.gameevent;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Lists;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraftforge.eventbus.api.Event;
import org.confluence.mod.common.gameevent.GameEvent;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * 服务端为世界事件构建刷怪列表前触发。修改 {@link #getModified()} 会改变本次生成的权重表。
 */
public class GameEventSpawnerDataModificationEvent extends Event {
    private final ResourceKey<? extends GameEvent> key;
    private final ServerLevel level;
    private final List<MobSpawnSettings.SpawnerData> original;
    private final List<MobSpawnSettings.SpawnerData> modified;

    public GameEventSpawnerDataModificationEvent(ResourceKey<? extends GameEvent> key, ServerLevel level, MobSpawnSettings.SpawnerData... original) {
        this.key = key;
        this.level = level;
        this.original = ImmutableList.copyOf(original);
        this.modified = Lists.newArrayList(original);
    }

    public ResourceKey<? extends GameEvent> getKey() {
        return key;
    }

    public ServerLevel getLevel() {
        return level;
    }

    /** 返回修改前的只读条目列表。 */
    public List<MobSpawnSettings.SpawnerData> getOriginal() {
        return original;
    }

    /** 返回本次构建使用的可修改列表，初始内容与原列表相同。 */
    public List<MobSpawnSettings.SpawnerData> getModified() {
        return modified;
    }

    @ApiStatus.Internal
    /** 按修改后的条目和权重生成刷怪表。 */
    public WeightedRandomList<MobSpawnSettings.SpawnerData> create() {
        return WeightedRandomList.create(modified);
    }
}
