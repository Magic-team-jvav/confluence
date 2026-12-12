package org.confluence.mod.common.summoner.minion;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.util.LibStreamCodecUtils;
import org.confluence.mod.api.event.summon.MinionSlotLimitEvent;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public enum MinionSlotType {
    Minion,
    Sentry,
    None;

    public static final PortStreamCodec<FriendlyByteBuf, MinionSlotType> STREAM_CODEC = LibStreamCodecUtils.fromEnum(values());

    public int getLimit(Player player) {
        AttributeInstance instance = switch (this) {
            case Minion -> player.getAttribute(ConfluenceMagicLib.MINION_CAPACITY);
            case Sentry -> player.getAttribute(ConfluenceMagicLib.SENTRY_CAPACITY);
            case None -> null;
        };
        if (instance == null) return 0;
        return PortEventHandler.postEventWithReturn(new MinionSlotLimitEvent(player, this, (int) instance.getValue())).getLimit();
    }
}
