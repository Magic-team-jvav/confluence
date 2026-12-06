package org.confluence.mod.client.renderer.block;

import org.confluence.mod.client.model.block.GardenGnomeBlockModel;
import org.confluence.mod.common.block.natural.GardenGnomeBlock;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

/// 花园侏儒的方块渲染器。
///
/// 四向朝向**不要**在这里自己转：GeckoLib 的 `GeoBlockRenderer` 在 `actuallyRender` 里已经按
/// `getFacing(animatable)` 调了 `rotateBlock(...)`，而默认的 `getFacing` 就是读
/// `HorizontalDirectionalBlock.FACING`。再叠一层旋转会与它互相抵消，
/// 表现成「只有部分朝向看起来有变化」。若以后模型正面方向与 GeckoLib 约定相反，
/// 只需覆写 `getFacing` 返回 `FACING.getOpposite()`，仍然不要动 pose。
public class GardenGnomeBlockRenderer extends GeoBlockRenderer<GardenGnomeBlock.BEntity> {
    public GardenGnomeBlockRenderer() {
        super(new GardenGnomeBlockModel());
    }
}