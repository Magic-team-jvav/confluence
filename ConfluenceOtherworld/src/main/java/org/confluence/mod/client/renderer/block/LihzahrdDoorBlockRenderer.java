package org.confluence.mod.client.renderer.block;

import net.minecraft.world.phys.AABB;
import org.confluence.mod.Confluence;
import org.confluence.mod.common.block.common.LihzahrdDoorBlock;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class LihzahrdDoorBlockRenderer extends GeoBlockRenderer<LihzahrdDoorBlock.BEntity> {
    public LihzahrdDoorBlockRenderer() {
        super(new DefaultedBlockGeoModel<LihzahrdDoorBlock.BEntity>(Confluence.asResource("lihzahrd_door"))
                .withAltTexture(Confluence.asResource("lihzahrd/lihzahrd_door")));
    }

    @Override
    public AABB getRenderBoundingBox(LihzahrdDoorBlock.BEntity blockEntity) {
        var pos = blockEntity.getBlockPos();
        // 包含向两侧滑开的门板，避免核心离开视锥时整扇门消失。
        return new AABB(pos.getX() - 5, pos.getY() - 2, pos.getZ() - 5,
                pos.getX() + 6, pos.getY() + 2, pos.getZ() + 6);
    }
}
