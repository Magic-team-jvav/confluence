package org.confluence.mod.common.summoner.minion;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.util.LibStreamCodecUtils;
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
        return instance == null ? 0 : (int) instance.getValue();
    }
}
