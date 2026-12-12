package org.confluence.mod.api.event;

import net.minecraft.resources.ResourceLocation;
import org.confluence.mod.client.effect.biome.BiomeSkyEffect;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class BiomeSkyEffectRegisterEvent extends PortEvent<org.confluence.mod.api.event.client.BiomeSkyEffectRegisterEvent> implements IPortModBusEvent {
    public BiomeSkyEffectRegisterEvent(org.confluence.mod.api.event.client.BiomeSkyEffectRegisterEvent e) {
        super(e);
    }

    public void register(ResourceLocation id, BiomeSkyEffect effect) {
        e.register(id, effect);
    }

    static {
        PortEventHooks.register();
    }
}
