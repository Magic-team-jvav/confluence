package org.confluence.mod.common.item.common;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.confluence.lib.color.GlobalColors;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.lib.common.item.CustomRarityItem;
import org.confluence.mod.common.data.spawner.NPCSpawner;
import org.confluence.mod.util.OverworldUtils;

public class NPCInvitationItem extends CustomRarityItem {
    public NPCInvitationItem() {
        super(new Properties().stacksTo(1), ModRarity.WHITE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack itemStack = player.getItemInHand(usedHand);
        if (player instanceof ServerPlayer serverPlayer && level.dimension() == OverworldUtils.dimension()) {
            NPCSpawner.Region region = new NPCSpawner.Region(player.chunkPosition());
            NPCSpawner.INSTANCE.inviteResidents(serverPlayer.serverLevel(), player.blockPosition());
            player.sendSystemMessage(Component.translatable(
                    "event.confluence.npc_invitation",
                    region.x(), region.z(),
                    region.x() + 15, region.z() + 15
            ).withColor(GlobalColors.TIPS.get()));
        }
        return InteractionResultHolder.sidedSuccess(itemStack, level.isClientSide);
    }
}
