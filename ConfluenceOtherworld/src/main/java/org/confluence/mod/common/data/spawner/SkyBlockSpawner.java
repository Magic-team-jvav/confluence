package org.confluence.mod.common.data.spawner;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.CustomSpawner;

public class SkyBlockSpawner implements CustomSpawner {
    @Override
    public int tick(ServerLevel level, boolean spawnEnemies, boolean spawnFriendlies) {
        return 0;
    }
}
