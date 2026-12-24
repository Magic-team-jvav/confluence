package org.confluence.mod.client.renderer.entity.slime;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.QueenSlimePartModel;
import org.confluence.mod.common.entity.boss.QueenSlime;
import software.bernie.geckolib.cache.object.GeoBone;

public final class QueenSlimeRenderer extends GeoSlimeRenderer<QueenSlime> {
    public QueenSlimeRenderer(EntityRendererProvider.Context context) {
        super(context, new QueenSlimePartModel<>("queen_slime"), Confluence.asResource("textures/entity/queen_slime/queen_slime_crown.png"));
    }

    @Override
    public void renderRecursively(PoseStack poses, QueenSlime queen, GeoBone bone, RenderType type, MultiBufferSource buffers,
                                  VertexConsumer vertices, boolean reRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        if (bone.getName().equals(queen.isFlyingPhase() ? "first" : "wings")) return;
        super.renderRecursively(poses, queen, bone, type, buffers, vertices, reRender, partialTick, light, overlay, red, green, blue, alpha);
    }

    @Override
    protected float getEffectiveModelScale(QueenSlime queen) {
        return queen.getType().getWidth() * 2;
    }
}
