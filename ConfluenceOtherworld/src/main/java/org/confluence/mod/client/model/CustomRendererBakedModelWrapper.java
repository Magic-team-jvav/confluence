package org.confluence.mod.client.model;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraftforge.client.model.BakedModelWrapper;

/// isCustomRenderer = true
public class CustomRendererBakedModelWrapper extends BakedModelWrapper<BakedModel> {
    public CustomRendererBakedModelWrapper(BakedModel wrapped) {
        super(wrapped);
    }

    @Override
    public boolean isCustomRenderer() {
        return true;
    }
}
