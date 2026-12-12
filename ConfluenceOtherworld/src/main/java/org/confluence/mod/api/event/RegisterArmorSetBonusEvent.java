package org.confluence.mod.api.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;
import org.confluence.mod.common.init.armor.ArmorSetBonusKey;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class RegisterArmorSetBonusEvent extends Event implements IModBusEvent {
    private final org.confluence.mod.api.event.player.RegisterArmorSetBonusEvent e;

    public RegisterArmorSetBonusEvent(org.confluence.mod.api.event.player.RegisterArmorSetBonusEvent e) {
        this.e = e;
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
        DeprecatedEventDispatch.register("player");
    }
}
