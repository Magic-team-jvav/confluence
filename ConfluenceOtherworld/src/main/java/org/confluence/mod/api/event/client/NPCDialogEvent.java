package org.confluence.mod.api.event.client;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.jetbrains.annotations.Nullable;

/**
 * 客户端选好对话后触发。没有匹配台词时键为 {@code null}，可指定其他翻译键。
 */
public final class NPCDialogEvent extends PlayerEvent {
    private final BaseNPC npc;
    private final boolean rescued;
    private final boolean homeless;
    private final int deaths;
    private @Nullable String dialogKey;

    public NPCDialogEvent(Player player, BaseNPC npc, boolean rescued, boolean homeless, int deaths, @Nullable String dialogKey) {
        super(player);
        this.npc = npc;
        this.rescued = rescued;
        this.homeless = homeless;
        this.deaths = deaths;
        this.dialogKey = dialogKey;
    }

    public BaseNPC getNpc() {
        return npc;
    }

    public boolean isRescued() {
        return rescued;
    }

    public boolean isHomeless() {
        return homeless;
    }

    public int getDeaths() {
        return deaths;
    }

    public @Nullable String getDialogKey() {
        return dialogKey;
    }

    /**
     * 指定这次对话使用的翻译键。传入 {@code null} 表示没有匹配的台词。
     */
    public void setDialogKey(@Nullable String dialogKey) {
        this.dialogKey = dialogKey;
    }
}
