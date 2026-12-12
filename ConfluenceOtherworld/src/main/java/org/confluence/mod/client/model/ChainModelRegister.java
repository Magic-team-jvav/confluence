package org.confluence.mod.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.ModelEvent;
import org.confluence.mod.Confluence;

// 发现并烘焙 `models/chain` 下的链条模型（3 格 / 5 格通用几何 + 各颜色的贴图子模型）。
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
    public static ModelResourceLocation location(String name) {
        return new ModelResourceLocation(Confluence.asResource("chain/" + name), "inventory");
    }

    private static ModelResourceLocation stripModelResourcePath(ResourceLocation resource) {
        String path = resource.getPath();
        path = path.substring(MODEL_PREFIX.length(), path.length() - JSON_SUFFIX.length());
        return new ModelResourceLocation(ResourceLocation.fromNamespaceAndPath(resource.getNamespace(), path), "inventory");
    }
}
