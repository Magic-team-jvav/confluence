package org.confluence.mod.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.entity.mount.RollerSkatesMount;
import org.confluence.terra_curio.client.model.accessory.AccessoryGeoModel;
import org.confluence.terra_curio.client.renderer.accessory.AccessoryGeoRenderer;
import software.bernie.geckolib.util.RenderUtils;

/// 轮滑鞋由玩家层绘制，左右鞋各自继承对应腿的最终姿势。坐骑实体只负责移动。
public final class RollerSkatesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ResourceLocation MODEL = Confluence.asResource("geo/entity/rideable/roller_skates.geo.json");

    private final Reference2ObjectMap<EntityType<?>, Boots> boots = new Reference2ObjectOpenHashMap<>();

    public RollerSkatesLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    public static ResourceLocation texture(ResourceLocation id) {
        return id.withPrefix("textures/entity/rideable/").withSuffix(".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        if (player.isInvisible() || !(player.getVehicle() instanceof RollerSkatesMount skates))
            return;
        Boots pair = boots.computeIfAbsent(skates.getType(), Boots::new);
        pair.draw(getParentModel().leftLeg, "armorLeftBoot", pose, buffers, light);
        pair.draw(getParentModel().rightLeg, "armorRightBoot", pose, buffers, light);
    }

    private static final class Boots extends AccessoryGeoRenderer {
        private Boots(EntityType<?> type) {
            super(new AccessoryGeoModel(MODEL, texture(BuiltInRegistries.ENTITY_TYPE.getKey(type))));
        }

        private void draw(ModelPart leg, String name, PoseStack pose, MultiBufferSource buffers, int light) {
            if (!leg.visible) return;
            var model = geoModel.getBakedModel();
            if (model == null) return;
            var boot = model.getBone(name).orElse(null);
            if (boot == null) return;
            // 与背包物品共用烘焙模型，只变换当前矩阵，避免物品继承上一帧的迈步角度。
            pose.pushPose();
            leg.translateAndRotate(pose);
            pose.scale(-1, -1, 1);
            RenderUtils.translateAwayFromPivotPoint(pose, boot);
            renderChildBones(pose, boot, buffers.getBuffer(currentRenderType()), light);
            pose.popPose();
        }
    }
}
