package org.confluence.mod.api.event;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

import java.util.List;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class RegisterEvilMaterialReplacesEvent extends PortEvent<org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent> implements IPortModBusEvent {
    public RegisterEvilMaterialReplacesEvent(org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent e) {
        super(e);
    }

    public static @Nullable Item fromCorrupt(Item corruptItem) {
        return org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent.fromCorrupt(corruptItem);
    }

    public static @Nullable Item fromCrimson(Item crimsonItem) {
        return org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent.fromCrimson(crimsonItem);
    }

    public static @Nullable Item getPossible(Item source, boolean corrupt, boolean crimson) {
        return org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent.getPossible(source, corrupt, crimson);
    }

    public static List<ItemStack> replaceTargets(List<ItemStack> original, boolean corrupt, boolean crimson) {
        return org.confluence.mod.api.event.world.RegisterEvilMaterialReplacesEvent.replaceTargets(original, corrupt, crimson);
    }

    public void register(ItemLike corruptItem, ItemLike crimsonItem) {
        e.register(corruptItem, crimsonItem);
    }

    static {
        PortEventHooks.register();
    }
}
