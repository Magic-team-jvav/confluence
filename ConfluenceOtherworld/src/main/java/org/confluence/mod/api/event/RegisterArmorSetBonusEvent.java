package org.confluence.mod.api.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

import java.util.function.Consumer;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class RegisterArmorSetBonusEvent extends PortEvent<org.confluence.mod.api.event.player.RegisterArmorSetBonusEvent> implements IPortModBusEvent {
    public RegisterArmorSetBonusEvent(org.confluence.mod.api.event.player.RegisterArmorSetBonusEvent e) {
        super(e);
    }

    public void register(
            ResourceLocation id,
            int tooltipCount,
            @Nullable ItemLike head,
            @Nullable ItemLike chest,
            @Nullable ItemLike legs,
            @Nullable ItemLike feet,
            Consumer<ArmorSetBonusKey> consumer
    ) {
        e.register(id, tooltipCount, head, chest, legs, feet, consumer);
    }

    static {
        PortEventHooks.register();
    }
}
