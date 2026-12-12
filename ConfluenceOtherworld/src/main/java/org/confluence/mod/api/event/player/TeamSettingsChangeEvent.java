package org.confluence.mod.api.event.player;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.data.Team;

/**
 * 玩家请求更换队伍或切换 PvP 时在服务端触发。取消后将原设置同步回发起请求的客户端。
 */
public final class TeamSettingsChangeEvent extends PlayerEvent implements ICancellableEvent {
    private final Team previousTeam;
    private final Team team;
    private final boolean previousPvp;
    private final boolean pvp;

    public TeamSettingsChangeEvent(ServerPlayer player, Team previousTeam, Team team, boolean previousPvp, boolean pvp) {
        super(player);
        this.previousTeam = previousTeam;
        this.team = team;
        this.previousPvp = previousPvp;
        this.pvp = pvp;
    }

    public Team getPreviousTeam() {
        return previousTeam;
    }

    public Team getTeam() {
        return team;
    }

    public boolean isPreviousPvp() {
        return previousPvp;
    }

    public boolean isPvp() {
        return pvp;
    }
}
