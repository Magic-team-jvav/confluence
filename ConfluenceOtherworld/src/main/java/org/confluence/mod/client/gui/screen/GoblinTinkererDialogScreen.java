package org.confluence.mod.client.gui.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.network.c2s.OpenNPCServicePacketC2S;

/// 哥布林工匠的专属服务入口，公共商店不负责重铸业务。
public final class GoblinTinkererDialogScreen extends NPCDialogScreen {

    public GoblinTinkererDialogScreen(int entityId) {
        super(entityId, true);
    }

    @Override
    protected void addTradeButtons(BaseNPC npc) {
        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.dialog"), button -> selectDialog(npc)).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.confluence.shop"), button -> OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.TRADE)).build());
        addRenderableWidget(Button.builder(Component.translatable("button.confluence.reforge"), button -> OpenNPCServicePacketC2S.sendToServer(entityId, OpenNPCServicePacketC2S.REFORGE)).build());
    }
}
