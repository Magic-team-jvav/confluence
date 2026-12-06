package org.confluence.mod.client.renderer.entity.bestiary;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import org.confluence.mod.Confluence;
import org.confluence.mod.client.model.entity.BaseSlimeModel;

public final class SlimeZombieRenderer extends ZombieRenderer {
    private static final ResourceLocation GEL_TEXTURE = Confluence.asResource("textures/entity/slime/slime_blue.png");

    public SlimeZombieRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new GelLayer(this, context.bakeLayer(BaseSlimeModel.OUTER_LAYER)));
    }

    private static final class GelLayer extends RenderLayer<Zombie, ZombieModel<Zombie>> {
        private final ModelPart shell;

        private GelLayer(ZombieRenderer renderer, ModelPart shell) {
            super(renderer);
            this.shell = shell;
        }

        @Override
        public void render(PoseStack poses, MultiBufferSource buffers, int light, Zombie zombie, float swing,
                           float amount, float partialTick, float age, float yaw, float pitch) {
            if (zombie.isInvisible()) return;
            poses.pushPose();
            if (getParentModel().young) {
                poses.scale(0.75F, 0.75F, 0.75F);
                poses.translate(0, 1, 0);
            }
            getParentModel().head.translateAndRotate(poses);
            // 外壳模型原本以脚底为基准，将其中心对齐到僵尸头部。
            poses.translate(0, 0.1F, 0);
            poses.scale(1.4F, 1.4F, 1.4F);
            poses.translate(0, -1.5F, 0);
            shell.render(poses, buffers.getBuffer(RenderType.entityTranslucent(GEL_TEXTURE)), light,
                    LivingEntityRenderer.getOverlayCoords(zombie, 0));
            poses.popPose();
        }
    }
}
