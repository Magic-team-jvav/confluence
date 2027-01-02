package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class SilverfishFormRenderer {
    private static @Nullable Silverfish renderEntity;

    private SilverfishFormRenderer() {}

    public static boolean render(Player player, float partialTick, PoseStack poses, MultiBufferSource buffers, int packedLight) {
        if (renderEntity == null || renderEntity.level() != player.level()) {
            renderEntity = EntityType.SILVERFISH.create(player.level());
        }
        Silverfish fish = renderEntity;
        if (fish == null) return false;

        fish.copyPosition(player);
        fish.yBodyRotO = fish.yBodyRot = player.yBodyRot;
        fish.yHeadRotO = fish.yHeadRot = player.yHeadRot;
        fish.tickCount = player.tickCount;

        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(fish);
        renderer.render(fish, player.getYRot(), partialTick, poses, buffers, packedLight);
        return true;
    }

    public static void clear() {
        renderEntity = null;
    }
}
