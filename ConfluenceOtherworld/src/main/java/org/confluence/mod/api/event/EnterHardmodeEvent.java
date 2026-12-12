package org.confluence.mod.api.event;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.eventbus.api.Event;

/**
 * 服务端进入困难模式时触发。
 */
public class EnterHardmodeEvent extends Event {
    private final MinecraftServer server;

    public EnterHardmodeEvent(MinecraftServer server) {
        this.server = server;
    }

    public MinecraftServer getServer() {
        return server;
    }
}
