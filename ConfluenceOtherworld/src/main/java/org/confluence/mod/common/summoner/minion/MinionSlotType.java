package org.confluence.mod.common.summoner.minion;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.util.LibStreamCodecUtils;
import org.confluence.mod.api.event.summon.MinionSlotLimitEvent;

public enum MinionSlotType {
    Minion,
    Sentry,
    None;

    public static final StreamCodec<FriendlyByteBuf, MinionSlotType> STREAM_CODEC = LibStreamCodecUtils.fromEnum(values());

    public int getLimit(Player player) {
        AttributeInstance instance = switch (this) {
            case Minion -> player.getAttribute(ConfluenceMagicLib.MINION_CAPACITY);
            case Sentry -> player.getAttribute(ConfluenceMagicLib.SENTRY_CAPACITY);
            case None -> null;
        };
        if (instance == null) return 0;
        return NeoForge.EVENT_BUS.post(new MinionSlotLimitEvent(player, this, (int) instance.getValue())).getLimit();
    }
}
