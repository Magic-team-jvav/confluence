package org.confluence.mod.network.s2c;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.confluence.lib.network.IPacketS2C;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.gui.npc.AnglerDialogScreen;
import org.confluence.mod.common.entity.npc.mood.NPCMood;

/// 同步渔夫任务阶段。成功交付和当天已完成使用不同的对话。
public record OpenAnglerDialogPacketS2C(
        int entityId,
        NPCMood mood,
        byte state,
        Item questFish,
        String levelName,
        int questCount,
        Component catchConditions
) implements IPacketS2C {
    public static final byte COMPLETED = 0;
    public static final byte NO_QUEST = 1;
    public static final byte SHOW_HINT = 2;
    public static final byte WAKE_UP = 3;
    public static final byte TURNED_IN = 4;

    public static final Type<OpenAnglerDialogPacketS2C> TYPE = Confluence.createType("open_angler_dialog");
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenAnglerDialogPacketS2C> STREAM_CODEC =
            StreamCodec.ofMember(OpenAnglerDialogPacketS2C::write, OpenAnglerDialogPacketS2C::read);
    private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM_CODEC = ByteBufCodecs.registry(Registries.ITEM);

    public OpenAnglerDialogPacketS2C(int entityId, NPCMood mood, byte state, Item questFish, String levelName, int questCount) {
        this(entityId, mood, state, questFish, levelName, questCount, Component.empty());
    }

    @Override
    public void work(Player player) {
        AnglerDialogScreen.State s = switch (state) {
            case COMPLETED -> AnglerDialogScreen.State.COMPLETED;
            case NO_QUEST -> AnglerDialogScreen.State.NO_QUEST;
            case WAKE_UP -> AnglerDialogScreen.State.WAKE_UP;
            case TURNED_IN -> AnglerDialogScreen.State.TURNED_IN;
            default -> AnglerDialogScreen.State.SHOW_HINT;
        };
        AnglerDialogScreen.open(entityId, mood, s, questFish, levelName, questCount, catchConditions);
    }

    @Override
    public Type<OpenAnglerDialogPacketS2C> type() {
        return TYPE;
    }

    private void write(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        NPCMood.STREAM_CODEC.encode(buffer, mood);
        buffer.writeByte(state);
        ITEM_CODEC.encode(buffer, questFish);
        buffer.writeUtf(levelName);
        buffer.writeVarInt(questCount);
        ComponentSerialization.STREAM_CODEC.encode(buffer, catchConditions);
    }

    private static OpenAnglerDialogPacketS2C read(RegistryFriendlyByteBuf buffer) {
        return new OpenAnglerDialogPacketS2C(
                buffer.readVarInt(), NPCMood.STREAM_CODEC.decode(buffer), buffer.readByte(), ITEM_CODEC.decode(buffer),
                buffer.readUtf(), buffer.readVarInt(), ComponentSerialization.STREAM_CODEC.decode(buffer)
        );
    }
}
