package org.confluence.mod.client.renderer.accessory;

import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.terra_curio.client.renderer.accessory.LayeredGeoRenderer;
import org.confluence.terra_curio.client.renderer.accessory.LayeredGeoRenderer.Layer;

/// 本体独有的饰品 geo 模型登记处。
///
/// 模型与贴图分别放在 `confluence:geo/accessory` 和 `confluence:textures/accessory` 下，
/// 部位图层与吸附逻辑复用 TerraCurio 的 {@link LayeredGeoRenderer}。
public final class AccessoryRenderers {
    private AccessoryRenderers() {}

    public static void register() {
        // 头部：头顶
        LayeredGeoRenderer.register(AccessoryItems.NATURES_GIFT, Layer.HEAD_TOP, 0);
        LayeredGeoRenderer.register(AccessoryItems.ARCANE_FLOWER, Layer.HEAD_TOP, 200);
        // 手部：双手位
        LayeredGeoRenderer.register(AccessoryItems.MAGIC_CUFFS, Layer.DOUBLE_HAND, 1100, LayeredGeoRenderer.SHACKLE_MODEL);
        LayeredGeoRenderer.register(AccessoryItems.CELESTIAL_CUFFS, Layer.DOUBLE_HAND, 1200, LayeredGeoRenderer.SHACKLE_MODEL);
        // 手部：右手手环
        LayeredGeoRenderer.register(AccessoryItems.BAND_OF_STARPOWER, Layer.RIGHT_HAND, 200);
        LayeredGeoRenderer.register(AccessoryItems.MANA_REGENERATION_BAND, Layer.RIGHT_HAND, 300);
        LayeredGeoRenderer.register(AccessoryItems.CHARM_OF_MYTHS, Layer.RIGHT_HAND, 400);
        // 身体：斗篷位
        LayeredGeoRenderer.register(AccessoryItems.CHROMATIC_CLOAK, Layer.CLOAK, 100, LayeredGeoRenderer.CLOAK_MODEL);
        LayeredGeoRenderer.register(AccessoryItems.MANA_CLOAK, Layer.CLOAK, 300, LayeredGeoRenderer.CLOAK_MODEL);
        // 身体：瓶位
        LayeredGeoRenderer.register(AccessoryItems.MANA_FLOWER, Layer.BOTTLE, 400);
        // 身体：背后位
        LayeredGeoRenderer.register(AccessoryItems.ANGLER_TACKLE_BAG, Layer.BACK, 200);
        LayeredGeoRenderer.register(AccessoryItems.LAVAPROOF_TACKLE_BAG, Layer.BACK, 300);
        // 身体：项链位
        LayeredGeoRenderer.register(AccessoryItems.PYGMY_NECKLACE, Layer.NECKLACE, 900, LayeredGeoRenderer.CHARM_MODEL);
    }
}
