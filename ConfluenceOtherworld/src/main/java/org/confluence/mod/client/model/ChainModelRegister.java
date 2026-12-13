package org.confluence.mod.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import org.confluence.mod.Confluence;

/// 发现并烘焙 `models/chain` 下的链条模型（3 格 / 5 格通用几何 + 各颜色的贴图子模型）。
///
/// 附加模型在 1.20.1 里按原版路径解析：登记 `chain/<name>` 才读 `models/chain/<name>.json`，
/// 而 `ModelResourceLocation` 的 `inventory` 变体会被加 `item/` 前缀去找 `models/item/chain/<name>.json`。
/// 所以这里登记与查询都用同一个不带变体的 {@link ResourceLocation}。
public final class ChainModelRegister {
    private static final String RESOURCE_FOLDER = "models/chain";
    private static final String MODEL_PREFIX = "models/";
    private static final String JSON_SUFFIX = ".json";

    private ChainModelRegister() {
    }

    public static void register(ModelEvent.RegisterAdditional event) {
        Minecraft.getInstance().getResourceManager()
                .listResources(RESOURCE_FOLDER, location -> location.getPath().endsWith(JSON_SUFFIX))
                .keySet().stream().map(ChainModelRegister::stripModelResourcePath).forEach(event::register);
    }

    /// 链条模型位置：`assets/confluence/models/chain/<name>.json`。
    public static ResourceLocation location(String name) {
        return Confluence.asResource("chain/" + name);
    }

    private static ResourceLocation stripModelResourcePath(ResourceLocation resource) {
        String path = resource.getPath();
        path = path.substring(MODEL_PREFIX.length(), path.length() - JSON_SUFFIX.length());
        return ResourceLocation.fromNamespaceAndPath(resource.getNamespace(), path);
    }
}
