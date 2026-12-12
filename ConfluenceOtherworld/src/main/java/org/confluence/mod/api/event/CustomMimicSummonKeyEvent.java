package org.confluence.mod.api.event;

import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import org.confluence.mod.common.entity.monster.BaseMimic;
import org.jetbrains.annotations.ApiStatus;
import org.mesdag.portlib.event.PortEventHooks;
import org.mesdag.portlib.event.entity.player.PortPlayerEvent;

@Deprecated(since = "1.2.15", forRemoval = true)
@ApiStatus.ScheduledForRemoval(inVersion = "1.3.0")
public class CustomMimicSummonKeyEvent extends PortPlayerEvent<org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent> {
    public CustomMimicSummonKeyEvent(org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent e) {
        super(e);
    }

    public ItemStack getKey() {
        return e.getKey();
    }

    public ChestMenu getMenu() {
        return e.getMenu();
    }

    public ChestBlockEntity getBlockEntity() {
        return e.getBlockEntity();
    }

    public static void summon(BaseMimic mimic, ChestBlockEntity blockEntity) {
        org.confluence.mod.api.event.item.CustomMimicSummonKeyEvent.summon(mimic, blockEntity);
    }

    static {
        PortEventHooks.register();
    }
}
