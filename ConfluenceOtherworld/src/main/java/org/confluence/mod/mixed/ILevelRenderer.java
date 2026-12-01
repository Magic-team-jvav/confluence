package org.confluence.mod.mixed;

import net.minecraft.client.Minecraft;

public interface ILevelRenderer {
    void confluence$rebuildAllChunks();

    static void rebuildAllChunks() {
        ((ILevelRenderer) Minecraft.getInstance().levelRenderer).confluence$rebuildAllChunks();
    }
}
