package org.confluence.mod.api.event;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.confluence.mod.client.effect.biome.BiomeSkyEffect;
import org.jetbrains.annotations.ApiStatus;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class BiomeSkyEffectRegisterEvent extends Event implements IModBusEvent {
    private final org.confluence.mod.api.event.client.BiomeSkyEffectRegisterEvent e;

    public BiomeSkyEffectRegisterEvent(org.confluence.mod.api.event.client.BiomeSkyEffectRegisterEvent e) {
        this.e = e;
    }

    public void register(ResourceLocation id, BiomeSkyEffect effect) {
        e.register(id, effect);
    }

    static {
        DeprecatedEventDispatch.register("client");
    }
}
