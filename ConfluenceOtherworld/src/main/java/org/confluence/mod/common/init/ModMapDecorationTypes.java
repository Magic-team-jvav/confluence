package org.confluence.mod.common.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.mod.Confluence;

public final class ModMapDecorationTypes {
    public static final DeferredRegister<MapDecorationType> TYPES = DeferredRegister.create(Registries.MAP_DECORATION_TYPE, Confluence.MODID);
    public static final DeferredHolder<MapDecorationType, MapDecorationType> SPARKLING_EXPLORER = TYPES.register(
            "sparkling_explorer",
            () -> new MapDecorationType(Confluence.asResource("sparkling_explorer"), true, -1, true, false)
    );

    private ModMapDecorationTypes() {}

    public static void register(IEventBus eventBus) {
        TYPES.register(eventBus);
    }
}
